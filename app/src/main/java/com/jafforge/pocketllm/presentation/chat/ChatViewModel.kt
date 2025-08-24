package com.jafforge.pocketllm.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.model.ChatMessage
import com.jafforge.pocketllm.domain.usecase.InitializeChatUseCase
import com.jafforge.pocketllm.domain.usecase.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val initializeChatUseCase: InitializeChatUseCase,
    private val sendMessageUseCase: SendMessageUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ChatUiEvent>()
    val uiEvent: SharedFlow<ChatUiEvent> = _uiEvent.asSharedFlow()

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
                                    content = "Hello! How can I help you today?",
                                    isUser = false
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

        // Add user message
        val userMessage = ChatMessage(content = message.trim(), isUser = true)
        _uiState.update { 
            it.copy(
                messages = it.messages + userMessage,
                isGenerating = true
            )
        }

        // Add empty AI message for streaming updates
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

        viewModelScope.launch {
            try {
                sendMessageUseCase(message)
                    .collect { response ->
                        // Update the AI message with the response
                        _uiState.update { state ->
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == aiMessageId) {
                                        msg.copy(content = response, isComplete = true)
                                    } else {
                                        msg
                                    }
                                },
                                isGenerating = false
                            )
                        }
                    }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isGenerating = false,
                        messages = it.messages.dropLast(1) // Remove the empty AI message
                    )
                }
                _uiEvent.emit(ChatUiEvent.ShowError("Failed to generate response: ${e.message}"))
            }
        }
    }

    private fun clearChat() {
        _uiState.update { 
            it.copy(
                messages = listOf(
                    ChatMessage(
                        content = "Chat cleared. How can I help you?",
                        isUser = false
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

sealed class ChatAction {
    data class SendMessage(val message: String) : ChatAction()
    object ClearChat : ChatAction()
    object ChangeModel : ChatAction()
}

sealed class ChatUiEvent {
    object NavigateToModelPicker : ChatUiEvent()
    data class ShowError(val message: String) : ChatUiEvent()
}