package com.liveklass.domain.enrollment.presentation

import com.liveklass.domain.enrollment.application.dto.request.EnrollmentCreateRequest
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentCreateResult
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentResponse
import com.liveklass.domain.enrollment.application.dto.response.EnrollmentStatusResponse
import com.liveklass.domain.enrollment.application.usecase.command.CancelEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.ConfirmEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.command.CreateEnrollmentUseCase
import com.liveklass.domain.enrollment.application.usecase.query.GetEnrollmentQueryService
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
@RequestMapping("/enrollments")
class EnrollmentController(
    private val createEnrollmentUseCase: CreateEnrollmentUseCase,
    private val confirmEnrollmentUseCase: ConfirmEnrollmentUseCase,
    private val cancelEnrollmentUseCase: CancelEnrollmentUseCase,
    private val getEnrollmentQueryService: GetEnrollmentQueryService,
) {
    @PostMapping
    fun create(
        @RequestParam @Positive classmateId: Long,
        @RequestBody @Valid request: EnrollmentCreateRequest,
    ): ResponseEntity<CommonResponse<*>> =
        when (val result = createEnrollmentUseCase.execute(classmateId, request)) {
            is EnrollmentCreateResult.Enrolled -> {
                ResponseEntity
                    .status(EnrollmentResponseCode.ENROLLMENT_CREATED.status)
                    .body(CommonResponse.success(EnrollmentResponseCode.ENROLLMENT_CREATED, result.response))
            }

            is EnrollmentCreateResult.Waitlisted -> {
                ResponseEntity
                    .status(EnrollmentResponseCode.WAITLIST_REGISTERED.status)
                    .body(CommonResponse.success(EnrollmentResponseCode.WAITLIST_REGISTERED, result.response))
            }
        }

    @PatchMapping("/{enrollmentId}/confirm")
    fun confirm(
        @PathVariable @Positive enrollmentId: Long,
        @RequestParam @Positive classmateId: Long,
    ): ResponseEntity<CommonResponse<EnrollmentStatusResponse>> {
        val response = confirmEnrollmentUseCase.execute(enrollmentId, classmateId)

        return ResponseEntity
            .status(EnrollmentResponseCode.ENROLLMENT_CONFIRMED.status)
            .body(CommonResponse.success(EnrollmentResponseCode.ENROLLMENT_CONFIRMED, response))
    }

    @PatchMapping("/{enrollmentId}/cancel")
    fun cancel(
        @PathVariable @Positive enrollmentId: Long,
        @RequestParam @Positive classmateId: Long,
    ): ResponseEntity<CommonResponse<EnrollmentStatusResponse>> {
        val response = cancelEnrollmentUseCase.execute(enrollmentId, classmateId)

        return ResponseEntity
            .status(EnrollmentResponseCode.ENROLLMENT_CANCELLED.status)
            .body(CommonResponse.success(EnrollmentResponseCode.ENROLLMENT_CANCELLED, response))
    }

    @GetMapping
    fun getMyEnrollments(
        @RequestParam @Positive classmateId: Long,
        @PageableDefault(size = 20, sort = ["id"], direction = Sort.Direction.DESC) pageable: Pageable,
    ): ResponseEntity<CommonResponse<PageResponse<EnrollmentResponse>>> {
        val response = getEnrollmentQueryService.getMyEnrollments(classmateId, pageable)

        return ResponseEntity
            .status(EnrollmentResponseCode.ENROLLMENT_LIST_FETCHED.status)
            .body(CommonResponse.success(EnrollmentResponseCode.ENROLLMENT_LIST_FETCHED, response))
    }
}
