package com.liveklass.domain.course.application.usecase.query

import com.liveklass.domain.course.application.dto.response.CourseDetailResponse
import com.liveklass.domain.course.application.dto.response.CourseSummaryResponse
import com.liveklass.domain.course.application.exception.CourseNotFoundException
import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.global.common.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetCourseQueryService(
    private val courseRepository: CourseRepository,
) {
    fun getDetail(courseId: Long): CourseDetailResponse {
        val course =
            courseRepository.findById(courseId).orElseThrow {
                CourseNotFoundException()
            }

        return course.toDetailResponse()
    }

    fun getCourses(
        status: CourseStatus?,
        pageable: Pageable,
    ): PageResponse<CourseSummaryResponse> {
        val courses =
            if (status != null) {
                courseRepository.findAllByStatus(status, pageable)
            } else {
                courseRepository.findAll(pageable)
            }

        return PageResponse.from(courses) { it.toResponse() }
    }

    private fun Course.toDetailResponse(): CourseDetailResponse =
        CourseDetailResponse(
            courseId = id,
            creatorId = creatorId,
            title = title,
            description = description,
            price = price,
            capacity = capacity,
            enrolledCount = enrolledCount,
            status = status,
            startAt = startAt,
            endAt = endAt,
        )

    private fun Course.toResponse(): CourseSummaryResponse =
        CourseSummaryResponse(
            courseId = id,
            creatorId = creatorId,
            title = title,
            price = price,
            capacity = capacity,
            status = status,
            startAt = startAt,
            endAt = endAt,
        )
}
