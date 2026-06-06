package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface EnrollmentReader {
    fun findAllByCourseId(
        courseId: Long,
        pageable: Pageable,
    ): Page<Enrollment>

    fun findAllByCourseIdAndStatus(
        courseId: Long,
        status: EnrollmentStatus,
        pageable: Pageable,
    ): Page<Enrollment>
}
