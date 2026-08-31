package com.waffle.playground.web

import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.domain.TestCaseResult
import com.waffle.playground.grading.store.SubmissionRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.server.ResponseStatusException

@Controller
class SubmissionController(
    private val repository: SubmissionRepository,
) {
    /** 제출 상세: 헤더 + 개별 테스트 케이스 + 에러 로그. */
    @GetMapping("/submissions/{id}")
    fun detail(@PathVariable id: String, model: Model): String {
        val submission = repository.findById(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "제출을 찾을 수 없습니다: $id")
        val cases = repository.findTestCases(id)

        // 실패한 케이스를 위로 정렬해 눈에 먼저 띄게 한다.
        val ordered = cases.sortedWith(compareBy({ it.passed }, { it.ordinal }))

        model.addAttribute("s", submission)
        model.addAttribute("statusLabel", submission.status.label())
        model.addAttribute("statusClass", submission.status.cssClass())
        model.addAttribute("cases", ordered.map { it.toView() })
        model.addAttribute("hasCases", cases.isNotEmpty())
        model.addAttribute("hasError", !submission.errorLog.isNullOrBlank())
        model.addAttribute("createdAt", submission.createdAt.toString().replace('T', ' ').take(19))
        model.addAttribute("waiting", submission.status == SubmissionStatus.RECEIVED)
        return "submission-detail"
    }

    private fun TestCaseResult.toView() = CaseView(
        className = className,
        testName = testName,
        passed = passed,
        durationMs = durationMs,
        message = message,
    )

    data class CaseView(
        val className: String,
        val testName: String,
        val passed: Boolean,
        val durationMs: Int?,
        val message: String?,
    )
}
