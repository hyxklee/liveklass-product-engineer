package com.liveklass.domain.enrollment.application.exception

import com.liveklass.global.common.exception.BaseException

class WaitlistAccessDeniedException : BaseException(EnrollmentErrorCode.WAITLIST_ACCESS_DENIED)
