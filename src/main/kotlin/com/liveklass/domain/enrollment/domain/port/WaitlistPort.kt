package com.liveklass.domain.enrollment.domain.port

import com.liveklass.domain.enrollment.domain.entity.Waitlist
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface WaitlistPort {
    fun enqueue(
        courseId: Long,
        classmateId: Long,
    ): Waitlist

    fun peekNext(courseId: Long): Waitlist?

    fun remove(waitlistId: Long)

    fun findByClassmate(
        classmateId: Long,
        pageable: Pageable,
    ): Page<Waitlist>

    fun findByIdWithLock(waitlistId: Long): Waitlist?

    fun findByIdOrNull(waitlistId: Long): Waitlist?

    fun exists(
        courseId: Long,
        classmateId: Long,
    ): Boolean
}
