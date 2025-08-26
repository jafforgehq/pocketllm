package com.jafforge.pocketllm.presentation.chat_history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.data.repository.SessionNavigationRepository
import com.jafforge.pocketllm.domain.model.ChatSession
import com.jafforge.pocketllm.domain.repository.ChatHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatHistoryViewModel @Inject constructor(
    private val chatHistoryRepository: ChatHistoryRepository,
    private val sessionNavigationRepository: SessionNavigationRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatHistoryUiState())
    val uiState: StateFlow<ChatHistoryUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ChatHistoryUiEvent>()
    val uiEvent: SharedFlow<ChatHistoryUiEvent> = _uiEvent.asSharedFlow()

    init {
        loadChatHistory()
    }

    private fun loadChatHistory() {
        viewModelScope.launch {
            chatHistoryRepository.getAllChatSessions()
                .catch { error ->
                    _uiState.update { it.copy(error = error.message, isLoading = false) }
                }
                .collect { sessions ->
                    _uiState.update { 
                        it.copy(
                            chatSessions = sessions,
                            isLoading = false,
                            error = null
                        )
                    }
                }
        }
    }

    fun onAction(action: ChatHistoryAction) {
        when (action) {
            is ChatHistoryAction.DeleteSession -> deleteSession(action.sessionId)
            is ChatHistoryAction.OpenSession -> openSession(action.session)
            ChatHistoryAction.ClearAllHistory -> clearAllHistory()
        }
    }

    private fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            try {
                chatHistoryRepository.deleteChatSession(sessionId)
                _uiEvent.emit(ChatHistoryUiEvent.ShowMessage("Chat deleted"))
            } catch (e: Exception) {
                _uiEvent.emit(ChatHistoryUiEvent.ShowError("Failed to delete chat: ${e.message}"))
            }
        }
    }

    private fun openSession(session: ChatSession) {
        viewModelScope.launch {
            // Set the session ID to be loaded
            sessionNavigationRepository.setPendingSessionId(session.id)
            _uiEvent.emit(ChatHistoryUiEvent.NavigateToChat)
        }
    }

    private fun clearAllHistory() {
        viewModelScope.launch {
            try {
                chatHistoryRepository.clearAllHistory()
                _uiEvent.emit(ChatHistoryUiEvent.ShowMessage("All chat history cleared"))
            } catch (e: Exception) {
                _uiEvent.emit(ChatHistoryUiEvent.ShowError("Failed to clear history: ${e.message}"))
            }
        }
    }
}

data class ChatHistoryUiState(
    val chatSessions: List<ChatSession> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null
)

sealed interface ChatHistoryAction {
    data class DeleteSession(val sessionId: String) : ChatHistoryAction
    data class OpenSession(val session: ChatSession) : ChatHistoryAction
    data object ClearAllHistory : ChatHistoryAction
}

sealed interface ChatHistoryUiEvent {
    data object NavigateToChat : ChatHistoryUiEvent
    data class ShowError(val message: String) : ChatHistoryUiEvent
    data class ShowMessage(val message: String) : ChatHistoryUiEvent
}