package com.liveklass.domain.enrollment.application.dto.response

data class WaitlistResponse(
    val waitlistId: Long,
    val courseId: Long,
    val classmateId: Long,
    val position: Long,
)
