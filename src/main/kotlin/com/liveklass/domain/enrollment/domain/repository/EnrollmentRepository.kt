package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.domain.enrollment.domain.entity.Enrollment
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface EnrollmentRepository : JpaRepository<Enrollment, Long> {
    fun findByCourseIdAndClassmateId(
        courseId: Long,
        classmateId: Long,
    ): Enrollment?

    fun findAllByClassmateId(
        classmateId: Long,
        pageable: Pageable,
    ): Page<Enrollment>
}
