package com.jafforge.pocketllm.data.util

import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File

class FileIntegrityVerifierTest {

    private lateinit var testFile: File
    private val testContent = "Hello, World! This is a test file for integrity verification."

    @Before
    fun setup() {
        testFile = File.createTempFile("test_model", ".bin")
        testFile.writeText(testContent)
    }

    @After
    fun cleanup() {
        if (testFile.exists()) {
            testFile.delete()
        }
    }

    @Test
    fun `computeSha256 returns consistent hash for file`() = runTest {
        val actualHash = FileIntegrityVerifier.computeSha256(testFile)

        assertEquals(64, actualHash.length)
        assertTrue(actualHash.matches(Regex("[a-f0-9]{64}")))
    }

    @Test
    fun `computeSha256 returns same hash for same content`() = runTest {
        val hash1 = FileIntegrityVerifier.computeSha256(testFile)
        val hash2 = FileIntegrityVerifier.computeSha256(testFile)

        assertEquals(hash1, hash2)
    }

    @Test
    fun `computeSha256 returns different hash for different content`() = runTest {
        val hash1 = FileIntegrityVerifier.computeSha256(testFile)

        testFile.writeText("Different content")
        val hash2 = FileIntegrityVerifier.computeSha256(testFile)

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun `verifyFileSize returns true when size matches exactly`() {
        val oneMbFile = File.createTempFile("test_exact", ".bin")
        try {
            val exactSize = 1024 * 1024
            oneMbFile.writeBytes(ByteArray(exactSize) { 0 })

            assertTrue(FileIntegrityVerifier.verifyFileSize(oneMbFile, 1, tolerancePercent = 5.0))
        } finally {
            oneMbFile.delete()
        }
    }

    @Test
    fun `verifyFileSize returns true when size is within tolerance`() {
        val oneMbFile = File.createTempFile("test_1mb", ".bin")
        try {
            val oneMbContent = ByteArray(1024 * 1024) { it.toByte() }
            oneMbFile.writeBytes(oneMbContent)

            assertTrue(FileIntegrityVerifier.verifyFileSize(oneMbFile, 1, tolerancePercent = 5.0))
        } finally {
            oneMbFile.delete()
        }
    }

    @Test
    fun `verifyFileSize returns false when size is outside tolerance`() {
        val smallFile = File.createTempFile("test_small", ".bin")
        try {
            smallFile.writeText("Small content")

            assertFalse(FileIntegrityVerifier.verifyFileSize(smallFile, 100, tolerancePercent = 5.0))
        } finally {
            smallFile.delete()
        }
    }

    @Test
    fun `verifyFileSize returns false when file does not exist`() {
        val nonExistentFile = File("nonexistent.bin")
        val result = FileIntegrityVerifier.verifyFileSize(nonExistentFile, 1)

        assertFalse(result)
    }

    @Test
    fun `verifyFileIntegrity returns Valid when file matches hash and size`() = runTest {
        val testLargeFile = File.createTempFile("test_integrity", ".bin")
        try {
            val exactSize = 1024 * 1024
            testLargeFile.writeBytes(ByteArray(exactSize) { it.toByte() })

            val correctHash = FileIntegrityVerifier.computeSha256(testLargeFile)

            val result = FileIntegrityVerifier.verifyFileIntegrity(
                file = testLargeFile,
                expectedSha256 = correctHash,
                expectedSizeMB = 1
            )

            assertTrue(result is IntegrityResult.Valid)
            assertTrue(result.isValid)
        } finally {
            testLargeFile.delete()
        }
    }

    @Test
    fun `verifyFileIntegrity returns HashMismatch when SHA256 does not match`() = runTest {
        val testLargeFile = File.createTempFile("test_hash_mismatch", ".bin")
        try {
            testLargeFile.writeBytes(ByteArray(1024 * 1024) { it.toByte() })

            val wrongHash = "0000000000000000000000000000000000000000000000000000000000000000"

            val result = FileIntegrityVerifier.verifyFileIntegrity(
                file = testLargeFile,
                expectedSha256 = wrongHash,
                expectedSizeMB = 1
            )

            assertTrue(result is IntegrityResult.HashMismatch)
            assertFalse(result.isValid)
            assertTrue(result.errorMessage.contains("integrity check failed"))
        } finally {
            testLargeFile.delete()
        }
    }

    @Test
    fun `verifyFileIntegrity returns SizeMismatch when size is wrong`() = runTest {
        val result = FileIntegrityVerifier.verifyFileIntegrity(
            file = testFile,
            expectedSha256 = null,
            expectedSizeMB = 1000
        )

        assertTrue(result is IntegrityResult.SizeMismatch)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage.contains("size mismatch"))
    }

    @Test
    fun `verifyFileIntegrity returns FileNotFound when file does not exist`() = runTest {
        val nonExistentFile = File("nonexistent.bin")

        val result = FileIntegrityVerifier.verifyFileIntegrity(
            file = nonExistentFile,
            expectedSha256 = "somehash",
            expectedSizeMB = 1
        )

        assertTrue(result is IntegrityResult.FileNotFound)
        assertFalse(result.isValid)
        assertEquals("File not found", result.errorMessage)
    }

    @Test
    fun `verifyFileIntegrity skips hash check when expectedSha256 is null`() = runTest {
        val testLargeFile = File.createTempFile("test_skip_hash", ".bin")
        try {
            testLargeFile.writeBytes(ByteArray(1024 * 1024) { it.toByte() })

            val result = FileIntegrityVerifier.verifyFileIntegrity(
                file = testLargeFile,
                expectedSha256 = null,
                expectedSizeMB = 1
            )

            assertTrue(result is IntegrityResult.Valid)
        } finally {
            testLargeFile.delete()
        }
    }

    @Test
    fun `verifyFileIntegrity handles case insensitive hash comparison`() = runTest {
        val testLargeFile = File.createTempFile("test_case_insensitive", ".bin")
        try {
            testLargeFile.writeBytes(ByteArray(1024 * 1024) { it.toByte() })

            val hash = FileIntegrityVerifier.computeSha256(testLargeFile)
            val upperCaseHash = hash.uppercase()

            val result = FileIntegrityVerifier.verifyFileIntegrity(
                file = testLargeFile,
                expectedSha256 = upperCaseHash,
                expectedSizeMB = 1
            )

            assertTrue(result is IntegrityResult.Valid)
        } finally {
            testLargeFile.delete()
        }
    }

    @Test
    fun `IntegrityResult Valid has empty error message`() {
        val result = IntegrityResult.Valid
        assertEquals("", result.errorMessage)
    }

    @Test
    fun `IntegrityResult SizeMismatch has descriptive error message`() {
        val result = IntegrityResult.SizeMismatch(
            expected = 1024L * 1024 * 1024,
            actual = 512L * 1024 * 1024
        )

        assertTrue(result.errorMessage.contains("1024MB"))
        assertTrue(result.errorMessage.contains("512MB"))
    }
}
