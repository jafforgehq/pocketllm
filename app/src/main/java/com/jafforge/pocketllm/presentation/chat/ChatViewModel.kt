package com.jafforge.pocketllm.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.model.ChatMessage
import com.jafforge.pocketllm.domain.model.GenerationStats
import com.jafforge.pocketllm.domain.model.ThinkingState
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.domain.usecase.InitializeChatUseCase
import com.jafforge.pocketllm.domain.usecase.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val initializeChatUseCase: InitializeChatUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ChatUiEvent>()
    val uiEvent: SharedFlow<ChatUiEvent> = _uiEvent.asSharedFlow()
    
    private var sessionStartTime = System.currentTimeMillis()
    private var messageCounter = 0
    private var totalResponseTime = 0L

    init {
        initializeChat()
    }

    private fun initializeChat() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializing = true) }
            
            try {
                val initialized = initializeChatUseCase()
                if (initialized) {
                    _uiState.update { 
                        it.copy(
                            isInitializing = false,
                            isModelReady = true,
                            messages = listOf(
                                ChatMessage(
                                    content = "Hey there! What would you like to chat about?",
                                    isUser = false,
                                    generationStats = GenerationStats(
                                        messageNumber = ++messageCounter,
                                        sessionStartTime = sessionStartTime,
                                        totalSessionMessages = 1
                                    )
                                )
                            )
                        )
                    }
                } else {
                    _uiState.update { it.copy(isInitializing = false) }
                    _uiEvent.emit(ChatUiEvent.NavigateToModelPicker)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isInitializing = false) }
                _uiEvent.emit(ChatUiEvent.ShowError("Failed to initialize chat: ${e.message}"))
            }
        }
    }

    fun onAction(action: ChatAction) {
        when (action) {
            is ChatAction.SendMessage -> sendMessage(action.message)
            ChatAction.ClearChat -> clearChat()
            ChatAction.ChangeModel -> changeModel()
        }
    }

    private fun sendMessage(message: String) {
        if (message.isBlank() || _uiState.value.isGenerating) return

        messageCounter++
        val userMessage = ChatMessage(content = message.trim(), isUser = true)
        _uiState.update { 
            it.copy(
                messages = it.messages + userMessage,
                isGenerating = true
            )
        }

        viewModelScope.launch {
            // Get current temperature for this generation
            val currentTemp = settingsRepository.getTemperature().first()
            val thinkingState = ThinkingState.forCreativity(currentTemp)
            
            // Add AI message with thinking state
            val aiMessageId = "ai_${System.currentTimeMillis()}"
            val aiMessage = ChatMessage(
                id = aiMessageId,
                content = "",
                isUser = false,
                isComplete = false,
                thinkingState = thinkingState
            )
            _uiState.update { 
                it.copy(messages = it.messages + aiMessage)
            }

            val startTime = System.currentTimeMillis()
            
            // Update thinking state with timer
            startThinkingTimer(aiMessageId, startTime)
            
            try {
                sendMessageUseCase(message)
                    .collect { fullResponse ->
                        val responseTime = System.currentTimeMillis() - startTime
                        totalResponseTime += responseTime
                        
                        // Record response time in settings
                        settingsRepository.recordResponseTime(responseTime)
                        
                        // Record token usage in settings
                        val estimatedTokens = estimateTokens(fullResponse)
                        settingsRepository.incrementTokensUsed(estimatedTokens)
                        
                        // Create generation stats
                        val stats = GenerationStats(
                            responseTimeMs = responseTime,
                            temperature = currentTemp,
                            estimatedTokens = estimatedTokens,
                            wordCount = fullResponse.split(" ").size,
                            characterCount = fullResponse.length,
                            messageNumber = messageCounter,
                            modelType = "MediaPipe LLM",
                            sessionStartTime = sessionStartTime,
                            totalSessionMessages = _uiState.value.messages.count { !it.isUser },
                            averageResponseTime = totalResponseTime / messageCounter
                        )
                        
                        // Simulate streaming with stats
                        simulateStreamingResponseWithStats(aiMessageId, fullResponse, stats)
                    }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isGenerating = false,
                        messages = it.messages.dropLast(1)
                    )
                }
                _uiEvent.emit(ChatUiEvent.ShowError("Failed to generate response: ${e.message}"))
            }
        }
    }
    
    private fun estimateTokens(text: String): Int {
        // Rough estimation: average of 1.3 tokens per word
        return (text.split(" ").size * 1.3).toInt()
    }
    
    private fun startThinkingTimer(messageId: String, startTime: Long) {
        viewModelScope.launch {
            while (_uiState.value.isGenerating) {
                val elapsed = System.currentTimeMillis() - startTime
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.map { msg ->
                            if (msg.id == messageId && msg.thinkingState != null) {
                                msg.copy(
                                    thinkingState = msg.thinkingState.copy(elapsedMs = elapsed)
                                )
                            } else {
                                msg
                            }
                        }
                    )
                }
                delay(100) // Update every 100ms
            }
        }
    }
    
    private suspend fun simulateStreamingResponseWithStats(
        messageId: String, 
        fullResponse: String, 
        stats: GenerationStats
    ) {
        val words = fullResponse.split(" ")
        var currentText = ""
        
        words.forEachIndexed { index, word ->
            currentText += if (index == 0) word else " $word"
            
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id == messageId) {
                            msg.copy(
                                content = currentText,
                                isComplete = index == words.size - 1,
                                generationStats = if (index == words.size - 1) stats else null,
                                thinkingState = null // Clear thinking state when streaming
                            )
                        } else {
                            msg
                        }
                    },
                    isGenerating = index < words.size - 1
                )
            }
            
            // Add a small delay between words for typing effect
            if (index < words.size - 1) {
                delay(50) // 50ms delay between words
            }
        }
    }

    private fun clearChat() {
        // Reset session stats
        sessionStartTime = System.currentTimeMillis()
        messageCounter = 0
        totalResponseTime = 0L
        
        _uiState.update { 
            it.copy(
                messages = listOf(
                    ChatMessage(
                        content = "Fresh start! What's next?",
                        isUser = false,
                        generationStats = GenerationStats(
                            messageNumber = ++messageCounter,
                            sessionStartTime = sessionStartTime,
                            totalSessionMessages = 1
                        )
                    )
                )
            )
        }
    }

    private fun changeModel() {
        viewModelScope.launch {
            _uiEvent.emit(ChatUiEvent.NavigateToModelPicker)
        }
    }
    
}

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isInitializing: Boolean = false,
    val isModelReady: Boolean = false,
    val isGenerating: Boolean = false,
    val error: String? = null
)

sealed interface ChatAction {
    data class SendMessage(val message: String) : ChatAction
    data object ClearChat : ChatAction
    data object ChangeModel : ChatAction
}

sealed interface ChatUiEvent {
    data object NavigateToModelPicker : ChatUiEvent
    data class ShowError(val message: String) : ChatUiEvent
}