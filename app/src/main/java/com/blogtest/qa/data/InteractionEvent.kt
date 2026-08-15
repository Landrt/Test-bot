package com.blogtest.qa.data

data class InteractionEvent(
    val timestamp: Long,
    val type: EventType,
    val target: String
)

enum class EventType {
    CLICK, SCROLL, INPUT, SIMULATED
}
