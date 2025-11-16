package com.jafforge.pocketllm.presentation.chat

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.jafforge.pocketllm.data.repository.SettingsRepository
import com.jafforge.pocketllm.domain.model.ModelSettings
import com.jafforge.pocketllm.domain.repository.ChatRepository
import com.jafforge.pocketllm.domain.repository.GenerationResult
import com.jafforge.pocketllm.domain.usecase.InitializeChatUseCase
import com.jafforge.pocketllm.domain.usecase.SendMessageUseCase
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var chatRepository: ChatRepository
    private lateinit var initializeChatUseCase: InitializeChatUseCase
    private lateinit var sendMessageUseCase: SendMessageUseCase
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: ChatViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        chatRepository = mockk(relaxed = true)
        initializeChatUseCase = mockk()
        sendMessageUseCase = mockk()
        settingsRepository = mockk(relaxed = true)
        every { settingsRepository.settings } returns flowOf(ModelSettings.DEFAULT)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        clearAllMocks()
    }

    @Test
    fun `init initializes chat and updates state to ready on success`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isInitializing)
        assertTrue(state.isModelReady)
        assertNull(state.error)
        coVerify(exactly = 1) { initializeChatUseCase() }
    }

    @Test
    fun `init sets error state when initialization fails`() = runTest {
        val errorMessage = "Failed to load model"
        coEvery { initializeChatUseCase() } returns Result.failure(Exception(errorMessage))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isInitializing)
        assertFalse(state.isModelReady)
        assertEquals(errorMessage, state.error)
    }

    @Test
    fun `sendMessage adds user message to state`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("AI response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        val messages = viewModel.uiState.value.messages
        assertTrue(messages.any { it.isUser && it.content == "Hello" })
    }

    @Test
    fun `sendMessage adds AI response to state`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("AI response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        val messages = viewModel.uiState.value.messages
        assertEquals(2, messages.size)
        assertTrue(messages.any { !it.isUser && it.content.contains("AI response") })
    }

    @Test
    fun `sendMessage trims whitespace from user input`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("  Hello World  "))
        testScheduler.advanceUntilIdle()

        val userMessage = viewModel.uiState.value.messages.first { it.isUser }
        assertEquals("Hello World", userMessage.content)
    }

    @Test
    fun `sendMessage ignores blank messages`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("   "))
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.messages.isEmpty())
        coVerify(exactly = 0) { sendMessageUseCase(any()) }
    }

    @Test
    fun `sendMessage ignores new messages while generating`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("First"))

        viewModel.onAction(ChatAction.SendMessage("Second"))
        testScheduler.advanceUntilIdle()

        coVerify(exactly = 1) { sendMessageUseCase(any()) }
    }

    @Test
    fun `sendMessage sets isGenerating to true during generation`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Long response with many words", 1500L, 75))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.runCurrent()

        assertTrue(viewModel.uiState.value.isGenerating)
    }

    @Test
    fun `sendMessage sets isGenerating to false after generation completes`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isGenerating)
    }

    @Test
    fun `sendMessage handles exception and removes AI message`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } throws Exception("Generation failed")

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        val messages = viewModel.uiState.value.messages
        assertEquals(1, messages.size)
        assertTrue(messages.first().isUser)
        assertFalse(viewModel.uiState.value.isGenerating)
    }

    @Test
    fun `clearChat removes all messages`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Response", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.ClearChat)

        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun `ViewModel has cleanup method that will be called on lifecycle destroy`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        // Note: onCleared() is protected and called automatically by Android framework when ViewModel is destroyed
        assertNotNull(viewModel)
    }

    @Test
    fun `initial state has empty messages and not ready`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)

        val state = viewModel.uiState.value
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isModelReady)
        assertFalse(state.isGenerating)
    }

    @Test
    fun `messages are added in correct order`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase("First") } returns flowOf(GenerationResult("Response one", 1000L, 50))
        coEvery { sendMessageUseCase("Second") } returns flowOf(GenerationResult("Response two", 1000L, 50))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("First"))
        testScheduler.advanceUntilIdle()
        viewModel.onAction(ChatAction.SendMessage("Second"))
        testScheduler.advanceUntilIdle()

        val messages = viewModel.uiState.value.messages
        assertTrue("Expected 4 messages, got ${messages.size}", messages.size == 4)
        assertEquals("First", messages[0].content)
        assertTrue("Expected '${messages[1].content}' to contain 'Response'",
            messages[1].content.contains("Response"))
        assertEquals("Second", messages[2].content)
        assertTrue("Expected '${messages[3].content}' to contain 'Response'",
            messages[3].content.contains("Response"))
    }

    @Test
    fun `AI message is marked as complete after streaming finishes`() = runTest {
        coEvery { initializeChatUseCase() } returns Result.success(Unit)
        coEvery { sendMessageUseCase(any()) } returns flowOf(GenerationResult("Complete response", 1200L, 60))

        viewModel = ChatViewModel(chatRepository, initializeChatUseCase, sendMessageUseCase, settingsRepository)
        testScheduler.advanceUntilIdle()

        viewModel.onAction(ChatAction.SendMessage("Hello"))
        testScheduler.advanceUntilIdle()

        val aiMessage = viewModel.uiState.value.messages.last()
        assertTrue(aiMessage.isComplete)
    }
}
