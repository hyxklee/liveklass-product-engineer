package com.liveklass.domain.course.application.dto.response

data class CourseWaitlistResponse(
    val waitlistId: Long,
    val courseId: Long,
    val classmateId: Long,
    val classmateName: String,
    val position: Long,
)
