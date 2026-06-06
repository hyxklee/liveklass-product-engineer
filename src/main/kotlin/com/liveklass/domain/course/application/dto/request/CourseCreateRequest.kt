package com.liveklass.domain.course.application.dto.request

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.PositiveOrZero
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

data class CourseCreateRequest(
    @field:NotBlank
    @field:Size(max = 200)
    val title: String,
    @field:Size(max = 5000)
    val description: String?,
    @field:PositiveOrZero
    val price: Long,
    @field:Min(1)
    val capacity: Int,
    val startAt: LocalDateTime,
    val endAt: LocalDateTime,
)
