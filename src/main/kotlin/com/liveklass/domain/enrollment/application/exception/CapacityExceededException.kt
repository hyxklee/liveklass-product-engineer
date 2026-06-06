package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class CapacityExceededException : BaseException(EnrollmentErrorCode.CAPACITY_EXCEEDED)
