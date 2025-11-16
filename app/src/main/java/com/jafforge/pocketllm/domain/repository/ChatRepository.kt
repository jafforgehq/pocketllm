package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.domain.model.ModelSettings
import kotlinx.coroutines.flow.Flow

data class GenerationResult(
    val text: String,
    val generationTimeMs: Long,
    val tokenCount: Int
)

interface ChatRepository {
    suspend fun initializeModel()
    suspend fun updateSettings(settings: ModelSettings)
    suspend fun generateResponse(prompt: String): Flow<GenerationResult>
    suspend fun isModelInitialized(): Boolean
    fun cleanup()
}
