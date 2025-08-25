package com.jafforge.pocketllm.presentation.model_picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.usecase.DownloadModelUseCase
import com.jafforge.pocketllm.domain.usecase.GetAvailableModelsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ModelPickerViewModel @Inject constructor(
    private val getAvailableModelsUseCase: GetAvailableModelsUseCase,
    private val downloadModelUseCase: DownloadModelUseCase,
    private val modelRepository: ModelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelPickerUiState())
    val uiState: StateFlow<ModelPickerUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ModelPickerUiEvent>()
    val uiEvent: SharedFlow<ModelPickerUiEvent> = _uiEvent.asSharedFlow()
    
    private var isSelectingModel = false

    init {
        loadModels()
    }

    private fun loadModels() {
        viewModelScope.launch {
            getAvailableModelsUseCase()
                .catch { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
                .collect { models ->
                    _uiState.update { it.copy(models = models, isLoading = false) }
                }
        }
    }

    fun onAction(action: ModelPickerAction) {
        when (action) {
            is ModelPickerAction.DownloadModel -> downloadModel(action.modelType)
            is ModelPickerAction.SelectModel -> selectModel(action.modelType)
            is ModelPickerAction.DeleteModel -> deleteModel(action.modelType)
        }
    }

    private fun downloadModel(modelType: ModelType) {
        viewModelScope.launch {
            try {
                updateModelDownloadState(modelType, isDownloading = true)
                
                downloadModelUseCase(modelType)
                    .collect { progress ->
                        when (progress) {
                            -1 -> {
                                // Error
                                updateModelDownloadState(modelType, isDownloading = false)
                                _uiEvent.emit(ModelPickerUiEvent.ShowError("Download failed. Please check logs for details."))
                            }
                            100 -> {
                                // Complete
                                updateModelDownloadState(modelType, isDownloading = false, isDownloaded = true)
                                _uiEvent.emit(ModelPickerUiEvent.ShowSuccess("${modelType.displayName} downloaded successfully!"))
                                loadModels() // Refresh the models list
                            }
                            else -> {
                                // Progress update
                                updateModelProgress(modelType, progress)
                            }
                        }
                    }
            } catch (e: Exception) {
                updateModelDownloadState(modelType, isDownloading = false)
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Download failed: ${e.message}"))
            }
        }
    }

    private fun selectModel(modelType: ModelType) {
        if (isSelectingModel) {
            return // Ignore multiple rapid taps
        }
        
        viewModelScope.launch {
            try {
                isSelectingModel = true
                _uiState.update { it.copy(isSelectingModel = true) }
                
                modelRepository.selectModel(modelType)
                _uiEvent.emit(ModelPickerUiEvent.NavigateToChat)
            } catch (e: Exception) {
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Failed to select model: ${e.message}"))
            } finally {
                isSelectingModel = false
                _uiState.update { it.copy(isSelectingModel = false) }
            }
        }
    }

    private fun deleteModel(modelType: ModelType) {
        viewModelScope.launch {
            try {
                modelRepository.deleteModel(modelType)
                loadModels() // Refresh the list
                _uiEvent.emit(ModelPickerUiEvent.ShowSuccess("Model deleted"))
            } catch (e: Exception) {
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Failed to delete model: ${e.message}"))
            }
        }
    }

    private fun updateModelDownloadState(
        modelType: ModelType,
        isDownloading: Boolean,
        isDownloaded: Boolean? = null
    ) {
        _uiState.update { state ->
            state.copy(
                models = state.models.map { model ->
                    if (model.type == modelType) {
                        model.copy(
                            isDownloading = isDownloading,
                            isDownloaded = isDownloaded ?: model.isDownloaded
                        )
                    } else {
                        model
                    }
                }
            )
        }
    }

    private fun updateModelProgress(modelType: ModelType, progress: Int) {
        _uiState.update { state ->
            state.copy(
                models = state.models.map { model ->
                    if (model.type == modelType) {
                        model.copy(downloadProgress = progress)
                    } else {
                        model
                    }
                }
            )
        }
    }
}

data class ModelPickerUiState(
    val models: List<ModelInfo> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isSelectingModel: Boolean = false
)

sealed class ModelPickerAction {
    data class DownloadModel(val modelType: ModelType) : ModelPickerAction()
    data class SelectModel(val modelType: ModelType) : ModelPickerAction()
    data class DeleteModel(val modelType: ModelType) : ModelPickerAction()
}

sealed class ModelPickerUiEvent {
    object NavigateToChat : ModelPickerUiEvent()
    data class ShowError(val message: String) : ModelPickerUiEvent()
    data class ShowSuccess(val message: String) : ModelPickerUiEvent()
}