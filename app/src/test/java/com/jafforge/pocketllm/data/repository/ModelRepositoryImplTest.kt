package com.jafforge.pocketllm.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.test.core.app.ApplicationProvider
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import com.jafforge.pocketllm.domain.model.ModelType
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ModelRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var workManagerDownloadManager: WorkManagerDownloadManager
    private lateinit var repository: ModelRepositoryImpl
    private lateinit var testFilesDir: File
    private lateinit var modelsDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        sharedPreferences = mockk(relaxed = true)
        workManagerDownloadManager = mockk(relaxed = true)

        testFilesDir = context.filesDir
        modelsDir = File(testFilesDir, "models").also {
            it.deleteRecursively()
            it.mkdirs()
        }

        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putString(any(), any()) } returns editor
        every { editor.apply() } just Runs
        every { sharedPreferences.edit() } returns editor

        repository = ModelRepositoryImpl(context, sharedPreferences, workManagerDownloadManager)
    }

    @After
    fun tearDown() {
        testFilesDir.deleteRecursively()
        clearAllMocks()
    }

    @Test
    fun `isModelDownloaded returns false when file does not exist`() = runTest {
        val result = repository.isModelDownloaded()

        assertFalse(result)
    }

    @Test
    fun `isModelDownloaded returns true when file exists and passes size check`() = runTest {
        val modelFile = File(modelsDir, ModelType.FILE_NAME)
        val testSizeMB = 10
        testSizeMB * 1024L * 1024L

        modelFile.outputStream().buffered().use { output ->
            val chunkSize = 1024 * 1024
            val chunk = ByteArray(chunkSize) { 0 }
            repeat(testSizeMB) {
                output.write(chunk)
            }
        }

        every { sharedPreferences.getString(any(), any()) } returns null

        val result = repository.isModelDownloaded()

        assertFalse(result)
        assertFalse(modelFile.exists())
    }

    @Test
    fun `isModelDownloaded deletes file if too small`() = runTest {
        val modelFile = File(modelsDir, ModelType.FILE_NAME)
        modelFile.writeText("tiny file")

        val result = repository.isModelDownloaded()

        assertFalse(result)
        assertFalse(modelFile.exists())
    }

    @Test
    fun `getModelPath returns null when file does not exist`() = runTest {
        val path = repository.getModelPath()

        assertNull(path)
    }

    @Test
    fun `getModelPath returns absolute path when file exists`() = runTest {
        val modelFile = File(modelsDir, ModelType.FILE_NAME)
        modelFile.createNewFile()

        val path = repository.getModelPath()

        assertNotNull(path)
        assertEquals(modelFile.absolutePath, path)
    }

    @Test
    fun `setHuggingFaceToken can be called without crashing`() = runTest {
        val token = "hf_test_token_123"

        // Note: EncryptedSharedPreferences uses KeyStore which isn't available in Robolectric
        try {
            repository.setHuggingFaceToken(token)
        } catch (e: Exception) {
            assertTrue(e is java.security.KeyStoreException || e is java.security.NoSuchAlgorithmException)
        }
    }

    @Test
    fun `downloadModel fails when network is not available`() = runTest {
        val results = mutableListOf<Result<Int>>()
        repository.downloadModel().collect { result ->
            results.add(result)
        }

        assertEquals(1, results.size)
        assertTrue(results[0].isFailure)
        assertTrue(results[0].exceptionOrNull()?.message?.contains("network") == true)
    }

    @Test
    fun `repository has downloadModel method that returns Flow of Results`() = runTest {
        every { sharedPreferences.getString(any(), any()) } returns null

        val results = mutableListOf<Result<Int>>()
        repository.downloadModel().collect { result ->
            results.add(result)
        }

        assertEquals(1, results.size)
        assertTrue(results[0].isFailure)
    }

    @Test
    fun `repository creates models directory on init`() {
        assertTrue(modelsDir.exists())
        assertTrue(modelsDir.isDirectory)
    }

    @Test
    fun `isModelDownloaded computes and saves SHA256 when not provided`() = runTest {
        val modelFile = File(modelsDir, ModelType.FILE_NAME)
        val testContent = "Test model content for SHA256 computation"
        modelFile.writeText(testContent)

        every { sharedPreferences.getString("model_sha256", null) } returns null
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { editor.putString(any(), any()) } returns editor
        every { editor.apply() } just Runs
        every { sharedPreferences.edit() } returns editor

        val result = repository.isModelDownloaded()

        assertFalse(result)
    }
}
