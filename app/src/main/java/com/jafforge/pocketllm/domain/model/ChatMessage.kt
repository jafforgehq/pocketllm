package com.jafforge.pocketllm.domain.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val isComplete: Boolean = true,
    val generationStats: GenerationStats? = null,
    val thinkingState: ThinkingState? = null
) {
    val formattedTime: String
        get() = Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    
    val hasStats: Boolean
        get() = generationStats != null && !isUser
        
    val isThinking: Boolean
        get() = !isUser && !isComplete && thinkingState != null
}