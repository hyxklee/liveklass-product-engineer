package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class CancellationPeriodExpiredException : BaseException(EnrollmentErrorCode.CANCELLATION_PERIOD_EXPIRED)
