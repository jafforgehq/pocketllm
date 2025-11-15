package com.jafforge.pocketllm.domain.exception

class ModelInitializationException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)
