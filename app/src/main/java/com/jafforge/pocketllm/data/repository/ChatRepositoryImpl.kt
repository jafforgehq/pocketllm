package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ChatRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ChatRepository {

    private var llmInference: LlmInference? = null
    private var isInitializing = false

    override suspend fun initializeModel(modelType: ModelType): Boolean {
        return try {
            if (isInitializing) return false
            
            isInitializing = true
            
            val modelsDir = File(context.filesDir, "models")
            val modelFile = File(modelsDir, modelType.fileName)
            
            if (!modelFile.exists()) {
                isInitializing = false
                return false
            }
            
            llmInference?.close()
            
            // Create LlmInference using the correct MediaPipe GenAI API
            // Based on MediaPipe GenAI 0.10.24 documentation
            llmInference = LlmInference.createFromOptions(
                context,
                LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelFile.absolutePath)
                    .build()
            )
            
            isInitializing = false
            true
        } catch (e: Exception) {
            isInitializing = false
            e.printStackTrace()
            false
        }
    }

    override suspend fun generateResponse(prompt: String): Flow<String> = flow {
        val inference = llmInference ?: throw IllegalStateException("Model not initialized")
        
        try {
            // Generate response using MediaPipe GenAI
            val response = inference.generateResponse(prompt)
            emit(response)
        } catch (e: Exception) {
            throw e
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun isModelInitialized(): Boolean {
        return llmInference != null && !isInitializing
    }

    override fun cleanup() {
        llmInference?.close()
        llmInference = null
    }
}