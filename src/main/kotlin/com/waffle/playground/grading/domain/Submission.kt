package com.waffle.playground.grading.domain

import java.time.LocalDateTime

/** 채점 제출 1건의 상태. */
enum class SubmissionStatus {
    RECEIVED,        // 접수만 됨 (채점 엔진 대기)
    GRADING,         // 채점 진행 중
    SUCCEEDED,       // 전부 통과
    TESTS_FAILED,    // 일부 실패
    COMPILE_ERROR,   // 컴파일 실패 (0점)
    ERROR,           // 인프라 오류 (fetch 실패 등)
    ;

    companion object {
        fun from(raw: String): SubmissionStatus =
            entries.firstOrNull { it.name == raw } ?: ERROR
    }
}

/** 리스트/상세 공통 헤더. 개별 테스트 케이스는 별도로 로드한다. */
data class Submission(
    val id: String,
    val assignment: String,
    val repository: String,
    val actor: String,
    val gitRef: String,
    val commitSha: String,
    val runId: Long,
    val runAttempt: Int,
    val status: SubmissionStatus,
    val testsTotal: Int?,
    val testsPassed: Int?,
    val testsFailed: Int?,
    val durationMs: Int?,
    val errorLog: String?,
    val createdAt: LocalDateTime,
    val finishedAt: LocalDateTime?,
) {
    val shortSha: String get() = commitSha.take(7)
}

/** 개별 테스트 케이스 결과. */
data class TestCaseResult(
    val className: String,
    val testName: String,
    val passed: Boolean,
    val durationMs: Int?,
    val message: String?,
    val ordinal: Int,
)

/** 상세 페이지용 = 헤더 + 케이스 목록. */
data class SubmissionDetail(
    val submission: Submission,
    val testCases: List<TestCaseResult>,
)
