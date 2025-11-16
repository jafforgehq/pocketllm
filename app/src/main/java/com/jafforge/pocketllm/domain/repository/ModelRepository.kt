package com.jafforge.pocketllm.domain.repository

import kotlinx.coroutines.flow.Flow

interface ModelRepository {
    suspend fun isModelDownloaded(): Boolean
    suspend fun downloadModel(): Flow<Result<Int>>
    suspend fun getModelPath(): String?
    suspend fun setHuggingFaceToken(token: String)
    suspend fun getHuggingFaceToken(): String?
}
