package com.jafforge.pocketllm.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.presentation.chat.ChatScreen
import com.jafforge.pocketllm.presentation.chat_history.ChatHistoryScreen
import com.jafforge.pocketllm.presentation.education.EducationalHubScreen
import com.jafforge.pocketllm.presentation.education.ModuleDetailScreen
import com.jafforge.pocketllm.presentation.model_picker.ModelPickerScreen
import com.jafforge.pocketllm.presentation.onboarding.OnboardingScreen
import com.jafforge.pocketllm.presentation.settings.SettingsScreen

@Composable
fun PocketLLMNavigation(
    navController: NavHostController,
    startDestination: String,
    onRequestNotificationPermission: (ModelType) -> Unit = {},
    onRequestNotificationPermissionOnboarding: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onComplete = {
                    navController.navigate(Screen.ModelPicker.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                },
                onRequestNotificationPermission = onRequestNotificationPermissionOnboarding
            )
        }
        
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
                } else null,
                onRequestNotificationPermission = onRequestNotificationPermission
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
                },
                onNavigateToEducation = {
                    navController.navigate(Screen.EducationalHub.route)
                }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEducation = {
                    navController.navigate(Screen.EducationalHub.route)
                }
            )
        }
        
        composable(Screen.EducationalHub.route) {
            EducationalHubScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToModule = { moduleId ->
                    navController.navigate(Screen.ModuleDetail.createRoute(moduleId))
                }
            )
        }
        
        composable(
            route = Screen.ModuleDetail.route,
            arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val moduleId = backStackEntry.arguments?.getString("moduleId") ?: return@composable
            ModuleDetailScreen(
                moduleId = moduleId,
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
    
    data object Onboarding : Screen {
        override val route = "onboarding"
    }
    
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
    
    data object EducationalHub : Screen {
        override val route = "educational_hub"
    }
    
    data object ModuleDetail : Screen {
        override val route = "module_detail/{moduleId}"
        fun createRoute(moduleId: String) = "module_detail/$moduleId"
    }
}