package com.blogtest.qa

import com.blogtest.qa.data.EventType
import com.blogtest.qa.data.InteractionEvent
import com.blogtest.qa.data.RepeatedSequence

class InteractionAnalyzer {
    private val events = mutableListOf<InteractionEvent>()

    fun recordEvent(type: EventType, target: String) {
        events.add(InteractionEvent(System.currentTimeMillis(), type, target))
    }

    fun clearEvents() {
        events.clear()
    }

    fun getClickCount() = events.count { it.type == EventType.CLICK }
    fun getScrollCount() = events.count { it.type == EventType.SCROLL }
    fun getLikeCount() = events.count { it.target.startsWith("Like") }
    fun getCommentCount() = events.count { it.target.startsWith("SendComment") }

    fun getAverageDelayMs(): Long {
        if (events.size < 2) return 0
        var totalDelay = 0L
        for (i in 1 until events.size) {
            totalDelay += (events[i].timestamp - events[i-1].timestamp)
        }
        return totalDelay / (events.size - 1)
    }

    fun detectRepeatedSequences(): List<RepeatedSequence> {
        if (events.size < 4) return emptyList()
        val targets = events.map { it.target }
        val sequences = mutableMapOf<String, Int>()
        
        for (i in 0 until targets.size - 2) {
            val seq = "${targets[i]}|${targets[i+1]}|${targets[i+2]}"
            sequences[seq] = sequences.getOrDefault(seq, 0) + 1
        }
        
        return sequences.filter { it.value > 1 }.map { 
            RepeatedSequence(it.key.split("|"), it.value) 
        }
    }

    fun calculateVariabilityScore(): Int {
        if (events.isEmpty()) return 0
        
        val uniqueTargets = events.map { it.target }.distinct().size
        val totalEvents = events.size
        val repetitionPenalty = detectRepeatedSequences().sumOf { it.occurrences } * 10
        
        var score = (uniqueTargets.toFloat() / totalEvents.coerceAtLeast(1) * 100).toInt()
        score -= repetitionPenalty
        
        return score.coerceIn(0, 100)
    }
}
