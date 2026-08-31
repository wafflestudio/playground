package com.waffle.playground.grading.engine

import java.io.BufferedInputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.util.zip.GZIPInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/**
 * public GitHub 레포의 tarball 을 받아 워크스페이스에 푼다.
 * 채점 대상 커밋(sha)으로 직접 당겨오므로, 학생이 워크플로우에서 무엇을
 * 보냈든 상관없이 우리가 신뢰하는 소스를 확보한다.
 */
@Component
class RepoFetcher(
    @param:Value("\${grader.github-token:}") private val githubToken: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** tarball 을 dest 아래에 풀고, 실제 소스 루트(GitHub 이 감싸는 최상위 디렉토리)를 돌려준다. */
    fun fetchInto(repository: String, ref: String, dest: Path): Path {
        val url = "https://api.github.com/repos/$repository/tarball/$ref"
        log.info("레포 fetch: {} @ {}", repository, ref)

        val conn = URI(url).toURL().openConnection()
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "playground-grader")
        if (githubToken.isNotBlank()) {
            conn.setRequestProperty("Authorization", "Bearer $githubToken")
        }
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000

        TarArchiveInputStream(GZIPInputStream(BufferedInputStream(conn.getInputStream()))).use { tar ->
            var entry = tar.nextEntry
            while (entry != null) {
                val target = dest.resolve(entry.name).normalize()
                // zip-slip 방지
                require(target.startsWith(dest)) { "tar 경로 이탈: ${entry.name}" }
                if (entry.isDirectory) {
                    Files.createDirectories(target)
                } else {
                    Files.createDirectories(target.parent)
                    Files.newOutputStream(target).use { tar.copyTo(it) }
                }
                entry = tar.nextEntry
            }
        }

        // GitHub tarball 은 "owner-repo-sha/" 한 겹으로 감싼다. 그 안이 실제 루트.
        val roots = Files.list(dest).use { it.filter { p -> Files.isDirectory(p) }.toList() }
        return roots.singleOrNull() ?: dest
    }
}
