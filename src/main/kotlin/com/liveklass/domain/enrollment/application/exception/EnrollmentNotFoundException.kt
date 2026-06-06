package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class EnrollmentNotFoundException : BaseException(EnrollmentErrorCode.ENROLLMENT_NOT_FOUND)
