package com.blogtest.qa.data

data class SessionReport(
    val sessionId: Int,
    val startDate: String,
    val durationSeconds: Long,
    val variabilityScore: Int,
    val clickCount: Int,
    val likeCount: Int,
    val commentCount: Int,
    val scrollCount: Int,
    val averageDelayMs: Long,
    val repeatedSequences: List<RepeatedSequence>
)
