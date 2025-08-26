package com.jafforge.pocketllm.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class GenerationStats(
    val responseTimeMs: Long = 0L,
    val temperature: Float = 0.7f,
    val estimatedTokens: Int = 0,
    val wordCount: Int = 0,
    val characterCount: Int = 0,
    val messageNumber: Int = 1,
    val modelType: String = "",
    val sessionStartTime: Long = System.currentTimeMillis(),
    val totalSessionMessages: Int = 1,
    val averageResponseTime: Long = 0L
) {
    val responseTimeSeconds: String
        get() = "%.1fs".format(responseTimeMs / 1000.0)
    
    val creativityLevel: CreativityLevel
        get() = when {
            temperature <= 0.3f -> CreativityLevel.LOW
            temperature <= 0.7f -> CreativityLevel.MEDIUM
            temperature <= 1.2f -> CreativityLevel.HIGH
            else -> CreativityLevel.MAXIMUM
        }
    
    val sessionDurationMinutes: Long
        get() = (System.currentTimeMillis() - sessionStartTime) / 60000
}

@Serializable
enum class CreativityLevel(val displayName: String, val emoji: String) {
    LOW("Focused", "🎯"),
    MEDIUM("Balanced", "⚖️"),
    HIGH("Creative", "🎨"),
    MAXIMUM("Wild", "🌟")
}

@Serializable
data class ThinkingState(
    val message: String,
    val emoji: String,
    val elapsedMs: Long = 0L
) {
    companion object {
        private val thinkingStates = listOf(
            ThinkingState("Thinking", "🧠"),
            ThinkingState("Brainstorming", "💡"),
            ThinkingState("Resonating", "🌊"),
            ThinkingState("Crafting response", "✍️"),
            ThinkingState("Processing", "⚡"),
            ThinkingState("Analyzing", "🔍"),
            ThinkingState("Contemplating", "🤔"),
            ThinkingState("Synthesizing", "🧬"),
            ThinkingState("Formulating", "⚗️"),
            ThinkingState("Weaving words", "🕸️")
        )
        
        fun random(): ThinkingState = thinkingStates.random()
        
        fun forCreativity(temperature: Float): ThinkingState {
            return when {
                temperature <= 0.3f -> thinkingStates.filter { it.message in listOf("Analyzing", "Processing", "Thinking") }.random()
                temperature <= 0.7f -> thinkingStates.filter { it.message in listOf("Contemplating", "Crafting response", "Formulating") }.random()
                temperature <= 1.2f -> thinkingStates.filter { it.message in listOf("Brainstorming", "Resonating", "Synthesizing") }.random()
                else -> thinkingStates.filter { it.message in listOf("Weaving words", "Resonating") }.random()
            }
        }
    }
}