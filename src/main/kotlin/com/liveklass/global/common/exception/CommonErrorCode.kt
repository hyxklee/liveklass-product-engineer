package com.liveklass.global.common.exception

import org.springframework.http.HttpStatus

enum class CommonErrorCode(
    override val code: Int,
    override val status: HttpStatus,
    override val message: String,
) : ErrorCodeInterface {
    BAD_REQUEST(20000, HttpStatus.BAD_REQUEST, "잘못된 요청"),
    FORBIDDEN(20001, HttpStatus.FORBIDDEN, "권한 없음"),
    NOT_FOUND(20002, HttpStatus.NOT_FOUND, "리소스 없음"),
    INTERNAL_SERVER_ERROR(50000, HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류"),
    LOCK_TIMEOUT(50001, HttpStatus.SERVICE_UNAVAILABLE, "잠시 후 다시 시도"),
}
