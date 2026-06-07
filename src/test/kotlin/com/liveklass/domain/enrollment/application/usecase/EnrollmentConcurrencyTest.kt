package com.liveklass.domain.enrollment.application.usecase

import com.liveklass.TestcontainersConfiguration
import com.liveklass.domain.classmate.domain.repository.ClassmateRepository
import com.liveklass.domain.classmate.fixture.ClassmateTestFixture
import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.course.fixture.CourseTestFixture
import com.liveklass.domain.creator.domain.repository.CreatorRepository
import com.liveklass.domain.creator.fixture.CreatorTestFixture
import com.liveklass.domain.enrollment.application.dto.request.EnrollmentCreateRequest
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResult
import com.liveklass.domain.enrollment.application.exception.DuplicateActiveEnrollmentException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.application.usecase.command.CancelEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.CreateEnrollmentUseCase
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.data.repository.findByIdOrNull
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.measureTimeMillis

private val EnrollmentCreateResult.enrollmentId: Long
    get() = (this as EnrollmentCreateResult.Enrolled).response.enrollmentId

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class EnrollmentConcurrencyTest(
    private val createEnrollmentUseCase: CreateEnrollmentUseCase,
    private val cancelEnrollmentUseCase: CancelEnrollmentUseCase,
    private val enrollmentRepository: EnrollmentRepository,
    private val courseRepository: CourseRepository,
    private val classmateRepository: ClassmateRepository,
    private val creatorRepository: CreatorRepository,
) : DescribeSpec({
        beforeTest {
            enrollmentRepository.deleteAll()
            courseRepository.deleteAll()
            classmateRepository.deleteAll()
            creatorRepository.deleteAll()
        }

        fun saveCreatorId(): Long = creatorRepository.save(CreatorTestFixture.createCreator()).id

        fun saveClassmateIds(count: Int): List<Long> =
            (1..count).map { classmateRepository.save(ClassmateTestFixture.createClassmate(name = "수강생-$it")).id }

        fun saveOpenCourse(
            creatorId: Long,
            capacity: Int,
        ): Course =
            courseRepository.save(
                CourseTestFixture.createUnsavedCourse(creatorId = creatorId, capacity = capacity, open = true),
            )

        fun reloadCourse(courseId: Long): Course =
            courseRepository.findByIdOrNull(courseId) ?: error("course not found")

        fun activeEnrollmentCount(courseId: Long): Long =
            enrollmentRepository
                .findAll()
                .count { it.courseId == courseId && it.status != EnrollmentStatus.CANCELLED }
                .toLong()

        /**
         * 동시 실행 헬퍼 메서드
         */
        fun runSimultaneously(
            tasks: List<() -> Unit>,
            doneTimeoutSec: Long = 60,
        ) {
            val executor = Executors.newFixedThreadPool(tasks.size)
            val readyLatch = CountDownLatch(tasks.size)
            val startLatch = CountDownLatch(1)
            val doneLatch = CountDownLatch(tasks.size)

            tasks.forEach { task ->
                executor.submit {
                    readyLatch.countDown()
                    try {
                        startLatch.await()
                        task()
                    } finally {
                        doneLatch.countDown()
                    }
                }
            }

            readyLatch.await(30, TimeUnit.SECONDS) shouldBe true
            startLatch.countDown()
            doneLatch.await(doneTimeoutSec, TimeUnit.SECONDS) shouldBe true
            executor.shutdown()
            executor.awaitTermination(30, TimeUnit.SECONDS) shouldBe true
        }

        /**
         * 수강신청 task 빌더
         */
        fun buildEnrollTask(
            classmateId: Long,
            courseId: Long,
            counters: EnrollCounters,
        ): () -> Unit =
            {
                try {
                    when (createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))) {
                        is EnrollmentCreateResult.Enrolled -> counters.enrolled.incrementAndGet()
                        is EnrollmentCreateResult.Waitlisted -> counters.waitlisted.incrementAndGet()
                    }
                } catch (e: DuplicateActiveEnrollmentException) {
                    counters.duplicateFail.incrementAndGet()
                } catch (e: DataIntegrityViolationException) {
                    counters.duplicateFail.incrementAndGet()
                } catch (e: PessimisticLockingFailureException) {
                    counters.lockFail.incrementAndGet()
                } catch (e: Exception) {
                    counters.unexpectedFail.incrementAndGet()
                }
            }

        /**
         * 동시 수강신청 테스트 헬퍼 메서드
         */
        fun runConcurrentEnroll(
            classmateIds: List<Long>,
            courseId: Long,
            doneTimeoutSec: Long = 60,
        ): EnrollResult {
            val counters = EnrollCounters()
            val tasks = classmateIds.map { buildEnrollTask(it, courseId, counters) }

            // elapsedMs: 동시 신청 처리 소요 시간 확인용
            val elapsedMs = measureTimeMillis { runSimultaneously(tasks, doneTimeoutSec = doneTimeoutSec) }

            return counters.toResult(elapsedMs)
        }

        /**
         * 수강 취소 task 빌더
         */
        fun buildCancelTask(
            enrollmentId: Long,
            classmateId: Long,
            counters: CancelCounters,
        ): () -> Unit =
            {
                try {
                    cancelEnrollmentUseCase.execute(enrollmentId, classmateId)
                    counters.success.incrementAndGet()
                } catch (e: InvalidEnrollmentStateTransitionException) {
                    counters.stateFail.incrementAndGet()
                } catch (e: PessimisticLockingFailureException) {
                    counters.lockFail.incrementAndGet()
                } catch (e: Exception) {
                    counters.unexpectedFail.incrementAndGet()
                }
            }

        /**
         * 동시 수강 취소 테스트 헬퍼 메서드
         */
        fun runConcurrentCancel(
            enrollmentId: Long,
            classmateId: Long,
            attempts: Int,
            doneTimeoutSec: Long = 60,
        ): CancelResult {
            val counters = CancelCounters()
            val tasks = List(attempts) { buildCancelTask(enrollmentId, classmateId, counters) }

            runSimultaneously(tasks, doneTimeoutSec = doneTimeoutSec)

            return counters.toResult()
        }

        describe("CreateEnrollmentUseCase 동시 신청") {
            it("정원이 5명인 강의에 50건이 동시 신청되어도 정원을 초과하지 않고 나머지는 대기열로 간다") {
                val capacity = 5
                val attempts = 50
                val creatorId = saveCreatorId()
                val classmateIds = saveClassmateIds(attempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val result = runConcurrentEnroll(classmateIds, courseId)

                result.unexpectedFail shouldBe 0
                result.enrolled shouldBe capacity
                result.waitlisted shouldBe (attempts - capacity)
                result.enrolled + result.waitlisted + result.duplicateFail + result.lockFail shouldBe attempts
                reloadCourse(courseId).enrolledCount shouldBe capacity
                activeEnrollmentCount(courseId) shouldBe capacity.toLong()
            }

            it("정원 하나 남은 강의에 100건이 동시 신청되어도 1명만 신청되고 나머지는 대기열로 간다") {
                val capacity = 1
                val attempts = 100
                val creatorId = saveCreatorId()
                val classmateIds = saveClassmateIds(attempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val result = runConcurrentEnroll(classmateIds, courseId)

                result.unexpectedFail shouldBe 0
                result.enrolled shouldBe capacity
                result.waitlisted shouldBe (attempts - capacity)
                result.enrolled + result.waitlisted + result.duplicateFail + result.lockFail shouldBe attempts
                reloadCourse(courseId).enrolledCount shouldBe capacity
                activeEnrollmentCount(courseId) shouldBe capacity.toLong()
            }

            it("정원 100명 강의에 800건이 동시 신청되어도 정원을 초과하지 않는다") {
                val capacity = 100
                val attempts = 800
                val creatorId = saveCreatorId()
                val classmateIds = saveClassmateIds(attempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val result = runConcurrentEnroll(classmateIds, courseId, doneTimeoutSec = 180)

                val total =
                    result.enrolled + result.waitlisted + result.duplicateFail +
                        result.lockFail + result.unexpectedFail

                total shouldBe attempts
                result.enrolled shouldBeLessThanOrEqual capacity
                reloadCourse(courseId).enrolledCount shouldBe result.enrolled
                activeEnrollmentCount(courseId) shouldBe result.enrolled.toLong()
            }

            it("같은 클래스메이트의 동시 신청은 한 번만 성공하고 row 1건만 유지된다") {
                val attempts = 10
                val creatorId = saveCreatorId()
                val courseId = saveOpenCourse(creatorId, capacity = 100).id
                val classmateId = saveClassmateIds(1).first()
                val ids = List(attempts) { classmateId }

                val result = runConcurrentEnroll(ids, courseId)

                result.unexpectedFail shouldBe 0
                result.enrolled shouldBe 1
                result.waitlisted shouldBe 0
                result.enrolled + result.duplicateFail + result.lockFail shouldBe attempts
                reloadCourse(courseId).enrolledCount shouldBe 1
                activeEnrollmentCount(courseId) shouldBe 1L
                enrollmentRepository.findAll().count { it.courseId == courseId } shouldBe 1
            }
        }

        describe("CancelEnrollmentUseCase 동시 취소") {
            it("같은 신청 건에 동시 취소가 몰려도 정원 복원은 1회만 일어난다") {
                val capacity = 10
                val cancelAttempts = 20
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateIds(1).first()
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val enrollmentId =
                    createEnrollmentUseCase
                        .execute(classmateId, EnrollmentCreateRequest(courseId))
                        .enrollmentId

                reloadCourse(courseId).enrolledCount shouldBe 1

                val result = runConcurrentCancel(enrollmentId, classmateId, cancelAttempts)

                result.unexpectedFail shouldBe 0
                result.success shouldBe 1
                result.success + result.stateFail + result.lockFail shouldBe cancelAttempts
                reloadCourse(courseId).enrolledCount shouldBe 0
                (enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.CANCELLED
                activeEnrollmentCount(courseId) shouldBe 0L
            }

            it("만석 강의의 기존 신청 취소와 신규 신청이 경합해도 활성 신청 수가 정원을 넘지 않는다") {
                val capacity = 5
                val newAttempts = 20
                val creatorId = saveCreatorId()
                val existingIds = saveClassmateIds(capacity)
                val newIds = saveClassmateIds(newAttempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                // 만석으로 만든다 (직렬 실행)
                val createdIds =
                    existingIds.map {
                        createEnrollmentUseCase.execute(it, EnrollmentCreateRequest(courseId)).enrollmentId
                    }
                reloadCourse(courseId).enrolledCount shouldBe capacity

                val cancelCounters = CancelCounters()
                val enrollCounters = EnrollCounters()

                val cancelTasks =
                    createdIds.zip(existingIds).map { (enrollmentId, classmateId) ->
                        buildCancelTask(enrollmentId, classmateId, cancelCounters)
                    }

                val enrollTasks =
                    newIds.map { classmateId ->
                        buildEnrollTask(classmateId, courseId, enrollCounters)
                    }

                runSimultaneously(cancelTasks + enrollTasks)

                cancelCounters.unexpectedFail.get() shouldBe 0
                enrollCounters.unexpectedFail.get() shouldBe 0

                val cancelTotal =
                    cancelCounters.success.get() + cancelCounters.stateFail.get() + cancelCounters.lockFail.get()
                val enrollTotal =
                    enrollCounters.enrolled.get() +
                        enrollCounters.waitlisted.get() +
                        enrollCounters.duplicateFail.get() +
                        enrollCounters.lockFail.get()
                cancelTotal shouldBe createdIds.size
                enrollTotal shouldBe newAttempts

                val finalCourse = reloadCourse(courseId)
                finalCourse.enrolledCount shouldBeLessThanOrEqual capacity
                activeEnrollmentCount(courseId) shouldBe finalCourse.enrolledCount.toLong()
            }
        }
    }) {
    private data class EnrollResult(
        val enrolled: Int,
        val waitlisted: Int,
        val duplicateFail: Int,
        val lockFail: Int,
        val unexpectedFail: Int,
        // elapsedMs: 동시 신청 처리 소요 시간 확인용
        val elapsedMs: Long,
    )

    private data class CancelResult(
        val success: Int,
        val stateFail: Int,
        val lockFail: Int,
        val unexpectedFail: Int,
    )

    private class EnrollCounters {
        val enrolled = AtomicInteger()
        val waitlisted = AtomicInteger()
        val duplicateFail = AtomicInteger()
        val lockFail = AtomicInteger()
        val unexpectedFail = AtomicInteger()

        fun toResult(elapsedMs: Long): EnrollResult =
            EnrollResult(
                enrolled = enrolled.get(),
                waitlisted = waitlisted.get(),
                duplicateFail = duplicateFail.get(),
                lockFail = lockFail.get(),
                unexpectedFail = unexpectedFail.get(),
                elapsedMs = elapsedMs,
            )
    }

    private class CancelCounters {
        val success = AtomicInteger()
        val stateFail = AtomicInteger()
        val lockFail = AtomicInteger()
        val unexpectedFail = AtomicInteger()

        fun toResult(): CancelResult =
            CancelResult(
                success = success.get(),
                stateFail = stateFail.get(),
                lockFail = lockFail.get(),
                unexpectedFail = unexpectedFail.get(),
            )
    }
}
