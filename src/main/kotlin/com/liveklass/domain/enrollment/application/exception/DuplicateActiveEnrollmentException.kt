package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class DuplicateActiveEnrollmentException : BaseException(EnrollmentErrorCode.DUPLICATE_ACTIVE_ENROLLMENT)
