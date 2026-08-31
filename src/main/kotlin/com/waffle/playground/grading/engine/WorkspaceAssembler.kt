package com.waffle.playground.grading.engine

import java.nio.file.Files
import java.nio.file.Path
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

/**
 * 학생 레포 소스 위에 과제 번들을 얹어 실행 가능한 워크스페이스를 만든다.
 * 1) 과제가 지정한 overwrite 경로(예: src/test)를 통째로 지우고
 * 2) overlay 파일들을 같은 위치에 쓴다.
 */
@Component
class WorkspaceAssembler {
    private val log = LoggerFactory.getLogger(javaClass)

    fun assemble(sourceRoot: Path, assignment: Assignment) {
        // 1) 학생 테스트 폐기
        for (prefix in assignment.overwrite) {
            val target = sourceRoot.resolve(prefix).normalize()
            require(target.startsWith(sourceRoot)) { "overwrite 경로 이탈: $prefix" }
            if (Files.exists(target)) {
                deleteRecursively(target)
                log.info("교체 대상 삭제: {}", prefix)
            }
        }
        // 2) 우리 overlay 주입
        for ((rel, bytes) in assignment.overlayFiles) {
            val target = sourceRoot.resolve(rel).normalize()
            require(target.startsWith(sourceRoot)) { "overlay 경로 이탈: $rel" }
            Files.createDirectories(target.parent)
            Files.write(target, bytes)
        }
        log.info("워크스페이스 조립 완료: overlay {} 개", assignment.overlayFiles.size)
    }

    private fun deleteRecursively(path: Path) {
        Files.walk(path).use { stream ->
            stream.sorted(Comparator.reverseOrder()).forEach(Files::delete)
        }
    }
}
