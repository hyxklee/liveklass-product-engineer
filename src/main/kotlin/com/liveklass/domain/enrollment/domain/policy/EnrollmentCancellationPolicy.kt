package com.liveklass.domain.enrollment.domain.policy

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import java.time.LocalDateTime
import java.time.LocalTime

// todo: 더 직관적으로 리팩토링
object EnrollmentCancellationPolicy {
    /**
     * 결제 확정 후 취소 가능 기간 (일 단위, 경계일 23:59:59까지 허용)
     * 운영상 기간을 변경해야하는 경우 해당 정책의 일 수를 변경
     * 예: 6/5 10:00 확정 → 6/12 23:59:59까지 취소 가능
     */
    const val CONFIRMED_CANCELLABLE_DAYS: Long = 7L

    fun isCancellable(
        status: EnrollmentStatus,
        confirmedAt: LocalDateTime?,
        now: LocalDateTime,
    ): Boolean =
        when (status) {
            EnrollmentStatus.PENDING -> {
                true
            }

            // CONFIRMED는 확정일로부터 7일째 되는 날 자정 직전까지 취소 가능
            EnrollmentStatus.CONFIRMED -> {
                confirmedAt != null && now >= confirmedAt && now <= deadlineOf(confirmedAt)
            }

            EnrollmentStatus.CANCELLED -> {
                false
            }
        }

    private fun deadlineOf(confirmedAt: LocalDateTime): LocalDateTime =
        confirmedAt
            .toLocalDate()
            .plusDays(CONFIRMED_CANCELLABLE_DAYS)
            .atTime(LocalTime.MAX)
}
