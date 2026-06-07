package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.classmate.domain.repository.ClassmateReader
import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.enrollment.application.dto.request.EnrollmentCreateRequest
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResponse
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResult
import com.liveklass.domain.enrollment.application.dto.response.WaitlistResponse
import com.liveklass.domain.enrollment.application.exception.DuplicateActiveEnrollmentException
import com.liveklass.domain.enrollment.application.exception.EnrollmentClassmateNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.port.WaitlistPort
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CreateEnrollmentUseCase(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseReader: CourseReader,
    private val classmateReader: ClassmateReader,
    private val waitlistPort: WaitlistPort,
) {
    @Transactional
    fun execute(
        classmateId: Long,
        request: EnrollmentCreateRequest,
    ): EnrollmentCreateResult {
        val course =
            courseReader.findByIdWithLock(request.courseId)
                ?: throw EnrollmentCourseNotFoundException()

        if (!classmateReader.existsById(classmateId)) {
            throw EnrollmentClassmateNotFoundException()
        }

        if (!course.isOpen()) {
            throw InvalidEnrollmentStateTransitionException()
        }

        val existing = enrollmentRepository.findByCourseIdAndClassmateId(course.id, classmateId)
        if (existing != null && existing.status != EnrollmentStatus.CANCELLED) {
            throw DuplicateActiveEnrollmentException()
        }

        if (waitlistPort.exists(course.id, classmateId)) {
            throw DuplicateActiveEnrollmentException()
        }

        // 만석 → 대기열로 라우팅
        if (course.isFull()) {
            val waiter = waitlistPort.enqueue(course.id, classmateId)

            return EnrollmentCreateResult.Waitlisted(
                WaitlistResponse(
                    waitlistId = waiter.id,
                    courseId = waiter.courseId,
                    classmateId = waiter.classmateId,
                    position = waiter.position,
                ),
            )
        }

        // 자리 있음
        val enrollment =
            when {
                existing == null -> Enrollment.create(course.id, classmateId)
                else -> existing.also { it.reEnroll() }
            }

        course.enroll()
        val saved = enrollmentRepository.save(enrollment)

        return EnrollmentCreateResult.Enrolled(
            EnrollmentCreateResponse(
                enrollmentId = saved.id,
                courseId = saved.courseId,
                classmateId = saved.classmateId,
                status = saved.status,
                confirmedAt = saved.confirmedAt,
                cancelledAt = saved.cancelledAt,
            ),
        )
    }
}
