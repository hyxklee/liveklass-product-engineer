package com.liveklass.domain.classmate.presentation

import com.liveklass.domain.classmate.application.dto.request.ClassmateCreateRequest
import com.liveklass.domain.classmate.application.dto.response.ClassmateResponse
import com.liveklass.domain.classmate.application.usecase.command.CreateClassmateUseCase
import com.liveklass.global.common.response.CommonResponse
import jakarta.validation.Valid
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
    fun save(
        @RequestBody @Valid request: ClassmateCreateRequest,
    ): CommonResponse<ClassmateResponse> =
        CommonResponse.success(ClassmateResponseCode.CLASSMATE_CREATED, createClassmateUseCase.execute(request))
}
