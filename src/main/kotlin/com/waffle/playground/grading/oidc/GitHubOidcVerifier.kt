package com.waffle.playground.grading.oidc

import org.slf4j.LoggerFactory
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.stereotype.Component

/**
 * 서명/발급자/audience/만료는 JwtDecoder 가 이미 검증한 뒤다.
 * 여기서는 "이 토큰이 우리가 허용한 경로로 발급됐는가"만 본다.
 */
@Component
class GitHubOidcVerifier(
    private val properties: GitHubOidcProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun verify(jwt: Jwt): GitHubOidcClaims {
        val claims = GitHubOidcClaims.from(jwt)

        verifyOwner(claims)
        verifyWorkflow(claims)
        verifyRef(claims)

        return claims
    }

    /**
     * 채점 요청을 보낼 수 있는 사람(레포 소유자)을 화이트리스트로 제한한다.
     * repository_owner 는 GitHub 이 서명한 값이라 위조할 수 없다.
     * 세미나 인원이 fork 한 레포는 owner 가 각자의 계정이 되므로,
     * 그 계정들만 등록하면 등록되지 않은 사람의 요청은 거부된다.
     */
    private fun verifyOwner(claims: GitHubOidcClaims) {
        if (properties.allowedOwners.isEmpty()) {
            log.warn(
                "grader.oidc.allowed-owners 가 비어 있어 소유자 검사를 건너뜁니다. " +
                    "실제 채점 전에 세미나 인원 계정을 등록하세요. (요청 소유자: {})",
                claims.repositoryOwner,
            )
            return
        }
        val allowed = properties.allowedOwners.map { it.lowercase() }.toSet()
        if (claims.repositoryOwner.lowercase() !in allowed) {
            throw OidcVerificationException("채점이 허용되지 않은 소유자입니다: ${claims.repositoryOwner}")
        }
    }

    /**
     * job_workflow_ref 는 "owner/repo/.github/workflows/file.yml@ref" 형태다.
     * 우리 org 의 reusable workflow 를 호출했을 때만 우리 경로가 찍히고,
     * 이 값은 GitHub 이 서명했으므로 학생이 조작할 수 없다.
     */
    private fun verifyWorkflow(claims: GitHubOidcClaims) {
        if (properties.allowedWorkflowRefs.isEmpty()) {
            log.warn(
                "grader.oidc.allowed-workflow-refs 가 비어 있어 워크플로우 검사를 건너뜁니다. " +
                    "실제 채점 전에 반드시 설정하세요. (요청 워크플로우: {})",
                claims.jobWorkflowRef,
            )
            return
        }
        val workflowPath = claims.jobWorkflowRef.substringBefore('@')
        if (workflowPath !in properties.allowedWorkflowRefs) {
            throw OidcVerificationException("허용되지 않은 워크플로우입니다: $workflowPath")
        }
    }

    private fun verifyRef(claims: GitHubOidcClaims) {
        // 환경변수 기본값(${VAR:})은 null 이 아니라 빈 문자열로 들어온다.
        // 빈 값은 "검사 안 함"으로 취급해야 한다.
        val required = properties.requiredRef
        if (required.isNullOrBlank()) return
        if (claims.ref != required) {
            throw OidcVerificationException("$required 에서만 채점할 수 있습니다 (요청: ${claims.ref})")
        }
    }
}
