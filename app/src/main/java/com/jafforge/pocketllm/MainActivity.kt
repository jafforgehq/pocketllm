package com.jafforge.pocketllm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.presentation.navigation.PocketLLMNavigation
import com.jafforge.pocketllm.presentation.navigation.Screen
import com.jafforge.pocketllm.ui.theme.PocketLLMTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var modelRepository: ModelRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            PocketLLMTheme {
                val navController = rememberNavController()
                var startDestination by remember { mutableStateOf<String?>(null) }
                
                LaunchedEffect(Unit) {
                    launch {
                        val selectedModel = modelRepository.getSelectedModel()
                        startDestination = if (selectedModel != null && modelRepository.isModelDownloaded(selectedModel)) {
                            Screen.Chat.route
                        } else {
                            Screen.ModelPicker.route
                        }
                    }
                }
                
                startDestination?.let { destination ->
                    PocketLLMNavigation(
                        navController = navController,
                        startDestination = destination
                    )
                } ?: Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}