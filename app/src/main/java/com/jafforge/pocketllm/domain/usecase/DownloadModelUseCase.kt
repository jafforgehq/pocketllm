package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class DownloadModelUseCase @Inject constructor(
    private val modelRepository: ModelRepository
) {
    suspend operator fun invoke(modelType: ModelType): Flow<Int> {
        return modelRepository.downloadModel(modelType)
    }
}