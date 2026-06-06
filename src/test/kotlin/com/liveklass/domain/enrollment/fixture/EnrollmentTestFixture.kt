package com.liveklass.domain.enrollment.fixture

import com.liveklass.domain.enrollment.domain.entity.Enrollment

object EnrollmentTestFixture {
    fun createEnrollment(
        courseId: Long = 1L,
        classmateId: Long = 2L,
    ): Enrollment =
        Enrollment.create(
            courseId = courseId,
            classmateId = classmateId,
        )
}
