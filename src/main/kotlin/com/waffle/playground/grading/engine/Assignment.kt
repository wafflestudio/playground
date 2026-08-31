package com.waffle.playground.grading.engine

/** 과제 정의 = 어떤 경로를 우리 것으로 덮고, 무엇을 얹을지. */
data class Assignment(
    val id: String,
    val name: String,
    /** 학생 워크스페이스에서 지우고 교체할 경로 prefix (예: "src/test") */
    val overwrite: List<String>,
    /** 상대경로 -> 파일 내용. 워크스페이스에 그대로 쓴다. */
    val overlayFiles: Map<String, ByteArray>,
    val timeoutSeconds: Long,
)
