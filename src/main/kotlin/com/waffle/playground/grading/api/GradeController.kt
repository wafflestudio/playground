package com.waffle.playground.grading.api

import com.waffle.playground.grading.oidc.GitHubOidcVerifier
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
class GradeController(
    private val verifier: GitHubOidcVerifier,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping("/grade")
    fun submit(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: GradeRequest,
    ): ResponseEntity<GradeAcceptedResponse> {
        val claims = verifier.verify(jwt)

        log.info(
            "채점 요청 수신 assignment={} repository={} sha={} actor={} runId={}",
            request.assignment, claims.repository, claims.sha, claims.actor, claims.runId,
        )

        return ResponseEntity.accepted().body(
            GradeAcceptedResponse(
                status = "RECEIVED",
                assignment = request.assignment,
                claims = claims,
            ),
        )
    }
}
