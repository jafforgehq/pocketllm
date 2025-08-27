package com.jafforge.pocketllm.data.util

import kotlinx.coroutines.delay
import kotlin.math.pow

class DownloadRetryManager(
    private val maxRetries: Int = 3,
    private val baseDelayMs: Long = 2000L,
    private val maxDelayMs: Long = 30000L
) {
    
    /**
     * Executes a download operation with exponential backoff retry logic
     */
    suspend fun <T> executeWithRetry(
        operation: suspend (attempt: Int) -> T
    ): Result<T> {
        var lastException: Exception? = null
        
        repeat(maxRetries) { attempt ->
            try {
                val result = operation(attempt + 1)
                return Result.success(result)
            } catch (e: Exception) {
                lastException = e
                println("Download attempt ${attempt + 1} failed: ${e.message}")
                
                // Don't delay after the last attempt
                if (attempt < maxRetries - 1) {
                    val delayTime = calculateBackoffDelay(attempt)
                    println("Retrying in ${delayTime}ms...")
                    delay(delayTime)
                }
            }
        }
        
        return Result.failure(
            lastException ?: Exception("Download failed after $maxRetries attempts")
        )
    }
    
    /**
     * Calculates exponential backoff delay with jitter
     */
    private fun calculateBackoffDelay(attempt: Int): Long {
        val exponentialDelay = (baseDelayMs * 2.0.pow(attempt)).toLong()
        val delayWithCap = minOf(exponentialDelay, maxDelayMs)
        
        // Add jitter (±25% random variation) to avoid thundering herd
        val jitterRange = (delayWithCap * 0.25).toLong()
        val jitter = (-jitterRange..jitterRange).random()
        
        return maxOf(delayWithCap + jitter, 1000L) // Minimum 1 second delay
    }
}

/**
 * Common download error types
 */
sealed class DownloadError(message: String) : Exception(message) {
    class NetworkError(message: String) : DownloadError("Network error: $message")
    class ServerError(val code: Int, message: String) : DownloadError("Server error $code: $message")
    class FileSystemError(message: String) : DownloadError("File system error: $message")
    class IntegrityError(message: String) : DownloadError("File integrity error: $message")
    class UnknownError(message: String) : DownloadError("Unknown error: $message")
    
    companion object {
        fun fromDownloadManagerReason(reason: Int): DownloadError {
            return when (reason) {
                1000 -> NetworkError("HTTP data error")
                1001 -> ServerError(0, "Unhandled HTTP code")
                1002 -> FileSystemError("File error")
                1006 -> FileSystemError("Insufficient space")
                1007 -> NetworkError("Cannot resume download")
                1008 -> FileSystemError("Device not found")
                1009 -> NetworkError("Too many redirects")
                else -> UnknownError("Download manager error code: $reason")
            }
        }
    }
}