package com.waffle.playground.grading.engine

import com.waffle.playground.grading.store.SubmissionRepository
import java.util.concurrent.atomic.AtomicBoolean
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * RECEIVED 제출을 하나씩 집어 채점한다.
 * 폴러가 겹쳐 돌지 않도록 실행 플래그로 보호한다(단일 인스턴스 가정).
 * 채점은 무거우므로 한 틱에 한 건만 — 순차 처리로 자원을 아낀다.
 */
@Component
class GradingPoller(
    private val repository: SubmissionRepository,
    private val engine: GradingEngine,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val running = AtomicBoolean(false)

    @Scheduled(fixedDelayString = "\${grader.poll-interval-ms:5000}")
    fun poll() {
        if (!running.compareAndSet(false, true)) return
        try {
            // GRADING 으로 원자적 전환에 성공한 제출만 내가 처리한다.
            val submission = repository.claimNextReceived() ?: return
            log.info("채점 시작 id={} repo={} assignment={}",
                submission.id, submission.repository, submission.assignment)
            engine.grade(submission)
        } catch (e: Exception) {
            log.error("폴러 오류", e)
        } finally {
            running.set(false)
        }
    }
}
