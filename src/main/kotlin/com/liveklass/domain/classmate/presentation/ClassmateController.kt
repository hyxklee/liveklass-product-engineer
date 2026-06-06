package com.liveklass.domain.classmate.presentation

import com.liveklass.domain.classmate.application.dto.request.ClassmateCreateRequest
import com.liveklass.domain.classmate.application.dto.response.ClassmateResponse
import com.liveklass.domain.classmate.application.usecase.command.CreateClassmateUseCase
import com.liveklass.global.common.response.CommonResponse
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/classmates")
class ClassmateController(
    private val createClassmateUseCase: CreateClassmateUseCase,
) {
    @PostMapping
    fun create(
        @RequestBody @Valid request: ClassmateCreateRequest,
    ): ResponseEntity<CommonResponse<ClassmateResponse>> {
        val response = createClassmateUseCase.execute(request)

        return ResponseEntity
            .status(ClassmateResponseCode.CLASSMATE_CREATED.status)
            .body(CommonResponse.success(ClassmateResponseCode.CLASSMATE_CREATED, response))
    }
}
