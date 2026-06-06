package com.liveklass.domain.course.application.exception

import com.liveklass.global.common.exception.ErrorCodeInterface
import org.springframework.http.HttpStatus

enum class CourseErrorCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ErrorCodeInterface {
    COURSE_NOT_FOUND(20100, HttpStatus.NOT_FOUND, "강의를 찾을 수 없습니다."),
    INVALID_COURSE_STATE_TRANSITION(20101, HttpStatus.CONFLICT, "현재 상태에서 요청한 작업을 수행할 수 없습니다."),
    COURSE_ACCESS_DENIED(20102, HttpStatus.FORBIDDEN, "해당 강의에 대한 권한이 없습니다."),
    COURSE_CREATOR_NOT_FOUND(20103, HttpStatus.NOT_FOUND, "크리에이터를 찾을 수 없습니다."),
}
