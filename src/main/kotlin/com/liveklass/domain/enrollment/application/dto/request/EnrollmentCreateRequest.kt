package com.liveklass.domain.enrollment.application.dto.request

import jakarta.validation.constraints.Positive

data class EnrollmentCreateRequest(
    @field:Positive
    val courseId: Long,
)
