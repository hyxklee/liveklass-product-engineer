package com.liveklass.domain.course.application.usecase

import com.liveklass.TestcontainersConfiguration
import com.liveklass.domain.classmate.domain.repository.ClassmateRepository
import com.liveklass.domain.classmate.fixture.ClassmateTestFixture
import com.liveklass.domain.course.application.exception.CourseAccessDeniedException
import com.liveklass.domain.course.application.exception.CourseCreatorNotFoundException
import com.liveklass.domain.course.application.usecase.command.CloseCourseUseCase
import com.liveklass.domain.course.application.usecase.command.CreateCourseUseCase
import com.liveklass.domain.course.application.usecase.command.OpenCourseUseCase
import com.liveklass.domain.course.application.usecase.query.GetCourseQueryService
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.course.fixture.CourseTestFixture
import com.liveklass.domain.creator.domain.repository.CreatorRepository
import com.liveklass.domain.creator.fixture.CreatorTestFixture
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class CourseIntegrationTest(
    private val createCourseUseCase: CreateCourseUseCase,
    private val openCourseUseCase: OpenCourseUseCase,
    private val closeCourseUseCase: CloseCourseUseCase,
    private val getCourseQueryService: GetCourseQueryService,
    private val courseRepository: CourseRepository,
    private val creatorRepository: CreatorRepository,
    private val classmateRepository: ClassmateRepository,
    private val enrollmentRepository: EnrollmentRepository,
) : DescribeSpec({
        beforeTest {
            enrollmentRepository.deleteAll()
            courseRepository.deleteAll()
            classmateRepository.deleteAll()
            creatorRepository.deleteAll()
        }

        fun saveCreator(name: String = "이강혁") = creatorRepository.save(CreatorTestFixture.createCreator(name = name))

        fun saveClassmate(name: String) = classmateRepository.save(ClassmateTestFixture.createClassmate(name = name))

        fun saveCourse(
            creatorId: Long,
            title: String = "Kotlin 마스터 클래스",
            open: Boolean = false,
        ): Long {
            val course =
                courseRepository.save(
                    CourseTestFixture.createUnsavedCourse(
                        creatorId = creatorId,
                        title = title,
                        open = open,
                    ),
                )
            return course.id
        }

        fun saveEnrollment(
            courseId: Long,
            classmateId: Long,
            status: EnrollmentStatus = EnrollmentStatus.PENDING,
        ): Long {
            val enrollment = Enrollment.create(courseId = courseId, classmateId = classmateId)
            if (status == EnrollmentStatus.CONFIRMED) {
                enrollment.confirm(java.time.LocalDateTime.of(2026, 6, 1, 10, 0))
            }
            return enrollmentRepository.save(enrollment).id
        }

        describe("CreateCourseUseCase") {
            it("크리에이터가 존재하면 DRAFT 강의를 생성한다") {
                val creator = saveCreator()
                val request = CourseTestFixture.createRequest()

                val createResponse = createCourseUseCase.execute(creator.id, request)
                val savedCourse = courseRepository.findByIdOrNull(createResponse.courseId) ?: error("course not found")

                savedCourse.creatorId shouldBe creator.id
                savedCourse.title shouldBe request.title
                savedCourse.description shouldBe request.description
                savedCourse.status shouldBe CourseStatus.DRAFT
                savedCourse.enrolledCount shouldBe 0
            }

            it("존재하지 않는 크리에이터로 강의를 생성할 수 없다") {
                shouldThrow<CourseCreatorNotFoundException> {
                    createCourseUseCase.execute(creatorId = 999L, request = CourseTestFixture.createRequest())
                }
            }
        }

        describe("OpenCourseUseCase / CloseCourseUseCase") {
            it("강의 소유자는 모집 시작과 모집 마감을 수행할 수 있다") {
                val creator = saveCreator()
                val courseId = saveCourse(creatorId = creator.id)

                val openResponse = openCourseUseCase.execute(courseId = courseId, creatorId = creator.id)
                val closeResponse = closeCourseUseCase.execute(courseId = courseId, creatorId = creator.id)

                openResponse.status shouldBe CourseStatus.OPEN
                closeResponse.status shouldBe CourseStatus.CLOSED
                getCourseQueryService.getDetail(courseId).status shouldBe CourseStatus.CLOSED
            }

            it("강의 소유자가 아니면 모집 상태를 변경할 수 없다") {
                val owner = saveCreator(name = "소유자")
                val other = saveCreator(name = "다른 크리에이터")
                val courseId = saveCourse(creatorId = owner.id)

                shouldThrow<CourseAccessDeniedException> {
                    openCourseUseCase.execute(courseId = courseId, creatorId = other.id)
                }

                getCourseQueryService.getDetail(courseId).status shouldBe CourseStatus.DRAFT
            }
        }

        describe("GetCourseQueryService") {
            it("강의 상세를 조회할 수 있다") {
                val creator = saveCreator()
                val course =
                    courseRepository.save(
                        CourseTestFixture.createUnsavedCourse(
                            creatorId = creator.id,
                            title = "상세 조회 강의",
                        ),
                    )

                val response = getCourseQueryService.getDetail(course.id)

                response.courseId shouldBe course.id
                response.creatorId shouldBe creator.id
                response.title shouldBe course.title
                response.description shouldBe course.description
                response.status shouldBe CourseStatus.DRAFT
                response.enrolledCount shouldBe 0
            }

            it("상태 필터로 강의 목록을 조회할 수 있다") {
                val creator = saveCreator()
                val draftCourseId = saveCourse(creatorId = creator.id, title = "DRAFT 강의")
                val openCourseId = saveCourse(creatorId = creator.id, title = "OPEN 강의", open = true)

                val response =
                    getCourseQueryService.getCourses(
                        status = CourseStatus.OPEN,
                        pageable = PageRequest.of(0, 20),
                    )

                response.totalElements shouldBe 1
                response.content.first().courseId shouldBe openCourseId
                response.content.first().status shouldBe CourseStatus.OPEN
                (courseRepository.findByIdOrNull(draftCourseId) ?: error("course not found")).status shouldBe
                    CourseStatus.DRAFT
            }

            it("페이지네이션이 적절하게 수행된다") {
                val creator = saveCreator()
                val courseIds =
                    (1..5).map { index ->
                        saveCourse(creatorId = creator.id, title = "강의 $index")
                    }

                val response =
                    getCourseQueryService.getCourses(
                        status = null,
                        pageable = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "id")),
                    )

                response.page shouldBe 1
                response.size shouldBe 2
                response.totalElements shouldBe 5
                response.totalPages shouldBe 3
                response.content.map { it.courseId } shouldBe courseIds.drop(2).take(2)
            }

            it("강의 소유자는 상태별 수강생 목록을 조회할 수 있다") {
                val owner = saveCreator(name = "소유자")
                val courseId = saveCourse(creatorId = owner.id, open = true)
                val firstClassmate = saveClassmate("김수강")
                val secondClassmate = saveClassmate("이수강")
                saveEnrollment(courseId, firstClassmate.id, EnrollmentStatus.CONFIRMED)
                saveEnrollment(courseId, secondClassmate.id, EnrollmentStatus.PENDING)

                val response =
                    getCourseQueryService.getCourseEnrollments(
                        courseId = courseId,
                        creatorId = owner.id,
                        status = EnrollmentStatus.CONFIRMED,
                        pageable = PageRequest.of(0, 20),
                    )

                response.totalElements shouldBe 1
                response.content.first().courseId shouldBe courseId
                response.content.first().classmateId shouldBe firstClassmate.id
                response.content.first().classmateName shouldBe firstClassmate.name
                response.content.first().enrollmentStatus shouldBe EnrollmentStatus.CONFIRMED
            }

            it("강의 소유자가 아니면 수강생 목록을 조회할 수 없다") {
                val owner = saveCreator(name = "소유자")
                val other = saveCreator(name = "다른 크리에이터")
                val courseId = saveCourse(creatorId = owner.id, open = true)

                shouldThrow<CourseAccessDeniedException> {
                    getCourseQueryService.getCourseEnrollments(
                        courseId = courseId,
                        creatorId = other.id,
                        status = null,
                        pageable = PageRequest.of(0, 20),
                    )
                }
            }
        }
    })
