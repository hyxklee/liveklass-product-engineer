package com.liveklass.domain.enrollment.application.dto.response

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import java.time.LocalDateTime

data class EnrollmentStatusResponse(
    val enrollmentId: Long,
    val courseId: Long,
    val classmateId: Long,
    val status: EnrollmentStatus,
    val confirmedAt: LocalDateTime?,
    val cancelledAt: LocalDateTime?,
)
