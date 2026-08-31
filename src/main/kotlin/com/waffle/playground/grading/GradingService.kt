package com.waffle.playground.grading

import com.waffle.playground.grading.domain.Submission
import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.oidc.GitHubOidcClaims
import com.waffle.playground.grading.store.SubmissionRepository
import com.waffle.playground.grading.store.Ulid
import java.time.LocalDateTime
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class GradingService(
    private val repository: SubmissionRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 워크플로우가 보낸 채점 요청을 접수한다.
     * 아직 채점 엔진이 없으므로 상태는 RECEIVED 로만 저장한다.
     * 재실행(같은 repo/sha/run)이면 기존 제출 id 를 그대로 돌려준다.
     */
    fun accept(claims: GitHubOidcClaims, assignment: String): AcceptResult {
        val existing = repository.findIdByIdempotency(
            claims.repository, claims.sha, claims.runId.toLong(), claims.runAttempt.toInt(),
        )
        if (existing != null) {
            log.info("이미 접수된 제출 재요청 id={} repo={}", existing, claims.repository)
            return AcceptResult(existing, duplicate = true)
        }

        val submission = Submission(
            id = Ulid.next(),
            assignment = assignment,
            repository = claims.repository,
            actor = claims.actor,
            gitRef = claims.ref,
            commitSha = claims.sha,
            runId = claims.runId.toLong(),
            runAttempt = claims.runAttempt.toInt(),
            status = SubmissionStatus.RECEIVED,
            testsTotal = null, testsPassed = null, testsFailed = null,
            durationMs = null, errorLog = null,
            createdAt = LocalDateTime.now(), finishedAt = null,
        )
        repository.insertReceived(submission)
        log.info("채점 제출 접수 id={} repo={} sha={}", submission.id, claims.repository, claims.sha)
        return AcceptResult(submission.id, duplicate = false)
    }

    data class AcceptResult(val submissionId: String, val duplicate: Boolean)
}
