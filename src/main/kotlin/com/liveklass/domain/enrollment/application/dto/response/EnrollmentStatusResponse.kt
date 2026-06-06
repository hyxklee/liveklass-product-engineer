package com.liveklass.domain.enrollment.application.dto.response

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus

data class EnrollmentStatusResponse(
    val enrollmentId: Long,
    val status: EnrollmentStatus,
)
