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
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.rememberNavController
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.repository.SettingsRepository
import com.jafforge.pocketllm.presentation.navigation.PocketLLMNavigation
import com.jafforge.pocketllm.presentation.navigation.Screen
import com.jafforge.pocketllm.presentation.settings.ThemeMode
import com.jafforge.pocketllm.ui.theme.PocketLLMTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var modelRepository: ModelRepository
    
    @Inject
    lateinit var settingsRepository: SettingsRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            val themeMode by settingsRepository.getThemeMode().collectAsState(initial = ThemeMode.SYSTEM)
            
            PocketLLMTheme(themeMode = themeMode) {
                val navController = rememberNavController()
                var startDestination by remember { mutableStateOf<String?>(null) }
                
                LaunchedEffect(Unit) {
                    val selectedModel = modelRepository.getSelectedModel()
                    startDestination = when {
                        selectedModel != null && modelRepository.isModelDownloaded(selectedModel) -> 
                            Screen.Chat.route
                        else -> Screen.ModelPicker.route
                    }
                }
                
                startDestination?.let { destination ->
                    PocketLLMNavigation(
                        navController = navController,
                        startDestination = destination
                    )
                } ?: LoadingScreen()
            }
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
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Starting up...",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}