package com.jafforge.pocketllm.domain.exception

open class ModelInitializationException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class NoActiveModelException : ModelInitializationException(
    message = "No downloaded model is selected."
)
