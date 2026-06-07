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
import com.liveklass.domain.enrollment.application.exception.CapacityExceededException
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

        fun buildEnrollTask(
            classmateId: Long,
            courseId: Long,
            success: AtomicInteger,
            capacityFail: AtomicInteger,
            duplicateFail: AtomicInteger,
            lockFail: AtomicInteger,
            unexpectedFail: AtomicInteger,
        ): () -> Unit =
            {
                try {
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))
                    success.incrementAndGet()
                    Unit
                } catch (e: CapacityExceededException) {
                    capacityFail.incrementAndGet()
                } catch (e: DuplicateActiveEnrollmentException) {
                    duplicateFail.incrementAndGet()
                } catch (e: DataIntegrityViolationException) {
                    duplicateFail.incrementAndGet()
                } catch (e: PessimisticLockingFailureException) {
                    lockFail.incrementAndGet()
                } catch (e: Exception) {
                    unexpectedFail.incrementAndGet()
                }
            }

        fun runConcurrentEnroll(
            classmateIds: List<Long>,
            courseId: Long,
            doneTimeoutSec: Long = 60,
        ): EnrollResult {
            val success = AtomicInteger()
            val capacityFail = AtomicInteger()
            val duplicateFail = AtomicInteger()
            val lockFail = AtomicInteger()
            val unexpectedFail = AtomicInteger()

            val tasks =
                classmateIds.map { classmateId ->
                    buildEnrollTask(
                        classmateId,
                        courseId,
                        success,
                        capacityFail,
                        duplicateFail,
                        lockFail,
                        unexpectedFail,
                    )
                }

            val elapsedMs = measureTimeMillis { runSimultaneously(tasks, doneTimeoutSec = doneTimeoutSec) }

            return EnrollResult(
                success = success.get(),
                capacityFail = capacityFail.get(),
                duplicateFail = duplicateFail.get(),
                lockFail = lockFail.get(),
                unexpectedFail = unexpectedFail.get(),
                elapsedMs = elapsedMs,
            )
        }

        fun buildCancelTask(
            enrollmentId: Long,
            classmateId: Long,
            success: AtomicInteger,
            stateFail: AtomicInteger,
            lockFail: AtomicInteger,
            unexpectedFail: AtomicInteger,
        ): () -> Unit =
            {
                try {
                    cancelEnrollmentUseCase.execute(enrollmentId, classmateId)
                    success.incrementAndGet()
                    Unit
                } catch (e: InvalidEnrollmentStateTransitionException) {
                    stateFail.incrementAndGet()
                } catch (e: PessimisticLockingFailureException) {
                    lockFail.incrementAndGet()
                } catch (e: Exception) {
                    unexpectedFail.incrementAndGet()
                }
            }

        describe("CreateEnrollmentUseCase 동시 신청") {
            it("정원이 5명인 강의에 50건이 동시 신청되어도 정원을 초과하지 않는다") {
                val capacity = 5
                val attempts = 50
                val creatorId = saveCreatorId()
                val classmateIds = saveClassmateIds(attempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val result = runConcurrentEnroll(classmateIds, courseId)

                result.unexpectedFail shouldBe 0
                result.success shouldBe capacity
                result.success + result.capacityFail + result.duplicateFail + result.lockFail shouldBe attempts
                reloadCourse(courseId).enrolledCount shouldBe capacity
                activeEnrollmentCount(courseId) shouldBe capacity.toLong()
            }

            it("정원 하나 남은 강의에 100건이 동시 신청되어도 1명만 성공한다") {
                val capacity = 1
                val attempts = 100
                val creatorId = saveCreatorId()
                val classmateIds = saveClassmateIds(attempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val result = runConcurrentEnroll(classmateIds, courseId)

                result.unexpectedFail shouldBe 0
                result.success shouldBe capacity
                result.success + result.capacityFail + result.duplicateFail + result.lockFail shouldBe attempts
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
                    result.success + result.capacityFail + result.duplicateFail +
                        result.lockFail + result.unexpectedFail

                total shouldBe attempts
                result.success shouldBeLessThanOrEqual capacity
                reloadCourse(courseId).enrolledCount shouldBe result.success
                activeEnrollmentCount(courseId) shouldBe result.success.toLong()
            }

            it("같은 클래스메이트의 동시 신청은 한 번만 성공하고 row 1건만 유지된다") {
                val attempts = 10
                val creatorId = saveCreatorId()
                val courseId = saveOpenCourse(creatorId, capacity = 100).id
                val classmateId = saveClassmateIds(1).first()
                val ids = List(attempts) { classmateId }

                val result = runConcurrentEnroll(ids, courseId)

                result.unexpectedFail shouldBe 0
                result.success shouldBe 1
                result.success + result.duplicateFail + result.lockFail shouldBe attempts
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

                val success = AtomicInteger()
                val stateFail = AtomicInteger()
                val lockFail = AtomicInteger()
                val unexpectedFail = AtomicInteger()

                val tasks =
                    List(cancelAttempts) {
                        buildCancelTask(enrollmentId, classmateId, success, stateFail, lockFail, unexpectedFail)
                    }

                runSimultaneously(tasks)

                unexpectedFail.get() shouldBe 0
                success.get() shouldBe 1
                success.get() + stateFail.get() + lockFail.get() shouldBe cancelAttempts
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

                val cancelSuccess = AtomicInteger()
                val cancelStateFail = AtomicInteger()
                val cancelLockFail = AtomicInteger()
                val cancelUnexpectedFail = AtomicInteger()
                val enrollSuccess = AtomicInteger()
                val enrollCapacityFail = AtomicInteger()
                val enrollDuplicateFail = AtomicInteger()
                val enrollLockFail = AtomicInteger()
                val enrollUnexpectedFail = AtomicInteger()

                val cancelTasks =
                    createdIds.zip(existingIds).map { (enrollmentId, classmateId) ->
                        buildCancelTask(
                            enrollmentId,
                            classmateId,
                            cancelSuccess,
                            cancelStateFail,
                            cancelLockFail,
                            cancelUnexpectedFail,
                        )
                    }

                val enrollTasks =
                    newIds.map { classmateId ->
                        buildEnrollTask(
                            classmateId,
                            courseId,
                            enrollSuccess,
                            enrollCapacityFail,
                            enrollDuplicateFail,
                            enrollLockFail,
                            enrollUnexpectedFail,
                        )
                    }

                runSimultaneously(cancelTasks + enrollTasks)

                cancelUnexpectedFail.get() shouldBe 0
                enrollUnexpectedFail.get() shouldBe 0

                val cancelTotal = cancelSuccess.get() + cancelStateFail.get() + cancelLockFail.get()
                val enrollTotal =
                    enrollSuccess.get() +
                        enrollCapacityFail.get() +
                        enrollDuplicateFail.get() +
                        enrollLockFail.get()
                cancelTotal shouldBe createdIds.size
                enrollTotal shouldBe newAttempts

                val finalCourse = reloadCourse(courseId)
                finalCourse.enrolledCount shouldBeLessThanOrEqual capacity
                activeEnrollmentCount(courseId) shouldBe finalCourse.enrolledCount.toLong()

                finalCourse.enrolledCount shouldBe (capacity - cancelSuccess.get() + enrollSuccess.get())
            }
        }
    }) {
    private data class EnrollResult(
        val success: Int,
        val capacityFail: Int,
        val duplicateFail: Int,
        val lockFail: Int,
        val unexpectedFail: Int,
        val elapsedMs: Long,
    )
}
