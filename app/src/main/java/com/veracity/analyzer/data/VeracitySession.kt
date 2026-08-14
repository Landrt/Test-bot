package com.veracity.analyzer.data

data class VeracitySession(
    val sessionId: Int = 1,
    val startTime: Long = System.currentTimeMillis(),
    val totalInteractions: Int = 0,
    val clickPrecisionMean: Float = 30f,
    val pressDurationStdDev: Float = 150f,
    val typingIntervalStdDev: Float = 200f,
    val swipeCurvatureMax: Float = 80f,
    val veracityScore: Int = 100,
    val suspiciousEvents: List<SuspiciousEvent> = emptyList()
)
