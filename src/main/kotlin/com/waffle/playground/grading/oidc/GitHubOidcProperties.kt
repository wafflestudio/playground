package com.waffle.playground.grading.oidc

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * GitHub Actions OIDC 토큰 검증 설정.
 *
 * 모든 리스트/문자열 검사는 "비어 있으면 검사 안 함"이다.
 * 개발 중에는 비워두고, 실제 채점 전에 채워서 접근을 좁힌다.
 */
@ConfigurationProperties(prefix = "grader.oidc")
data class GitHubOidcProperties(
    val issuer: String = "https://token.actions.githubusercontent.com",
    val jwkSetUri: String = "https://token.actions.githubusercontent.com/.well-known/jwks",
    /** 워크플로우가 core.getIDToken(audience) 로 요청해야 하는 값 */
    val audience: String = "grader.wafflestudio",
    /**
     * 채점을 허용할 레포 소유자(GitHub username/org) 목록.
     * 세미나 인원의 GitHub 계정을 넣는다. 비어있으면 검사 안 함.
     * GitHub username 은 대소문자를 구분하지 않으므로 비교 시 소문자로 정규화한다.
     */
    val allowedOwners: List<String> = emptyList(),
    /** "owner/repo/.github/workflows/file.yml" 형태. 비어있으면 검사 안 함 */
    val allowedWorkflowRefs: List<String> = emptyList(),
    /** 예: "refs/heads/main". 비어있으면 검사 안 함 */
    val requiredRef: String? = null,
)
