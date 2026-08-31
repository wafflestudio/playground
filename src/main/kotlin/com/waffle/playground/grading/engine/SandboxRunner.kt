package com.waffle.playground.grading.engine

import java.nio.file.Path

/** 조립된 워크스페이스에서 gradle test 를 실행하는 실행기. */
interface SandboxRunner {
    fun run(workspace: Path, timeoutSeconds: Long): RunResult
}

data class RunResult(
    val exitCode: Int,
    val timedOut: Boolean,
    /** 실행 로그(컴파일 에러 등). 256KB 로 절단한다. */
    val log: String,
)
