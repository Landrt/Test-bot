package com.blogtest.qa

import android.content.Context
import com.blogtest.qa.data.SessionReport
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionManager(private val context: Context, private val analyzer: InteractionAnalyzer) {
    var sessionId = 1
    var sessionStartTime = 0L
    private val sessionDurationMs = 5 * 60 * 1000L // 5 minutes

    fun startSession() {
        sessionStartTime = System.currentTimeMillis()
        analyzer.clearEvents()
    }

    fun getElapsedTimeSeconds(): Long {
        return (System.currentTimeMillis() - sessionStartTime) / 1000
    }

    fun isSessionExpired(): Boolean {
        return (System.currentTimeMillis() - sessionStartTime) >= sessionDurationMs
    }

    fun generateReport(): File {
        val score = analyzer.calculateVariabilityScore()
        val report = SessionReport(
            sessionId = sessionId,
            startDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(sessionStartTime)),
            durationSeconds = getElapsedTimeSeconds(),
            variabilityScore = score,
            clickCount = analyzer.getClickCount(),
            likeCount = analyzer.getLikeCount(),
            commentCount = analyzer.getCommentCount(),
            scrollCount = analyzer.getScrollCount(),
            averageDelayMs = analyzer.getAverageDelayMs(),
            repeatedSequences = analyzer.detectRepeatedSequences()
        )

        val reportContent = buildMarkdownReport(report)
        val timeStr = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
        val fileName = "session_${String.format("%02d", sessionId)}_$timeStr.md"
        val dir = context.getExternalFilesDir(null)
        
        val file = File(dir, fileName)
        file.writeText(reportContent)
        
        val latestFile = File(dir, "latest.md")
        latestFile.writeText(reportContent)
        
        sessionId++
        return file
    }

    private fun buildMarkdownReport(report: SessionReport): String {
        val scoreCategory = when(report.variabilityScore) {
            in 0..29 -> "Très répétitif"
            in 30..69 -> "Mixte"
            else -> "Varié"
        }

        val sb = StringBuilder()
        sb.append("# Rapport de Session QA BlogTest\n\n")
        sb.append("## Informations Générales\n")
        sb.append("- **Session ID** : ${report.sessionId}\n")
        sb.append("- **Date de début** : ${report.startDate}\n")
        sb.append("- **Durée** : ${report.durationSeconds} secondes\n")
        sb.append("- **Score de Variabilité** : ${report.variabilityScore}/100 ($scoreCategory)\n\n")
        
        sb.append("## Statistiques d'Interaction\n")
        sb.append("- **Nombre de clics totaux** : ${report.clickCount}\n")
        sb.append("- **Nombre de likes** : ${report.likeCount}\n")
        sb.append("- **Nombre de commentaires envoyés** : ${report.commentCount}\n")
        sb.append("- **Nombre de défilements (scrolls)** : ${report.scrollCount}\n")
        sb.append("- **Délai moyen entre actions** : ${report.averageDelayMs} ms\n\n")
        
        sb.append("## Séquences Répétées Détectées\n")
        if (report.repeatedSequences.isEmpty()) {
            sb.append("Aucune séquence répétitive détectée.\n\n")
        } else {
            report.repeatedSequences.forEach { seq ->
                sb.append("- Séquence `[${seq.sequence.joinToString(" -> ")}]` répétée ${seq.occurrences} fois.\n")
            }
            sb.append("\n")
        }
        
        sb.append("## Recommandations\n")
        if (report.variabilityScore < 30) {
            sb.append("⚠️ **Le comportement semble très mécanique.** Il est recommandé d'introduire de la variance dans les délais d'attente et d'interagir avec d'autres composants de l'interface.\n")
        } else if (report.variabilityScore < 70) {
            sb.append("✅ **Comportement acceptable.** Pensez à varier davantage la longueur des commentaires ou à modifier la vitesse de défilement pour simuler un comportement plus naturel.\n")
        } else {
            sb.append("🌟 **Scénario varié.** Les actions semblent bien distribuées et naturelles.\n")
        }

        return sb.toString()
    }
}
