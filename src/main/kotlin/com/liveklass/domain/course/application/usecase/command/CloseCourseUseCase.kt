package com.liveklass.domain.course.application.usecase.command

import com.liveklass.domain.course.application.dto.response.CourseStatusResponse
import com.liveklass.domain.course.application.exception.CourseNotFoundException
import com.liveklass.domain.course.domain.repository.CourseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CloseCourseUseCase(
    private val courseRepository: CourseRepository,
) {
    @Transactional
    fun execute(
        courseId: Long,
        creatorId: Long,
    ): CourseStatusResponse {
        val course =
            courseRepository.findById(courseId).orElseThrow {
                CourseNotFoundException()
            }

        course.validateOwnerOrThrow(creatorId)

        course.close()

        return CourseStatusResponse(
            courseId = course.id,
            status = course.status,
        )
    }
}
