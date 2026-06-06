package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.course.fixture.CourseTestFixture
import com.liveklass.domain.enrollment.application.exception.CancellationPeriodExpiredException
import com.liveklass.domain.enrollment.application.exception.EnrollmentAccessDeniedException
import com.liveklass.domain.enrollment.application.exception.EnrollmentNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import com.liveklass.domain.enrollment.fixture.EnrollmentTestFixture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Optional

class CancelEnrollmentUseCaseTest :
    DescribeSpec({
        val enrollmentRepository = mockk<EnrollmentRepository>()
        val courseReader = mockk<CourseReader>()
        val fixedNow = LocalDateTime.of(2026, 6, 10, 10, 0)
        val clock = Clock.fixed(fixedNow.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        val useCase = CancelEnrollmentUseCase(enrollmentRepository, courseReader, clock)

        val enrollmentId = 10L
        val classmateId = 2L
        val courseId = 1L

        beforeTest {
            clearMocks(enrollmentRepository, courseReader)
        }

        describe("execute") {
            it("수강신청이 존재하지 않으면 예외를 던진다") {
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.empty()

                shouldThrow<EnrollmentNotFoundException> {
                    useCase.execute(enrollmentId, classmateId)
                }

                verify(exactly = 0) { courseReader.findByIdWithLock(any()) }
            }

            it("소유자가 아니면 예외를 던진다") {
                val enrollment =
                    EnrollmentTestFixture.createEnrollment(courseId = courseId, classmateId = classmateId)
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                shouldThrow<EnrollmentAccessDeniedException> {
                    useCase.execute(enrollmentId, classmateId = 999L)
                }

                verify(exactly = 0) { courseReader.findByIdWithLock(any()) }
            }

            it("이미 취소된 수강신청은 다시 취소할 수 없다") {
                val enrollment =
                    EnrollmentTestFixture
                        .createEnrollment(courseId = courseId, classmateId = classmateId)
                        .also { it.cancel(LocalDateTime.of(2026, 1, 2, 10, 0)) }
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                shouldThrow<InvalidEnrollmentStateTransitionException> {
                    useCase.execute(enrollmentId, classmateId)
                }

                verify(exactly = 0) { courseReader.findByIdWithLock(any()) }
            }

            it("PENDING 수강신청을 취소하고 강의 정원을 감소시킨다") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                openCourse.enroll()
                val enrollment =
                    EnrollmentTestFixture.createEnrollment(courseId = courseId, classmateId = classmateId)
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)
                every { courseReader.findByIdWithLock(courseId) } returns openCourse

                val response = useCase.execute(enrollmentId, classmateId)

                response.status shouldBe EnrollmentStatus.CANCELLED
                enrollment.status shouldBe EnrollmentStatus.CANCELLED
                openCourse.enrolledCount shouldBe 0
            }

            it("CONFIRMED 상태의 수강신청은 일정 기간 내에 취소가 가능하다.") {
                val openCourse = CourseTestFixture.createCourse(id = courseId, open = true)
                openCourse.enroll()
                val enrollment =
                    EnrollmentTestFixture
                        .createEnrollment(courseId = courseId, classmateId = classmateId)
                        .also { it.confirm(LocalDateTime.of(2026, 6, 5, 10, 0)) }
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)
                every { courseReader.findByIdWithLock(courseId) } returns openCourse

                val response = useCase.execute(enrollmentId, classmateId)

                response.status shouldBe EnrollmentStatus.CANCELLED
                enrollment.status shouldBe EnrollmentStatus.CANCELLED
                enrollment.cancelledAt shouldBe fixedNow
                openCourse.enrolledCount shouldBe 0
            }

            it("CONFIRMED 상태의 수강신청은 일정 기간 후에는 취소할 수 없다.") {
                val enrollment =
                    EnrollmentTestFixture
                        .createEnrollment(courseId = courseId, classmateId = classmateId)
                        .also { it.confirm(LocalDateTime.of(2026, 6, 2, 10, 0)) }
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                shouldThrow<CancellationPeriodExpiredException> {
                    useCase.execute(enrollmentId, classmateId)
                }

                verify(exactly = 0) { courseReader.findByIdWithLock(any()) }
            }
        }
    })
