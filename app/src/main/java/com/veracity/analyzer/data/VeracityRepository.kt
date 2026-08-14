package com.veracity.analyzer.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object VeracityRepository {
    private val _session = MutableStateFlow(VeracitySession())
    val session: StateFlow<VeracitySession> = _session.asStateFlow()

    private val _isServiceActive = MutableStateFlow(false)
    val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

    fun updateSession(newSession: VeracitySession) {
        _session.value = newSession
    }

    fun setServiceActive(isActive: Boolean) {
        _isServiceActive.value = isActive
    }

    fun startNewSession(newSessionId: Int) {
        _session.value = VeracitySession(sessionId = newSessionId)
    }
}
