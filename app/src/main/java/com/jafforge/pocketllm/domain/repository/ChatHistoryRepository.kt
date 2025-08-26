package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.domain.model.ChatSession
import kotlinx.coroutines.flow.Flow

interface ChatHistoryRepository {
    suspend fun saveChatSession(session: ChatSession)
    suspend fun updateChatSession(session: ChatSession)
    suspend fun deleteChatSession(sessionId: String)
    suspend fun getChatSession(sessionId: String): ChatSession?
    fun getAllChatSessions(): Flow<List<ChatSession>>
    suspend fun clearAllHistory()
}