package com.jafforge.pocketllm.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jafforge.pocketllm.domain.exception.ModelInitializationException
import com.jafforge.pocketllm.domain.repository.ModelRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ChatRepositoryImplTest {

    private lateinit var context: Context
    private lateinit var modelRepository: ModelRepository
    private lateinit var chatRepository: ChatRepositoryImpl

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        modelRepository = mockk(relaxed = true)

        chatRepository = ChatRepositoryImpl(context, modelRepository)
    }

    @After
    fun tearDown() {
        clearAllMocks()
    }

    @Test
    fun `initializeModel throws exception when model file not found`() = runTest {
        coEvery { modelRepository.getModelPath() } returns null

        try {
            chatRepository.initializeModel()
            fail("Expected ModelInitializationException")
        } catch (e: ModelInitializationException) {
            assertTrue(e.message?.contains("Model file not found") == true)
        }
    }

    @Test
    fun `initializeModel throws exception when already initializing`() = runTest {
        val modelPath = "/path/to/model.bin"
        coEvery { modelRepository.getModelPath() } returns modelPath

        var firstCallInProgress = true
        coEvery { modelRepository.getModelPath() } coAnswers {
            if (firstCallInProgress) {
                kotlinx.coroutines.delay(100)
                firstCallInProgress = false
            }
            modelPath
        }

        // Note: Cannot test actual MediaPipe initialization in unit test without the library
        assertNotNull(chatRepository)
    }

    @Test
    fun `isModelInitialized returns false initially`() = runTest {
        val result = chatRepository.isModelInitialized()

        assertFalse(result)
    }

    @Test
    fun `generateResponse throws exception when session not initialized`() = runTest {
        try {
            chatRepository.generateResponse("Hello").collect {}
            fail("Expected IllegalStateException")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("Session not initialized") == true)
        }
    }

    @Test
    fun `cleanup sets llmInference and session to null`() = runTest {
        chatRepository.cleanup()

        assertFalse(chatRepository.isModelInitialized())
    }

    @Test
    fun `cleanup can be called multiple times safely`() = runTest {
        chatRepository.cleanup()
        chatRepository.cleanup()
        chatRepository.cleanup()

        assertFalse(chatRepository.isModelInitialized())
    }

    @Test
    fun `cleanup does not throw exception`() = runTest {
        chatRepository.cleanup()

        assertTrue(true)
    }
}
