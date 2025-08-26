package com.jafforge.pocketllm.domain.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Serializable
data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val messages: List<ChatMessage> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val modelName: String = "Unknown Model"
) {
    val formattedDate: String
        get() = Instant.ofEpochMilli(updatedAt)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm"))
    
    val messageCount: Int
        get() = messages.size
    
    val lastUserMessage: String?
        get() = messages.lastOrNull { it.isUser }?.content
    
    val preview: String
        get() = lastUserMessage?.take(100) ?: "No messages"
}