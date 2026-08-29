package com.waffle.playground.grading.oidc

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * GitHub Actions OIDC 토큰 검증 설정.
 *
 * allowedWorkflowRefs 와 requiredRef 는 비워두면 해당 검사를 건너뛴다.
 * 우리 reusable workflow 가 준비되기 전까지는 비워둔 채로 개발하고,
 * 준비되면 값을 채워서 우회 경로를 막는다.
 */
@ConfigurationProperties(prefix = "grader.oidc")
data class GitHubOidcProperties(
    val issuer: String = "https://token.actions.githubusercontent.com",
    val jwkSetUri: String = "https://token.actions.githubusercontent.com/.well-known/jwks",
    /** 워크플로우가 core.getIDToken(audience) 로 요청해야 하는 값 */
    val audience: String = "grader.wafflestudio",
    /** "owner/repo/.github/workflows/file.yml" 형태. 비어있으면 검사 안 함 */
    val allowedWorkflowRefs: List<String> = emptyList(),
    /** 예: "refs/heads/main". 비어있으면 검사 안 함 */
    val requiredRef: String? = null,
)
