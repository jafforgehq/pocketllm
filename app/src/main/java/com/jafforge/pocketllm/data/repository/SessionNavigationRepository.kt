package com.jafforge.pocketllm.data.repository

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionNavigationRepository @Inject constructor() {
    private var pendingSessionId: String? = null
    
    fun setPendingSessionId(sessionId: String) {
        pendingSessionId = sessionId
    }
    
    fun consumePendingSessionId(): String? {
        val sessionId = pendingSessionId
        pendingSessionId = null
        return sessionId
    }
}