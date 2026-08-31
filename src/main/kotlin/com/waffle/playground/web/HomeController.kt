package com.waffle.playground.web

import com.waffle.playground.grading.domain.Submission
import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.store.SubmissionRepository
import java.time.Duration
import java.time.LocalDateTime
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam

@Controller
class HomeController(
    private val repository: SubmissionRepository,
) {
    /** 제출 리스트. repo 파라미터로 특정 레포만 필터. */
    @GetMapping("/")
    fun list(
        @RequestParam(required = false) repo: String?,
        model: Model,
    ): String {
        val selected = repo?.takeIf { it.isNotBlank() }
        val submissions = repository.findRecent(selected, limit = 100)

        model.addAttribute("items", submissions.map { it.toRow() })
        model.addAttribute("repositories", repository.findRepositories())
        model.addAttribute("selectedRepo", selected)
        model.addAttribute("total", submissions.size)
        return "submissions"
    }

    private fun Submission.toRow() = SubmissionRow(
        id = id,
        repository = repository,
        actor = actor,
        assignment = assignment,
        shortSha = shortSha,
        status = status,
        statusLabel = status.label(),
        statusClass = status.cssClass(),
        summary = summaryText(),
        passRatio = passRatio(),
        relativeTime = createdAt.relative(),
    )

    private fun Submission.summaryText(): String = when (status) {
        SubmissionStatus.RECEIVED -> "채점 대기"
        SubmissionStatus.GRADING -> "채점 중"
        SubmissionStatus.COMPILE_ERROR -> "컴파일 에러"
        SubmissionStatus.ERROR -> "실행 오류"
        else -> "${testsPassed ?: 0} / ${testsTotal ?: 0} 통과"
    }

    private fun Submission.passRatio(): Int? {
        val t = testsTotal ?: return null
        if (t == 0) return null
        return (testsPassed ?: 0) * 100 / t
    }

    data class SubmissionRow(
        val id: String,
        val repository: String,
        val actor: String,
        val assignment: String,
        val shortSha: String,
        val status: SubmissionStatus,
        val statusLabel: String,
        val statusClass: String,
        val summary: String,
        val passRatio: Int?,
        val relativeTime: String,
    )
}

fun SubmissionStatus.label(): String = when (this) {
    SubmissionStatus.RECEIVED -> "대기"
    SubmissionStatus.GRADING -> "채점 중"
    SubmissionStatus.SUCCEEDED -> "성공"
    SubmissionStatus.TESTS_FAILED -> "실패"
    SubmissionStatus.COMPILE_ERROR -> "컴파일 에러"
    SubmissionStatus.ERROR -> "오류"
}

fun SubmissionStatus.cssClass(): String = when (this) {
    SubmissionStatus.SUCCEEDED -> "ok"
    SubmissionStatus.TESTS_FAILED -> "fail"
    SubmissionStatus.COMPILE_ERROR, SubmissionStatus.ERROR -> "err"
    SubmissionStatus.RECEIVED -> "wait"
    SubmissionStatus.GRADING -> "wait"
}

/** "3분 전" 형태. */
fun LocalDateTime.relative(now: LocalDateTime = LocalDateTime.now()): String {
    val d = Duration.between(this, now)
    return when {
        d.toMinutes() < 1 -> "방금 전"
        d.toHours() < 1 -> "${d.toMinutes()}분 전"
        d.toDays() < 1 -> "${d.toHours()}시간 전"
        d.toDays() < 7 -> "${d.toDays()}일 전"
        else -> this.toLocalDate().toString()
    }
}
