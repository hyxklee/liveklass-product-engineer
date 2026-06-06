package com.liveklass.domain.enrollment.application.usecase.command

import com.liveklass.domain.enrollment.application.exception.EnrollmentAccessDeniedException
import com.liveklass.domain.enrollment.domain.entity.Enrollment

internal fun Enrollment.validateOwnerOrThrow(classmateId: Long) {
    try {
        validateOwner(classmateId)
    } catch (exception: IllegalArgumentException) {
        throw EnrollmentAccessDeniedException()
    }
}
