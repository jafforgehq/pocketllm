package com.jafforge.pocketllm.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.jafforge.pocketllm.presentation.chat.ChatScreen
import com.jafforge.pocketllm.presentation.model_picker.ModelPickerScreen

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
                }
            )
        }
        
        composable(Screen.Chat.route) {
            ChatScreen(
                onNavigateToModelPicker = {
                    navController.navigate(Screen.ModelPicker.route) {
                        popUpTo(Screen.Chat.route) { inclusive = true }
                    }
                }
            )
        }
    }
}

sealed class Screen(val route: String) {
    object ModelPicker : Screen("model_picker")
    object Chat : Screen("chat")
}