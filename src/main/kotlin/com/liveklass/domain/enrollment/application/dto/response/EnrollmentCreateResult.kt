package com.liveklass.domain.enrollment.application.dto.response

/**
 * 수강신청 요청 결과
 * 정원이 있으면 Enrolled, 만석이면 Waitlisted로 반환
 */
sealed interface EnrollmentCreateResult {
    data class Enrolled(
        val response: EnrollmentCreateResponse,
    ) : EnrollmentCreateResult

    data class Waitlisted(
        val response: WaitlistResponse,
    ) : EnrollmentCreateResult
}
