package com.waffle.playground.grading.engine

import com.waffle.playground.grading.domain.Submission
import com.waffle.playground.grading.domain.SubmissionStatus
import com.waffle.playground.grading.domain.TestCaseResult
import com.waffle.playground.grading.store.SubmissionRepository
import java.nio.file.Files
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * 한 제출을 처음부터 끝까지 채점한다.
 *   fetch → 오버레이 → 샌드박스 실행 → XML 파싱 → 결과 저장
 */
@Service
class GradingEngine(
    private val loader: AssignmentLoader,
    private val fetcher: RepoFetcher,
    private val assembler: WorkspaceAssembler,
    private val runner: SandboxRunner,
    private val parser: JUnitXmlParser,
    private val repository: SubmissionRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun grade(submission: Submission) {
        val assignment = loader.load(submission.assignment)
        if (assignment == null) {
            fail(submission, "알 수 없는 과제입니다: ${submission.assignment}")
            return
        }

        val work = Files.createTempDirectory("grade-${submission.id}-")
        val started = System.currentTimeMillis()
        try {
            // 1) 채점 대상 커밋을 직접 당겨온다 (main 에 push 된 sha)
            val sourceRoot = fetcher.fetchInto(submission.repository, submission.commitSha, work)
            // 2) 학생 test 를 우리 것으로 교체
            assembler.assemble(sourceRoot, assignment)
            // 3) 샌드박스에서 실행
            val result = runner.run(sourceRoot, assignment.timeoutSeconds)
            val durationMs = (System.currentTimeMillis() - started).toInt()

            if (result.timedOut) {
                repository.saveResult(submission.id, SubmissionStatus.ERROR, null, durationMs,
                    "채점 시간(${assignment.timeoutSeconds}s)을 초과했습니다.\n\n" + result.log.takeLast(4000))
                return
            }

            val cases = parser.parse(sourceRoot)
            if (cases.isEmpty()) {
                // 테스트 결과 XML 이 없음 = 컴파일 실패 등으로 테스트가 시작되지 못함
                val status = if (result.exitCode == 0) SubmissionStatus.ERROR else SubmissionStatus.COMPILE_ERROR
                repository.saveResult(submission.id, status, null, durationMs, extractError(result.log))
                log.info("제출 {} → {} (테스트 결과 없음)", submission.id, status)
                return
            }

            val passed = cases.count { it.passed }
            val failed = cases.size - passed
            val status = if (failed == 0) SubmissionStatus.SUCCEEDED else SubmissionStatus.TESTS_FAILED
            repository.saveResult(submission.id, status, Counts(cases.size, passed, failed), durationMs, null)
            repository.insertTestCases(submission.id, cases)
            log.info("제출 {} → {} ({}/{} 통과)", submission.id, status, passed, cases.size)
        } catch (e: Exception) {
            log.error("채점 실패 id={}", submission.id, e)
            fail(submission, "채점 중 오류: ${e.message}")
        } finally {
            runCatching { deleteRecursively(work) }
        }
    }

    private fun fail(submission: Submission, message: String) {
        repository.saveResult(submission.id, SubmissionStatus.ERROR, null, null, message)
    }

    /** gradle 로그에서 컴파일 에러 라인만 추려 보여준다. */
    private fun extractError(logText: String): String {
        val lines = logText.lines()
        val errorLines = lines.filter {
            it.startsWith("e: ") || it.contains("error:") ||
                it.contains("FAILED") || it.contains("What went wrong") ||
                it.contains("Compilation error")
        }
        return if (errorLines.isNotEmpty()) errorLines.joinToString("\n").take(8000)
        else logText.takeLast(4000)
    }

    private fun deleteRecursively(path: java.nio.file.Path) {
        Files.walk(path).use { s -> s.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
    }

    data class Counts(val total: Int, val passed: Int, val failed: Int)
}
