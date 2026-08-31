package com.waffle.playground.grading.oidc

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Test
import org.springframework.security.oauth2.jwt.Jwt

/**
 * 서명 검증은 NimbusJwtDecoder 책임이므로 여기서는 다루지 않는다.
 * 이 테스트는 "서명이 유효한 토큰이 들어왔을 때 우리 정책이 맞게 도는가"만 본다.
 */
class GitHubOidcVerifierTest {

    private val ourWorkflow = "wafflestudio/grader-workflows/.github/workflows/grade.yml"

    private fun jwt(
        jobWorkflowRef: String = "$ourWorkflow@refs/tags/v1",
        ref: String = "refs/heads/main",
    ): Jwt = Jwt.withTokenValue("token")
        .header("alg", "RS256")
        .claim("repository", "student/algo-hw")
        .claim("repository_owner", "student")
        .claim("repository_id", "123456")
        .claim("actor", "student")
        .claim("ref", ref)
        .claim("sha", "a1b2c3d4e5f60718293a4b5c6d7e8f9012345678")
        .claim("run_id", "987654321")
        .claim("run_attempt", "1")
        .claim("event_name", "push")
        .claim("workflow_ref", "student/algo-hw/.github/workflows/grade.yml@refs/heads/main")
        .claim("job_workflow_ref", jobWorkflowRef)
        .claim("jti", "8f14e45f-ceea-467a-9575-9a3f0e4b1c2d")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(300))
        .build()

    private fun verifier(
        allowed: List<String> = listOf(ourWorkflow),
        requiredRef: String? = "refs/heads/main",
        allowedOwners: List<String> = listOf("student"),
    ) = GitHubOidcVerifier(
        GitHubOidcProperties(
            allowedOwners = allowedOwners,
            allowedWorkflowRefs = allowed,
            requiredRef = requiredRef,
        ),
    )

    @Test
    fun `클레임을 매핑한다`() {
        val claims = verifier().verify(jwt())

        assertEquals("student/algo-hw", claims.repository)
        assertEquals("a1b2c3d4e5f60718293a4b5c6d7e8f9012345678", claims.sha)
        assertEquals("student", claims.actor)
        assertEquals("987654321", claims.runId)
    }

    @Test
    fun `우리 워크플로우가 아니면 거부한다`() {
        val attacker = "attacker/evil/.github/workflows/bypass.yml@refs/heads/main"

        val e = assertFailsWith<OidcVerificationException> {
            verifier().verify(jwt(jobWorkflowRef = attacker))
        }
        assertEquals(true, e.message!!.contains("허용되지 않은 워크플로우"))
    }

    @Test
    fun `main 이 아닌 브랜치는 거부한다`() {
        assertFailsWith<OidcVerificationException> {
            verifier().verify(jwt(ref = "refs/heads/cheat"))
        }
    }

    @Test
    fun `설정이 비어있으면 워크플로우 검사를 건너뛴다`() {
        val claims = verifier(allowed = emptyList(), requiredRef = null)
            .verify(jwt(jobWorkflowRef = "anyone/anything/.github/workflows/x.yml@main"))

        assertEquals("student/algo-hw", claims.repository)
    }

    @Test
    fun `requiredRef 가 빈 문자열이면 검사를 건너뛴다`() {
        // 환경변수 기본값 ${VAR:} 은 null 이 아니라 "" 로 주입된다
        val claims = verifier(requiredRef = "").verify(jwt(ref = "refs/heads/main"))
        assertEquals("refs/heads/main", claims.ref)
    }

    @Test
    fun `허용된 소유자면 통과한다`() {
        val claims = verifier(allowedOwners = listOf("student")).verify(jwt())
        assertEquals("student", claims.repositoryOwner)
    }

    @Test
    fun `허용되지 않은 소유자는 거부한다`() {
        assertFailsWith<OidcVerificationException> {
            verifier(allowedOwners = listOf("someone-else")).verify(jwt())
        }
    }

    @Test
    fun `소유자 비교는 대소문자를 무시한다`() {
        // GitHub username 은 대소문자를 구분하지 않는다
        val claims = verifier(allowedOwners = listOf("STUDENT")).verify(jwt())
        assertEquals("student", claims.repositoryOwner)
    }

    @Test
    fun `allowedOwners 가 비어있으면 소유자 검사를 건너뛴다`() {
        val claims = verifier(allowedOwners = emptyList()).verify(jwt())
        assertEquals("student", claims.repositoryOwner)
    }

    @Test
    fun `필수 클레임이 없으면 거부한다`() {
        val incomplete = Jwt.withTokenValue("token")
            .header("alg", "RS256")
            .claim("repository", "student/algo-hw")
            .build()

        assertFailsWith<OidcVerificationException> { verifier().verify(incomplete) }
    }
}
