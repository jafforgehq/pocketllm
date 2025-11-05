package com.jafforge.pocketllm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.jafforge.pocketllm.data.permission.NotificationPermissionManager
import com.jafforge.pocketllm.data.permission.PermissionResultManager
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.presentation.model_picker.ModelPickerViewModel
import com.jafforge.pocketllm.data.repository.OnboardingRepository
import com.jafforge.pocketllm.presentation.navigation.PocketLLMNavigation
import com.jafforge.pocketllm.presentation.navigation.Screen
import com.jafforge.pocketllm.presentation.settings.ThemeMode
import com.jafforge.pocketllm.ui.theme.PocketLLMTheme
import com.jafforge.pocketllm.ui.theme.Spacing
import com.jafforge.pocketllm.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var modelRepository: ModelRepository
    
    @Inject
    lateinit var settingsRepository: SettingsRepository
    
    @Inject
    lateinit var notificationPermissionManager: NotificationPermissionManager
    
    @Inject
    lateinit var permissionResultManager: PermissionResultManager
    
    @Inject
    lateinit var onboardingRepository: OnboardingRepository
    
    private var pendingModelType: ModelType? = null
    private var isOnboardingPermissionRequest = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            val themeMode by settingsRepository.getThemeMode().collectAsState(initial = ThemeMode.SYSTEM)
            
            PocketLLMTheme(themeMode = themeMode) {
                val navController = rememberNavController()
                var startDestination by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    onboardingRepository.isOnboardingCompleted().collect { isCompleted ->
                        if (!isCompleted) {
                            startDestination = Screen.Onboarding.route
                        } else {
                            val selectedModel = modelRepository.getSelectedModel()
                            val ready = selectedModel != null && modelRepository.isModelDownloaded(selectedModel)
                            startDestination = if (ready) Screen.Chat.route else Screen.ModelPicker.route
                        }
                    }
                }

                startDestination?.let { destination ->
                    PocketLLMNavigation(
                        navController = navController,
                        startDestination = destination,
                        onRequestNotificationPermission = { modelType ->
                            handleNotificationPermissionRequest(modelType, isOnboarding = false)
                        },
                        onRequestNotificationPermissionOnboarding = {
                            handleNotificationPermissionRequest(null, isOnboarding = true)
                        }
                    )
                } ?: LoadingScreen()
            }
        }
    }
    
    private fun handleNotificationPermissionRequest(modelType: ModelType?, isOnboarding: Boolean = false) {
        pendingModelType = modelType
        isOnboardingPermissionRequest = isOnboarding
        notificationPermissionManager.requestNotificationPermission(this)
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int, 
        permissions: Array<String>, 
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        val result = notificationPermissionManager.handlePermissionResult(
            requestCode, permissions, grantResults
        )
        
        // Emit the permission result through the shared manager
        lifecycleScope.launch {
            permissionResultManager.emitPermissionResult(result, pendingModelType)
            pendingModelType = null
            isOnboardingPermissionRequest = false
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(Spacing.lg))
            Text(
                text = stringResource(id = R.string.loading_startup),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
