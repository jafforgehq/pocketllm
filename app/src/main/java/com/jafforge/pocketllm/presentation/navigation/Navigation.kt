package com.jafforge.pocketllm.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.jafforge.pocketllm.presentation.chat.ChatScreen
import com.jafforge.pocketllm.presentation.onboarding.OnboardingScreen

@Composable
fun PocketLLMNavigation(
    navController: NavHostController,
    startDestination: String
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onComplete = {
                    navController.navigate(Screen.Chat.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Chat.route) {
            ChatScreen()
        }
    }
}

sealed interface Screen {
    val route: String

    data object Onboarding : Screen {
        override val route = "onboarding"
    }

    data object Chat : Screen {
        override val route = "chat"
    }
}
