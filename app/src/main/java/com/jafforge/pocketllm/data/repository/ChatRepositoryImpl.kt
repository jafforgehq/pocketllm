package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.jafforge.pocketllm.domain.exception.ModelInitializationException
import com.jafforge.pocketllm.domain.exception.NoActiveModelException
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
    private var currentModelFile: File? = null
    private var currentMaxTokens: Int = 1024
    private var currentTopK: Int = 40
    private var currentTopP: Float = 0.95f
    private val initializationMutex = Mutex()

    override suspend fun initializeModel(modelType: ModelType) {
        initializeModelWithTemperature(modelType, currentTemperature)
    }

    private suspend fun initializeModelWithTemperature(modelType: ModelType, temperature: Float) {
        initializationMutex.withLock {
            try {
                if (isInitializing) {
                    throw ModelInitializationException("Model initialization already in progress.")
                }

                isInitializing = true
                currentModelType = modelType
                currentTemperature = temperature

                val modelsDir = File(context.filesDir, "models")
                val modelFile = File(modelsDir, modelType.fileName)

                if (!modelFile.exists()) {
                    throw NoActiveModelException()
                }

                currentModelFile = modelFile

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
                currentMaxTokens = maxTokens
                llmInference = LlmInference.createFromOptions(
                    context,
                    LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelFile.absolutePath)
                        .setMaxTokens(maxTokens)
                        .build()
                )
                
                val topK = settingsRepository.getTopK().first()
                val topP = settingsRepository.getTopP().first()
                currentTopK = topK
                currentTopP = topP
                createNewSession(temperature, topK, topP)
            } catch (e: Exception) {
                val wrapped = if (e is ModelInitializationException) {
                    e
                } else {
                    ModelInitializationException(
                        message = e.message ?: "Failed to initialize model.",
                        cause = e
                    )
                }
                throw wrapped
            } finally {
                isInitializing = false
            }
        }
    }

    private suspend fun refreshSessionIfNeeded() {
        initializationMutex.withLock {
            val modelType = currentModelType ?: return
            val modelFile = currentModelFile ?: return

            val latestMaxTokens = settingsRepository.getMaxTokens().first()
            val latestTopK = settingsRepository.getTopK().first()
            val latestTopP = settingsRepository.getTopP().first()

            val needsNewInference = latestMaxTokens != currentMaxTokens
            val needsNewSession = needsNewInference || latestTopK != currentTopK || latestTopP != currentTopP

            if (!needsNewSession) return

            try {
                currentSession?.close()
            } catch (e: Exception) {
            }
            currentSession = null

            if (needsNewInference) {
                try {
                    llmInference?.close()
                } catch (e: Exception) {
                }

                llmInference = LlmInference.createFromOptions(
                    context,
                    LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelFile.absolutePath)
                        .setMaxTokens(latestMaxTokens)
                        .build()
                )
                currentMaxTokens = latestMaxTokens
            }

            currentTopK = latestTopK
            currentTopP = latestTopP
            createNewSession(currentTemperature, currentTopK, currentTopP)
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
            currentTopK = topK
            currentTopP = topP
            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(temperature)
                .setTopK(topK)
                .setTopP(topP)
                .build()
                
            currentSession = LlmInferenceSession.createFromOptions(inference, sessionOptions)
            currentTemperature = temperature
        } catch (_: Exception) {
            currentSession = null
        }
    }

    override suspend fun generateResponse(prompt: String, temperature: Float): Flow<String> = flow {
        refreshSessionIfNeeded()

        if (temperature != currentTemperature) {
            currentTemperature = temperature
            createNewSession(temperature, currentTopK, currentTopP)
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
            PromptFormat.DIRECT,
            PromptFormat.REASONING -> prompt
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
            PromptFormat.REASONING -> {
                cleaned = cleaned
                    .replace(Regex("<think>.*?</think>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "")
                    .replace(Regex("</?think>", RegexOption.IGNORE_CASE), "")
            }
            PromptFormat.DIRECT -> Unit
        }

        return cleaned
            .replace(Regex("[\\p{C}&&[^\\n\\r\\t]]"), "")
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
        currentModelFile = null
        
        isInitializing = false
    }
}
