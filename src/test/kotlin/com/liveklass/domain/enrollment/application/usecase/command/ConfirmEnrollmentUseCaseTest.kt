package com.liveklass.domain.enrollment.application.usecase.command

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
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Optional

class ConfirmEnrollmentUseCaseTest :
    DescribeSpec({
        val enrollmentRepository = mockk<EnrollmentRepository>()
        val fixedNow = LocalDateTime.of(2026, 6, 6, 10, 0)
        val clock = Clock.fixed(fixedNow.toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        val useCase = ConfirmEnrollmentUseCase(enrollmentRepository, clock)

        val enrollmentId = 10L
        val classmateId = 2L

        beforeTest {
            clearMocks(enrollmentRepository)
        }

        describe("execute") {
            it("수강신청이 존재하지 않으면 예외를 던진다") {
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.empty()

                shouldThrow<EnrollmentNotFoundException> {
                    useCase.execute(enrollmentId, classmateId)
                }
            }

            it("소유자가 아니면 예외를 던진다") {
                val enrollment = EnrollmentTestFixture.createEnrollment(classmateId = classmateId)
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                shouldThrow<EnrollmentAccessDeniedException> {
                    useCase.execute(enrollmentId, classmateId = 999L)
                }
            }

            it("PENDING 상태가 아니면 예외를 던진다") {
                val enrollment =
                    EnrollmentTestFixture
                        .createEnrollment(classmateId = classmateId)
                        .also { it.confirm(LocalDateTime.of(2026, 1, 1, 10, 0)) }
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                shouldThrow<InvalidEnrollmentStateTransitionException> {
                    useCase.execute(enrollmentId, classmateId)
                }
            }

            it("PENDING 수강신청을 CONFIRMED로 변경한다") {
                val enrollment = EnrollmentTestFixture.createEnrollment(classmateId = classmateId)
                every { enrollmentRepository.findById(enrollmentId) } returns Optional.of(enrollment)

                val response = useCase.execute(enrollmentId, classmateId)

                response.status shouldBe EnrollmentStatus.CONFIRMED
                enrollment.status shouldBe EnrollmentStatus.CONFIRMED
                enrollment.confirmedAt shouldBe fixedNow
            }
        }
    })
