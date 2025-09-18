package com.jafforge.pocketllm.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jafforge.pocketllm.data.permission.NotificationPermissionManager
import com.jafforge.pocketllm.data.permission.NotificationPermissionResult
import com.jafforge.pocketllm.data.permission.PermissionResultManager
import com.jafforge.pocketllm.data.repository.OnboardingRepository
import com.jafforge.pocketllm.domain.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val onboardingRepository: OnboardingRepository,
    private val permissionResultManager: PermissionResultManager,
    private val notificationPermissionManager: NotificationPermissionManager,
    private val deviceRepository: DeviceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<OnboardingUiEvent>()
    val uiEvent: SharedFlow<OnboardingUiEvent> = _uiEvent.asSharedFlow()
    
    init {
        // Build pages based on device + permission state
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val hasPermission = notificationPermissionManager.hasNotificationPermission()
            val asked = onboardingRepository.wasNotificationPermissionAsked()
            val capability = deviceRepository.getDeviceCapability()
            val recommended = capability.getRecommendedModel().displayName

            val base = OnboardingData.pages
            val filtered = base.filterNot { page ->
                page.isPermissionStep && (hasPermission || asked)
            }.map { page ->
                if (page.title == "Choose Your AI Model") {
                    page.copy(recommended = "Best for your device: $recommended")
                } else page
            }
            _uiState.update { it.copy(isLoading = false, pages = filtered) }
        }
        observePermissionResults()
    }

    fun onAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.RequestNotificationPermission -> {
                viewModelScope.launch {
                    _uiEvent.emit(OnboardingUiEvent.RequestNotificationPermission)
                }
            }
            OnboardingAction.Complete -> {
                completeOnboarding()
            }
        }
    }
    
    private fun observePermissionResults() {
        viewModelScope.launch {
            permissionResultManager.permissionResults.collect { event ->
                when (event.result) {
                    NotificationPermissionResult.GRANTED -> {
                        onboardingRepository.setNotificationPermissionGranted(true)
                        onboardingRepository.setNotificationPermissionAsked(true)
                        // Continue to next page after permission granted
                        _uiEvent.emit(OnboardingUiEvent.ContinueToNextPage)
                    }
                    NotificationPermissionResult.DENIED -> {
                        onboardingRepository.setNotificationPermissionGranted(false)
                        onboardingRepository.setNotificationPermissionAsked(true)
                        // Continue to next page even if denied
                        _uiEvent.emit(OnboardingUiEvent.ContinueToNextPage)
                    }
                    NotificationPermissionResult.NOT_REQUESTED -> {
                        // Do nothing
                    }
                }
            }
        }
    }
    
    private fun completeOnboarding() {
        viewModelScope.launch {
            onboardingRepository.setOnboardingCompleted(true)
            _uiEvent.emit(OnboardingUiEvent.NavigateToModelPicker)
        }
    }
}

data class OnboardingUiState(
    val isLoading: Boolean = false,
    val pages: List<OnboardingPage> = emptyList()
)

sealed class OnboardingAction {
    object RequestNotificationPermission : OnboardingAction()
    object Complete : OnboardingAction()
}

sealed class OnboardingUiEvent {
    object RequestNotificationPermission : OnboardingUiEvent()
    object NavigateToModelPicker : OnboardingUiEvent()
    object ContinueToNextPage : OnboardingUiEvent()
}
