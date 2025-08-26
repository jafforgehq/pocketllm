package com.jafforge.pocketllm.domain.model

enum class Difficulty(val displayName: String, val color: String) {
    BEGINNER("Beginner", "#4CAF50"),
    INTERMEDIATE("Intermediate", "#FF9800"), 
    ADVANCED("Advanced", "#F44336")
}

enum class ContentType {
    TEXT,
    INTERACTIVE_PARAMETER,
    CHAT_EXAMPLE,
    COMPARISON,
    TIPS
}

data class LearningExample(
    val prompt: String,
    val response: String,
    val explanation: String
)

data class LearningSection(
    val title: String,
    val content: String,
    val type: ContentType = ContentType.TEXT,
    val examples: List<LearningExample> = emptyList(),
    val tips: List<String> = emptyList()
)

data class LearningModule(
    val id: String,
    val title: String,
    val description: String,
    val icon: String, // Material icon name or emoji
    val estimatedTime: Int, // in minutes
    val difficulty: Difficulty,
    val sections: List<LearningSection>,
    val isCompleted: Boolean = false
) {
    val formattedTime: String
        get() = when {
            estimatedTime < 60 -> "${estimatedTime}min"
            else -> "${estimatedTime / 60}h ${estimatedTime % 60}m"
        }
}