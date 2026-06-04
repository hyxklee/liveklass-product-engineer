package com.liveklass.global.common.exception

abstract class BaseException(
    val errorCode: ErrorCodeInterface,
    message: String? = null,
) : RuntimeException(message ?: errorCode.message) {
    val statusCode: Int get() = errorCode.status.value()
}
