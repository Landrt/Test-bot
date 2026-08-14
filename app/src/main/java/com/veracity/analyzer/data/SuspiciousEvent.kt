package com.veracity.analyzer.data

data class SuspiciousEvent(
    val timestamp: Long,
    val type: String, // "click", "swipe", "type", "scroll"
    val reason: String,
    val detail: String
)
