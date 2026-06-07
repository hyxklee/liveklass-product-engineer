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
import com.liveklass.domain.enrollment.application.exception.CancellationPeriodExpiredException
import com.liveklass.domain.enrollment.application.exception.DuplicateActiveEnrollmentException
import com.liveklass.domain.enrollment.application.exception.EnrollmentAccessDeniedException
import com.liveklass.domain.enrollment.application.exception.EnrollmentClassmateNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.application.usecase.command.CancelEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.ConfirmEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.CreateEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.query.GetEnrollmentQueryService
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import com.liveklass.domain.enrollment.domain.repository.WaitlistRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import java.time.LocalDateTime

private val EnrollmentCreateResult.enrollmentId: Long
    get() = (this as EnrollmentCreateResult.Enrolled).response.enrollmentId

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class EnrollmentIntegrationTest(
    private val createEnrollmentUseCase: CreateEnrollmentUseCase,
    private val confirmEnrollmentUseCase: ConfirmEnrollmentUseCase,
    private val cancelEnrollmentUseCase: CancelEnrollmentUseCase,
    private val getEnrollmentQueryService: GetEnrollmentQueryService,
    private val enrollmentRepository: EnrollmentRepository,
    private val courseRepository: CourseRepository,
    private val classmateRepository: ClassmateRepository,
    private val creatorRepository: CreatorRepository,
    private val waitlistRepository: WaitlistRepository,
) : DescribeSpec({
        beforeTest {
            enrollmentRepository.deleteAll()
            courseRepository.deleteAll()
            classmateRepository.deleteAll()
            creatorRepository.deleteAll()
            waitlistRepository.deleteAll()
        }

        fun saveCreatorId(name: String = "이강혁"): Long =
            creatorRepository.save(CreatorTestFixture.createCreator(name = name)).id

        fun saveClassmateId(name: String = "김수강"): Long =
            classmateRepository.save(ClassmateTestFixture.createClassmate(name = name)).id

        fun saveCourse(
            creatorId: Long,
            title: String = "Kotlin 마스터 클래스",
            capacity: Int = 30,
            open: Boolean = true,
        ): Course =
            courseRepository.save(
                CourseTestFixture.createUnsavedCourse(
                    creatorId = creatorId,
                    title = title,
                    capacity = capacity,
                    open = open,
                ),
            )

        fun reloadCourse(courseId: Long): Course =
            courseRepository.findByIdOrNull(courseId) ?: error("course not found")

        describe("CreateEnrollmentUseCase") {
            it("OPEN 강의에 신청하면 PENDING 신청과 정원 차감이 반영된다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id

                val response = createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))
                val saved =
                    enrollmentRepository.findByIdOrNull(response.enrollmentId) ?: error("enrollment not found")

                saved.status shouldBe EnrollmentStatus.PENDING
                saved.courseId shouldBe courseId
                saved.classmateId shouldBe classmateId
                reloadCourse(courseId).enrolledCount shouldBe 1
                enrollmentRepository.count() shouldBe 1
            }

            it("DRAFT 강의에는 신청할 수 없고 정원도 변하지 않는다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId, open = false).id

                shouldThrow<InvalidEnrollmentStateTransitionException> {
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))
                }

                reloadCourse(courseId).enrolledCount shouldBe 0
                enrollmentRepository.count() shouldBe 0
            }

            it("존재하지 않는 강의에는 신청할 수 없다") {
                val classmateId = saveClassmateId()

                shouldThrow<EnrollmentCourseNotFoundException> {
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId = 999L))
                }
            }

            it("존재하지 않는 클래스메이트는 신청할 수 없다") {
                val creatorId = saveCreatorId()
                val courseId = saveCourse(creatorId).id

                shouldThrow<EnrollmentClassmateNotFoundException> {
                    createEnrollmentUseCase.execute(classmateId = 999L, EnrollmentCreateRequest(courseId))
                }

                reloadCourse(courseId).enrolledCount shouldBe 0
            }

            it("정원이 가득 차면 대기열에 등록되고 enrolledCount는 유지된다") {
                val creatorId = saveCreatorId()
                val firstClassmate = saveClassmateId(name = "선신청자")
                val secondClassmate = saveClassmateId(name = "후신청자")
                val courseId = saveCourse(creatorId, capacity = 1).id

                createEnrollmentUseCase.execute(firstClassmate, EnrollmentCreateRequest(courseId))

                val result = createEnrollmentUseCase.execute(secondClassmate, EnrollmentCreateRequest(courseId))

                (result is EnrollmentCreateResult.Waitlisted) shouldBe true
                (result as EnrollmentCreateResult.Waitlisted).response.position shouldBe 1L
                result.response.classmateId shouldBe secondClassmate
                reloadCourse(courseId).enrolledCount shouldBe 1
                enrollmentRepository.count() shouldBe 1
            }

            it("만석 강의에 순차 신청하면 대기열 position은 신청 순서대로 부여된다") {
                val creatorId = saveCreatorId()
                val enrolledClassmate = saveClassmateId(name = "수강생")
                val firstWaiter = saveClassmateId(name = "대기자-1")
                val secondWaiter = saveClassmateId(name = "대기자-2")
                val thirdWaiter = saveClassmateId(name = "대기자-3")
                val courseId = saveCourse(creatorId, capacity = 1).id

                createEnrollmentUseCase.execute(enrolledClassmate, EnrollmentCreateRequest(courseId))

                val firstResult = createEnrollmentUseCase.execute(firstWaiter, EnrollmentCreateRequest(courseId))
                val secondResult = createEnrollmentUseCase.execute(secondWaiter, EnrollmentCreateRequest(courseId))
                val thirdResult = createEnrollmentUseCase.execute(thirdWaiter, EnrollmentCreateRequest(courseId))

                (firstResult as EnrollmentCreateResult.Waitlisted).response.position shouldBe 1L
                firstResult.response.classmateId shouldBe firstWaiter
                (secondResult as EnrollmentCreateResult.Waitlisted).response.position shouldBe 2L
                secondResult.response.classmateId shouldBe secondWaiter
                (thirdResult as EnrollmentCreateResult.Waitlisted).response.position shouldBe 3L
                thirdResult.response.classmateId shouldBe thirdWaiter
                reloadCourse(courseId).enrolledCount shouldBe 1
                enrollmentRepository.count() shouldBe 1
            }

            it("이미 신청한 강의는 중복으로 수강 신청할 수 없다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id

                createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))

                shouldThrow<DuplicateActiveEnrollmentException> {
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId))
                }

                reloadCourse(courseId).enrolledCount shouldBe 1
                enrollmentRepository.count() shouldBe 1
            }

            it("취소한 수강신청을 재신청하면 PENDING으로 되돌린다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id

                val firstId =
                    createEnrollmentUseCase
                        .execute(
                            classmateId,
                            EnrollmentCreateRequest(courseId),
                        ).enrollmentId
                cancelEnrollmentUseCase.execute(firstId, classmateId)

                val secondId =
                    createEnrollmentUseCase
                        .execute(
                            classmateId,
                            EnrollmentCreateRequest(courseId),
                        ).enrollmentId

                secondId shouldBe firstId
                enrollmentRepository.count() shouldBe 1
                (enrollmentRepository.findByIdOrNull(firstId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.PENDING
                reloadCourse(courseId).enrolledCount shouldBe 1
            }
        }

        describe("ConfirmEnrollmentUseCase") {
            it("수강 신청을 확정하면 CONFIRMED 상태로 변경하고 confirmedAt이 기록된다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId)).enrollmentId

                val response = confirmEnrollmentUseCase.execute(enrollmentId, classmateId)
                val saved = enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")

                response.status shouldBe EnrollmentStatus.CONFIRMED
                saved.status shouldBe EnrollmentStatus.CONFIRMED
                (saved.confirmedAt != null) shouldBe true
            }

            it("본인이 아닌 사용자는 수강 확정할 수 없다") {
                val creatorId = saveCreatorId()
                val owner = saveClassmateId(name = "본인")
                val intruder = saveClassmateId(name = "타인")
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(owner, EnrollmentCreateRequest(courseId)).enrollmentId

                shouldThrow<EnrollmentAccessDeniedException> {
                    confirmEnrollmentUseCase.execute(enrollmentId, intruder)
                }

                (enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.PENDING
            }
        }

        describe("CancelEnrollmentUseCase") {
            it("수강 신청 취소 시 CANCELLED 상태로 변경되며 정원이 복구된다.") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId)).enrollmentId

                cancelEnrollmentUseCase.execute(enrollmentId, classmateId)

                val saved = enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")
                saved.status shouldBe EnrollmentStatus.CANCELLED
                (saved.cancelledAt != null) shouldBe true
                reloadCourse(courseId).enrolledCount shouldBe 0
            }

            it("확정 후 취소 가능 기간 이내라면 취소할 수 있다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId)).enrollmentId

                // confirmedAt을 3일 전으로 조작
                val enrollment = enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")
                enrollment.confirm(LocalDateTime.now().minusDays(3))
                enrollmentRepository.save(enrollment)

                cancelEnrollmentUseCase.execute(enrollmentId, classmateId)

                (enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.CANCELLED
                reloadCourse(courseId).enrolledCount shouldBe 0
            }

            it("확정 후 취소 가능 기간을 초과하면 취소할 수 없고 상태가 유지된다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId)).enrollmentId

                val enrollment = enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")

                // 운영상 7일로 고려하고 작성
                enrollment.confirm(LocalDateTime.now().minusDays(10))
                enrollmentRepository.save(enrollment)

                shouldThrow<CancellationPeriodExpiredException> {
                    cancelEnrollmentUseCase.execute(enrollmentId, classmateId)
                }

                (enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.CONFIRMED
                reloadCourse(courseId).enrolledCount shouldBe 1
            }

            it("이미 취소한 수강 신청은 다시 취소할 수 없다") {
                val creatorId = saveCreatorId()
                val classmateId = saveClassmateId()
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(classmateId, EnrollmentCreateRequest(courseId)).enrollmentId

                cancelEnrollmentUseCase.execute(enrollmentId, classmateId)

                shouldThrow<InvalidEnrollmentStateTransitionException> {
                    cancelEnrollmentUseCase.execute(enrollmentId, classmateId)
                }

                reloadCourse(courseId).enrolledCount shouldBe 0
            }

            it("본인이 아닌 사용자는 취소할 수 없다") {
                val creatorId = saveCreatorId()
                val owner = saveClassmateId(name = "본인")
                val intruder = saveClassmateId(name = "타인")
                val courseId = saveCourse(creatorId).id
                val enrollmentId =
                    createEnrollmentUseCase.execute(owner, EnrollmentCreateRequest(courseId)).enrollmentId

                shouldThrow<EnrollmentAccessDeniedException> {
                    cancelEnrollmentUseCase.execute(enrollmentId, intruder)
                }

                (enrollmentRepository.findByIdOrNull(enrollmentId) ?: error("enrollment not found")).status shouldBe
                    EnrollmentStatus.PENDING
                reloadCourse(courseId).enrolledCount shouldBe 1
            }
        }

        describe("GetEnrollmentQueryService.getMyEnrollments") {
            it("본인 신청만 페이지네이션 결과에 포함되고 id DESC 정렬을 따른다") {
                val creatorId = saveCreatorId()
                val me = saveClassmateId(name = "나")
                val other = saveClassmateId(name = "타인")
                val courseA = saveCourse(creatorId, title = "강의 A").id
                val courseB = saveCourse(creatorId, title = "강의 B").id
                val courseC = saveCourse(creatorId, title = "강의 C").id

                val firstId = createEnrollmentUseCase.execute(me, EnrollmentCreateRequest(courseA)).enrollmentId
                val secondId = createEnrollmentUseCase.execute(me, EnrollmentCreateRequest(courseB)).enrollmentId
                val thirdId = createEnrollmentUseCase.execute(me, EnrollmentCreateRequest(courseC)).enrollmentId
                createEnrollmentUseCase.execute(other, EnrollmentCreateRequest(courseA))

                val idDesc = Sort.by(Sort.Direction.DESC, "id")
                val firstPage = getEnrollmentQueryService.getMyEnrollments(me, PageRequest.of(0, 2, idDesc))

                firstPage.totalElements shouldBe 3
                firstPage.size shouldBe 2
                firstPage.content.map { it.enrollmentId } shouldBe listOf(thirdId, secondId)
                firstPage.content.all { it.classmateId == me } shouldBe true

                val secondPage = getEnrollmentQueryService.getMyEnrollments(me, PageRequest.of(1, 2, idDesc))
                secondPage.content.map { it.enrollmentId } shouldBe listOf(firstId)
            }
        }
    })
