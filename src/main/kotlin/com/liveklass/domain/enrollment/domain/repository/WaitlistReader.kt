package com.liveklass.domain.enrollment.domain.repository

import com.liveklass.domain.enrollment.domain.entity.Waitlist
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface WaitlistReader {
    fun findAllByCourseId(
        courseId: Long,
        pageable: Pageable,
    ): Page<Waitlist>
}
