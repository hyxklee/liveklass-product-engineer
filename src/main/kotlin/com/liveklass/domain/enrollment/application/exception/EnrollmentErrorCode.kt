package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.ErrorCodeInterface
import org.springframework.http.HttpStatus

enum class EnrollmentErrorCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ErrorCodeInterface {
    ENROLLMENT_NOT_FOUND(20200, HttpStatus.NOT_FOUND, "수강신청을 찾을 수 없습니다."),
    CAPACITY_EXCEEDED(20201, HttpStatus.CONFLICT, "정원이 초과되었습니다."),
    DUPLICATE_ACTIVE_ENROLLMENT(20202, HttpStatus.CONFLICT, "이미 활성화된 수강신청이 존재합니다."),
    CANCELLATION_PERIOD_EXPIRED(20203, HttpStatus.CONFLICT, "취소 가능 기간이 지났습니다."),
    INVALID_ENROLLMENT_STATE_TRANSITION(20204, HttpStatus.CONFLICT, "현재 상태에서 요청한 작업을 수행할 수 없습니다."),
    ENROLLMENT_ACCESS_DENIED(20205, HttpStatus.FORBIDDEN, "해당 수강신청에 대한 권한이 없습니다."),
    CLASSMATE_NOT_FOUND(20206, HttpStatus.NOT_FOUND, "클래스메이트를 찾을 수 없습니다."),
    COURSE_NOT_FOUND(20207, HttpStatus.NOT_FOUND, "강의를 찾을 수 없습니다."),
    WAITLIST_NOT_FOUND(20208, HttpStatus.NOT_FOUND, "대기열을 찾을 수 없습니다."),
    WAITLIST_ACCESS_DENIED(20209, HttpStatus.FORBIDDEN, "해당 대기열에 대한 권한이 없습니다."),
}
