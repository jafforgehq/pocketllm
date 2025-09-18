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
class ModuleDetailViewModel @Inject constructor(
    private val educationalRepository: EducationalContentRepository
) : ViewModel() {

    private val _module = MutableStateFlow<LearningModule?>(null)

    fun getModule(moduleId: String): StateFlow<LearningModule?> = _module.asStateFlow()

    fun loadModule(moduleId: String) {
        _module.value = educationalRepository.getModuleById(moduleId)
    }
}
