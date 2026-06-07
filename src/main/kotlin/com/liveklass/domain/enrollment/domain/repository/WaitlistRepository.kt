package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.domain.enrollment.domain.entity.Waitlist
import jakarta.persistence.LockModeType
import jakarta.persistence.QueryHint
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.jpa.repository.QueryHints
import org.springframework.data.repository.query.Param

interface WaitlistRepository :
    JpaRepository<Waitlist, Long>,
    WaitlistReader {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "2000"))
    @Query("SELECT w FROM Waitlist w WHERE w.id = :id")
    fun findByIdWithLock(id: Long): Waitlist?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(QueryHint(name = "jakarta.persistence.lock.timeout", value = "2000"))
    fun findFirstByCourseIdOrderByPositionAsc(courseId: Long): Waitlist?

    fun existsByCourseIdAndClassmateId(
        courseId: Long,
        classmateId: Long,
    ): Boolean

    fun findAllByClassmateId(
        classmateId: Long,
        pageable: Pageable,
    ): Page<Waitlist>

    @Query("SELECT COALESCE(MAX(w.position), 0) FROM Waitlist w WHERE w.courseId = :courseId")
    fun maxPosition(
        @Param("courseId") courseId: Long,
    ): Long
}
