package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.presentation.settings.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getThemeMode(): Flow<ThemeMode>
    suspend fun updateThemeMode(theme: ThemeMode)
    
    fun getTemperature(): Flow<Float>
    suspend fun updateTemperature(temperature: Float)
    
    fun getCurrentModel(): Flow<String>
    suspend fun updateCurrentModel(model: String)
    
    fun getTotalTokensUsed(): Flow<Int>
    suspend fun incrementTokensUsed(tokens: Int)
    
    fun getAverageResponseTime(): Flow<Int>
    suspend fun recordResponseTime(timeMs: Long)
}