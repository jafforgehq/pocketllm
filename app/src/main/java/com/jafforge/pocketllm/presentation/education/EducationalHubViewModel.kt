package com.jafforge.pocketllm.presentation.education

import androidx.lifecycle.ViewModel
import com.jafforge.pocketllm.data.repository.EducationalContentRepository
import com.jafforge.pocketllm.domain.model.LearningModule
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class EducationalHubViewModel @Inject constructor(
    private val educationalRepository: EducationalContentRepository
) : ViewModel() {

    private val _modules = MutableStateFlow<List<LearningModule>>(emptyList())
    val modules: StateFlow<List<LearningModule>> = _modules.asStateFlow()

    init {
        loadModules()
    }

    private fun loadModules() {
        _modules.value = educationalRepository.getAllLearningModules()
    }
}