package com.liveklass.domain.course.domain.repository

import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.enums.CourseStatus
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints

interface CourseRepository :
    JpaRepository<Course, Long>,
    CourseReader {
    fun findAllByStatus(
        status: CourseStatus,
        pageable: Pageable,
    ): Page<Course>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "2000"))
    @Query("SELECT c FROM Course c WHERE c.id = :id")
    override fun findByIdWithLock(id: Long): Course?
}
