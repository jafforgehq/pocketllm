package com.jafforge.pocketllm.data.repository

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.jafforge.pocketllm.domain.exception.ModelInitializationException
import com.jafforge.pocketllm.domain.model.ModelSettings
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.GenerationResult
import com.jafforge.pocketllm.domain.repository.ModelRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelRepository: ModelRepository
) : ChatRepository {

    private var llmInference: LlmInference? = null
    private var currentSession: LlmInferenceSession? = null
    private var isInitializing = false
    private val initializationMutex = Mutex()
    private var currentSettings = ModelSettings.DEFAULT

    override suspend fun initializeModel() {
        initializationMutex.withLock {
            try {
                if (isInitializing) {
                    throw ModelInitializationException("Model initialization already in progress")
                }

                isInitializing = true

                val modelPath = modelRepository.getModelPath()
                    ?: throw ModelInitializationException("Model file not found")

                currentSession?.close()
                currentSession = null

                llmInference?.close()
                llmInference = null

                llmInference = LlmInference.createFromOptions(
                    context,
                    LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelPath)
                        .setMaxTokens(currentSettings.maxTokens)
                        .build()
                )

                createNewSession()
            } catch (e: Exception) {
                val wrapped = if (e is ModelInitializationException) {
                    e
                } else {
                    ModelInitializationException(
                        message = e.message ?: "Failed to initialize model",
                        cause = e
                    )
                }
                throw wrapped
            } finally {
                isInitializing = false
            }
        }
    }

    override suspend fun updateSettings(settings: ModelSettings) {
        currentSettings = settings
        // Only recreate session if model is already initialized
        if (llmInference != null) {
            createNewSession()
        }
    }

    private fun createNewSession() {
        val inference = llmInference ?: return

        try {
            currentSession?.close()
            currentSession = null

            val sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(currentSettings.temperature)
                .setTopK(currentSettings.topK)
                .setTopP(currentSettings.topP)
                .build()

            currentSession = LlmInferenceSession.createFromOptions(inference, sessionOptions)
        } catch (_: Exception) {
            currentSession = null
        }
    }

    override suspend fun generateResponse(prompt: String): Flow<GenerationResult> = flow {
        val session = currentSession ?: throw IllegalStateException("Session not initialized")

        try {
            val startTime = System.currentTimeMillis()

            session.addQueryChunk(prompt)
            val rawResponse = session.generateResponse()
            val cleanedResponse = cleanResponse(rawResponse)

            val endTime = System.currentTimeMillis()
            val generationTimeMs = endTime - startTime

            val finalResponse = cleanedResponse.ifBlank {
                rawResponse.ifBlank {
                    "I apologize, but I couldn't generate a proper response."
                }
            }

            val tokenCount = estimateTokenCount(finalResponse)

            emit(GenerationResult(
                text = finalResponse,
                generationTimeMs = generationTimeMs,
                tokenCount = tokenCount
            ))
        } catch (e: Exception) {
            throw e
        }
    }.flowOn(Dispatchers.IO)

    private fun estimateTokenCount(text: String): Int {
        return (text.split(Regex("\\s+")).size * 1.3).toInt()
    }

    private fun cleanResponse(response: String): String {
        return response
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
        } catch (_: Exception) {
        }
        currentSession = null

        try {
            llmInference?.close()
        } catch (_: Exception) {
        }
        llmInference = null

        isInitializing = false
    }
}
