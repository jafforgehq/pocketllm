package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(message: String): Flow<String> {
        val temperature = settingsRepository.getTemperature().first()
        return chatRepository.generateResponse(message, temperature)
    }
}