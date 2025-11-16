package com.jafforge.pocketllm.domain.model

data class ModelSettings(
    val temperature: Float = 0.7f,
    val topK: Int = 40,
    val topP: Float = 0.95f,
    val maxTokens: Int = 1024
) {
    companion object {
        val DEFAULT = ModelSettings()

        const val MIN_TEMPERATURE = 0.0f
        const val MAX_TEMPERATURE = 1.0f

        const val MIN_TOP_K = 1
        const val MAX_TOP_K = 100

        const val MIN_TOP_P = 0.0f
        const val MAX_TOP_P = 1.0f

        const val MIN_MAX_TOKENS = 128
        const val MAX_MAX_TOKENS = 2048
    }
}

data class GenerationStats(
    val generationTimeMs: Long = 0,
    val tokensGenerated: Int = 0,
    val tokensPerSecond: Float = 0f
) {
    companion object {
        fun calculate(timeMs: Long, tokenCount: Int): GenerationStats {
            val tokensPerSec = if (timeMs > 0) {
                (tokenCount * 1000f) / timeMs
            } else {
                0f
            }
            return GenerationStats(
                generationTimeMs = timeMs,
                tokensGenerated = tokenCount,
                tokensPerSecond = tokensPerSec
            )
        }
    }
}
