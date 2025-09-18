package com.jafforge.pocketllm.presentation.education

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.data.repository.EducationalContentRepository
import com.jafforge.pocketllm.domain.model.LearningModule
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class EducationalHubViewModel @Inject constructor(
    private val educationalRepository: EducationalContentRepository
) : ViewModel() {

    private val _modules = MutableStateFlow<List<LearningModule>>(emptyList())
    val modules: StateFlow<List<LearningModule>> = _modules.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredModules: StateFlow<List<LearningModule>> = combine(_modules, _searchQuery) { modules, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            modules
        } else {
            val lower = trimmed.lowercase()
            modules.filter { module ->
                module.title.lowercase().contains(lower) ||
                    module.description.lowercase().contains(lower) ||
                    module.sections.any { section ->
                        section.title.lowercase().contains(lower) ||
                            section.content.lowercase().contains(lower)
                    }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        loadModules()
    }

    private fun loadModules() {
        _modules.value = educationalRepository.getAllLearningModules()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.update { query }
    }
}
