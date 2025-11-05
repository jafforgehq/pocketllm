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
        return when {
            totalRamMB >= 6 * 1024 -> ModelType.QWEN_2_5_3B // 6GB+ RAM -> Larger multilingual model
            totalRamMB >= 5 * 1024 -> ModelType.DEEPSEEK_R1_QWEN_1_5B_Q8 // 5GB+ RAM -> Reasoning-focused DeepSeek variant
            totalRamMB >= 4 * 1024 -> ModelType.GEMMA_3N_E2B_IT // 4GB+ RAM -> Newest, most efficient model
            totalRamMB >= 3 * 1024 -> ModelType.GEMMA3_1B_IT_Q8 // 3GB+ RAM -> Higher quality Gemma3
            totalRamMB >= 2 * 1024 -> ModelType.GEMMA3_1B_IT_Q4 // 2GB+ RAM -> Efficient Gemma3
            else -> ModelType.GEMMA3_1B_IT_Q4 // Fallback to smallest model
        }
    }
}
