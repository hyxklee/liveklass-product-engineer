package com.liveklass.domain.course.application.dto.response

import com.liveklass.domain.course.domain.enums.CourseStatus
import java.time.LocalDateTime

data class CourseDetailResponse(
    val courseId: Long,
    val creatorId: Long,
    val title: String,
    val description: String?,
    val price: Long,
    val capacity: Int,
    val enrolledCount: Int,
    val status: CourseStatus,
    val startAt: LocalDateTime,
    val endAt: LocalDateTime,
)
