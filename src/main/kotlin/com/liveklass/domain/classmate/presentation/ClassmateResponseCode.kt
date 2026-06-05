package com.liveklass.domain.classmate.presentation

import com.liveklass.global.common.response.ResponseCodeInterface
import org.springframework.http.HttpStatus

enum class ClassmateResponseCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ResponseCodeInterface {
    CLASSMATE_CREATED(10300, HttpStatus.CREATED, "클래스메이트가 등록되었습니다."),
}
