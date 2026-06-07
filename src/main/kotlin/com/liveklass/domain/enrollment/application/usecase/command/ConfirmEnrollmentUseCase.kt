package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.enrollment.application.dto.response.EnrollmentStatusResponse
import com.liveklass.domain.enrollment.application.exception.EnrollmentNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime

@Service
class ConfirmEnrollmentUseCase(
    private val enrollmentRepository: EnrollmentRepository,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        enrollmentId: Long,
        classmateId: Long,
    ): EnrollmentStatusResponse {
        val enrollment =
            enrollmentRepository.findById(enrollmentId).orElseThrow {
                EnrollmentNotFoundException()
            }

        // 단순 상태 변경
        enrollment.validateOwnerOrThrow(classmateId)

        if (!enrollment.isPending()) {
            throw InvalidEnrollmentStateTransitionException()
        }

        enrollment.confirm(LocalDateTime.now(clock))

        return EnrollmentStatusResponse(
            enrollmentId = enrollment.id,
            courseId = enrollment.courseId,
            classmateId = enrollment.classmateId,
            status = enrollment.status,
            confirmedAt = enrollment.confirmedAt,
            cancelledAt = enrollment.cancelledAt,
        )
    }
}
