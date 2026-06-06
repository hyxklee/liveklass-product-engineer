package com.liveklass.domain.creator.application.dto.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class CreatorCreateRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val name: String,
)
