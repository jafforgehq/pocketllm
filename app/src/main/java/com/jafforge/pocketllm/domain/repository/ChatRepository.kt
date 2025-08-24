package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.domain.model.ChatMessage
import com.jafforge.pocketllm.domain.model.ModelType
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun initializeModel(modelType: ModelType): Boolean
    suspend fun generateResponse(prompt: String, temperature: Float = 0.7f): Flow<String>
    suspend fun isModelInitialized(): Boolean
    fun cleanup()
}