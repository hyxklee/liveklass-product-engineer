package com.liveklass.domain.enrollment.application.usecase.query

import com.liveklass.domain.enrollment.application.dto.response.EnrollmentResponse
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.repository.EnrollmentRepository
import com.liveklass.global.common.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetEnrollmentQueryService(
    private val enrollmentRepository: EnrollmentRepository,
) {
    fun getMyEnrollments(
        classmateId: Long,
        pageable: Pageable,
    ): PageResponse<EnrollmentResponse> {
        val enrollments = enrollmentRepository.findAllByClassmateId(classmateId, pageable)

        return PageResponse.from(enrollments) { it.toResponse() }
    }

    private fun Enrollment.toResponse(): EnrollmentResponse =
        EnrollmentResponse(
            enrollmentId = id,
            courseId = courseId,
            classmateId = classmateId,
            status = status,
            confirmedAt = confirmedAt,
            cancelledAt = cancelledAt,
        )
}
