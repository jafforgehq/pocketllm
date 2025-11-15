package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(message: String): Flow<String> {
        return chatRepository.generateResponse(message)
    }
}
