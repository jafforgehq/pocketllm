package com.jafforge.pocketllm.presentation.onboarding

data class OnboardingPage(
    val title: String,
    val description: String,
    val features: List<String> = emptyList(),
    val ctaText: String = "Next",
    val skipText: String = "Skip",
    val isPermissionStep: Boolean = false,
    val recommended: String? = null
)

object OnboardingData {
    val pages = listOf(
        OnboardingPage(
            title = "Local AI, made private",
            description = "PocketLLM runs on your device — no cloud, no accounts.",
            features = listOf(
                "Private by default",
                "Works offline",
                "Switch models anytime"
            ),
            ctaText = "Continue",
            skipText = "Skip"
        ),
        OnboardingPage(
            title = "Get progress alerts",
            description = "Enable notifications to see large model downloads finish.",
            features = listOf(
                "Background progress",
                "Completion alerts",
                "Optional at any time"
            ),
            ctaText = "Allow Notifications",
            skipText = "Maybe Later",
            isPermissionStep = true
        ),
        OnboardingPage(
            title = "You’re all set",
            description = "Pick a model next and start chatting.",
            features = listOf(
                "Best model suggested",
                "Download & chat",
                "Everything stays on-device"
            ),
            ctaText = "Choose Model",
            skipText = ""
        )
    )
}
