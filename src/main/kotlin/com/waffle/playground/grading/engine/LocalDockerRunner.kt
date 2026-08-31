package com.waffle.playground.grading.engine

import java.nio.file.Path
import java.util.concurrent.TimeUnit
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

/**
 * 로컬/서버의 Docker 로 채점 컨테이너를 띄운다.
 * 운영(OKE)에서는 이 구현을 K8sJobRunner 로 갈아끼운다 — 인터페이스는 동일.
 *
 * 격리:
 *  - 비 root, 자원 제한, pid 제한
 *  - 네트워크는 의존성 다운로드를 위해 허용(화이트리스트로 출처를 신뢰하므로 감수)
 *  - gradle 캐시 볼륨 재사용으로 반복 실행을 빠르게
 */
@Component
@Profile("!k8s")
class LocalDockerRunner(
    @param:Value("\${grader.docker.image:gradle:8.14-jdk17}") private val image: String,
    @param:Value("\${grader.docker.cache-volume:playground-grader-gradle-cache}") private val cacheVolume: String,
) : SandboxRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(workspace: Path, timeoutSeconds: Long): RunResult {
        val cmd = listOf(
            "docker", "run", "--rm",
            "--user", "1000:1000",
            "--memory", "2g", "--memory-swap", "2g",
            "--cpus", "2",
            "--pids-limit", "512",
            "--cap-drop", "ALL",
            "--security-opt", "no-new-privileges",
            "-v", "$workspace:/work",
            "-v", "$cacheVolume:/home/gradle/.gradle",
            "-w", "/work",
            image,
            "gradle", "test", "--no-daemon", "--console=plain", "-x", "checkKotlinGradlePluginConfigurationErrors",
        )
        log.info("docker 실행: image={} timeout={}s", image, timeoutSeconds)

        val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val output = StringBuilder()
        val reader = Thread {
            proc.inputStream.bufferedReader().forEachLine { line ->
                synchronized(output) { if (output.length < 256 * 1024) output.append(line).append('\n') }
            }
        }
        reader.start()

        val finished = proc.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroyForcibly()
            reader.join(2000)
            return RunResult(exitCode = -1, timedOut = true, log = output.toString())
        }
        reader.join(3000)
        return RunResult(exitCode = proc.exitValue(), timedOut = false, log = output.toString())
    }
}
