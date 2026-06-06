package com.liveklass.domain.course.application.dto.response

import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus

data class CourseEnrollmentResponse(
    val courseId: Long,
    val classmateId: Long,
    val classmateName: String,
    val enrollmentStatus: EnrollmentStatus,
)
