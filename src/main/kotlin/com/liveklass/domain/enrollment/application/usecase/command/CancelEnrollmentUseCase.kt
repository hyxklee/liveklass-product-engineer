package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentStatusResponse
import com.liveklass.domain.enrollment.application.exception.CancellationPeriodExpiredException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime

@Service
class CancelEnrollmentUseCase(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseReader: CourseReader,
    private val clock: Clock,
) {
    @Transactional
    fun execute(
        enrollmentId: Long,
        classmateId: Long,
    ): EnrollmentStatusResponse {
        val enrollment =
            enrollmentRepository.findByIdWithLock(enrollmentId)
                ?: throw EnrollmentNotFoundException()

        enrollment.validateOwnerOrThrow(classmateId)

        val now = LocalDateTime.now(clock)
        if (enrollment.isCancelled()) {
            throw InvalidEnrollmentStateTransitionException()
        }

        if (!enrollment.isCancellable(now)) {
            throw CancellationPeriodExpiredException()
        }

        val course =
            courseReader.findByIdWithLock(enrollment.courseId)
                ?: throw EnrollmentCourseNotFoundException()

        enrollment.cancel(now)
        course.cancelEnrollment()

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
