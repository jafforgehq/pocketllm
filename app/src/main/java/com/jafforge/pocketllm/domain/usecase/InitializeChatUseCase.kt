package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.repository.ChatRepository
import javax.inject.Inject

class InitializeChatUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        return runCatching { chatRepository.initializeModel() }
    }
}
