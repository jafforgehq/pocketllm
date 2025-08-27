package com.jafforge.pocketllm.domain.repository

import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import kotlinx.coroutines.flow.Flow

interface ModelRepository {
    fun getAvailableModels(): Flow<List<ModelInfo>>
    suspend fun downloadModel(modelType: ModelType): Flow<Int> // Progress flow
    suspend fun selectModel(modelType: ModelType)
    suspend fun getSelectedModel(): ModelType?
    suspend fun isModelDownloaded(modelType: ModelType): Boolean
    suspend fun deleteModel(modelType: ModelType): Boolean
    suspend fun getModelPath(modelType: ModelType): String?
    suspend fun isLicenseAccepted(modelType: ModelType): Boolean
    suspend fun acceptLicense(modelType: ModelType)
    suspend fun setHuggingFaceToken(token: String)
    suspend fun getHuggingFaceToken(): String?
    suspend fun clearHuggingFaceToken()
    
    // Download control methods
    suspend fun pauseDownload()
    suspend fun resumeDownload()
    suspend fun cancelDownload()
}