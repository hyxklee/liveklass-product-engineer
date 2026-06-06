package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class EnrollmentCourseNotFoundException : BaseException(EnrollmentErrorCode.COURSE_NOT_FOUND)
