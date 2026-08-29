package com.waffle.playground.grading.api

import com.waffle.playground.grading.oidc.OidcVerificationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GradeExceptionHandler {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 서명은 유효하지만 정책 위반. 401 이 아니라 403 이어야 한다 —
     * 토큰을 다시 발급받아도 결과가 같기 때문이다.
     */
    @ExceptionHandler(OidcVerificationException::class)
    fun handleVerification(e: OidcVerificationException): ResponseEntity<ErrorResponse> {
        log.warn("OIDC 정책 위반: {}", e.message)
        return ResponseEntity
            .status(HttpStatus.FORBIDDEN)
            .body(ErrorResponse(error = "OIDC_VERIFICATION_FAILED", message = e.message ?: "검증 실패"))
    }
}
