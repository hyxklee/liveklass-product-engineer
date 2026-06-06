package com.liveklass.domain.creator.presentation

import com.liveklass.global.common.response.ResponseCodeInterface
import org.springframework.http.HttpStatus

enum class CreatorResponseCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ResponseCodeInterface {
    CREATOR_CREATED(10400, HttpStatus.CREATED, "크리에이터가 등록되었습니다."),
}
