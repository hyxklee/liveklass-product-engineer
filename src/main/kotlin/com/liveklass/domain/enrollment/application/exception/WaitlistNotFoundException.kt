package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class WaitlistNotFoundException : BaseException(EnrollmentErrorCode.WAITLIST_NOT_FOUND)
