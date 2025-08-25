package com.jafforge.pocketllm.domain.model

enum class ModelType(
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val fileSizeMB: Int,
    val minRamGB: Int,
    val promptFormat: PromptFormat = PromptFormat.DIRECT
) {
    QWEN_2_5_3B(
        "Qwen2.5 3B Instruct",
        "qwen2.5-3b-instruct-q8.task",
        "https://huggingface.co/litert-community/Qwen2.5-3B-Instruct/resolve/main/Qwen2.5-3B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        3053,
        6,
        PromptFormat.DIRECT
    )
    
    // Future models can be added here:
    // EXAMPLE_MODEL(
    //     "Example Model Name",
    //     "example-model.task",
    //     "https://huggingface.co/litert-community/example/resolve/main/example.task",
    //     fileSizeMB,
    //     minRamGB,
    //     PromptFormat.DIRECT
    // )
}