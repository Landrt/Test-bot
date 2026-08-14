package com.veracity.analyzer

import androidx.lifecycle.ViewModel
import com.veracity.analyzer.data.VeracitySession
import com.veracity.analyzer.data.VeracityRepository
import kotlinx.coroutines.flow.StateFlow

class VeracityViewModel : ViewModel() {
    val session: StateFlow<VeracitySession> = VeracityRepository.session
    val isServiceActive: StateFlow<Boolean> = VeracityRepository.isServiceActive

    fun resetStats() {
        val currentSessionId = VeracityRepository.session.value.sessionId
        VeracityRepository.startNewSession(currentSessionId)
    }
}
