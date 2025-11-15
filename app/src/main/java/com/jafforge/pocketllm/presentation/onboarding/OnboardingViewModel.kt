package com.jafforge.pocketllm.presentation.onboarding

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val modelRepository: ModelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<OnboardingUiEvent>()
    val uiEvent: SharedFlow<OnboardingUiEvent> = _uiEvent.asSharedFlow()

    fun onHfTokenChanged(token: String) {
        _uiState.update { it.copy(hfToken = token) }
    }

    fun onDownloadClick() {
        Log.d("OnboardingViewModel", "onDownloadClick called")
        if (_uiState.value.isDownloading) {
            Log.d("OnboardingViewModel", "Already downloading, ignoring")
            return
        }

        viewModelScope.launch {
            Log.d("OnboardingViewModel", "Starting download process")
            val token = _uiState.value.hfToken.trim()

            if (token.isEmpty()) {
                _uiState.update { it.copy(error = "HuggingFace API key is required for this model") }
                return@launch
            }

            if (!isValidHfToken(token)) {
                _uiState.update { it.copy(error = "Invalid HuggingFace token format") }
                return@launch
            }

            modelRepository.setHuggingFaceToken(token)

            _uiState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0,
                    error = null
                )
            }

            modelRepository.downloadModel().collect { result ->
                result.fold(
                    onSuccess = { progress ->
                        Log.d("OnboardingViewModel", "Download progress: $progress%")
                        if (progress == 100) {
                            _uiState.update {
                                it.copy(
                                    isDownloading = false,
                                    downloadProgress = 100
                                )
                            }
                            _uiEvent.emit(OnboardingUiEvent.NavigateToChat)
                        } else {
                            _uiState.update { it.copy(downloadProgress = progress) }
                        }
                    },
                    onFailure = { error ->
                        Log.e("OnboardingViewModel", "Download failed: ${error.message}")
                        _uiState.update {
                            it.copy(
                                isDownloading = false,
                                error = "Download failed: ${error.message}",
                                downloadProgress = 0
                            )
                        }
                    }
                )
            }
        }
    }

    private fun isValidHfToken(token: String): Boolean =
        token.startsWith("hf_") && token.length > 10
}

data class OnboardingUiState(
    val hfToken: String = "",
    val isDownloading: Boolean = false,
    val downloadProgress: Int = 0,
    val error: String? = null
)

sealed class OnboardingUiEvent {
    object NavigateToChat : OnboardingUiEvent()
}
