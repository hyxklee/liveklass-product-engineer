package com.liveklass.global.common.response

import com.liveklass.global.common.exception.ErrorCodeInterface

data class CommonResponse<T>(
    val code: Int,
    val message: String,
    val data: T?,
) {
    companion object {
        private const val DEFAULT_SUCCESS_CODE = 10000
        private const val DEFAULT_SUCCESS_MESSAGE = "성공"

        fun <T> success(data: T): CommonResponse<T> =
            CommonResponse(
                code = DEFAULT_SUCCESS_CODE,
                message = DEFAULT_SUCCESS_MESSAGE,
                data = data,
            )

        fun success(): CommonResponse<Void?> =
            CommonResponse(
                code = DEFAULT_SUCCESS_CODE,
                message = DEFAULT_SUCCESS_MESSAGE,
                data = null,
            )

        fun <T> success(
            responseCode: ResponseCodeInterface,
            data: T,
        ): CommonResponse<T> =
            CommonResponse(
                code = responseCode.code,
                message = responseCode.message,
                data = data,
            )

        fun success(responseCode: ResponseCodeInterface): CommonResponse<Void?> =
            CommonResponse(
                code = responseCode.code,
                message = responseCode.message,
                data = null,
            )

        fun error(errorCode: ErrorCodeInterface): CommonResponse<Void?> =
            CommonResponse(
                code = errorCode.code,
                message = errorCode.message,
                data = null,
            )

        fun error(
            errorCode: ErrorCodeInterface,
            message: String,
        ): CommonResponse<Void?> =
            CommonResponse(
                code = errorCode.code,
                message = message,
                data = null,
            )
    }
}
