package com.waffle.playground.grading.api

import com.waffle.playground.grading.GradingService
import com.waffle.playground.grading.oidc.GitHubOidcVerifier
import org.springframework.beans.factory.annotation.Value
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
    private val grading: GradingService,
    @param:Value("\${grader.public-url:}") private val publicUrl: String,
) {
    @PostMapping("/grade")
    fun submit(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: GradeRequest,
    ): ResponseEntity<GradeAcceptedResponse> {
        val claims = verifier.verify(jwt)
        val result = grading.accept(claims, request.assignment)

        return ResponseEntity.accepted().body(
            GradeAcceptedResponse(
                submissionId = result.submissionId,
                status = if (result.duplicate) "DUPLICATE" else "RECEIVED",
                resultUrl = publicUrl.trimEnd('/') + "/submissions/" + result.submissionId,
            ),
        )
    }
}
