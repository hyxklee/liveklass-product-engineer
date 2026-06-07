package com.liveklass.domain.course.presentation

import com.liveklass.domain.course.application.dto.request.CourseCreateRequest
import com.liveklass.domain.course.application.dto.response.CourseCreateResponse
import com.liveklass.domain.course.application.dto.response.CourseDetailResponse
import com.liveklass.domain.course.application.dto.response.CourseEnrollmentResponse
import com.liveklass.domain.course.application.dto.response.CourseStatusResponse
import com.liveklass.domain.course.application.dto.response.CourseSummaryResponse
import com.liveklass.domain.course.application.dto.response.CourseWaitlistResponse
import com.liveklass.domain.course.application.usecase.command.CloseCourseUseCase
import com.liveklass.domain.course.application.usecase.command.CreateCourseUseCase
import com.liveklass.domain.course.application.usecase.command.OpenCourseUseCase
import com.liveklass.domain.course.application.usecase.query.GetCourseQueryService
import com.liveklass.domain.course.domain.enums.CourseStatus
import com.liveklass.domain.enrollment.domain.enums.EnrollmentStatus
import com.liveklass.global.common.response.CommonResponse
import com.liveklass.global.common.response.PageResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Positive
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@Validated
@RequestMapping("/courses")
class CourseController(
    private val createCourseUseCase: CreateCourseUseCase,
    private val openCourseUseCase: OpenCourseUseCase,
    private val closeCourseUseCase: CloseCourseUseCase,
    private val getCourseQueryService: GetCourseQueryService,
) {
    @PostMapping
    fun create(
        @RequestParam @Positive creatorId: Long,
        @RequestBody @Valid request: CourseCreateRequest,
    ): ResponseEntity<CommonResponse<CourseCreateResponse>> {
        val response = createCourseUseCase.execute(creatorId, request)

        return ResponseEntity
            .status(CourseResponseCode.COURSE_CREATED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_CREATED, response))
    }

    @GetMapping
    fun getCourses(
        @RequestParam(required = false) status: CourseStatus?,
        @PageableDefault(size = 20, sort = ["id"], direction = Sort.Direction.DESC) pageable: Pageable,
    ): ResponseEntity<CommonResponse<PageResponse<CourseSummaryResponse>>> {
        val response = getCourseQueryService.getCourses(status, pageable)

        return ResponseEntity
            .status(CourseResponseCode.COURSE_LIST_FETCHED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_LIST_FETCHED, response))
    }

    @GetMapping("/{courseId}")
    fun getDetail(
        @PathVariable @Positive courseId: Long,
    ): ResponseEntity<CommonResponse<CourseDetailResponse>> {
        val response = getCourseQueryService.getDetail(courseId)

        return ResponseEntity
            .status(CourseResponseCode.COURSE_FETCHED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_FETCHED, response))
    }

    @PatchMapping("/{courseId}/open")
    fun open(
        @PathVariable @Positive courseId: Long,
        @RequestParam @Positive creatorId: Long,
    ): ResponseEntity<CommonResponse<CourseStatusResponse>> {
        val response = openCourseUseCase.execute(courseId, creatorId)

        return ResponseEntity
            .status(CourseResponseCode.COURSE_OPENED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_OPENED, response))
    }

    @PatchMapping("/{courseId}/close")
    fun close(
        @PathVariable @Positive courseId: Long,
        @RequestParam @Positive creatorId: Long,
    ): ResponseEntity<CommonResponse<CourseStatusResponse>> {
        val response = closeCourseUseCase.execute(courseId, creatorId)

        return ResponseEntity
            .status(CourseResponseCode.COURSE_CLOSED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_CLOSED, response))
    }

    @GetMapping("/{courseId}/enrollments")
    fun getCourseEnrollments(
        @PathVariable @Positive courseId: Long,
        @RequestParam @Positive creatorId: Long,
        @RequestParam(required = false) status: EnrollmentStatus?,
        @PageableDefault(size = 20, sort = ["id"], direction = Sort.Direction.DESC) pageable: Pageable,
    ): ResponseEntity<CommonResponse<PageResponse<CourseEnrollmentResponse>>> {
        val response =
            getCourseQueryService.getCourseEnrollments(
                courseId = courseId,
                creatorId = creatorId,
                status = status,
                pageable = pageable,
            )

        return ResponseEntity
            .status(CourseResponseCode.COURSE_ENROLLMENTS_FETCHED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_ENROLLMENTS_FETCHED, response))
    }

    @GetMapping("/{courseId}/waitlists")
    fun getCourseWaitlists(
        @PathVariable @Positive courseId: Long,
        @RequestParam @Positive creatorId: Long,
        @PageableDefault(size = 20, sort = ["position"], direction = Sort.Direction.ASC) pageable: Pageable,
    ): ResponseEntity<CommonResponse<PageResponse<CourseWaitlistResponse>>> {
        val response =
            getCourseQueryService.getCourseWaitlists(
                courseId = courseId,
                creatorId = creatorId,
                pageable = pageable,
            )

        return ResponseEntity
            .status(CourseResponseCode.COURSE_WAITLISTS_FETCHED.status)
            .body(CommonResponse.success(CourseResponseCode.COURSE_WAITLISTS_FETCHED, response))
    }
}
