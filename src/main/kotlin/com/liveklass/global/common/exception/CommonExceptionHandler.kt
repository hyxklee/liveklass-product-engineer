package com.liveklass.global.common.exception

import com.liveklass.global.common.response.CommonResponse
import jakarta.validation.ConstraintViolationException
import org.springframework.dao.CannotAcquireLockException
import org.springframework.dao.PessimisticLockingFailureException
import org.springframework.http.ResponseEntity
import org.springframework.validation.BindException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class CommonExceptionHandler {
    /**
     * BaseException 및 상속 관계에 존재하는 예외 처리
     */
    @ExceptionHandler(BaseException::class)
    fun handleBaseException(exception: BaseException): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(exception.statusCode)
            .body(CommonResponse.error(exception.errorCode, exception.message ?: exception.errorCode.message))

    /**
     * 요청 파라미터/바디 검증 실패 예외 처리
     */
    @ExceptionHandler(
        MethodArgumentNotValidException::class,
        BindException::class,
        ConstraintViolationException::class,
        MissingServletRequestParameterException::class,
        MethodArgumentTypeMismatchException::class,
    )
    fun handleBadRequest(exception: Exception): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(CommonErrorCode.BAD_REQUEST.status)
            .body(CommonResponse.error(CommonErrorCode.BAD_REQUEST, exception.resolveBadRequestMessage()))

    /**
     * 도메인 검증 실패 예외 처리
     */
    @ExceptionHandler(
        IllegalArgumentException::class,
        IllegalStateException::class,
    )
    fun handleDomainValidationException(exception: RuntimeException): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(CommonErrorCode.BAD_REQUEST.status)
            .body(
                CommonResponse.error(
                    CommonErrorCode.BAD_REQUEST,
                    exception.message ?: CommonErrorCode.BAD_REQUEST.message,
                ),
            )

    /**
     * 존재하지 않는 리소스/지원하지 않는 HTTP 메서드 예외 처리
     */
    @ExceptionHandler(
        NoResourceFoundException::class,
        HttpRequestMethodNotSupportedException::class,
    )
    fun handleNotFound(): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(CommonErrorCode.NOT_FOUND.status)
            .body(CommonResponse.error(CommonErrorCode.NOT_FOUND))

    /**
     * 락 획득 실패(타임아웃/경합) fallback 처리
     */
    @ExceptionHandler(
        PessimisticLockingFailureException::class,
        CannotAcquireLockException::class,
    )
    fun handleLockFailure(): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(CommonErrorCode.LOCK_TIMEOUT.status)
            .body(CommonResponse.error(CommonErrorCode.LOCK_TIMEOUT))

    /**
     * 처리되지 않은 모든 예외 처리
     */
    @ExceptionHandler(Exception::class)
    fun handleUnexpectedException(exception: Exception): ResponseEntity<CommonResponse<Void?>> =
        ResponseEntity
            .status(CommonErrorCode.INTERNAL_SERVER_ERROR.status)
            .body(CommonResponse.error(CommonErrorCode.INTERNAL_SERVER_ERROR))

    private fun Exception.resolveBadRequestMessage(): String =
        when (this) {
            is MethodArgumentNotValidException -> bindingResult.fieldErrors.firstOrNull()?.defaultMessage
            is BindException -> bindingResult.fieldErrors.firstOrNull()?.defaultMessage
            is ConstraintViolationException -> constraintViolations.firstOrNull()?.message
            else -> null
        } ?: CommonErrorCode.BAD_REQUEST.message
}
