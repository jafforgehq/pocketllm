package com.jafforge.pocketllm.data.repository

import com.jafforge.pocketllm.domain.model.ContentType
import com.jafforge.pocketllm.domain.model.Difficulty
import com.jafforge.pocketllm.domain.model.LearningModule
import com.jafforge.pocketllm.domain.model.LearningSection
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EducationalContentRepository @Inject constructor() {

    fun getAllLearningModules(): List<LearningModule> = listOf(
        createLlmFoundationsModule(),
        createOnDeviceInferenceModule(),
        createPromptingEssentialsModule(),
        createGenerationControlsModule(),
        createPrivacySafetyModule(),
        createGlossaryModule()
    )

    fun getModuleById(id: String): LearningModule? = getAllLearningModules().find { it.id == id }

    private fun createLlmFoundationsModule(): LearningModule = LearningModule(
        id = "llm_foundations",
        title = "What Is a Large Language Model?",
        description = "Plain-language explanation of how modern LLMs understand and generate text.",
        icon = "🧠",
        estimatedTime = 6,
        difficulty = Difficulty.BEGINNER,
        sections = listOf(
            LearningSection(
                title = "In Plain Language",
                content = "A large language model (LLM) is software trained on massive text collections so it can predict what words should come next. Instead of memorising sentences, it learns statistical patterns: the relationships between words, phrases, and ideas. When you ask a question, the model looks at everything you typed and keeps guessing the most likely next token (a short fragment of text) until it has formed a complete answer."
            ),
            LearningSection(
                title = "Why the Training Matters",
                content = "Training runs on specialised hardware for weeks or months. During that time the model adjusts billions of internal weights to minimise prediction mistakes. Those weights become the model you download. They store the patterns of language—not facts in a database—and that is why wording and context strongly influence the output.",
                tips = listOf(
                    "LLMs do not browse the internet; they rely on what they learned during training.",
                    "They approximate reasoning by predicting likely continuations, not by executing symbolic logic.",
                    "They respond faster when you provide clear roles, objectives, and constraints." 
                )
            ),
            LearningSection(
                title = "Why Responses Change",
                content = "Because the model predicts the next token, two replies to the same question can differ. Temperature and other sampling controls adjust how adventurous those predictions can be. Deterministic settings make the model stick to the safest continuation. Higher creativity settings let it explore less likely but potentially more interesting wording."
            )
        )
    )

    private fun createOnDeviceInferenceModule(): LearningModule = LearningModule(
        id = "on_device_inference",
        title = "How PocketLLM Runs Models Locally",
        description = "Step-by-step look at what happens when you load and use a model on your phone.",
        icon = "📱",
        estimatedTime = 7,
        difficulty = Difficulty.BEGINNER,
        sections = listOf(
            LearningSection(
                title = "Loading the Model",
                content = "When you choose a model, PocketLLM stores a single file that contains the learned weights. During initialisation the app maps those weights into memory and creates an inference session. Larger models need more RAM because more parameters must be available at once."
            ),
            LearningSection(
                title = "Processing a Prompt",
                content = "Every prompt is tokenised. Tokens are numeric IDs that represent words or word fragments. The sequence of tokens is passed through the neural network layer by layer. Each layer refines the internal representation until the model can estimate the probability for the next token."
            ),
            LearningSection(
                title = "Generating the Reply",
                content = "The model samples a token based on those probabilities, appends it to the sequence, and repeats the process. This loop continues until the model generates an end-of-response token or hits a length limit. PocketLLM streams tokens as they are produced, so you see the answer build in real time.",
                tips = listOf(
                    "On-device inference avoids sending prompts to external servers.",
                    "Long prompts and long answers use more RAM and battery.",
                    "Switch to a smaller model if your device pauses or closes the app." 
                )
            )
        )
    )

    private fun createPromptingEssentialsModule(): LearningModule = LearningModule(
        id = "prompting_essentials",
        title = "Prompting Essentials",
        description = "Guidelines for writing prompts that LLMs can follow reliably.",
        icon = "✍️",
        estimatedTime = 8,
        difficulty = Difficulty.INTERMEDIATE,
        sections = listOf(
            LearningSection(
                title = "Give the Model a Role",
                content = "LLMs respond best when the prompt establishes context. Opening with \"You are a fact-checking assistant\" or \"You are helping me draft release notes\" narrows the space of possible answers and reduces vague replies."
            ),
            LearningSection(
                title = "State the Objective",
                content = "Describe the task in concrete language. If you need a summary, mention the target audience and the length. If you need code, specify the language, framework, and any constraints. Ambiguous prompts produce average responses because the model cannot infer your intent."
            ),
            LearningSection(
                title = "Add Structure",
                content = "Request the format you expect—bullet list, table, numbered steps. Use examples when possible. Few-shot prompting (providing a couple of input/output pairs) teaches the model the pattern you want."
            ),
            LearningSection(
                title = "Iterate",
                content = "If the first answer is off, clarify the gaps instead of starting over. Reference parts of the previous reply (\"expand section two\", \"use a friendlier tone\"). The conversation history keeps the context alive."
            )
        )
    )

    private fun createGenerationControlsModule(): LearningModule = LearningModule(
        id = "generation_controls",
        title = "Temperature, Top-K, and Top-P",
        description = "How decoding settings influence creativity, repetition, and determinism.",
        icon = "🎛️",
        estimatedTime = 6,
        difficulty = Difficulty.INTERMEDIATE,
        sections = listOf(
            LearningSection(
                title = "Temperature",
                content = "Temperature scales the probability distribution before sampling. Values near 0 make the distribution sharp: the model mostly picks the highest-probability token. Values around 0.7–0.9 allow variation without going off-topic. Anything above 1.2 becomes imaginative but can drift or contradict itself.",
                tips = listOf(
                    "0.1 – 0.3 → factual answers, code, analysis",
                    "0.7 – 0.9 → balanced conversation",
                    "1.2+ → brainstorming, poetry"
                )
            ),
            LearningSection(
                title = "Top-K",
                content = "Top-K keeps only the K most probable next tokens and renormalises their probabilities. Small K (for example 10) forces tight, repetitive answers. Medium values (40–60) provide variety with control."
            ),
            LearningSection(
                title = "Top-P",
                content = "Top-P (also called nucleus sampling) chooses the smallest set of tokens whose cumulative probability exceeds P. It adapts to the context: if one token is obviously correct it keeps just that, but if the distribution is flat it includes more options."
            ),
            LearningSection(
                title = "Putting It Together",
                content = "Temperature, Top-K, and Top-P work together. PocketLLM lets you adjust them in Settings. Start with the defaults, tweak one parameter at a time, and review the output."
            )
        )
    )

    private fun createPrivacySafetyModule(): LearningModule = LearningModule(
        id = "privacy_safety",
        title = "Privacy & Responsible Use",
        description = "What stays on device, what to avoid, and how to evaluate answers critically.",
        icon = "🔐",
        estimatedTime = 5,
        difficulty = Difficulty.BEGINNER,
        sections = listOf(
            LearningSection(
                title = "Local by Design",
                content = "PocketLLM does not send prompts or replies to external servers. Everything lives in your app sandbox unless you manually export it. Delete downloaded models at any time to reclaim space."
            ),
            LearningSection(
                title = "Mind the Content",
                content = "Even offline models can reproduce bias or produce inaccurate statements. Double-check anything factual or sensitive. Avoid generating content that violates laws or the policies of platforms where you plan to share the output.",
                tips = listOf(
                    "Treat model output as a draft—verify before acting on it.",
                    "Keep a human in the loop for decisions that matter.",
                    "Remember that prompts may be recoverable by someone with device access." 
                )
            )
        )
    )

    private fun createGlossaryModule(): LearningModule = LearningModule(
        id = "glossary",
        title = "Key Terms Glossary",
        description = "Short definitions for jargon you will encounter in the app and in AI discussions.",
        icon = "📚",
        estimatedTime = 4,
        difficulty = Difficulty.BEGINNER,
        sections = listOf(
            LearningSection(
                title = "Core Vocabulary",
                content = "Keep this list handy when you come across technical terms in the app or documentation.",
                tips = listOf(
                    "Token – the smallest unit of text the model processes. Think of it as a word fragment.",
                    "Context window – the maximum number of tokens the model can consider at once (prompt + reply).",
                    "Inference – the process of running the trained model to generate an answer.",
                    "Quantisation – compressing model weights to use less memory, often with a slight quality trade-off.",
                    "Decoder-only model – the architecture used by PocketLLM; it predicts text left-to-right." 
                )
            ),
            LearningSection(
                title = "Quality & Evaluation",
                content = "Metrics you may see when comparing models online.",
                tips = listOf(
                    "Perplexity – how well a model predicts a sample; lower is better.",
                    "Benchmark – a standardised test (e.g., MMLU, GSM8K) used to compare models.",
                    "Hallucination – a confident answer that is factually incorrect.",
                    "Guardrails – techniques or policies that steer a model away from unsafe output." 
                )
            )
        )
    )
}

