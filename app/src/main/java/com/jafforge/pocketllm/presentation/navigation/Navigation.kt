package com.jafforge.pocketllm.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.jafforge.pocketllm.presentation.chat.ChatScreen
import com.jafforge.pocketllm.presentation.chat_history.ChatHistoryScreen
import com.jafforge.pocketllm.presentation.model_picker.ModelPickerScreen
import com.jafforge.pocketllm.presentation.settings.SettingsScreen

@Composable
fun PocketLLMNavigation(
    navController: NavHostController,
    startDestination: String
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.ModelPicker.route) {
            ModelPickerScreen(
                onNavigateToChat = {
                    navController.navigate(Screen.Chat.route) {
                        popUpTo(Screen.ModelPicker.route) { inclusive = true }
                    }
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateBack = if (navController.previousBackStackEntry != null) {
                    { navController.popBackStack() }
                } else null
            )
        }
        
        composable(Screen.Chat.route) {
            ChatScreen(
                onNavigateToModelPicker = {
                    navController.navigate(Screen.ModelPicker.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToChatHistory = {
                    navController.navigate(Screen.ChatHistory.route)
                }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.ChatHistory.route) {
            ChatHistoryScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToChat = {
                    navController.navigate(Screen.Chat.route) {
                        popUpTo(Screen.Chat.route) { inclusive = true }
                    }
                }
            )
        }
    }
}

sealed interface Screen {
    val route: String
    
    data object ModelPicker : Screen {
        override val route = "model_picker"
    }
    
    data object Chat : Screen {
        override val route = "chat"
    }
    
    data object Settings : Screen {
        override val route = "settings"
    }
    
    data object ChatHistory : Screen {
        override val route = "chat_history"
    }
}