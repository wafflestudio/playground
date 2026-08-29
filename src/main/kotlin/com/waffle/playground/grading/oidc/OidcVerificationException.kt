package com.waffle.playground.grading.oidc

/** 서명은 유효하지만 우리 정책을 만족하지 않는 토큰 */
class OidcVerificationException(message: String) : RuntimeException(message)
