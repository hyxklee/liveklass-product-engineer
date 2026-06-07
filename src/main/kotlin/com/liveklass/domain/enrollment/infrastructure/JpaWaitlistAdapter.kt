package com.liveklass.domain.enrollment.infrastructure

import com.liveklass.domain.enrollment.domain.entity.Waitlist
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import com.liveklass.domain.enrollment.domain.repository.WaitlistRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
class JpaWaitlistAdapter(
    private val waitlistRepository: WaitlistRepository,
) : WaitlistPort {
    override fun enqueue(
        courseId: Long,
        classmateId: Long,
    ): Waitlist {
        val nextPosition = waitlistRepository.maxPosition(courseId) + 1
        return waitlistRepository.save(Waitlist.create(courseId, classmateId, nextPosition))
    }

    override fun peekNext(courseId: Long): Waitlist? =
        waitlistRepository.findFirstByCourseIdOrderByPositionAsc(courseId)

    override fun remove(waitlistId: Long) {
        waitlistRepository.deleteById(waitlistId)
    }

    override fun findByClassmate(
        classmateId: Long,
        pageable: Pageable,
    ): Page<Waitlist> = waitlistRepository.findAllByClassmateId(classmateId, pageable)

    override fun findByIdWithLock(waitlistId: Long): Waitlist? = waitlistRepository.findByIdWithLock(waitlistId)

    override fun findByIdOrNull(waitlistId: Long): Waitlist? = waitlistRepository.findByIdOrNull(waitlistId)

    override fun exists(
        courseId: Long,
        classmateId: Long,
    ): Boolean = waitlistRepository.existsByCourseIdAndClassmateId(courseId, classmateId)
}
