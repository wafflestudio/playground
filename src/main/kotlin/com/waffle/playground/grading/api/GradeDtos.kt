package com.waffle.playground.grading.api

data class GradeRequest(
    val assignment: String,
)

data class GradeAcceptedResponse(
    val submissionId: String,
    val status: String,   // RECEIVED / DUPLICATE
    // 학생이 채점 결과를 확인할 페이지. 워크플로우 로그에 찍혀 바로 이동 가능.
    val resultUrl: String,
)

data class ErrorResponse(
    val error: String,
    val message: String,
)
