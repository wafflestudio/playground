package com.waffle.playground.grading.api

data class GradeRequest(
    val assignment: String,
)

data class GradeAcceptedResponse(
    val submissionId: String,
    val status: String,   // RECEIVED / DUPLICATE
)

data class ErrorResponse(
    val error: String,
    val message: String,
)
