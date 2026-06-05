package com.liveklass.domain.classmate.application.dto.request

import jakarta.validation.constraints.NotBlank

data class ClassmateCreateRequest(
    @field:NotBlank
    val name: String,
)
