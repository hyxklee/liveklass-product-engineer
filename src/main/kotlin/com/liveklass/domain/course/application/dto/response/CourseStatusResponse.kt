package com.liveklass.domain.course.application.dto.response

import com.liveklass.domain.course.domain.enums.CourseStatus

data class CourseStatusResponse(
    val courseId: Long,
    val status: CourseStatus,
)
