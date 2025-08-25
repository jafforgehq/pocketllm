package com.jafforge.pocketllm.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                combine(
                    settingsRepository.getThemeMode(),
                    settingsRepository.getTemperature(),
                    settingsRepository.getPowerUserMode(),
                    settingsRepository.getTopK(),
                    settingsRepository.getTopP()
                ) { theme, temp, powerUser, topK, topP ->
                    SettingsBasic(theme, temp, powerUser, topK, topP)
                },
                combine(
                    settingsRepository.getMaxTokens(),
                    settingsRepository.getCurrentModel(),
                    settingsRepository.getTotalTokensUsed(),
                    settingsRepository.getAverageResponseTime()
                ) { maxTokens, model, tokens, responseTime ->
                    SettingsStats(maxTokens, model, tokens, responseTime)
                }
            ) { basic, stats ->
                SettingsUiState(
                    selectedTheme = basic.theme,
                    temperature = basic.temperature,
                    powerUserMode = basic.powerUserMode,
                    topK = basic.topK,
                    topP = basic.topP,
                    maxTokens = stats.maxTokens,
                    currentModel = stats.currentModel,
                    totalTokensUsed = stats.totalTokensUsed,
                    averageResponseTime = stats.averageResponseTime
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun updateTheme(theme: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(theme)
        }
    }

    fun updateTemperature(temperature: Float) {
        viewModelScope.launch {
            settingsRepository.updateTemperature(temperature)
        }
    }

    fun updatePowerUserMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updatePowerUserMode(enabled)
        }
    }

    fun updateTopK(topK: Int) {
        viewModelScope.launch {
            settingsRepository.updateTopK(topK)
        }
    }

    fun updateTopP(topP: Float) {
        viewModelScope.launch {
            settingsRepository.updateTopP(topP)
        }
    }

    fun updateMaxTokens(maxTokens: Int) {
        viewModelScope.launch {
            settingsRepository.updateMaxTokens(maxTokens)
        }
    }

    fun resetAdvancedToDefaults() {
        viewModelScope.launch {
            settingsRepository.updateTopK(40)
            settingsRepository.updateTopP(0.95f)
            settingsRepository.updateMaxTokens(1024)
        }
    }
}

private data class SettingsBasic(
    val theme: ThemeMode,
    val temperature: Float,
    val powerUserMode: Boolean,
    val topK: Int,
    val topP: Float
)

private data class SettingsStats(
    val maxTokens: Int,
    val currentModel: String,
    val totalTokensUsed: Int,
    val averageResponseTime: Int
)

data class SettingsUiState(
    val selectedTheme: ThemeMode = ThemeMode.SYSTEM,
    val temperature: Float = 0.7f,
    val powerUserMode: Boolean = false,
    val topK: Int = 40,
    val topP: Float = 0.95f,
    val maxTokens: Int = 1024,
    val currentModel: String = "",
    val totalTokensUsed: Int = 0,
    val averageResponseTime: Int = 0
)