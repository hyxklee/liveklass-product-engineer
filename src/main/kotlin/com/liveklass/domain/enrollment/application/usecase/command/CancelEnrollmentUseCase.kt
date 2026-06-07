package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentStatusResponse
import com.liveklass.domain.enrollment.application.exception.CancellationPeriodExpiredException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime

@Service
class CancelEnrollmentUseCase(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseReader: CourseReader,
    private val waitlistPort: WaitlistPort,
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

        // 대기열 1번 자동 승급
        val nextWaiter = waitlistPort.peekNext(course.id)
        if (nextWaiter != null) {
            val existingForWaiter =
                enrollmentRepository.findByCourseIdAndClassmateId(course.id, nextWaiter.classmateId)
            val promoted =
                when {
                    existingForWaiter == null -> Enrollment.create(course.id, nextWaiter.classmateId)
                    existingForWaiter.status == EnrollmentStatus.CANCELLED -> existingForWaiter.also { it.reEnroll() }
                    else -> error("invariant violation: 대기열 진입 시 활성 enrollment가 존재할 수 없음")
                }
            enrollmentRepository.save(promoted)
            course.enroll()
            waitlistPort.remove(nextWaiter.id)
        }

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
