package com.jafforge.pocketllm.domain.model

data class ModelInfo(
    val type: ModelType,
    val isDownloaded: Boolean,
    val isRecommended: Boolean,
    val canRun: Boolean,
    val downloadProgress: Int = 0,
    val isDownloading: Boolean = false,
    val isSelected: Boolean = false,
    val errorMessage: String? = null
)
