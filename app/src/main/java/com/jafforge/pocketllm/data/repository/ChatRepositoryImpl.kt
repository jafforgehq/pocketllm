package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.model.PromptFormat
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) : ChatRepository {

    private var llmInference: LlmInference? = null
    private var currentSession: LlmInferenceSession? = null
    private var isInitializing = false
    private var currentModelType: ModelType? = null
    private var currentTemperature: Float = 0.7f
    private val initializationMutex = Mutex()

    override suspend fun initializeModel(modelType: ModelType): Boolean {
        return initializeModelWithTemperature(modelType, currentTemperature)
    }

    private suspend fun initializeModelWithTemperature(modelType: ModelType, temperature: Float): Boolean {
        return initializationMutex.withLock {
            try {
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
                
                try {
                    currentSession?.close()
                } catch (e: Exception) {
                }
                currentSession = null
                
                try {
                    llmInference?.close()
                } catch (e: Exception) {
                }
                llmInference = null
                
                val maxTokens = settingsRepository.getMaxTokens().first()
                llmInference = LlmInference.createFromOptions(
                    context,
                    LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelFile.absolutePath)
                        .setMaxTokens(maxTokens)
                        .build()
                )
                
                val topK = settingsRepository.getTopK().first()
                val topP = settingsRepository.getTopP().first()
                createNewSession(temperature, topK, topP)
                
                isInitializing = false
                true
            } catch (e: Exception) {
                isInitializing = false
                false
            }
        }
    }
    
    private fun createNewSession(temperature: Float, topK: Int = 40, topP: Float = 0.95f) {
        val inference = llmInference ?: return
        
        try {
            currentSession?.let { session ->
                try {
                    session.close()
                } catch (e: Exception) {
                }
            }
            currentSession = null
            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(temperature)
                .setTopK(topK)
                .setTopP(topP)
                .build()
                
            currentSession = LlmInferenceSession.createFromOptions(inference, sessionOptions)
            currentTemperature = temperature
        } catch (e: Exception) {
            currentSession = null
        }
    }

    override suspend fun generateResponse(prompt: String, temperature: Float): Flow<String> = flow {
        if (temperature != currentTemperature) {
            val topK = settingsRepository.getTopK().first()
            val topP = settingsRepository.getTopP().first()
            createNewSession(temperature, topK, topP)
        }
        
        val session = currentSession ?: throw IllegalStateException("Session not initialized")
        
        try {
            val formattedPrompt = formatPromptForModel(prompt)
            session.addQueryChunk(formattedPrompt)
            
            val rawResponse = session.generateResponse()
            val cleanedResponse = cleanResponse(rawResponse)
            
            if (cleanedResponse.isBlank()) {
                val fallbackResponse = rawResponse.takeIf { it.isNotBlank() } ?: "I apologize, but I couldn't generate a proper response."
                emit(fallbackResponse)
            } else {
                emit(cleanedResponse)
            }
        } catch (e: Exception) {
            throw e
        }
    }.flowOn(Dispatchers.IO)
    
    private fun formatPromptForModel(prompt: String): String {
        val model = currentModelType ?: return prompt
        return when (model.promptFormat) {
            PromptFormat.GEMMA -> {
                "<start_of_turn>user\n$prompt<end_of_turn>\n<start_of_turn>model\n"
            }
            PromptFormat.LLAMA -> {
                "<|begin_of_text|><|start_header_id|>user<|end_header_id|>\n\n$prompt<|eot_id|><|start_header_id|>assistant<|end_header_id|>\n\n"
            }
            PromptFormat.MISTRAL -> {
                "[INST] $prompt [/INST]"
            }
            PromptFormat.DIRECT -> {
                prompt
            }
        }
    }
    
    private fun cleanResponse(response: String): String {
        val model = currentModelType ?: return response.trim()
        
        var cleaned = response
        
        when (model.promptFormat) {
            PromptFormat.GEMMA -> {
                cleaned = cleaned
                    .replace("<end_of_turn>", "")
                    .replace("<start_of_turn>model\n", "")
                    .replace("<start_of_turn>model", "")
            }
            PromptFormat.LLAMA -> {
                cleaned = cleaned
                    .replace("<|eot_id|>", "")
                    .replace("<|end_of_text|>", "")
                    .replace(Regex("<\\|start_header_id\\|>.*?<\\|end_header_id\\|>"), "")
            }
            PromptFormat.MISTRAL -> {
                cleaned = cleaned
                    .replace("[/INST]", "")
                    .replace(Regex("\\[INST\\].*?\\[/INST\\]"), "")
            }
            PromptFormat.DIRECT -> {
            }
        }
        
        return cleaned
            .trim()
            .replace(Regex("\\s+"), " ")
    }
    

    override suspend fun isModelInitialized(): Boolean {
        return llmInference != null && currentSession != null && !isInitializing
    }

    override fun cleanup() {
        try {
            currentSession?.close()
        } catch (e: Exception) {
        }
        currentSession = null
        
        try {
            llmInference?.close()
        } catch (e: Exception) {
        }
        llmInference = null
        
        isInitializing = false
    }
}