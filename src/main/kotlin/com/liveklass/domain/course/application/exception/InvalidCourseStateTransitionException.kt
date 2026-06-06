package com.liveklass.domain.course.application.exception

import com.liveklass.global.common.exception.BaseException

class InvalidCourseStateTransitionException : BaseException(CourseErrorCode.INVALID_COURSE_STATE_TRANSITION)
