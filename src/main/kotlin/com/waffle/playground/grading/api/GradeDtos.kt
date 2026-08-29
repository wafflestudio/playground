package com.waffle.playground.grading.api

import com.waffle.playground.grading.oidc.GitHubOidcClaims

data class GradeRequest(
    val assignment: String,
)

/**
 * 지금은 검증된 클레임을 그대로 돌려준다. 워크플로우에서 무엇이 넘어오는지
 * 눈으로 확인하기 위한 것이고, 큐가 붙으면 submissionId/status 만 남긴다.
 */
data class GradeAcceptedResponse(
    val status: String,
    val assignment: String,
    val claims: GitHubOidcClaims,
)

data class ErrorResponse(
    val error: String,
    val message: String,
)
