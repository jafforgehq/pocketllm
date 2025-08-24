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
                settingsRepository.getThemeMode(),
                settingsRepository.getTemperature(),
                settingsRepository.getCurrentModel(),
                settingsRepository.getTotalTokensUsed(),
                settingsRepository.getAverageResponseTime()
            ) { theme: ThemeMode, temp: Float, model: String, tokens: Int, responseTime: Int ->
                SettingsUiState(
                    selectedTheme = theme,
                    temperature = temp,
                    currentModel = model,
                    totalTokensUsed = tokens,
                    averageResponseTime = responseTime
                )
            }.collect { newState: SettingsUiState ->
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
}

data class SettingsUiState(
    val selectedTheme: ThemeMode = ThemeMode.SYSTEM,
    val temperature: Float = 0.7f,
    val currentModel: String = "",
    val totalTokensUsed: Int = 0,
    val averageResponseTime: Int = 0
)