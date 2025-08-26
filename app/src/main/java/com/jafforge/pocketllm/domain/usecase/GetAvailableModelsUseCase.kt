package com.jafforge.pocketllm.domain.usecase

import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.repository.DeviceRepository
import com.jafforge.pocketllm.domain.repository.ModelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class GetAvailableModelsUseCase @Inject constructor(
    private val modelRepository: ModelRepository,
    private val deviceRepository: DeviceRepository
) {
    suspend operator fun invoke(): Flow<List<ModelInfo>> {
        return combine(
            modelRepository.getAvailableModels(),
            flow { emit(deviceRepository.getDeviceCapability()) }
        ) { models, deviceCapability ->
            val recommendedModel = deviceCapability.getRecommendedModel()
            val selectedModel = modelRepository.getSelectedModel()
            models.map { modelInfo ->
                modelInfo.copy(
                    isRecommended = modelInfo.type == recommendedModel,
                    canRun = deviceCapability.canRunModel(modelInfo.type),
                    isSelected = modelInfo.type == selectedModel
                )
            }
        }
    }
}