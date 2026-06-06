package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.domain.enrollment.domain.entity.Enrollment
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints

interface EnrollmentRepository :
    JpaRepository<Enrollment, Long>,
    EnrollmentReader {
    fun findByCourseIdAndClassmateId(
        courseId: Long,
        classmateId: Long,
    ): Enrollment?

    fun findAllByClassmateId(
        classmateId: Long,
        pageable: Pageable,
    ): Page<Enrollment>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "2000"))
    @Query("SELECT e FROM Enrollment e WHERE e.id = :id")
    fun findByIdWithLock(id: Long): Enrollment?
}
