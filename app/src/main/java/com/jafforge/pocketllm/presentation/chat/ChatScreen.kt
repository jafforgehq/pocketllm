package com.jafforge.pocketllm.presentation.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.domain.model.ChatMessage
import com.jafforge.pocketllm.presentation.chat.components.GenerationStatsCard
import com.jafforge.pocketllm.presentation.chat.components.ThinkingIndicator
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jafforge.pocketllm.R
import com.jafforge.pocketllm.ui.theme.CornerRadii
import com.jafforge.pocketllm.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateToModelPicker: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToChatHistory: () -> Unit,
    onNavigateToEducation: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var messageText by rememberSaveable { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val isAtConversationEnd by remember(uiState.messages.size) {
        derivedStateOf {
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()
            val lastIndex = uiState.messages.lastIndex
            if (lastIndex < 0) {
                true
            } else {
                lastVisibleItem == null || lastVisibleItem.index >= lastIndex - 1
            }
        }
    }

    LaunchedEffect(uiState.messages.size, isAtConversationEnd) {
        if (uiState.messages.isNotEmpty() && isAtConversationEnd) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    
    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                ChatUiEvent.NavigateToModelPicker -> onNavigateToModelPicker()
                is ChatUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    if (uiState.isInitializing) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(stringResource(id = R.string.chat_initializing_message))
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.chat_title)) },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = !showMenu }
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = stringResource(id = R.string.chat_menu)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.chat_menu_new)) },
                                onClick = {
                                    viewModel.onAction(ChatAction.ClearChat)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.chat_menu_change_model)) },
                                onClick = {
                                    viewModel.onAction(ChatAction.ChangeModel)
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Build, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.chat_menu_education)) },
                                onClick = {
                                    onNavigateToEducation()
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Info, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.chat_menu_history)) },
                                onClick = {
                                    onNavigateToChatHistory()
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.chat_menu_settings)) },
                                onClick = {
                                    onNavigateToSettings()
                                    showMenu = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Settings, contentDescription = null)
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // No model selected banner
            if (!uiState.isModelReady && !uiState.isInitializing) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Spacing.md))
                            Text(
                                text = stringResource(id = R.string.chat_no_model_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        
                        Text(
                            text = stringResource(id = R.string.chat_no_model_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        
                        Spacer(modifier = Modifier.height(Spacing.md))
                        
                        Button(
                            onClick = onNavigateToModelPicker,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text(stringResource(id = R.string.chat_choose_model))
                        }
                    }
                }
            }
            
            // Messages
            if (uiState.messages.isEmpty()) {
                EmptyChatState(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Spacing.lg),
                    onNavigateToModelPicker = onNavigateToModelPicker,
                    onNavigateToEducation = onNavigateToEducation,
                    isModelReady = uiState.isModelReady
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    contentPadding = PaddingValues(vertical = Spacing.sm)
                ) {
                    items(
                        items = uiState.messages,
                        key = { it.id }
                    ) { message ->
                        MessageBubble(message = message)
                    }
                }
            }

            // Input area
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canSend = uiState.isModelReady && messageText.isNotBlank() && !uiState.isGenerating
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = {
                            val hint = if (uiState.isModelReady) {
                                R.string.chat_input_hint_ready
                            } else {
                                R.string.chat_input_hint_select_model
                            }
                            Text(text = stringResource(id = hint))
                        },
                        modifier = Modifier.weight(1f),
                        maxLines = 4,
                        enabled = uiState.isModelReady && !uiState.isGenerating,
                        shape = RoundedCornerShape(CornerRadii.lg),
                        keyboardOptions = KeyboardOptions.Default.copy(
                            imeAction = if (uiState.isModelReady) ImeAction.Send else ImeAction.Default
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canSend) {
                                    viewModel.onAction(ChatAction.SendMessage(messageText))
                                    messageText = ""
                                    focusManager.clearFocus()
                                }
                            }
                        )
                    )
                    
                    Spacer(modifier = Modifier.width(Spacing.md))
                    
                    val sendDescription = stringResource(id = R.string.chat_send)
                    val sendContainerColor = if (canSend) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val sendContentColor = if (canSend) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }

                    Box(
                        modifier = Modifier.size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FloatingActionButton(
                            onClick = {
                                if (canSend) {
                                    viewModel.onAction(ChatAction.SendMessage(messageText))
                                    messageText = ""
                                    focusManager.clearFocus()
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = sendDescription
                                },
                            containerColor = sendContainerColor,
                            contentColor = sendContentColor,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = if (canSend) 6.dp else 2.dp
                            )
                        ) {
                            if (uiState.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send, 
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatState(
    modifier: Modifier = Modifier,
    onNavigateToModelPicker: () -> Unit,
    onNavigateToEducation: () -> Unit,
    isModelReady: Boolean
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.chat_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = stringResource(id = R.string.chat_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(Spacing.lg))

        FilledTonalButton(
            onClick = onNavigateToEducation,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(id = R.string.chat_empty_suggestion_learn))
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Button(
            onClick = onNavigateToModelPicker,
            enabled = !isModelReady,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(id = R.string.chat_empty_suggestion_models))
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xs),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f),
            shape = RoundedCornerShape(
                topStart = CornerRadii.lg,
                topEnd = CornerRadii.lg,
                bottomStart = if (message.isUser) CornerRadii.lg else CornerRadii.xs,
                bottomEnd = if (message.isUser) CornerRadii.xs else CornerRadii.lg
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser) 
                    MaterialTheme.colorScheme.primary 
                else 
                    MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
            ) {
                Text(
                    text = if (message.isUser) stringResource(id = R.string.chat_sender_you) else stringResource(
                        id = R.string.chat_sender_assistant
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (message.isUser) 
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                    else 
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                
                Spacer(modifier = Modifier.height(Spacing.sm))
                
                // Thinking indicator for AI messages
                if (message.isThinking && message.thinkingState != null) {
                    ThinkingIndicator(
                        thinkingState = message.thinkingState,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                }
                
                // Message content
                if (message.content.isNotBlank()) {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.2
                        ),
                        color = if (message.isUser) 
                            MaterialTheme.colorScheme.onPrimary
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Show typing indicator for incomplete AI messages (streaming)
                    if (!message.isUser && !message.isComplete && !message.isThinking) {
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        TypingIndicator()
                    }
                }
                
                Spacer(modifier = Modifier.height(Spacing.sm))
                
                Text(
                    text = message.formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.isUser) 
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                    else 
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                
                // Generation stats for completed AI messages
                if (message.hasStats && message.generationStats != null) {
                    Spacer(modifier = Modifier.height(Spacing.md))
                    GenerationStatsCard(
                        stats = message.generationStats
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    var dotCount by remember { mutableIntStateOf(1) }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            dotCount = (dotCount % 3) + 1
        }
    }
    
    Text(
        text = "•".repeat(dotCount),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    )
}
