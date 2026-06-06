package com.liveklass.domain.course.application.usecase.command

import com.liveklass.domain.course.application.dto.request.CourseCreateRequest
import com.liveklass.domain.course.application.dto.response.CourseCreateResponse
import com.liveklass.domain.course.application.exception.CourseCreatorNotFoundException
import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.creator.domain.repository.CreatorReader
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CreateCourseUseCase(
    private val courseRepository: CourseRepository,
    private val creatorReader: CreatorReader,
) {
    /**
     * 강의 생성
     */
    @Transactional
    fun execute(
        creatorId: Long,
        request: CourseCreateRequest,
    ): CourseCreateResponse {
        if (!creatorReader.existsById(creatorId)) {
            throw CourseCreatorNotFoundException()
        }

        val course =
            Course.create(
                title = request.title,
                description = request.description,
                price = request.price,
                creatorId = creatorId,
                capacity = request.capacity,
                startAt = request.startAt,
                endAt = request.endAt,
            )

        val savedCourse = courseRepository.save(course)

        return CourseCreateResponse(courseId = savedCourse.id)
    }
}
