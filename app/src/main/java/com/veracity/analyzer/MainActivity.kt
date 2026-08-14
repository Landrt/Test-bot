package com.veracity.analyzer

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.veracity.analyzer.data.SuspiciousEvent
import com.veracity.analyzer.data.VeracitySession
import com.veracity.analyzer.data.VeracityRepository
import com.veracity.analyzer.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.min

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: VeracityViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[VeracityViewModel::class.java]

        setupButtons()
        observeData()
    }

    private fun setupButtons() {
        binding.btnStartService.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        binding.btnStopService.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        binding.btnReset.setOnClickListener {
            viewModel.resetStats()
        }

        binding.btnSimulateClick.setOnClickListener {
            val current = VeracityRepository.session.value
            val newPrecision = 4f
            val suspiciousEvent = SuspiciousEvent(System.currentTimeMillis(), "click", "Précision de clic parfaite", "Distance: 4.0px")
            val newEvents = current.suspiciousEvents + suspiciousEvent
            val newScore = calculateNewScore(current.copy(clickPrecisionMean = newPrecision, suspiciousEvents = newEvents))
            VeracityRepository.updateSession(newScore)
        }

        binding.btnSimulateSwipe.setOnClickListener {
            val current = VeracityRepository.session.value
            val newCurvature = 8f
            val suspiciousEvent = SuspiciousEvent(System.currentTimeMillis(), "swipe", "Swipe parfaitement droit", "Courbure: 8.0px")
            val newEvents = current.suspiciousEvents + suspiciousEvent
            val newScore = calculateNewScore(current.copy(swipeCurvatureMax = newCurvature, suspiciousEvents = newEvents))
            VeracityRepository.updateSession(newScore)
        }

        binding.btnSimulateType.setOnClickListener {
            val current = VeracityRepository.session.value
            val newTypingDev = 25f
            val suspiciousEvent = SuspiciousEvent(System.currentTimeMillis(), "type", "Frappes trop régulières", "Ecart-type: 25.0ms")
            val newEvents = current.suspiciousEvents + suspiciousEvent
            val newScore = calculateNewScore(current.copy(typingIntervalStdDev = newTypingDev, suspiciousEvents = newEvents))
            VeracityRepository.updateSession(newScore)
        }

        binding.btnExportReport.setOnClickListener {
            val dir = File(getExternalFilesDir(null), "VeracityReports")
            val latestFile = File(dir, "latest.md")
            if (latestFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    latestFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/markdown"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Partager le rapport Veracity Analyzer"))
            }
        }
    }

    private fun calculateNewScore(session: VeracitySession): VeracitySession {
        val scorePrecision = interpolate(session.clickPrecisionMean, 5f, 30f, 25, 0)
        val scoreDuration = interpolate(session.pressDurationStdDev, 20f, 150f, 25, 0)
        val scoreTyping = interpolate(session.typingIntervalStdDev, 30f, 200f, 25, 0)
        val scoreSwipe = interpolate(session.swipeCurvatureMax, 10f, 80f, 25, 0)
        
        val totalSuspicion = scorePrecision + scoreDuration + scoreTyping + scoreSwipe
        val finalScore = max(0, min(100, 100 - totalSuspicion))
        return session.copy(totalInteractions = session.totalInteractions + 1, veracityScore = finalScore)
    }
    
    private fun interpolate(value: Float, minVal: Float, maxVal: Float, suspectScore: Int, humanScore: Int): Int {
        if (value <= minVal) return suspectScore
        if (value >= maxVal) return humanScore
        
        val ratio = (value - minVal) / (maxVal - minVal)
        return (suspectScore + ratio * (humanScore - suspectScore)).toInt()
    }

    private fun observeData() {
        lifecycleScope.launch {
            viewModel.session.collect { session ->
                updateUi(session)
            }
        }

        lifecycleScope.launch {
            viewModel.isServiceActive.collect { isActive ->
                if (!isActive) {
                    binding.tvStatus.text = "Service inactif"
                } else {
                    binding.tvStatus.text = "Analyse en cours..."
                }
            }
        }
    }

    private fun updateUi(session: VeracitySession) {
        binding.tvScore.text = "${session.veracityScore}%"
        binding.tvSession.text = "Session #${session.sessionId}"
        
        when {
            session.veracityScore < 30 -> {
                binding.tvScore.setTextColor(Color.RED)
                if (VeracityRepository.isServiceActive.value) binding.tvStatus.text = "Comportement suspect (Robot)"
            }
            session.veracityScore in 30..70 -> {
                binding.tvScore.setTextColor(Color.parseColor("#FFA500"))
                if (VeracityRepository.isServiceActive.value) binding.tvStatus.text = "Comportement mitigé"
            }
            else -> {
                binding.tvScore.setTextColor(Color.parseColor("#4CAF50"))
                if (VeracityRepository.isServiceActive.value) binding.tvStatus.text = "Comportement humain avéré"
            }
        }

        val details = """
            Interactions: ${session.totalInteractions}
            Précision: ${String.format("%.1f", session.clickPrecisionMean)} px
            Durée appui (dev): ${String.format("%.1f", session.pressDurationStdDev)} ms
            Frappes (dev): ${String.format("%.1f", session.typingIntervalStdDev)} ms
            Courbure: ${String.format("%.1f", session.swipeCurvatureMax)} px
            Événements suspects: ${session.suspiciousEvents.size}
        """.trimIndent()
        
        binding.tvDetails.text = details
    }
}
