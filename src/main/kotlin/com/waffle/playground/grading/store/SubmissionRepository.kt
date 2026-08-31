package com.waffle.playground.grading.store

import com.waffle.playground.grading.domain.Submission
import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.domain.TestCaseResult
import java.sql.ResultSet
import java.time.LocalDateTime
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class SubmissionRepository(
    private val jdbc: JdbcClient,
) {
    /** 접수된 제출을 저장한다. 이미 같은 (repo, sha, run) 이 있으면 무시하고 기존 id 를 돌려준다. */
    fun insertReceived(s: Submission): Boolean {
        val affected = jdbc.sql(
            """
            INSERT IGNORE INTO submissions
              (id, assignment, repository, actor, git_ref, commit_sha, run_id, run_attempt,
               status, created_at)
            VALUES
              (:id, :assignment, :repository, :actor, :ref, :sha, :runId, :runAttempt,
               :status, :createdAt)
            """.trimIndent(),
        )
            .param("id", s.id)
            .param("assignment", s.assignment)
            .param("repository", s.repository)
            .param("actor", s.actor)
            .param("ref", s.gitRef)
            .param("sha", s.commitSha)
            .param("runId", s.runId)
            .param("runAttempt", s.runAttempt)
            .param("status", s.status.name)
            .param("createdAt", s.createdAt)
            .update()
        return affected > 0
    }

    /** 멱등키로 기존 제출 id 조회. */
    fun findIdByIdempotency(repository: String, sha: String, runId: Long, attempt: Int): String? =
        jdbc.sql(
            """
            SELECT id FROM submissions
             WHERE repository = :repo AND commit_sha = :sha
               AND run_id = :runId AND run_attempt = :attempt
            """.trimIndent(),
        )
            .param("repo", repository).param("sha", sha)
            .param("runId", runId).param("attempt", attempt)
            .query(String::class.java)
            .optional()
            .orElse(null)

    /** 리스트: 최신순. repository 가 주어지면 해당 레포만. */
    fun findRecent(repository: String?, limit: Int): List<Submission> {
        val base = StringBuilder("SELECT * FROM submissions")
        if (repository != null) base.append(" WHERE repository = :repo")
        base.append(" ORDER BY created_at DESC LIMIT :limit")

        val spec = jdbc.sql(base.toString()).param("limit", limit)
        if (repository != null) spec.param("repo", repository)
        return spec.query(::mapSubmission).list()
    }

    /** 필터 UI 용: 제출이 있는 레포 목록(최근 제출 순). */
    fun findRepositories(): List<RepoCount> =
        jdbc.sql(
            """
            SELECT repository, COUNT(*) AS cnt, MAX(created_at) AS last_at
              FROM submissions
             GROUP BY repository
             ORDER BY last_at DESC
            """.trimIndent(),
        ).query { rs, _ ->
            RepoCount(rs.getString("repository"), rs.getInt("cnt"))
        }.list()

    fun findById(id: String): Submission? =
        jdbc.sql("SELECT * FROM submissions WHERE id = :id")
            .param("id", id)
            .query(::mapSubmission)
            .optional()
            .orElse(null)

    fun findTestCases(submissionId: String): List<TestCaseResult> =
        jdbc.sql(
            "SELECT * FROM test_case_results WHERE submission_id = :id ORDER BY ordinal",
        )
            .param("id", submissionId)
            .query { rs, _ ->
                TestCaseResult(
                    className = rs.getString("class_name"),
                    testName = rs.getString("test_name"),
                    passed = rs.getBoolean("passed"),
                    durationMs = rs.getObject("duration_ms") as? Int,
                    message = rs.getString("message"),
                    ordinal = rs.getInt("ordinal"),
                )
            }.list()

    private fun mapSubmission(rs: ResultSet, rowNum: Int): Submission = Submission(
        id = rs.getString("id"),
        assignment = rs.getString("assignment"),
        repository = rs.getString("repository"),
        actor = rs.getString("actor"),
        gitRef = rs.getString("git_ref"),
        commitSha = rs.getString("commit_sha"),
        runId = rs.getLong("run_id"),
        runAttempt = rs.getInt("run_attempt"),
        status = SubmissionStatus.from(rs.getString("status")),
        testsTotal = rs.getObject("tests_total") as? Int,
        testsPassed = rs.getObject("tests_passed") as? Int,
        testsFailed = rs.getObject("tests_failed") as? Int,
        durationMs = rs.getObject("duration_ms") as? Int,
        errorLog = rs.getString("error_log"),
        createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
        finishedAt = rs.getTimestamp("finished_at")?.toLocalDateTime(),
    )

    data class RepoCount(val repository: String, val count: Int)
}
