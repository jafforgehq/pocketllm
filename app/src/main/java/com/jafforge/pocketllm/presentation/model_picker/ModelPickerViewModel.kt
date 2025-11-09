package com.jafforge.pocketllm.presentation.model_picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.data.permission.NotificationPermissionManager
import com.jafforge.pocketllm.data.permission.NotificationPermissionResult
import com.jafforge.pocketllm.data.permission.PermissionResultManager
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.domain.usecase.DownloadModelUseCase
import com.jafforge.pocketllm.domain.usecase.GetAvailableModelsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import javax.inject.Inject

@HiltViewModel
class ModelPickerViewModel @Inject constructor(
    private val getAvailableModelsUseCase: GetAvailableModelsUseCase,
    private val downloadModelUseCase: DownloadModelUseCase,
    private val modelRepository: ModelRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationPermissionManager: NotificationPermissionManager,
    private val permissionResultManager: PermissionResultManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelPickerUiState())
    val uiState: StateFlow<ModelPickerUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ModelPickerUiEvent>()
    val uiEvent: SharedFlow<ModelPickerUiEvent> = _uiEvent.asSharedFlow()
    
    private var isSelectingModel = false
    // no quick-start pending model in minimal onboarding flow
    private var modelsJob: Job? = null

    init {
        loadModels()
        observePermissionResults()
    }

    private fun loadModels() {
        modelsJob?.cancel()
        modelsJob = viewModelScope.launch {
            combine(
                getAvailableModelsUseCase(),
                settingsRepository.getShowLicensedModels()
            ) { models, showLicensed ->
                showLicensed to models
            }
                .catch { error ->
                    _uiState.update { it.copy(error = error.message, isLoading = false) }
                }
                .collect { (showLicensed, models) ->
                    val visibleModels = filterModels(models, showLicensed)
                    _uiState.update {
                        it.copy(
                            models = visibleModels,
                            isLoading = false,
                            showLicensedModels = showLicensed
                        )
                    }
                }
        }
    }

    private fun filterModels(models: List<ModelInfo>, showLicensed: Boolean): List<ModelInfo> {
        val prioritized = if (showLicensed) {
            models
        } else {
            models.filter { it.type == ModelType.QWEN_2_5_3B }
        }
        return prioritized.sortedBy { model ->
            when (model.type) {
                ModelType.QWEN_2_5_3B -> 0
                else -> 1
            }
        }
    }
    
    private fun observePermissionResults() {
        viewModelScope.launch {
            permissionResultManager.permissionResults.collect { event ->
                handleNotificationPermissionResult(event.result, event.modelType)
            }
        }
    }

    fun onAction(action: ModelPickerAction) {
        when (action) {
            is ModelPickerAction.DownloadModel -> initiateDownload(action.modelType)
            is ModelPickerAction.SelectModel -> selectModel(action.modelType)
            is ModelPickerAction.DeleteModel -> deleteModel(action.modelType)
            is ModelPickerAction.RequestLicenseAcceptance -> showLicenseDialog(action.modelType)
            is ModelPickerAction.AcceptLicense -> acceptLicense(action.modelType)
            is ModelPickerAction.DismissLicenseDialog -> dismissLicenseDialog()
            is ModelPickerAction.RequestTokenInput -> showTokenDialog(action.modelType)
            is ModelPickerAction.SaveToken -> saveTokenAndDownload(action.token, action.modelType)
            is ModelPickerAction.DismissTokenDialog -> dismissTokenDialog()
            is ModelPickerAction.RequestNotificationPermission -> showNotificationPermissionDialog(action.modelType)
            is ModelPickerAction.AllowNotificationPermission -> handleNotificationPermissionAllow(action.modelType)
            is ModelPickerAction.DenyNotificationPermission -> handleNotificationPermissionDeny(action.modelType)
            is ModelPickerAction.DismissNotificationPermissionDialog -> dismissNotificationPermissionDialog()
            is ModelPickerAction.SetFilter -> setFilter(action.filter)
        }
    }

    private fun setFilter(filter: ModelFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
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

                                // Download complete; UI refreshed and user can select model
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

    // quick-start removed for minimal onboarding

    private fun selectModel(modelType: ModelType) {
        if (isSelectingModel) {
            return // Ignore multiple rapid taps
        }
        
        viewModelScope.launch {
            try {
                isSelectingModel = true
                _uiState.update { it.copy(isSelectingModel = true) }
                
                modelRepository.selectModel(modelType)
                loadModels() // Refresh to update selection state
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
    
    private fun initiateDownload(modelType: ModelType) {
        viewModelScope.launch {
            // Note: Notification permission is now requested during onboarding
            // We can still show a dialog if user denied it during onboarding and wants to enable it now
            if (!notificationPermissionManager.hasNotificationPermission()) {
                // Show a less intrusive message but don't block the download
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Tip: Enable notifications in Settings to track download progress when app is minimized"))
            }
            
            if (modelType.requiresLicense) {
                val isAccepted = modelRepository.isLicenseAccepted(modelType)
                if (!isAccepted) {
                    showLicenseDialog(modelType)
                    return@launch
                }
            }
            downloadModel(modelType)
        }
    }
    
    private fun showLicenseDialog(modelType: ModelType) {
        _uiState.update { 
            it.copy(
                showLicenseDialog = true,
                licenseDialogModel = modelType
            ) 
        }
    }
    
    private fun acceptLicense(modelType: ModelType) {
        viewModelScope.launch {
            try {
                modelRepository.acceptLicense(modelType)
                dismissLicenseDialog()
                
                // Check if we have a token for licensed models
                if (modelType.requiresLicense) {
                    val token = modelRepository.getHuggingFaceToken()
                    if (token.isNullOrBlank()) {
                        showTokenDialog(modelType)
                        return@launch
                    }
                }
                
                downloadModel(modelType)
            } catch (e: Exception) {
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Failed to accept license: ${e.message}"))
            }
        }
    }
    
    private fun dismissLicenseDialog() {
        _uiState.update { 
            it.copy(
                showLicenseDialog = false,
                licenseDialogModel = null
            ) 
        }
    }
    
    private fun showTokenDialog(modelType: ModelType) {
        _uiState.update { 
            it.copy(
                showTokenDialog = true,
                tokenDialogModel = modelType
            ) 
        }
    }
    
    private fun saveTokenAndDownload(token: String, modelType: ModelType) {
        viewModelScope.launch {
            try {
                modelRepository.setHuggingFaceToken(token.trim())
                dismissTokenDialog()
                downloadModel(modelType)
            } catch (e: Exception) {
                _uiEvent.emit(ModelPickerUiEvent.ShowError("Failed to save token: ${e.message}"))
            }
        }
    }
    
    private fun dismissTokenDialog() {
        _uiState.update { 
            it.copy(
                showTokenDialog = false,
                tokenDialogModel = null
            ) 
        }
    }
    
    private fun showNotificationPermissionDialog(modelType: ModelType) {
        _uiState.update { 
            it.copy(
                showNotificationPermissionDialog = true,
                notificationPermissionDialogModel = modelType
            ) 
        }
    }
    
    private fun handleNotificationPermissionAllow(modelType: ModelType) {
        dismissNotificationPermissionDialog()
        viewModelScope.launch {
            _uiEvent.emit(ModelPickerUiEvent.RequestNotificationPermission(modelType))
        }
    }
    
    private fun handleNotificationPermissionDeny(modelType: ModelType) {
        dismissNotificationPermissionDialog()
        viewModelScope.launch {
            // Still allow download but warn user
            _uiEvent.emit(ModelPickerUiEvent.ShowError("Without notifications, you won't see download progress when the app is in the background"))
            // Proceed with download anyway
            if (modelType.requiresLicense) {
                val isAccepted = modelRepository.isLicenseAccepted(modelType)
                if (!isAccepted) {
                    showLicenseDialog(modelType)
                    return@launch
                }
            }
            downloadModel(modelType)
        }
    }
    
    private fun dismissNotificationPermissionDialog() {
        _uiState.update { 
            it.copy(
                showNotificationPermissionDialog = false,
                notificationPermissionDialogModel = null
            ) 
        }
    }
    
    fun handleNotificationPermissionResult(result: NotificationPermissionResult, modelType: ModelType?) {
        when (result) {
            NotificationPermissionResult.GRANTED -> {
                modelType?.let { 
                    viewModelScope.launch {
                        if (it.requiresLicense) {
                            val isAccepted = modelRepository.isLicenseAccepted(it)
                            if (!isAccepted) {
                                showLicenseDialog(it)
                                return@launch
                            }
                        }
                        downloadModel(it)
                    }
                }
            }
            NotificationPermissionResult.DENIED -> {
                modelType?.let { 
                    handleNotificationPermissionDeny(it)
                }
            }
            NotificationPermissionResult.NOT_REQUESTED -> {
                // Do nothing
            }
        }
    }
}

data class ModelPickerUiState(
    val models: List<ModelInfo> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val isSelectingModel: Boolean = false,
    val showLicenseDialog: Boolean = false,
    val licenseDialogModel: ModelType? = null,
    val showTokenDialog: Boolean = false,
    val tokenDialogModel: ModelType? = null,
    val showNotificationPermissionDialog: Boolean = false,
    val notificationPermissionDialogModel: ModelType? = null,
    val selectedFilter: ModelFilter = ModelFilter.All,
    val showLicensedModels: Boolean = false
)

sealed class ModelPickerAction {
    data class DownloadModel(val modelType: ModelType) : ModelPickerAction()
    data class SelectModel(val modelType: ModelType) : ModelPickerAction()
    data class DeleteModel(val modelType: ModelType) : ModelPickerAction()
    data class RequestLicenseAcceptance(val modelType: ModelType) : ModelPickerAction()
    data class AcceptLicense(val modelType: ModelType) : ModelPickerAction()
    object DismissLicenseDialog : ModelPickerAction()
    data class RequestTokenInput(val modelType: ModelType) : ModelPickerAction()
    data class SaveToken(val token: String, val modelType: ModelType) : ModelPickerAction()
    object DismissTokenDialog : ModelPickerAction()
    data class RequestNotificationPermission(val modelType: ModelType) : ModelPickerAction()
    data class AllowNotificationPermission(val modelType: ModelType) : ModelPickerAction()
    data class DenyNotificationPermission(val modelType: ModelType) : ModelPickerAction()
    object DismissNotificationPermissionDialog : ModelPickerAction()
    data class SetFilter(val filter: ModelFilter) : ModelPickerAction()
}

sealed class ModelPickerUiEvent {
    object NavigateToChat : ModelPickerUiEvent()
    data class ShowError(val message: String) : ModelPickerUiEvent()
    data class ShowSuccess(val message: String) : ModelPickerUiEvent()
    data class RequestNotificationPermission(val modelType: ModelType) : ModelPickerUiEvent()
}

enum class ModelFilter {
    All,
    Downloaded,
    Recommended
}
