package com.waffle.playground.grading.oidc

import java.time.Instant
import org.springframework.security.oauth2.jwt.Jwt

/**
 * GitHub Actions 가 서명해서 발급한 클레임.
 * 러너가 아니라 GitHub 이 만든 값이므로 학생이 위조할 수 없다.
 */
data class GitHubOidcClaims(
    /** "owner/repo" */
    val repository: String,
    val repositoryOwner: String,
    val repositoryId: String,
    val actor: String,
    /** "refs/heads/main" */
    val ref: String,
    /** 채점 대상 커밋. main 을 다시 조회하지 말고 반드시 이 값을 쓴다 */
    val sha: String,
    val runId: String,
    val runAttempt: String,
    val eventName: String,
    /** 학생이 작성한 워크플로우 파일 */
    val workflowRef: String,
    /** 실제로 실행된 잡의 워크플로우. reusable workflow 를 쓰면 우리 경로가 찍힌다 */
    val jobWorkflowRef: String,
    val jti: String?,
    val expiresAt: Instant?,
) {
    companion object {
        fun from(jwt: Jwt): GitHubOidcClaims = GitHubOidcClaims(
            repository = jwt.requiredClaim("repository"),
            repositoryOwner = jwt.requiredClaim("repository_owner"),
            repositoryId = jwt.requiredClaim("repository_id"),
            actor = jwt.requiredClaim("actor"),
            ref = jwt.requiredClaim("ref"),
            sha = jwt.requiredClaim("sha"),
            runId = jwt.requiredClaim("run_id"),
            runAttempt = jwt.requiredClaim("run_attempt"),
            eventName = jwt.requiredClaim("event_name"),
            workflowRef = jwt.requiredClaim("workflow_ref"),
            jobWorkflowRef = jwt.requiredClaim("job_workflow_ref"),
            jti = jwt.getClaimAsString("jti"),
            expiresAt = jwt.expiresAt,
        )

        private fun Jwt.requiredClaim(name: String): String =
            getClaimAsString(name)
                ?: throw OidcVerificationException("필수 클레임이 없습니다: $name")
    }
}
