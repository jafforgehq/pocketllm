package com.jafforge.pocketllm.presentation.model_picker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.presentation.permission.NotificationPermissionDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerScreen(
    onNavigateToChat: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    onRequestNotificationPermission: (ModelType) -> Unit = {},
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
                is ModelPickerUiEvent.RequestNotificationPermission -> {
                    onRequestNotificationPermission(event.modelType)
                }
            }
        }
    }

    val showMenu = remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Models") },
                navigationIcon = {
                    onNavigateBack?.let { navigateBack ->
                        IconButton(onClick = navigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu.value = !showMenu.value }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                        }
                        DropdownMenu(
                            expanded = showMenu.value,
                            onDismissRequest = { showMenu.value = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                onClick = {
                                    onNavigateToSettings()
                                    showMenu.value = false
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
                .padding(16.dp)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading available models...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                ModernModelPicker(
                    models = uiState.models,
                    onAction = viewModel::onAction,
                    isSelectingModel = uiState.isSelectingModel
                )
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
    
    // Notification Permission Dialog
    uiState.notificationPermissionDialogModel?.let { modelType ->
        if (uiState.showNotificationPermissionDialog) {
            NotificationPermissionDialog(
                onAllowClicked = { viewModel.onAction(ModelPickerAction.AllowNotificationPermission(modelType)) },
                onDenyClicked = { viewModel.onAction(ModelPickerAction.DenyNotificationPermission(modelType)) },
                onDismiss = { viewModel.onAction(ModelPickerAction.DismissNotificationPermissionDialog) }
            )
        }
    }
}

// SmartStartHero removed per minimal onboarding

@Composable
private fun ModernModelPicker(
    models: List<ModelInfo>,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Performance tier section
        item {
            ModelCategorySection(
                title = "🚀 High Performance",
                description = "Best quality responses, requires more resources",
                models = models.filter { 
                    it.type == ModelType.GEMMA_3N_E2B_IT || it.type == ModelType.QWEN_2_5_3B 
                },
                onAction = onAction,
                isSelectingModel = isSelectingModel,
                gradientColors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary
                )
            )
        }
        
        // Efficiency tier section
        item {
            ModelCategorySection(
                title = "⚡ Balanced & Efficient",
                description = "Optimized for speed and lower resource usage",
                models = models.filter { 
                    it.type == ModelType.GEMMA3_1B_IT_Q8 || it.type == ModelType.GEMMA3_1B_IT_Q4 
                },
                onAction = onAction,
                isSelectingModel = isSelectingModel,
                gradientColors = listOf(
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.secondary
                )
            )
        }
    }
}


@Composable
private fun ModelCategorySection(
    title: String,
    description: String,
    models: List<ModelInfo>,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean,
    gradientColors: List<Color>
) {
    Column {
        // Category header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            brush = Brush.verticalGradient(gradientColors)
                        )
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${models.size} model${if (models.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Models list (non-scrollable)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            models.forEach { model ->
                EnhancedModelCard(
                    modelInfo = model,
                    onAction = onAction,
                    isSelectingModel = isSelectingModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnhancedModelCard(
    modelInfo: ModelInfo,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean
) {
    var showDetails by rememberSaveable(modelInfo.type) { mutableStateOf(false) }

    val containerColor = when {
        modelInfo.isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        modelInfo.errorMessage != null -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
        else -> MaterialTheme.colorScheme.surface
    }

    val cardBorder = when {
        modelInfo.isSelected -> CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
            ),
            width = 2.dp
        )
        else -> null
    }

    val statusText = when {
        modelInfo.errorMessage != null -> "Download failed: ${modelInfo.errorMessage}"
        modelInfo.isDownloaded -> "Ready to use offline"
        modelInfo.isDownloading && modelInfo.downloadProgress > 0 -> "Downloading • ${modelInfo.downloadProgress}% completed"
        modelInfo.isDownloading -> "Preparing download..."
        !modelInfo.canRun -> "Requires ${modelInfo.type.minRamGB}GB RAM"
        else -> "Download to use this model locally"
    }

    val statusColor = when {
        modelInfo.errorMessage != null -> MaterialTheme.colorScheme.error
        modelInfo.isDownloaded -> MaterialTheme.colorScheme.secondary
        modelInfo.isDownloading -> MaterialTheme.colorScheme.primary
        !modelInfo.canRun -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            HeaderSection(modelInfo)

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ModelSpec(
                    icon = Icons.Default.Info,
                    label = "${modelInfo.type.fileSizeMB}MB",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModelSpec(
                    icon = Icons.Default.Settings,
                    label = "${modelInfo.type.minRamGB}GB RAM",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (modelInfo.type.requiresLicense) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "📄 License required before download",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = statusColor,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                modelInfo.errorMessage != null -> ErrorActions(modelInfo, onAction)
                modelInfo.isDownloaded -> IdleModelActions(modelInfo, onAction, isSelectingModel)
                modelInfo.isDownloading -> DownloadInProgressSection(modelInfo)
                else -> IdleModelActions(modelInfo, onAction, isSelectingModel)
            }

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            AnimatedVisibility(visible = showDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = getModelDescription(modelInfo.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!modelInfo.canRun) {
                        Text(
                            text = "• Your device reports less than ${modelInfo.type.minRamGB}GB RAM",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text(
                        text = "Ideal for: ${modelInfo.type.displayName} workloads",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = { showDetails = !showDetails }) {
                val label = if (showDetails) "Hide details" else "Model details"
                Icon(
                    imageVector = if (showDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(label)
            }
        }
    }
}

@Composable
private fun HeaderSection(modelInfo: ModelInfo) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = modelInfo.type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (modelInfo.isSelected) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (modelInfo.isRecommended) {
                AssistChip(
                    onClick = { },
                    label = {
                        Text(
                            text = "Recommended",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                )
            }
        }

        if (modelInfo.isSelected) {
            Spacer(modifier = Modifier.height(8.dp))
            AssistChip(
                onClick = { },
                label = {
                    Text(
                        text = "Currently active",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    labelColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
private fun DownloadInProgressSection(
    modelInfo: ModelInfo
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LinearProgressIndicator(
            progress = { modelInfo.downloadProgress.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Keep the app open for faster downloads.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorActions(
    modelInfo: ModelInfo,
    onAction: (ModelPickerAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "You can retry or remove the partial file.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) },
                modifier = Modifier.weight(1f),
                enabled = modelInfo.canRun
            ) {
                Text("Retry download")
            }
            OutlinedButton(
                onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Delete file")
            }
        }
    }
}

@Composable
private fun IdleModelActions(
    modelInfo: ModelInfo,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean
) {
    when {
        modelInfo.isDownloaded && modelInfo.isSelected -> {
            Button(
                onClick = { },
                enabled = false,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("In use")
            }
        }
        modelInfo.isDownloaded -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onAction(ModelPickerAction.SelectModel(modelInfo.type)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isSelectingModel) "Switching..." else "Use this model")
                }
                OutlinedButton(
                    onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete")
                }
            }
        }
        !modelInfo.canRun -> {
            OutlinedButton(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Requires ${modelInfo.type.minRamGB}GB RAM")
            }
        }
        else -> {
            Button(
                onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download")
            }
        }
    }
}

@Composable
private fun ModelSpec(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = color
        )
    }
}


private fun getModelDescription(modelType: ModelType): String {
    return when (modelType) {
        ModelType.GEMMA_3N_E2B_IT -> "Latest Google model with optimized efficiency and quality"
        ModelType.QWEN_2_5_3B -> "High-performance model for the best quality responses"
        ModelType.GEMMA3_1B_IT_Q8 -> "Balanced performance with high-quality 8-bit quantization"
        ModelType.GEMMA3_1B_IT_Q4 -> "Efficient model optimized for lower-end devices"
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
