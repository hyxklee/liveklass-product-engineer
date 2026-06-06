package com.liveklass.domain.course.application.usecase.command

import com.liveklass.domain.course.application.exception.CourseAccessDeniedException
import com.liveklass.domain.course.domain.entity.Course

internal fun Course.validateOwnerOrThrow(creatorId: Long) {
    try {
        validateOwner(creatorId)
    } catch (exception: IllegalArgumentException) {
        throw CourseAccessDeniedException()
    }
}
