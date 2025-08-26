package com.jafforge.pocketllm.data.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object FileIntegrityVerifier {
    
    /**
     * Computes SHA256 hash of a file
     */
    suspend fun computeSha256(file: File): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(8192)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }
    
    /**
     * Verifies file size matches expected size (with tolerance)
     */
    fun verifyFileSize(file: File, expectedSizeMB: Int, tolerancePercent: Double = 5.0): Boolean {
        if (!file.exists()) return false
        
        val expectedBytes = expectedSizeMB * 1024 * 1024L
        val actualBytes = file.length()
        val tolerance = expectedBytes * (tolerancePercent / 100.0)
        
        return actualBytes >= (expectedBytes - tolerance) && actualBytes <= (expectedBytes + tolerance)
    }
    
    /**
     * Verifies file integrity using SHA256 hash (if provided) and size
     */
    suspend fun verifyFileIntegrity(
        file: File, 
        expectedSha256: String?, 
        expectedSizeMB: Int
    ): IntegrityResult = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            return@withContext IntegrityResult.FileNotFound
        }
        
        // Check file size first (quick check)
        if (!verifyFileSize(file, expectedSizeMB)) {
            return@withContext IntegrityResult.SizeMismatch(
                expected = expectedSizeMB * 1024 * 1024L,
                actual = file.length()
            )
        }
        
        // Check SHA256 hash if provided (thorough but slower)
        if (expectedSha256 != null) {
            val actualSha256 = computeSha256(file)
            if (actualSha256.lowercase() != expectedSha256.lowercase()) {
                return@withContext IntegrityResult.HashMismatch(
                    expected = expectedSha256,
                    actual = actualSha256
                )
            }
        }
        
        IntegrityResult.Valid
    }
}

sealed class IntegrityResult {
    object Valid : IntegrityResult()
    object FileNotFound : IntegrityResult()
    
    data class SizeMismatch(
        val expected: Long,
        val actual: Long
    ) : IntegrityResult()
    
    data class HashMismatch(
        val expected: String,
        val actual: String
    ) : IntegrityResult()
    
    val isValid: Boolean get() = this is Valid
    val errorMessage: String get() = when (this) {
        is Valid -> ""
        is FileNotFound -> "File not found"
        is SizeMismatch -> "File size mismatch: expected ${expected / (1024 * 1024)}MB, got ${actual / (1024 * 1024)}MB"
        is HashMismatch -> "File integrity check failed: SHA256 hash mismatch"
    }
}