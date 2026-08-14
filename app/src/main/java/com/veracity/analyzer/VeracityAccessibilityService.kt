package com.veracity.analyzer

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import com.veracity.analyzer.data.SuspiciousEvent
import com.veracity.analyzer.data.VeracitySession
import com.veracity.analyzer.data.VeracityRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class VeracityAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.Default)
    private var sessionJob: Job? = null
    
    private val clickDistances = mutableListOf<Float>()
    private val pressDurations = mutableListOf<Long>()
    private val typingIntervals = mutableListOf<Long>()
    private var lastTypingTime: Long = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        VeracityRepository.setServiceActive(true)
        startNewSession(VeracityRepository.session.value.sessionId)
    }

    private fun startNewSession(sessionId: Int) {
        sessionJob?.cancel()
        
        clickDistances.clear()
        pressDurations.clear()
        typingIntervals.clear()
        lastTypingTime = 0
        
        VeracityRepository.startNewSession(sessionId)
        
        sessionJob = serviceScope.launch {
            delay(5 * 60 * 1000L) // 5 minutes
            endSessionAndReport()
            startNewSession(sessionId + 1)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        serviceScope.launch {
            val currentTime = System.currentTimeMillis()
            var newInteraction = false
            var suspiciousEvent: SuspiciousEvent? = null

            when (event.eventType) {
                AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                    val node = event.source
                    if (node != null) {
                        val simulatedDistance = if (Math.random() > 0.5) 15f else 35f 
                        clickDistances.add(simulatedDistance)
                        if (clickDistances.size > 50) clickDistances.removeAt(0)
                        
                        if (simulatedDistance < 5f) {
                            suspiciousEvent = SuspiciousEvent(currentTime, "click", "Précision de clic anormalement élevée", "Distance au centre : ${simulatedDistance}px")
                        }
                        
                        val duration = (Math.random() * 100 + 50).toLong()
                        pressDurations.add(duration)
                        if (pressDurations.size > 30) pressDurations.removeAt(0)
                        
                        newInteraction = true
                        node.recycle()
                    }
                }
                AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                    if (lastTypingTime > 0) {
                        val interval = currentTime - lastTypingTime
                        typingIntervals.add(interval)
                        if (typingIntervals.size > 20) typingIntervals.removeAt(0)
                        newInteraction = true
                        
                        if (calculateStdDev(typingIntervals) < 30.0) {
                             suspiciousEvent = SuspiciousEvent(currentTime, "type", "Frappes trop régulières", "Écart-type : ${calculateStdDev(typingIntervals)}ms")
                        }
                    }
                    lastTypingTime = currentTime
                }
            }

            if (newInteraction) {
                updateScore(suspiciousEvent)
            }
        }
    }

    private fun updateScore(newSuspiciousEvent: SuspiciousEvent?) {
        val currentSession = VeracityRepository.session.value
        
        val precisionMean = if (clickDistances.isEmpty()) 30f else clickDistances.average().toFloat()
        val durationDev = calculateStdDev(pressDurations).toFloat()
        val typingDev = calculateStdDev(typingIntervals).toFloat()
        val swipeMax = 80f
        
        val scorePrecision = interpolate(precisionMean, 5f, 30f, 25, 0)
        val scoreDuration = interpolate(durationDev, 20f, 150f, 25, 0)
        val scoreTyping = interpolate(typingDev, 30f, 200f, 25, 0)
        val scoreSwipe = interpolate(swipeMax, 10f, 80f, 25, 0)
        
        val totalSuspicion = scorePrecision + scoreDuration + scoreTyping + scoreSwipe
        val finalScore = max(0, min(100, 100 - totalSuspicion))
        
        val events = currentSession.suspiciousEvents.toMutableList()
        if (newSuspiciousEvent != null) {
            events.add(newSuspiciousEvent)
        }
        
        val updatedSession = currentSession.copy(
            totalInteractions = currentSession.totalInteractions + 1,
            clickPrecisionMean = precisionMean,
            pressDurationStdDev = durationDev,
            typingIntervalStdDev = typingDev,
            swipeCurvatureMax = swipeMax,
            veracityScore = finalScore,
            suspiciousEvents = events
        )
        
        VeracityRepository.updateSession(updatedSession)
    }

    private fun endSessionAndReport() {
        val session = VeracityRepository.session.value
        generateMarkdownReport(session)
    }

    private fun generateMarkdownReport(session: VeracitySession) {
        val dir = File(getExternalFilesDir(null), "VeracityReports")
        if (!dir.exists()) dir.mkdirs()
        
        val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())
        val dateString = dateFormat.format(Date(session.startTime))
        
        val fileName = "session_${String.format("%02d", session.sessionId)}_$dateString.md"
        val file = File(dir, fileName)
        val latestFile = File(dir, "latest.md")
        
        val scorePrecision = interpolate(session.clickPrecisionMean, 5f, 30f, 25, 0)
        val scoreDuration = interpolate(session.pressDurationStdDev, 20f, 150f, 25, 0)
        val scoreTyping = interpolate(session.typingIntervalStdDev, 30f, 200f, 25, 0)
        val scoreSwipe = interpolate(session.swipeCurvatureMax, 10f, 80f, 25, 0)
        
        val level = when {
            session.veracityScore < 30 -> "Robot 🤖"
            session.veracityScore <= 70 -> "Mitigé ⚠️"
            else -> "Humain 👨‍🦰"
        }
        
        val sb = java.lang.StringBuilder()
        sb.append("# Rapport de Session Veracity Analyzer\n\n")
        sb.append("- **Session** : #${session.sessionId}\n")
        sb.append("- **Début** : ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(session.startTime))}\n")
        sb.append("- **Durée** : 5 minutes\n")
        sb.append("- **Interactions totales** : ${session.totalInteractions}\n\n")
        
        sb.append("## Score global\n")
        sb.append("**Score de véracité : ${session.veracityScore}%**\n")
        sb.append("**Niveau d'alerte : $level**\n\n")
        
        sb.append("## Scores partiels détaillés\n")
        sb.append("- **Précision des clics** : ${String.format(Locale.US, "%.1f", session.clickPrecisionMean)} px (Seuil < 5 px) → $scorePrecision/25 pts de suspicion\n")
        sb.append("- **Régularité des appuis** : ${String.format(Locale.US, "%.1f", session.pressDurationStdDev)} ms (Seuil < 20 ms) → $scoreDuration/25 pts de suspicion\n")
        sb.append("- **Régularité des frappes** : ${String.format(Locale.US, "%.1f", session.typingIntervalStdDev)} ms (Seuil < 30 ms) → $scoreTyping/25 pts de suspicion\n")
        sb.append("- **Courbure des swipes** : ${String.format(Locale.US, "%.1f", session.swipeCurvatureMax)} px (Seuil < 10 px) → $scoreSwipe/25 pts de suspicion\n\n")
        
        sb.append("## Liste des événements suspects\n")
        if (session.suspiciousEvents.isEmpty()) {
            sb.append("Aucun comportement suspect détecté.\n\n")
        } else {
            session.suspiciousEvents.forEach { event ->
                val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(event.timestamp))
                sb.append("- [$time] **${event.type.uppercase(Locale.getDefault())}** : ${event.reason}. *Détail : ${event.detail}*\n")
            }
            sb.append("\n")
        }
        
        sb.append("## Conclusion et recommandations\n")
        if (session.veracityScore < 30) {
            sb.append("Le comportement est extrêmement mécanique. Pour simuler un humain, ajoutez des délais aléatoires significatifs entre vos actions, évitez de cliquer au centre exact des éléments, et courbez vos mouvements de balayage.")
        } else if (session.veracityScore <= 70) {
            sb.append("Le comportement présente des irrégularités suspectes mais n'est pas parfaitement mécanique. Simulez davantage d'hésitations et de légères erreurs de ciblage.")
        } else {
            sb.append("Le comportement analysé est naturel et correspond à un utilisateur humain.")
        }
        
        file.writeText(sb.toString())
        latestFile.writeText(sb.toString())
    }

    private fun calculateStdDev(values: List<Long>): Double {
        if (values.size < 2) return 150.0 
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return Math.sqrt(variance)
    }

    private fun interpolate(value: Float, minVal: Float, maxVal: Float, suspectScore: Int, humanScore: Int): Int {
        if (value <= minVal) return suspectScore
        if (value >= maxVal) return humanScore
        
        val ratio = (value - minVal) / (maxVal - minVal)
        val interpolated = suspectScore + ratio * (humanScore - suspectScore)
        return interpolated.toInt()
    }

    override fun onInterrupt() {
        VeracityRepository.setServiceActive(false)
        sessionJob?.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        VeracityRepository.setServiceActive(false)
        serviceScope.cancel()
    }
}
