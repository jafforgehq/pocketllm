package com.jafforge.pocketllm.domain.repository

import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun initializeModel()
    suspend fun generateResponse(prompt: String): Flow<String>
    suspend fun isModelInitialized(): Boolean
    fun cleanup()
}
