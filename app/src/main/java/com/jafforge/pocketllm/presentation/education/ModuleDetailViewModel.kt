package com.jafforge.pocketllm.presentation.education

import androidx.lifecycle.ViewModel
import com.jafforge.pocketllm.data.repository.EducationalContentRepository
import com.jafforge.pocketllm.domain.model.LearningModule
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ModuleDetailViewModel @Inject constructor(
    private val educationalRepository: EducationalContentRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _module = MutableStateFlow<LearningModule?>(null)

    private val _temperature = MutableStateFlow(0.7f)
    val temperature: StateFlow<Float> = _temperature.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.getTemperature().collect {
                _temperature.value = it
            }
        }
    }

    fun getModule(moduleId: String): StateFlow<LearningModule?> = _module.asStateFlow()

    fun loadModule(moduleId: String) {
        _module.value = educationalRepository.getModuleById(moduleId)
    }

    fun updateTemperature(newTemperature: Float) {
        viewModelScope.launch {
            settingsRepository.updateTemperature(newTemperature)
        }
    }
}