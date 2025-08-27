package com.jafforge.pocketllm.presentation.onboarding

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.ui.graphics.vector.ImageVector

data class OnboardingPage(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val features: List<String> = emptyList(),
    val ctaText: String = "Next",
    val skipText: String = "Skip"
)

object OnboardingData {
    val pages = listOf(
        OnboardingPage(
            title = "Welcome to PocketLLM",
            description = "Your personal AI assistant that runs entirely on your device. Experience the power of AI with complete privacy and control.",
            icon = Icons.Default.Favorite,
            features = listOf(
                "🛡️ Complete privacy - your data never leaves your device",
                "🚀 Lightning fast responses with local processing", 
                "📱 Works offline - no internet required for chatting"
            )
        ),
        OnboardingPage(
            title = "Privacy First Design",
            description = "Unlike cloud-based AI services, all your conversations happen locally on your device. No data collection, no tracking, no privacy concerns.",
            icon = Icons.Default.Lock,
            features = listOf(
                "🔒 All conversations stored locally",
                "🚫 Zero data sent to external servers",
                "🔐 You own and control your data completely"
            )
        ),
        OnboardingPage(
            title = "Choose Your AI Model",
            description = "Download AI models that match your needs. Larger models provide smarter responses but require more storage space.",
            icon = Icons.Default.Phone,
            features = listOf(
                "🧠 Multiple intelligence levels available",
                "📊 Balance between model size and capabilities",
                "⚡ Switch between models anytime"
            )
        ),
        OnboardingPage(
            title = "Large Downloads Made Easy",
            description = "AI models can be 1-3GB in size. We've designed a seamless download experience that works reliably in the background.",
            icon = Icons.Default.Build,
            features = listOf(
                "📥 Resume interrupted downloads automatically",
                "🔄 Download continues when app is minimized",
                "✅ Integrity verification ensures perfect downloads"
            )
        ),
        OnboardingPage(
            title = "Stay Updated on Progress",
            description = "Allow notifications to track download progress and get notified when your AI models are ready to use.",
            icon = Icons.Default.Notifications,
            features = listOf(
                "📊 Real-time download progress tracking",
                "🔔 Get notified when downloads complete",
                "⏸️ See download status even when app is closed"
            ),
            ctaText = "Allow Notifications",
            skipText = "Maybe Later"
        ),
        OnboardingPage(
            title = "You're All Set!",
            description = "Everything is configured and ready to go. Let's download your first AI model and start having intelligent conversations.",
            icon = Icons.Default.CheckCircle,
            features = listOf(
                "🎯 Choose your first AI model",
                "💬 Start chatting immediately after download",
                "🌟 Discover the power of local AI"
            ),
            ctaText = "Choose First Model",
            skipText = ""
        )
    )
}