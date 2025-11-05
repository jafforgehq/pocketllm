package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.exception.NoActiveModelException
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.ModelRepository
import javax.inject.Inject

class InitializeChatUseCase @Inject constructor(
    private val chatRepository: ChatRepository,
    private val modelRepository: ModelRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val selectedModel = modelRepository.getSelectedModel()
        return if (selectedModel != null && modelRepository.isModelDownloaded(selectedModel)) {
            runCatching { chatRepository.initializeModel(selectedModel) }
        } else {
            Result.failure(NoActiveModelException())
        }
    }
}
