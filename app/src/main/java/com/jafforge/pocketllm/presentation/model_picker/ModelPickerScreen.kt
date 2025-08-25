package com.jafforge.pocketllm.presentation.model_picker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerScreen(
    onNavigateToChat: () -> Unit,
    viewModel: ModelPickerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                ModelPickerUiEvent.NavigateToChat -> onNavigateToChat()
                is ModelPickerUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is ModelPickerUiEvent.ShowSuccess -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pick Your Model") }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.models) { model ->
                        ModelCard(
                            modelInfo = model,
                            onAction = viewModel::onAction,
                            isSelectingModel = uiState.isSelectingModel
                        )
                    }
                }
            }
        }
    }
    
    // License Dialog
    uiState.licenseDialogModel?.let { modelType ->
        if (uiState.showLicenseDialog) {
            LicenseAcceptanceDialog(
                modelType = modelType,
                onAccept = { viewModel.onAction(ModelPickerAction.AcceptLicense(modelType)) },
                onDismiss = { viewModel.onAction(ModelPickerAction.DismissLicenseDialog) }
            )
        }
    }
    
    // Token Input Dialog
    uiState.tokenDialogModel?.let { modelType ->
        if (uiState.showTokenDialog) {
            TokenInputDialog(
                modelType = modelType,
                onSave = { token -> viewModel.onAction(ModelPickerAction.SaveToken(token, modelType)) },
                onDismiss = { viewModel.onAction(ModelPickerAction.DismissTokenDialog) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelCard(
    modelInfo: ModelInfo,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modelInfo.canRun) 
                MaterialTheme.colorScheme.surface 
            else 
                MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = modelInfo.type.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                if (modelInfo.isRecommended) {
                    AssistChip(
                        onClick = { },
                        label = { Text("Recommended") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Size: ${modelInfo.type.fileSizeMB} MB • Min RAM: ${modelInfo.type.minRamGB} GB",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            // Show model-specific info
            when (modelInfo.type) {
                ModelType.GEMMA_3N_E2B_IT -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⭐ Latest Google model • Optimized efficiency and quality",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ModelType.QWEN_2_5_3B -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🚀 High-performance • Best quality responses",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ModelType.GEMMA3_1B_IT_Q8 -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⚡ Balanced • High quality 8-bit quantization",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                ModelType.GEMMA3_1B_IT_Q4 -> {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📱 Efficient • Fast 4-bit quantization for lower-end devices",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            
            if (modelInfo.type.requiresLicense) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "⚠️ Requires license acceptance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            // RAM warning for insufficient devices
            if (!modelInfo.canRun) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "❌ Insufficient RAM - requires ${modelInfo.type.minRamGB} GB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (modelInfo.isDownloading) {
                Column {
                    LinearProgressIndicator(
                        progress = { modelInfo.downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Downloading... ${modelInfo.downloadProgress}%",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                when {
                    modelInfo.isDownloading -> {
                        Button(
                            onClick = { /* Cancel download - can be implemented */ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Cancel")
                        }
                    }
                    modelInfo.isDownloaded -> {
                        Button(
                            onClick = { onAction(ModelPickerAction.SelectModel(modelInfo.type)) },
                            enabled = !isSelectingModel
                        ) {
                            Text(if (isSelectingModel) "Selecting..." else "Use Model")
                        }
                        OutlinedButton(
                            onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) }
                        ) {
                            Text("Delete")
                        }
                    }
                    modelInfo.canRun -> {
                        Button(
                            onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) }
                        ) {
                            Text("Download")
                        }
                    }
                    else -> {
                        Button(
                            onClick = { },
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Text("Requires ${modelInfo.type.minRamGB} GB RAM")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseAcceptanceDialog(
    modelType: ModelType,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "License Agreement Required",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = "The ${modelType.displayName} model requires accepting the Gemma license agreement before download.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "By clicking \"Accept & Download\", you agree to:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• The Gemma license terms and conditions\n" +
                          "• Responsible use of the AI model\n" +
                          "• Compliance with applicable laws",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "You can review the full license on the model's HuggingFace page",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept
            ) {
                Text("Accept & Download")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TokenInputDialog(
    modelType: ModelType,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var token by remember { mutableStateOf("") }
    var showInstructions by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "HuggingFace Access Token Required",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = "To download ${modelType.displayName}, you need a HuggingFace access token.",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                if (showInstructions) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "How to get your token:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "1. Go to huggingface.co\n" +
                              "2. Sign in to your account\n" +
                              "3. Visit Settings → Access Tokens\n" +
                              "4. Create a new token (Read access)\n" +
                              "5. Accept the model license on the model's page\n" +
                              "6. Paste your token below",
                        style = MaterialTheme.typography.bodySmall
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(
                        onClick = { showInstructions = false }
                    ) {
                        Text("Hide Instructions")
                    }
                } else {
                    TextButton(
                        onClick = { showInstructions = true }
                    ) {
                        Text("Show Instructions")
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Access Token") },
                    placeholder = { Text("hf_...") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your token is stored securely and only used for model downloads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(token) },
                enabled = token.trim().isNotEmpty()
            ) {
                Text("Save & Download")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}