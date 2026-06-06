package com.liveklass.domain.course.domain.repository

import com.liveklass.domain.course.domain.entity.Course

interface CourseReader {
    fun findByIdWithLock(id: Long): Course?
}
