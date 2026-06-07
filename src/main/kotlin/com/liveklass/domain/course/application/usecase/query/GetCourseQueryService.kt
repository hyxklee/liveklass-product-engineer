package com.liveklass.domain.course.application.usecase.query

import com.liveklass.domain.classmate.domain.repository.ClassmateReader
import com.liveklass.domain.course.application.dto.response.CourseDetailResponse
import com.liveklass.domain.course.application.dto.response.CourseEnrollmentResponse
import com.liveklass.domain.course.application.dto.response.CourseSummaryResponse
import com.liveklass.domain.course.application.exception.CourseAccessDeniedException
import com.liveklass.domain.course.application.exception.CourseNotFoundException
import com.liveklass.domain.course.application.usecase.command.validateOwnerOrThrow
import com.liveklass.domain.course.domain.entity.Course
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.course.domain.repository.CourseRepository
import com.liveklass.domain.enrollment.domain.entity.Enrollment
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.domain.enrollment.domain.repository.EnrollmentReader
import com.liveklass.global.common.response.PageResponse
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetCourseQueryService(
    private val courseRepository: CourseRepository,
    private val classmateReader: ClassmateReader,
    private val enrollmentReader: EnrollmentReader,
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

    fun getCourseEnrollments(
        courseId: Long,
        creatorId: Long,
        status: EnrollmentStatus?,
        pageable: Pageable,
    ): PageResponse<CourseEnrollmentResponse> {
        val course =
            courseRepository.findById(courseId).orElseThrow {
                CourseNotFoundException()
            }

        course.validateOwnerOrThrow(creatorId)

        val enrollments =
            if (status != null) {
                enrollmentReader.findAllByCourseIdAndStatus(courseId, status, pageable)
            } else {
                enrollmentReader.findAllByCourseId(courseId, pageable)
            }

        val classmateIds = enrollments.content.map { it.classmateId }.distinct()
        val classmateNameById =
            if (classmateIds.isEmpty()) {
                emptyMap()
            } else {
                classmateReader
                    .findAllById(classmateIds)
                    .associate { it.id to it.name }
            }

        return PageResponse.from(enrollments) {
            it.toCourseEnrollmentResponse(classmateNameById)
        }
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

    private fun Enrollment.toCourseEnrollmentResponse(classmateNameById: Map<Long, String>): CourseEnrollmentResponse =
        CourseEnrollmentResponse(
            enrollmentId = id,
            courseId = courseId,
            classmateId = classmateId,
            classmateName = classmateNameById.getValue(classmateId),
            enrollmentStatus = status,
        )
}
