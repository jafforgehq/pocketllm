@file:OptIn(FlowPreview::class)

package com.jafforge.pocketllm.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val topKState = MutableStateFlow(40)
    private val topPState = MutableStateFlow(0.95f)
    private val maxTokensState = MutableStateFlow(1024)

    private val topKUpdates = MutableSharedFlow<Int>(extraBufferCapacity = 1)
    private val topPUpdates = MutableSharedFlow<Float>(extraBufferCapacity = 1)
    private val maxTokensUpdates = MutableSharedFlow<Int>(extraBufferCapacity = 1)

    init {
        viewModelScope.launch {
            settingsRepository.getTopK().collect { topKState.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getTopP().collect { topPState.value = it }
        }
        viewModelScope.launch {
            settingsRepository.getMaxTokens().collect { maxTokensState.value = it }
        }

        val preferenceFlow = combine(
            settingsRepository.getThemeMode(),
            settingsRepository.getTemperature(),
            settingsRepository.getPowerUserMode(),
            settingsRepository.getShowLicensedModels()
        ) { theme, temperature, powerUser, showLicensedModels ->
            PreferencesPayload(theme, temperature, powerUser, showLicensedModels)
        }

        val samplingFlow = combine(topKState, topPState) { topK, topP ->
            SamplingPayload(topK, topP)
        }

        val statsFlow = combine(
            maxTokensState,
            settingsRepository.getCurrentModel(),
            settingsRepository.getTotalTokensUsed(),
            settingsRepository.getAverageResponseTime()
        ) { maxTokens, currentModel, totalTokens, averageResponseTime ->
            SettingsStats(maxTokens, currentModel, totalTokens, averageResponseTime)
        }

        viewModelScope.launch {
            combine(
                combine(preferenceFlow, samplingFlow) { preferences, sampling ->
                    SettingsBasic(
                        theme = preferences.theme,
                        temperature = preferences.temperature,
                        powerUserMode = preferences.powerUserMode,
                        showLicensedModels = preferences.showLicensedModels,
                        topK = sampling.topK,
                        topP = sampling.topP
                    )
                },
                statsFlow
            ) { basic, stats ->
                SettingsUiState(
                    selectedTheme = basic.theme,
                    temperature = basic.temperature,
                    powerUserMode = basic.powerUserMode,
                    showLicensedModels = basic.showLicensedModels,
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

        viewModelScope.launch {
            topKUpdates
                .debounce(300)
                .distinctUntilChanged()
                .collect { settingsRepository.updateTopK(it) }
        }

        viewModelScope.launch {
            topPUpdates
                .debounce(300)
                .distinctUntilChanged()
                .collect { settingsRepository.updateTopP(it) }
        }

        viewModelScope.launch {
            maxTokensUpdates
                .debounce(300)
                .distinctUntilChanged()
                .collect { settingsRepository.updateMaxTokens(it) }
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

    fun updateShowLicensedModels(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateShowLicensedModels(enabled)
        }
    }

    fun updateTopK(topK: Int) {
        topKState.value = topK
        topKUpdates.tryEmit(topK)
    }

    fun updateTopP(topP: Float) {
        topPState.value = topP
        topPUpdates.tryEmit(topP)
    }

    fun updateMaxTokens(maxTokens: Int) {
        maxTokensState.value = maxTokens
        maxTokensUpdates.tryEmit(maxTokens)
    }

    fun resetAdvancedToDefaults() {
        updateTopK(40)
        updateTopP(0.95f)
        updateMaxTokens(1024)
    }
}

data class SettingsUiState(
    val selectedTheme: ThemeMode = ThemeMode.SYSTEM,
    val temperature: Float = 0.7f,
    val powerUserMode: Boolean = false,
    val showLicensedModels: Boolean = false,
    val topK: Int = 40,
    val topP: Float = 0.95f,
    val maxTokens: Int = 1024,
    val currentModel: String = "",
    val totalTokensUsed: Int = 0,
    val averageResponseTime: Int = 0
)

private data class SettingsBasic(
    val theme: ThemeMode,
    val temperature: Float,
    val powerUserMode: Boolean,
    val showLicensedModels: Boolean,
    val topK: Int,
    val topP: Float
)

private data class SettingsStats(
    val maxTokens: Int,
    val currentModel: String,
    val totalTokensUsed: Int,
    val averageResponseTime: Int
)

private data class PreferencesPayload(
    val theme: ThemeMode,
    val temperature: Float,
    val powerUserMode: Boolean,
    val showLicensedModels: Boolean
)

private data class SamplingPayload(
    val topK: Int,
    val topP: Float
)
