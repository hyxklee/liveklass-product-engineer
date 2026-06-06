package com.liveklass.domain.course.domain.repository

import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.enums.CourseStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface CourseRepository : JpaRepository<Course, Long> {
    fun findAllByStatus(
        status: CourseStatus,
        pageable: Pageable,
    ): Page<Course>
}
