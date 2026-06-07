package com.liveklass.domain.enrollment.presentation

import com.liveklass.domain.enrollment.application.dto.response.WaitlistResponse
import com.liveklass.domain.enrollment.application.usecase.command.CancelWaitlistUseCase
import com.liveklass.domain.enrollment.application.usecase.query.GetWaitlistQueryService
import com.liveklass.global.common.response.CommonResponse
import com.liveklass.global.common.response.PageResponse
import jakarta.validation.constraints.Positive
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@Validated
@RequestMapping("/waitlists")
class WaitlistController(
    private val cancelWaitlistUseCase: CancelWaitlistUseCase,
    private val getWaitlistQueryService: GetWaitlistQueryService,
) {
    @GetMapping
    fun getMyWaitlists(
        @RequestParam @Positive classmateId: Long,
        @PageableDefault(size = 20, sort = ["id"], direction = Sort.Direction.DESC) pageable: Pageable,
    ): ResponseEntity<CommonResponse<PageResponse<WaitlistResponse>>> {
        val response = getWaitlistQueryService.getMyWaitlists(classmateId, pageable)
        return ResponseEntity
            .status(EnrollmentResponseCode.WAITLIST_LIST_FETCHED.status)
            .body(CommonResponse.success(EnrollmentResponseCode.WAITLIST_LIST_FETCHED, response))
    }

    @DeleteMapping("/{waitlistId}")
    fun cancel(
        @PathVariable @Positive waitlistId: Long,
        @RequestParam @Positive classmateId: Long,
    ): ResponseEntity<CommonResponse<Void?>> {
        cancelWaitlistUseCase.execute(waitlistId, classmateId)
        return ResponseEntity
            .status(EnrollmentResponseCode.WAITLIST_CANCELLED.status)
            .body(CommonResponse.success(EnrollmentResponseCode.WAITLIST_CANCELLED))
    }
}
