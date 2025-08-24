package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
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
    private var currentSession: LlmInferenceSession? = null
    private var isInitializing = false
    private var currentModelType: ModelType? = null
    private var currentTemperature: Float = 0.7f

    override suspend fun initializeModel(modelType: ModelType): Boolean {
        return initializeModelWithTemperature(modelType, currentTemperature)
    }

    private suspend fun initializeModelWithTemperature(modelType: ModelType, temperature: Float): Boolean {
        return try {
            if (isInitializing) return false
            
            isInitializing = true
            currentModelType = modelType
            currentTemperature = temperature
            
            val modelsDir = File(context.filesDir, "models")
            val modelFile = File(modelsDir, modelType.fileName)
            
            if (!modelFile.exists()) {
                isInitializing = false
                return false
            }
            
            // Close existing resources
            currentSession?.close()
            llmInference?.close()
            
            // Create base LlmInference (without temperature - handled by session)
            llmInference = LlmInference.createFromOptions(
                context,
                LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(modelFile.absolutePath)
                    .setMaxTokens(1024)
                    .build()
            )
            
            // Create session with temperature control
            createNewSession(temperature)
            
            isInitializing = false
            true
        } catch (e: Exception) {
            isInitializing = false
            e.printStackTrace()
            false
        }
    }
    
    private fun createNewSession(temperature: Float) {
        val inference = llmInference ?: return
        
        currentSession?.close()
        currentSession = LlmInferenceSession.createFromOptions(
            inference,
            LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(temperature)
                .build()
        )
        currentTemperature = temperature
    }

    override suspend fun generateResponse(prompt: String, temperature: Float): Flow<String> = flow {
        // Check if temperature has changed - if so, create new session
        if (temperature != currentTemperature) {
            createNewSession(temperature)
        }
        
        val session = currentSession ?: throw IllegalStateException("Session not initialized")
        
        try {
            // Add the prompt to the session and generate response
            session.addQueryChunk(prompt)
            val response = session.generateResponse()
            emit(response)
        } catch (e: Exception) {
            throw e
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun isModelInitialized(): Boolean {
        return llmInference != null && currentSession != null && !isInitializing
    }

    override fun cleanup() {
        currentSession?.close()
        currentSession = null
        llmInference?.close()
        llmInference = null
    }
}