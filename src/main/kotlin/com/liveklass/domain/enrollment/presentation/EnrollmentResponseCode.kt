package com.liveklass.domain.enrollment.presentation

import com.liveklass.global.common.response.ResponseCodeInterface
import org.springframework.http.HttpStatus

enum class EnrollmentResponseCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ResponseCodeInterface {
    ENROLLMENT_CREATED(10200, HttpStatus.CREATED, "수강신청이 접수되었습니다."),
    ENROLLMENT_CONFIRMED(10201, HttpStatus.OK, "결제가 확정되었습니다."),
    ENROLLMENT_CANCELLED(10202, HttpStatus.OK, "수강신청이 취소되었습니다."),
    ENROLLMENT_LIST_FETCHED(10203, HttpStatus.OK, "수강신청 목록을 조회했습니다."),
    WAITLIST_REGISTERED(10204, HttpStatus.CREATED, "대기열에 등록되었습니다."),
    WAITLIST_LIST_FETCHED(10205, HttpStatus.OK, "대기열 목록을 조회했습니다."),
    WAITLIST_CANCELLED(10206, HttpStatus.OK, "대기열에서 이탈했습니다."),
}
