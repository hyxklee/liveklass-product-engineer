package com.liveklass.domain.course.application.exception

import com.liveklass.global.common.exception.BaseException

class CourseAccessDeniedException : BaseException(CourseErrorCode.COURSE_ACCESS_DENIED)
