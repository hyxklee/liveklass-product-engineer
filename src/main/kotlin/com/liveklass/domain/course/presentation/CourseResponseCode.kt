package com.liveklass.domain.course.presentation

import com.liveklass.global.common.response.ResponseCodeInterface
import org.springframework.http.HttpStatus

enum class CourseResponseCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ResponseCodeInterface {
    COURSE_CREATED(10100, HttpStatus.CREATED, "강의가 등록되었습니다."),
    COURSE_OPENED(10101, HttpStatus.OK, "강의 모집이 시작되었습니다."),
    COURSE_CLOSED(10102, HttpStatus.OK, "강의 모집이 마감되었습니다."),
    COURSE_LIST_FETCHED(10103, HttpStatus.OK, "강의 목록을 조회했습니다."),
    COURSE_FETCHED(10104, HttpStatus.OK, "강의 상세를 조회했습니다."),
    COURSE_ENROLLMENTS_FETCHED(10105, HttpStatus.OK, "강의별 수강생 목록을 조회했습니다."),
    COURSE_WAITLISTS_FETCHED(10106, HttpStatus.OK, "강의별 대기열 목록을 조회했습니다."),
}
