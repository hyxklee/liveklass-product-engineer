package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.classmate.domain.repository.ClassmateReader
import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.course.fixture.CourseTestFixture
import com.liveklass.domain.enrollment.application.dto.request.EnrollmentCreateRequest
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResult
import com.liveklass.domain.enrollment.application.exception.DuplicateActiveEnrollmentException
import com.liveklass.domain.enrollment.application.exception.EnrollmentClassmateNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.entity.Waitlist
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import com.liveklass.domain.enrollment.fixture.EnrollmentTestFixture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.LocalDateTime

class CreateEnrollmentUseCaseTest :
    DescribeSpec({
        val enrollmentRepository = mockk<EnrollmentRepository>()
        val courseReader = mockk<CourseReader>()
        val classmateReader = mockk<ClassmateReader>()
        val waitlistPort = mockk<WaitlistPort>(relaxed = true)
        val useCase = CreateEnrollmentUseCase(enrollmentRepository, courseReader, classmateReader, waitlistPort)

        val classmateId = 2L
        val courseId = 1L
        val request = EnrollmentCreateRequest(courseId = courseId)

        beforeTest {
            clearMocks(enrollmentRepository, courseReader, classmateReader, waitlistPort)
        }

        describe("execute") {
            it("클래스메이트가 존재하지 않으면 예외를 던진다") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                every { courseReader.findByIdWithLock(courseId) } returns openCourse
                every { classmateReader.existsById(classmateId) } returns false

                shouldThrow<EnrollmentClassmateNotFoundException> {
                    useCase.execute(classmateId, request)
                }

                verify(exactly = 0) { enrollmentRepository.save(any()) }
            }

            it("강의가 존재하지 않으면 예외를 던진다") {
                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns null

                shouldThrow<EnrollmentCourseNotFoundException> {
                    useCase.execute(classmateId, request)
                }

                verify(exactly = 0) { enrollmentRepository.save(any()) }
            }

            it("강의가 모집 중이 아니면 예외를 던진다") {
                val draftCourse = CourseTestFixture.createCourse(id = courseId, open = false)
                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns draftCourse

                shouldThrow<InvalidEnrollmentStateTransitionException> {
                    useCase.execute(classmateId, request)
                }

                verify(exactly = 0) { enrollmentRepository.save(any()) }
            }

            it("이미 활성화된 수강신청이 있으면 예외를 던진다") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                val existing =
                    EnrollmentTestFixture
                        .createEnrollment(courseId = courseId, classmateId = classmateId)
                        .also { it.confirm(LocalDateTime.now()) }

                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns openCourse
                every {
                    enrollmentRepository.findByCourseIdAndClassmateId(courseId, classmateId)
                } returns existing

                shouldThrow<DuplicateActiveEnrollmentException> {
                    useCase.execute(classmateId, request)
                }

                verify(exactly = 0) { enrollmentRepository.save(any()) }
            }

            it("강의 정원이 가득 차면 대기열에 등록되고 enrolledCount는 변하지 않는다") {
                val fullCourse = CourseTestFixture.createCourse(id = courseId, capacity = 1, open = true)
                fullCourse.enroll()
                val waiter = Waitlist.create(courseId = courseId, classmateId = classmateId, position = 1L)

                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns fullCourse
                every {
                    enrollmentRepository.findByCourseIdAndClassmateId(courseId, classmateId)
                } returns null
                every { waitlistPort.exists(courseId, classmateId) } returns false
                every { waitlistPort.enqueue(courseId, classmateId) } returns waiter

                val result = useCase.execute(classmateId, request)

                (result is EnrollmentCreateResult.Waitlisted) shouldBe true
                (result as EnrollmentCreateResult.Waitlisted).response.position shouldBe 1L
                result.response.classmateId shouldBe classmateId
                result.response.courseId shouldBe courseId
                fullCourse.enrolledCount shouldBe 1
                verify(exactly = 0) { enrollmentRepository.save(any()) }
            }

            it("취소된 수강신청이 있으면 재신청하고 강의 정원을 증가시킨다") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                val cancelled =
                    EnrollmentTestFixture
                        .createEnrollment(courseId = courseId, classmateId = classmateId)
                        .also {
                            it.confirm(LocalDateTime.of(2026, 1, 1, 10, 0))
                            it.cancel(LocalDateTime.of(2026, 1, 2, 10, 0))
                        }

                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns openCourse
                every {
                    enrollmentRepository.findByCourseIdAndClassmateId(courseId, classmateId)
                } returns cancelled
                every { enrollmentRepository.save(cancelled) } returns cancelled

                useCase.execute(classmateId, request)

                cancelled.status shouldBe EnrollmentStatus.PENDING
                openCourse.enrolledCount shouldBe 1
                verify(exactly = 1) { enrollmentRepository.save(cancelled) }
            }

            it("기존 수강신청이 없으면 새로 생성하고 강의 정원을 증가시킨다") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                val enrollmentSlot = slot<Enrollment>()

                every { classmateReader.existsById(classmateId) } returns true
                every { courseReader.findByIdWithLock(courseId) } returns openCourse
                every {
                    enrollmentRepository.findByCourseIdAndClassmateId(courseId, classmateId)
                } returns null
                every { enrollmentRepository.save(capture(enrollmentSlot)) } answers
                    { enrollmentSlot.captured }

                useCase.execute(classmateId, request)

                enrollmentSlot.captured.courseId shouldBe courseId
                enrollmentSlot.captured.classmateId shouldBe classmateId
                enrollmentSlot.captured.status shouldBe EnrollmentStatus.PENDING
                openCourse.enrolledCount shouldBe 1
            }
        }
    })
