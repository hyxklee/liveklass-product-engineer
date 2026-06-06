package com.liveklass.domain.enrollment.domain.entity

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.fixture.EnrollmentTestFixture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDateTime
import java.time.LocalTime

class EnrollmentTest :
    StringSpec({
        "수강신청을 생성하면 PENDING 상태와 대상 ID가 설정된다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()

            enrollment.courseId shouldBe 1L
            enrollment.classmateId shouldBe 2L
            enrollment.status shouldBe EnrollmentStatus.PENDING
            enrollment.confirmedAt shouldBe null
            enrollment.cancelledAt shouldBe null
        }

        "강의 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                EnrollmentTestFixture.createEnrollment(
                    courseId = 0L,
                )
            }
        }

        "클래스메이트 ID는 양수여야 한다" {
            shouldThrow<IllegalArgumentException> {
                EnrollmentTestFixture.createEnrollment(
                    classmateId = 0L,
                )
            }
        }

        "PENDING 상태의 수강신청은 결제를 확정할 수 있다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            val now = LocalDateTime.of(2026, 6, 5, 10, 0)

            enrollment.confirm(now)

            enrollment.status shouldBe EnrollmentStatus.CONFIRMED
            enrollment.confirmedAt shouldBe now
        }

        "CONFIRMED 상태의 수강신청은 다시 결제를 확정할 수 없다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            enrollment.confirm(LocalDateTime.of(2026, 6, 5, 10, 0))

            shouldThrow<IllegalArgumentException> {
                enrollment.confirm(LocalDateTime.of(2026, 6, 5, 11, 0))
            }
        }

        "PENDING 상태의 수강신청은 취소할 수 있다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            val now = LocalDateTime.of(2026, 6, 5, 10, 0)

            enrollment.cancel(now)

            enrollment.status shouldBe EnrollmentStatus.CANCELLED
            enrollment.cancelledAt shouldBe now
        }

        "CONFIRMED 상태의 수강신청은 결제 확정일로부터 7일째 되는 날까지 취소할 수 있다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)
            val cancelledAt = confirmedAt.toLocalDate().plusDays(7).atTime(LocalTime.MAX)
            enrollment.confirm(confirmedAt)

            enrollment.cancel(cancelledAt)

            enrollment.status shouldBe EnrollmentStatus.CANCELLED
            enrollment.cancelledAt shouldBe cancelledAt
        }

        "CONFIRMED 상태의 수강신청은 취소 가능 경계일 다음 날부터 취소할 수 없다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)
            enrollment.confirm(confirmedAt)

            shouldThrow<IllegalArgumentException> {
                enrollment.cancel(confirmedAt.toLocalDate().plusDays(8).atStartOfDay())
            }

            enrollment.status shouldBe EnrollmentStatus.CONFIRMED
            enrollment.cancelledAt shouldBe null
        }

        "CONFIRMED 상태의 수강신청은 확정 시각 이전에는 취소할 수 없다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)
            enrollment.confirm(confirmedAt)

            shouldThrow<IllegalArgumentException> {
                enrollment.cancel(confirmedAt.minusNanos(1))
            }

            enrollment.status shouldBe EnrollmentStatus.CONFIRMED
            enrollment.cancelledAt shouldBe null
        }

        "CANCELLED 상태의 수강신청은 재신청하면 PENDING으로 돌아가고 확정/취소 시각이 초기화된다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            enrollment.confirm(LocalDateTime.of(2026, 6, 5, 10, 0))
            enrollment.cancel(LocalDateTime.of(2026, 6, 6, 10, 0))

            enrollment.reEnroll()

            enrollment.status shouldBe EnrollmentStatus.PENDING
            enrollment.confirmedAt shouldBe null
            enrollment.cancelledAt shouldBe null
        }

        "PENDING 상태의 수강신청은 재신청할 수 없다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()

            shouldThrow<IllegalArgumentException> {
                enrollment.reEnroll()
            }
        }

        "CONFIRMED 상태의 수강신청은 재신청할 수 없다" {
            val enrollment = EnrollmentTestFixture.createEnrollment()
            enrollment.confirm(LocalDateTime.of(2026, 6, 5, 10, 0))

            shouldThrow<IllegalArgumentException> {
                enrollment.reEnroll()
            }
        }
    })
