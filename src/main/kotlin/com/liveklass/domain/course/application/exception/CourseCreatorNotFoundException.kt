package com.liveklass.domain.course.application.exception

import com.liveklass.global.common.exception.BaseException

class CourseCreatorNotFoundException : BaseException(CourseErrorCode.COURSE_CREATOR_NOT_FOUND)
