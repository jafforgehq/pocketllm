package com.jafforge.pocketllm.domain.model

data class DeviceCapability(
    val totalRamMB: Long,
    val availableRamMB: Long,
    val cpuCores: Int
) {
    fun canRunModel(modelType: ModelType): Boolean {
        return totalRamMB >= modelType.minRamGB * 1024
    }

    fun getRecommendedModel(): ModelType {
        return ModelType.QWEN_2_5_3B
    }
}