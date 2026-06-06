package com.liveklass.domain.course.application.exception

import com.liveklass.global.common.exception.BaseException

class CourseNotFoundException : BaseException(CourseErrorCode.COURSE_NOT_FOUND)
