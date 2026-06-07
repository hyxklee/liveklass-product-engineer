package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.enrollment.application.exception.WaitlistAccessDeniedException
import com.liveklass.domain.enrollment.application.exception.WaitlistNotFoundException
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CancelWaitlistUseCase(
    private val waitlistPort: WaitlistPort,
) {
    @Transactional
    fun execute(
        waitlistId: Long,
        classmateId: Long,
    ) {
        val waiter = waitlistPort.findByIdWithLock(waitlistId) ?: throw WaitlistNotFoundException()
        waiter.validateOwnerOrThrow(classmateId)

        waitlistPort.remove(waiter.id)
    }
}
