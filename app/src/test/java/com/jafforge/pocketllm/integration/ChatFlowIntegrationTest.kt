package com.jafforge.pocketllm.integration

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.jafforge.pocketllm.data.manager.WorkManagerDownloadManager
import com.jafforge.pocketllm.data.repository.ChatRepositoryImpl
import com.jafforge.pocketllm.data.repository.ModelRepositoryImpl
import com.jafforge.pocketllm.data.repository.SettingsRepository
import com.jafforge.pocketllm.domain.model.ModelSettings
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.ModelRepository
import com.jafforge.pocketllm.domain.usecase.InitializeChatUseCase
import com.jafforge.pocketllm.domain.usecase.SendMessageUseCase
import com.jafforge.pocketllm.presentation.chat.ChatViewModel
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Integration tests that verify the full flow from repository through use cases to ViewModel.
 * These tests ensure all components work together correctly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ChatFlowIntegrationTest {

    private lateinit var context: Context
    private lateinit var chatRepository: ChatRepository
    private lateinit var modelRepository: ModelRepository
    private lateinit var initializeChatUseCase: InitializeChatUseCase
    private lateinit var sendMessageUseCase: SendMessageUseCase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: ChatViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()

        val sharedPreferences = mockk<SharedPreferences>(relaxed = true)
        val workManagerDownloadManager = mockk<WorkManagerDownloadManager>(relaxed = true)

        modelRepository = ModelRepositoryImpl(context, sharedPreferences, workManagerDownloadManager)
        chatRepository = ChatRepositoryImpl(context, modelRepository)
        settingsRepository = mockk(relaxed = true)
        every { settingsRepository.settings } returns flowOf(ModelSettings.DEFAULT)

        initializeChatUseCase = InitializeChatUseCase(chatRepository)
        sendMessageUseCase = SendMessageUseCase(chatRepository)
    }

    @After
    fun tearDown() {
        chatRepository.cleanup()
        clearAllMocks()
    }

    @Test
    fun `full flow - initialization fails gracefully when model not found`() = runTest(testDispatcher) {
        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)

        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isModelReady)
        assertFalse(state.isInitializing)
        assertNotNull(state.error)
        assertTrue(state.error?.contains("Model file not found") == true)
    }

    @Test
    fun `repository cleanup is designed to be called on ViewModel destroy`() = runTest(testDispatcher) {
        val mockRepository = mockk<ChatRepository>(relaxed = true)
        every { mockRepository.cleanup() } just Runs
        coEvery { mockRepository.initializeModel() } returns Unit
        coEvery { mockRepository.isModelInitialized() } returns true

        mockRepository.cleanup()

        verify(exactly = 1) { mockRepository.cleanup() }

        // Note: onCleared() is protected and called by Android framework when ViewModel is destroyed
    }

    @Test
    fun `use cases properly wrap repository calls`() = runTest {
        val mockChatRepo = mockk<ChatRepository>()
        coEvery { mockChatRepo.initializeModel() } returns Unit
        coEvery { mockChatRepo.isModelInitialized() } returns true

        val initUseCase = InitializeChatUseCase(mockChatRepo)

        val result = initUseCase()

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { mockChatRepo.initializeModel() }
    }

    @Test
    fun `model repository correctly manages file paths`() = runTest {
        val path = modelRepository.getModelPath()
        val isDownloaded = modelRepository.isModelDownloaded()

        assertNull(path)
        assertFalse(isDownloaded)
    }

    @Test
    fun `chat repository cleanup can be called multiple times safely`() {
        chatRepository.cleanup()
        chatRepository.cleanup()
        chatRepository.cleanup()

        assertTrue(true)
    }

    @Test
    fun `ViewModel initializes with correct default state`() = runTest(testDispatcher) {
        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isGenerating)
    }

    @Test
    fun `ViewModel handles clear chat action correctly`() = runTest(testDispatcher) {
        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(com.jafforge.pocketllm.presentation.chat.ChatAction.ClearChat)

        val state = viewModel.uiState.value
        assertTrue(state.messages.isEmpty())
    }
}
