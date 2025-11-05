package com.jafforge.pocketllm.domain.model

enum class ModelType(
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val fileSizeMB: Int,
    val minRamGB: Int,
    val promptFormat: PromptFormat = PromptFormat.DIRECT,
    val requiresLicense: Boolean = false,
    val expectedSha256: String? = null // Expected SHA256 hash for integrity verification
) {
    GEMMA_3N_E2B_IT(
        "Gemma 3N E2B Instruct",
        "gemma-3n-e2b-it-int4.task",
        "https://huggingface.co/google/gemma-3n-E2B-it-litert-preview/resolve/main/gemma-3n-E2B-it-int4.task",
        3000,
        4,
        PromptFormat.DIRECT,
        true
    ),
    
    QWEN_2_5_3B(
        "Qwen2.5 3B Instruct",
        "qwen2.5-3b-instruct-q8.task",
        "https://huggingface.co/litert-community/Qwen2.5-3B-Instruct/resolve/main/Qwen2.5-3B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        3053,
        6,
        PromptFormat.DIRECT,
        false
    ),
    
    GEMMA3_1B_IT_Q8(
        "Gemma3 1B Instruct (Q8)",
        "gemma3-1b-it-q8.task",
        "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/Gemma3-1B-IT_multi-prefill-seq_q8_ekv1280.task",
        1024,
        3,
        PromptFormat.DIRECT,
        true
    ),
    
    GEMMA3_1B_IT_Q4(
        "Gemma3 1B Instruct (Q4)",
        "gemma3-1b-it-q4.task",
        "https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/Gemma3-1B-IT_multi-prefill-seq_dynamic_int4_ekv1280.task",
        512,
        2,
        PromptFormat.DIRECT,
        true
    ),

    DEEPSEEK_R1_QWEN_1_5B_Q8(
        "DeepSeek R1 Distill Qwen 1.5B (Q8)",
        "deepseek_q8_ekv1280.task",
        "https://huggingface.co/litert-community/DeepSeek-R1-Distill-Qwen-1.5B/resolve/main/deepseek_q8_ekv1280.task",
        1850,
        4,
        PromptFormat.REASONING
    )
}
