package com.jafforge.pocketllm.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.model.ChatMessage
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.usecase.InitializeChatUseCase
import com.jafforge.pocketllm.domain.usecase.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val initializeChatUseCase: InitializeChatUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val settingsRepository: com.jafforge.pocketllm.data.repository.SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ChatUiEvent>()
    val uiEvent: SharedFlow<ChatUiEvent> = _uiEvent.asSharedFlow()

    val modelSettings = settingsRepository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        com.jafforge.pocketllm.domain.model.ModelSettings.DEFAULT
    )

    init {
        initializeChat()
    }

    private fun initializeChat() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializing = true, error = null) }

            // Load and apply saved settings first
            val savedSettings = modelSettings.value
            chatRepository.updateSettings(savedSettings)

            initializeChatUseCase()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isInitializing = false,
                            isModelReady = true,
                            error = null
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isInitializing = false,
                            isModelReady = false,
                            error = throwable.message
                        )
                    }
                    _uiEvent.emit(
                        ChatUiEvent.ShowError(
                            throwable.message ?: "Failed to initialize chat"
                        )
                    )
                }
        }
    }

    fun onAction(action: ChatAction) {
        when (action) {
            is ChatAction.SendMessage -> sendMessage(action.message)
            ChatAction.ClearChat -> clearChat()
            ChatAction.OpenSettings -> _uiState.update { it.copy(showSettings = true) }
            ChatAction.CloseSettings -> _uiState.update { it.copy(showSettings = false) }
            is ChatAction.SaveSettings -> saveSettings(action.settings)
        }
    }

    private fun saveSettings(settings: com.jafforge.pocketllm.domain.model.ModelSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(settings)
            chatRepository.updateSettings(settings)
            _uiEvent.emit(ChatUiEvent.ShowError("Settings saved! Changes will apply to new messages."))
        }
    }

    private fun sendMessage(message: String) {
        if (message.isBlank() || _uiState.value.isGenerating) return

        val userMessage = ChatMessage(content = message.trim(), isUser = true)
        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                isGenerating = true
            )
        }

        viewModelScope.launch {
            val aiMessageId = "ai_${System.currentTimeMillis()}"
            val aiMessage = ChatMessage(
                id = aiMessageId,
                content = "",
                isUser = false,
                isComplete = false
            )
            _uiState.update {
                it.copy(messages = it.messages + aiMessage)
            }

            try {
                sendMessageUseCase(message)
                    .collect { result ->
                        simulateStreamingResponse(aiMessageId, result.text, result.generationTimeMs, result.tokenCount)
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

    private suspend fun simulateStreamingResponse(
        messageId: String,
        fullResponse: String,
        generationTimeMs: Long,
        tokenCount: Int
    ) {
        val words = fullResponse.split(" ")
        val totalWords = words.size
        var currentText = ""

        words.forEachIndexed { index, word ->
            currentText += if (index == 0) word else " $word"

            val isLastWord = index == totalWords - 1
            val shouldUpdate = isLastWord || index % 3 == 0

            if (shouldUpdate) {
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.map { msg ->
                            if (msg.id == messageId) {
                                msg.copy(
                                    content = currentText,
                                    isComplete = isLastWord,
                                    generationTimeMs = if (isLastWord) generationTimeMs else null,
                                    tokensGenerated = if (isLastWord) tokenCount else null
                                )
                            } else {
                                msg
                            }
                        },
                        isGenerating = !isLastWord
                    )
                }

                if (!isLastWord) {
                    delay(30)
                }
            }
        }
    }

    private fun clearChat() {
        _uiState.update {
            it.copy(messages = emptyList())
        }
    }

    override fun onCleared() {
        super.onCleared()
        chatRepository.cleanup()
    }
}

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isInitializing: Boolean = false,
    val isModelReady: Boolean = false,
    val isGenerating: Boolean = false,
    val error: String? = null,
    val showSettings: Boolean = false
)

sealed interface ChatAction {
    data class SendMessage(val message: String) : ChatAction
    data object ClearChat : ChatAction
    data object OpenSettings : ChatAction
    data object CloseSettings : ChatAction
    data class SaveSettings(val settings: com.jafforge.pocketllm.domain.model.ModelSettings) : ChatAction
}

sealed interface ChatUiEvent {
    data class ShowError(val message: String) : ChatUiEvent
}
