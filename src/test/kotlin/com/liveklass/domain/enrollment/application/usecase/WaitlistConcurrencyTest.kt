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
import com.liveklass.domain.enrollment.application.usecase.command.CancelEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.CreateEnrollmentUseCase
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import com.liveklass.domain.enrollment.domain.repository.WaitlistRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.data.domain.Pageable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class WaitlistConcurrencyTest(
    private val createEnrollmentUseCase: CreateEnrollmentUseCase,
    private val cancelEnrollmentUseCase: CancelEnrollmentUseCase,
    private val enrollmentRepository: EnrollmentRepository,
    private val waitlistRepository: WaitlistRepository,
    private val courseRepository: CourseRepository,
    private val classmateRepository: ClassmateRepository,
    private val creatorRepository: CreatorRepository,
) : DescribeSpec({
        beforeTest {
            waitlistRepository.deleteAll()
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
            courseRepository.findById(courseId).orElseThrow { error("course not found") }

        fun activeEnrollmentCount(courseId: Long): Long =
            enrollmentRepository
                .findAll()
                .count { it.courseId == courseId && it.status != EnrollmentStatus.CANCELLED }
                .toLong()

        fun waitlistCount(courseId: Long): Long =
            waitlistRepository.findAll().count { it.courseId == courseId }.toLong()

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

        describe("Waitlist 동시성") {
            it("만석 상태에서 50건 동시 신청은 모두 대기열에 들어가고 position 1~50이 중복 없이 채워진다") {
                val capacity = 5
                val attempts = 50
                val creatorId = saveCreatorId()
                val initialIds = saveClassmateIds(capacity) // 사전 등록자
                val newIds = saveClassmateIds(attempts) // 대기열 진입 예정
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                // 만석으로 만든다 (직렬 실행)
                initialIds.forEach { createEnrollmentUseCase.execute(it, EnrollmentCreateRequest(courseId)) }
                reloadCourse(courseId).enrolledCount shouldBe capacity

                val enrolled = AtomicInteger()
                val waitlisted = AtomicInteger()
                val unexpected = AtomicInteger()

                val tasks: List<() -> Unit> =
                    newIds.map { cid ->
                        {
                            try {
                                when (createEnrollmentUseCase.execute(cid, EnrollmentCreateRequest(courseId))) {
                                    is EnrollmentCreateResult.Enrolled -> enrolled.incrementAndGet()
                                    is EnrollmentCreateResult.Waitlisted -> waitlisted.incrementAndGet()
                                }
                                Unit
                            } catch (e: Exception) {
                                unexpected.incrementAndGet()
                            }
                        }
                    }

                runSimultaneously(tasks)

                unexpected.get() shouldBe 0
                enrolled.get() shouldBe 0
                waitlisted.get() shouldBe attempts
                reloadCourse(courseId).enrolledCount shouldBe capacity
                activeEnrollmentCount(courseId) shouldBe capacity.toLong()

                val positions = waitlistRepository.findAll().filter { it.courseId == courseId }.map { it.position }
                positions.size shouldBe attempts
                positions.toSet().size shouldBe attempts // 중복 없음
                positions.toSet() shouldBe (1L..attempts.toLong()).toSet()
            }

            it("만석 상태에서 1건 취소 + 10건 동시 신규 신청 시 최종 enrolledCount는 capacity를 넘지 않는다") {
                val capacity = 1
                val newAttempts = 10
                val creatorId = saveCreatorId()
                val initialId = saveClassmateIds(1).first()
                val newIds = saveClassmateIds(newAttempts)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                val initialEnrollmentId =
                    (
                        createEnrollmentUseCase.execute(initialId, EnrollmentCreateRequest(courseId))
                            as EnrollmentCreateResult.Enrolled
                    ).response.enrollmentId
                reloadCourse(courseId).enrolledCount shouldBe capacity

                val enrolled = AtomicInteger()
                val waitlisted = AtomicInteger()
                val cancelSuccess = AtomicInteger()
                val duplicate = AtomicInteger()
                val lockFail = AtomicInteger()
                val unexpected = AtomicInteger()

                val cancelTask: () -> Unit = {
                    try {
                        cancelEnrollmentUseCase.execute(initialEnrollmentId, initialId)
                        cancelSuccess.incrementAndGet()
                        Unit
                    } catch (e: PessimisticLockingFailureException) {
                        lockFail.incrementAndGet()
                    } catch (e: Exception) {
                        unexpected.incrementAndGet()
                    }
                }

                val enrollTasks: List<() -> Unit> =
                    newIds.map { cid ->
                        {
                            try {
                                when (createEnrollmentUseCase.execute(cid, EnrollmentCreateRequest(courseId))) {
                                    is EnrollmentCreateResult.Enrolled -> enrolled.incrementAndGet()
                                    is EnrollmentCreateResult.Waitlisted -> waitlisted.incrementAndGet()
                                }
                                Unit
                            } catch (e: DuplicateActiveEnrollmentException) {
                                duplicate.incrementAndGet()
                            } catch (e: DataIntegrityViolationException) {
                                duplicate.incrementAndGet()
                            } catch (e: PessimisticLockingFailureException) {
                                lockFail.incrementAndGet()
                            } catch (e: Exception) {
                                unexpected.incrementAndGet()
                            }
                        }
                    }

                runSimultaneously(listOf(cancelTask) + enrollTasks)

                unexpected.get() shouldBe 0
                cancelSuccess.get() shouldBe 1
                enrolled.get() + waitlisted.get() + duplicate.get() + lockFail.get() shouldBe newAttempts

                val finalCourse = reloadCourse(courseId)
                finalCourse.enrolledCount shouldBeLessThanOrEqual capacity
                activeEnrollmentCount(courseId) shouldBe finalCourse.enrolledCount.toLong()
            }

            it("대기 10명 상태에서 5건 동시 취소 시 정확히 5명만 promote되고 waitlist 5건이 남는다") {
                val capacity = 5
                val waitingCount = 10
                val creatorId = saveCreatorId()
                val initialIds = saveClassmateIds(capacity)
                val waitingIds = saveClassmateIds(waitingCount)
                val courseId = saveOpenCourse(creatorId, capacity = capacity).id

                // 만석 + 대기 10명 사전 셋업
                val enrolledIds =
                    initialIds.map {
                        (
                            createEnrollmentUseCase.execute(it, EnrollmentCreateRequest(courseId))
                                as EnrollmentCreateResult.Enrolled
                        ).response.enrollmentId
                    }
                waitingIds.forEach { createEnrollmentUseCase.execute(it, EnrollmentCreateRequest(courseId)) }
                reloadCourse(courseId).enrolledCount shouldBe capacity
                waitlistCount(courseId) shouldBe waitingCount.toLong()

                val cancelSuccess = AtomicInteger()
                val stateFail = AtomicInteger()
                val lockFail = AtomicInteger()
                val unexpected = AtomicInteger()

                val cancelTasks: List<() -> Unit> =
                    enrolledIds.zip(initialIds).map { (enrId, cid) ->
                        {
                            try {
                                cancelEnrollmentUseCase.execute(enrId, cid)
                                cancelSuccess.incrementAndGet()
                                Unit
                            } catch (e: PessimisticLockingFailureException) {
                                lockFail.incrementAndGet()
                            } catch (e: Exception) {
                                unexpected.incrementAndGet()
                            }
                        }
                    }

                runSimultaneously(cancelTasks)

                unexpected.get() shouldBe 0
                stateFail.get() shouldBe 0
                cancelSuccess.get() shouldBe capacity

                // 5명 promote → enrolledCount는 capacity 유지
                val finalCourse = reloadCourse(courseId)
                finalCourse.enrolledCount shouldBe capacity
                activeEnrollmentCount(courseId) shouldBe capacity.toLong()

                // waitlist는 5건 남음 (10 - 5 promote)
                waitlistCount(courseId) shouldBe (waitingCount - capacity).toLong()

                // 남은 waitlist의 position은 처음 5건이 빠진 뒤의 연속 영역이어야 함 (FIFO 보장)
                val remaining =
                    waitlistRepository
                        .findAll(Pageable.unpaged())
                        .content
                        .filter { it.courseId == courseId }
                        .map { it.position }
                        .sorted()
                remaining.size shouldBe (waitingCount - capacity)
                // 처음 5개(position 1~5)가 promote되어 사라졌고 6~10이 남아 있음
                remaining shouldBe (capacity + 1L..waitingCount.toLong()).toList()
            }
        }
    })
