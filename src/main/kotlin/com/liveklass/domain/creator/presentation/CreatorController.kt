package com.liveklass.domain.creator.presentation

import com.liveklass.domain.creator.application.dto.request.CreatorCreateRequest
import com.liveklass.domain.creator.application.dto.response.CreatorResponse
import com.liveklass.domain.creator.application.usecase.command.CreateCreatorUseCase
import com.liveklass.global.common.response.CommonResponse
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/creators")
class CreatorController(
    private val createCreatorUseCase: CreateCreatorUseCase,
) {
    @PostMapping
    fun create(
        @RequestBody @Valid request: CreatorCreateRequest,
    ): ResponseEntity<CommonResponse<CreatorResponse>> {
        val response = createCreatorUseCase.execute(request)

        return ResponseEntity
            .status(CreatorResponseCode.CREATOR_CREATED.status)
            .body(CommonResponse.success(CreatorResponseCode.CREATOR_CREATED, response))
    }
}
