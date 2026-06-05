package com.liveklass.domain.enrollment.domain.policy

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.time.LocalDateTime
import java.time.LocalTime

class EnrollmentCancellationPolicyTest :
    StringSpec({
        "PENDING 상태의 수강신청은 취소할 수 있다" {
            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.PENDING,
                confirmedAt = null,
                now = LocalDateTime.of(2026, 6, 5, 10, 0),
            ) shouldBe true
        }

        "CONFIRMED 상태의 수강신청은 결제 확정일로부터 7일째 되는 날까지 취소할 수 있다" {
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)

            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.CONFIRMED,
                confirmedAt = confirmedAt,
                now = confirmedAt.toLocalDate().plusDays(7).atTime(LocalTime.MAX),
            ) shouldBe true
        }

        "CONFIRMED 상태의 수강신청은 취소 가능 경계일 다음 날부터 취소할 수 없다" {
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)

            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.CONFIRMED,
                confirmedAt = confirmedAt,
                now = confirmedAt.toLocalDate().plusDays(8).atStartOfDay(),
            ) shouldBe false
        }

        "CONFIRMED 상태의 수강신청은 확정 시각 이전에는 취소할 수 없다" {
            val confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0)

            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.CONFIRMED,
                confirmedAt = confirmedAt,
                now = confirmedAt.minusNanos(1),
            ) shouldBe false
        }

        "CONFIRMED 상태의 수강신청에 확정 시각이 없으면 취소할 수 없다" {
            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.CONFIRMED,
                confirmedAt = null,
                now = LocalDateTime.of(2026, 6, 5, 10, 0),
            ) shouldBe false
        }

        "CANCELLED 상태의 수강신청은 취소할 수 없다" {
            EnrollmentCancellationPolicy.isCancellable(
                status = EnrollmentStatus.CANCELLED,
                confirmedAt = LocalDateTime.of(2026, 6, 5, 10, 0),
                now = LocalDateTime.of(2026, 6, 6, 10, 0),
            ) shouldBe false
        }
    })
