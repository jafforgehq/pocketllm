package com.jafforge.pocketllm.data.repository

import com.jafforge.pocketllm.domain.model.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EducationalContentRepository @Inject constructor() {
    
    fun getAllLearningModules(): List<LearningModule> {
        return listOf(
            createQuickStartModule(),
            createLlmBasicsModule(),
            createModelParametersModule(),
            createBestPracticesModule(),
            createModelComparisonModule(),
            createGlossaryModule()
        )
    }
    
    fun getModuleById(id: String): LearningModule? {
        return getAllLearningModules().find { it.id == id }
    }
    
    private fun createQuickStartModule(): LearningModule {
        return LearningModule(
            id = "quick_start",
            title = "Quick Start Guide",
            description = "Get started with PocketLLM in 5 minutes",
            icon = "🚀",
            estimatedTime = 5,
            difficulty = Difficulty.BEGINNER,
            sections = listOf(
                LearningSection(
                    title = "Welcome to PocketLLM!",
                    content = "PocketLLM runs powerful AI models directly on your phone. No internet required, complete privacy, and fast responses!\n\nLet's get you set up with your first conversation.",
                    type = ContentType.TEXT
                ),
                LearningSection(
                    title = "Choosing Your First Model",
                    content = "Different models work better for different tasks and devices:",
                    type = ContentType.COMPARISON,
                    tips = listOf(
                        "Gemma3 1B (Q4) - Great for phones with 2GB+ RAM",
                        "Gemma3 1B (Q8) - Better quality, needs 3GB+ RAM", 
                        "Qwen2.5 3B - Best for powerful phones (6GB+ RAM)",
                        "Gemma 3N E2B - Most capable, needs 4GB+ RAM"
                    )
                ),
                LearningSection(
                    title = "Your First Chat",
                    content = "Ready to chat? Here are some great starter prompts:",
                    type = ContentType.CHAT_EXAMPLE,
                    examples = listOf(
                        LearningExample(
                            prompt = "Explain quantum physics in simple terms",
                            response = "Quantum physics is like the rulebook for the tiniest particles in the universe...",
                            explanation = "Ask for explanations to test understanding"
                        ),
                        LearningExample(
                            prompt = "Write a haiku about coffee",
                            response = "Steam rises gently\nMorning brew awakens soul\nCaffeine brings new hope",
                            explanation = "Try creative writing tasks"
                        ),
                        LearningExample(
                            prompt = "Help me plan a birthday party for a 10-year-old",
                            response = "Here's a fun birthday party plan for a 10-year-old...",
                            explanation = "Ask for practical help and planning"
                        )
                    )
                )
            )
        )
    }
    
    private fun createLlmBasicsModule(): LearningModule {
        return LearningModule(
            id = "llm_basics",
            title = "LLM Basics", 
            description = "Understanding Large Language Models",
            icon = "🧠",
            estimatedTime = 8,
            difficulty = Difficulty.BEGINNER,
            sections = listOf(
                LearningSection(
                    title = "What are Large Language Models?",
                    content = "Large Language Models (LLMs) are AI systems trained on vast amounts of text to understand and generate human-like language.\n\nThink of them as incredibly well-read assistants who have studied millions of books, articles, and conversations. They can help with writing, analysis, creative tasks, and answering questions.",
                    type = ContentType.TEXT
                ),
                LearningSection(
                    title = "On-Device vs Cloud",
                    content = "PocketLLM runs models directly on your phone, which means:",
                    type = ContentType.COMPARISON,
                    tips = listOf(
                        "✅ Complete privacy - your conversations never leave your device",
                        "✅ Works offline - no internet needed after model download",
                        "✅ Fast responses - no network delays",
                        "✅ No usage limits - chat as much as you want",
                        "⚡ Uses phone battery and processing power"
                    )
                ),
                LearningSection(
                    title = "How Do They Work?",
                    content = "LLMs predict the next word based on patterns learned from training data. They break text into 'tokens' and analyze relationships between them.\n\nIt's like having an incredibly sophisticated autocomplete that understands context, meaning, and intent.",
                    type = ContentType.TEXT
                )
            )
        )
    }
    
    private fun createModelParametersModule(): LearningModule {
        return LearningModule(
            id = "model_parameters",
            title = "Model Parameters",
            description = "Master Temperature, Top-K, and other controls",
            icon = "🎛️", 
            estimatedTime = 12,
            difficulty = Difficulty.INTERMEDIATE,
            sections = listOf(
                LearningSection(
                    title = "Temperature: The Creativity Dial",
                    content = "Temperature controls how creative vs focused the AI responses are. Think of it as a creativity dial:",
                    type = ContentType.INTERACTIVE_PARAMETER,
                    examples = listOf(
                        LearningExample(
                            prompt = "Describe a sunset",
                            response = "The sun sets in the west, creating orange and red colors in the sky.",
                            explanation = "Low temperature (0.3) - Predictable, factual"
                        ),
                        LearningExample(
                            prompt = "Describe a sunset", 
                            response = "The golden orb slowly melts into the horizon, painting the clouds in brilliant shades of amber and crimson.",
                            explanation = "Medium temperature (0.8) - Natural, varied"
                        ),
                        LearningExample(
                            prompt = "Describe a sunset",
                            response = "Behold! The celestial fire-dancer pirouettes behind mountains of jade, while cotton candy clouds blush with secrets of twilight!",
                            explanation = "High temperature (1.5) - Creative, unpredictable"
                        )
                    ),
                    tips = listOf(
                        "0.1-0.3: Use for factual questions, coding, analysis",
                        "0.7-0.9: Best for general conversations", 
                        "1.2-2.0: Great for creative writing, brainstorming"
                    )
                ),
                LearningSection(
                    title = "Top-K: Word Choice Filtering", 
                    content = "Top-K limits how many word options the AI considers. Lower values make responses more focused.",
                    type = ContentType.INTERACTIVE_PARAMETER,
                    tips = listOf(
                        "1-10: Very focused, may be repetitive",
                        "20-50: Good balance for most tasks",
                        "100+: Maximum variety, may be unfocused"
                    )
                ),
                LearningSection(
                    title = "Top-P: Smart Word Filtering",
                    content = "Top-P uses probability to select words. It's more sophisticated than Top-K and works well with it.",
                    type = ContentType.TEXT,
                    tips = listOf(
                        "0.1-0.5: Conservative, safe choices",
                        "0.8-0.95: Natural, varied responses",
                        "0.95-1.0: Maximum creativity"
                    )
                )
            )
        )
    }
    
    private fun createBestPracticesModule(): LearningModule {
        return LearningModule(
            id = "best_practices",
            title = "Chat Best Practices",
            description = "Get better responses with effective prompting",
            icon = "💡",
            estimatedTime = 10,
            difficulty = Difficulty.INTERMEDIATE,
            sections = listOf(
                LearningSection(
                    title = "Effective Prompting",
                    content = "The key to great AI conversations is clear, specific prompts. Here's how to get better results:",
                    type = ContentType.TIPS,
                    tips = listOf(
                        "Be specific: 'Write a formal email to my boss about taking vacation' vs 'Help me write an email'",
                        "Provide context: Include relevant background information",
                        "Ask for examples: 'Give me 3 examples of...'",
                        "Specify format: 'List 5 bullet points' or 'Write in paragraph form'",
                        "Use role-playing: 'Act as a fitness trainer and...'",
                        "Break complex tasks into steps: Ask follow-up questions"
                    )
                ),
                LearningSection(
                    title = "Common Patterns",
                    content = "These prompt patterns work great with most models:",
                    type = ContentType.CHAT_EXAMPLE,
                    examples = listOf(
                        LearningExample(
                            prompt = "Act as a creative writing teacher. Help me improve this paragraph: [your text]",
                            response = "As a creative writing teacher, I can see several ways to enhance your paragraph...",
                            explanation = "Role-playing prompts give the AI context for how to respond"
                        ),
                        LearningExample(
                            prompt = "Explain [complex topic] using analogies and simple language, as if I'm 12 years old",
                            response = "Think of [topic] like [simple analogy]...",
                            explanation = "Specify the audience and approach you want"
                        )
                    )
                )
            )
        )
    }
    
    private fun createModelComparisonModule(): LearningModule {
        return LearningModule(
            id = "model_comparison",
            title = "Model Comparison",
            description = "Choose the right model for your needs",
            icon = "⚖️",
            estimatedTime = 7,
            difficulty = Difficulty.BEGINNER,
            sections = listOf(
                LearningSection(
                    title = "Current Models Overview", 
                    content = "Each model has different strengths and requirements:",
                    type = ContentType.COMPARISON,
                    tips = listOf(
                        "🔥 Gemma 3N E2B (3GB) - Most capable, best reasoning",
                        "⚡ Qwen2.5 3B (3GB) - Great balance of speed and quality",
                        "💎 Gemma3 1B Q8 (1GB) - High quality, faster responses",
                        "🚀 Gemma3 1B Q4 (512MB) - Fastest, works on any device"
                    )
                ),
                LearningSection(
                    title = "Use Case Recommendations",
                    content = "Choose your model based on what you plan to do:",
                    type = ContentType.TIPS,
                    tips = listOf(
                        "📝 Long-form writing → Gemma 3N E2B or Qwen2.5",
                        "💬 Quick questions → Gemma3 1B models",
                        "🎨 Creative tasks → Higher temperature with any model",
                        "📊 Analysis work → Gemma 3N E2B with low temperature",
                        "⚡ Fast responses → Gemma3 1B Q4"
                    )
                )
            )
        )
    }
    
    private fun createGlossaryModule(): LearningModule {
        return LearningModule(
            id = "glossary",
            title = "AI Glossary",
            description = "Key terms and concepts explained simply", 
            icon = "📖",
            estimatedTime = 15,
            difficulty = Difficulty.BEGINNER,
            sections = listOf(
                LearningSection(
                    title = "Core AI Concepts",
                    content = "Master the fundamental vocabulary of artificial intelligence. These terms will help you understand how AI works and communicate more effectively about AI technology.",
                    type = ContentType.TIPS,
                    tips = listOf(
                        "🧠 Large Language Model (LLM) - AI systems trained on vast amounts of text to understand and generate human-like language",
                        "🔤 Token - The basic unit that AI uses to process text (words, parts of words, or punctuation marks)",
                        "📝 Context Window - The amount of previous conversation or text that the AI can remember and reference",
                        "⚙️ Inference - The process where AI analyzes your input and generates a response based on its training",
                        "📦 Quantization - A compression technique that makes AI models smaller and faster (Q4, Q8 indicate different compression levels)",
                        "📱 On-device Processing - AI that runs directly on your phone rather than in the cloud, ensuring privacy and offline capability",
                        "💭 Prompt - Your input, question, or instruction that you give to the AI to get a response",
                        "🌀 Hallucination - When AI confidently generates information that is incorrect, misleading, or entirely fictional"
                    )
                ),
                LearningSection(
                    title = "Model Parameters Explained",
                    content = "Understanding the controls that shape AI behavior helps you get better results from your conversations.",
                    type = ContentType.TIPS,
                    tips = listOf(
                        "🌡️ Temperature - Controls creativity vs consistency (0.1 = very focused, 2.0 = very creative)",
                        "🎯 Top-K - Limits word choices to the K most likely options (lower = more focused, higher = more variety)",
                        "🎲 Top-P (Nucleus Sampling) - Uses probability to filter word choices (0.1 = conservative, 0.9 = diverse)",
                        "📏 Max Tokens - Sets the maximum length of AI responses (256 = short, 2048 = very long)",
                        "🔄 Sampling - The method AI uses to select the next word from probable options",
                        "🎭 Deterministic - When AI gives the same response to identical prompts (very low temperature)",
                        "🎨 Stochastic - When AI gives varied responses to the same prompt (higher temperature)"
                    )
                ),
                LearningSection(
                    title = "Technical Terms",
                    content = "Deeper technical concepts for those who want to understand the mechanics behind AI.",
                    type = ContentType.TIPS,
                    tips = listOf(
                        "🏗️ Neural Network - The mathematical structure that enables AI to learn patterns from data",
                        "⚡ Attention Mechanism - How AI focuses on different parts of text when generating responses",
                        "🔄 Transformer - The architecture that most modern language models are built on",
                        "📊 Training Data - The massive collection of text used to teach the AI language patterns",
                        "🎯 Fine-tuning - Additional training to specialize an AI model for specific tasks",
                        "💾 Model Weights - The learned parameters that store the AI's knowledge",
                        "📈 Perplexity - A measure of how well an AI model predicts text (lower is better)",
                        "🔒 RLHF (Reinforcement Learning from Human Feedback) - Training technique to align AI with human preferences"
                    )
                )
            )
        )
    }
}