package com.waffle.playground.grading.engine

import org.slf4j.LoggerFactory
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.stereotype.Component

/**
 * classpath 의 grading-assignments/{id}/ 에서 과제 번들을 읽는다.
 *   manifest.yaml  : overwrite 목록, timeout
 *   overlay 디렉토리 : 워크스페이스에 얹을 파일들
 * 번들은 배포 jar 안에 함께 들어가므로 원본 레포에서 관리된다.
 */
@Component
class AssignmentLoader {
    private val log = LoggerFactory.getLogger(javaClass)
    private val resolver = PathMatchingResourcePatternResolver()

    /** 존재하지 않는 과제면 null. */
    fun load(assignmentId: String): Assignment? {
        // 경로 순회 방지: 단순 식별자만 허용
        if (!assignmentId.matches(Regex("^[a-zA-Z0-9_-]+$"))) {
            log.warn("잘못된 assignment id: {}", assignmentId)
            return null
        }
        val root = "classpath:grading-assignments/$assignmentId"
        val manifestRes = resolver.getResource("$root/manifest.yaml")
        if (!manifestRes.exists()) {
            log.warn("과제 번들 없음: {}", assignmentId)
            return null
        }

        val manifest = parseManifest(manifestRes.inputStream.bufferedReader().readText())

        val overlayPrefix = "grading-assignments/$assignmentId/overlay/"
        val overlay = LinkedHashMap<String, ByteArray>()
        val resources = runCatching {
            resolver.getResources("$root/overlay/**")
        }.getOrDefault(emptyArray())
        for (res in resources) {
            if (!res.isReadable) continue
            val uri = res.uri.toString()
            val idx = uri.indexOf(overlayPrefix)
            if (idx < 0) continue
            val rel = uri.substring(idx + overlayPrefix.length)
            if (rel.isBlank() || rel.endsWith("/")) continue
            overlay[rel] = res.inputStream.readBytes()
        }

        return Assignment(
            id = assignmentId,
            name = manifest.name ?: assignmentId,
            overwrite = manifest.overwrite.ifEmpty { listOf("src/test") },
            overlayFiles = overlay,
            timeoutSeconds = manifest.timeoutSeconds ?: 240,
        )
    }

    // 의존성 없이 필요한 필드만 읽는 최소 YAML 파서.
    private data class Manifest(
        val name: String?,
        val overwrite: List<String>,
        val timeoutSeconds: Long?,
    )

    private fun parseManifest(text: String): Manifest {
        var name: String? = null
        var timeout: Long? = null
        val overwrite = mutableListOf<String>()
        var inOverwrite = false

        for (raw in text.lines()) {
            val line = raw.substringBefore('#').trimEnd()
            if (line.isBlank()) continue
            when {
                line.startsWith("name:") ->
                    name = line.substringAfter("name:").trim().trim('"')
                line.startsWith("timeoutSeconds:") ->
                    timeout = line.substringAfter("timeoutSeconds:").trim().toLongOrNull()
                line.startsWith("overwrite:") -> inOverwrite = true
                inOverwrite && line.trimStart().startsWith("-") ->
                    overwrite += line.trimStart().removePrefix("-").trim().trim('"')
                !line.startsWith(" ") -> inOverwrite = false
            }
        }
        return Manifest(name, overwrite, timeout)
    }
}
