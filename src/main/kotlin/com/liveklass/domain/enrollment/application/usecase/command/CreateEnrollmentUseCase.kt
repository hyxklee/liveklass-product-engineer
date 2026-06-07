package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.classmate.domain.repository.ClassmateReader
import com.liveklass.domain.course.domain.repository.CourseReader
import com.liveklass.domain.enrollment.application.dto.request.EnrollmentCreateRequest
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResponse
import com.liveklass.domain.enrollment.application.exception.CapacityExceededException
import com.liveklass.domain.enrollment.application.exception.DuplicateActiveEnrollmentException
import com.liveklass.domain.enrollment.application.exception.EnrollmentClassmateNotFoundException
import com.liveklass.domain.enrollment.application.exception.EnrollmentCourseNotFoundException
import com.liveklass.domain.enrollment.application.exception.InvalidEnrollmentStateTransitionException
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CreateEnrollmentUseCase(
    private val enrollmentRepository: EnrollmentRepository,
    private val courseReader: CourseReader,
    private val classmateReader: ClassmateReader,
) {
    @Transactional
    fun execute(
        classmateId: Long,
        request: EnrollmentCreateRequest,
    ): EnrollmentCreateResponse {
        if (!classmateReader.existsById(classmateId)) {
            throw EnrollmentClassmateNotFoundException()
        }

        val course =
            courseReader.findByIdWithLock(request.courseId)
                ?: throw EnrollmentCourseNotFoundException()

        if (!course.isOpen()) {
            throw InvalidEnrollmentStateTransitionException()
        }
        if (course.isFull()) {
            throw CapacityExceededException()
        }

        val existing = enrollmentRepository.findByCourseIdAndClassmateId(course.id, classmateId)
        val enrollment =
            when {
                existing == null -> Enrollment.create(request.courseId, classmateId)
                existing.status == EnrollmentStatus.CANCELLED -> existing.also { it.reEnroll() }
                else -> throw DuplicateActiveEnrollmentException()
            }

        course.enroll()

        val savedEnrollment = enrollmentRepository.save(enrollment)
        return EnrollmentCreateResponse(
            enrollmentId = savedEnrollment.id,
            courseId = savedEnrollment.courseId,
            classmateId = savedEnrollment.classmateId,
            status = savedEnrollment.status,
            confirmedAt = savedEnrollment.confirmedAt,
            cancelledAt = savedEnrollment.cancelledAt,
        )
    }
}
