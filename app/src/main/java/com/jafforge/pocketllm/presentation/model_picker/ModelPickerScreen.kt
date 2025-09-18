package com.jafforge.pocketllm.presentation.model_picker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
                }
                AssistChip(
                    onClick = { },
                    label = {
                        Text(
                            text = "${models.size} model${if (models.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.align(Alignment.CenterVertically),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        labelColor = MaterialTheme.colorScheme.primary
                    )
                )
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                modelInfo.isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                !modelInfo.canRun -> MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        border = if (modelInfo.isSelected) {
            CardDefaults.outlinedCardBorder().copy(
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                ),
                width = 2.dp
            )
        } else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header with icon, title and recommended label
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = modelInfo.type.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (modelInfo.isSelected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    if (modelInfo.isRecommended) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Recommended",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                // Status badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (modelInfo.isSelected) {
                        AssistChip(
                            onClick = { },
                            label = { 
                                Text(
                                    "Currently Active", 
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
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                labelColor = MaterialTheme.colorScheme.primary,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.height(24.dp)
                        )
                    }
                    if (modelInfo.isRecommended) {
                        AssistChip(
                            onClick = { },
                            label = { 
                                Text(
                                    "Recommended", 
                                    style = MaterialTheme.typography.labelSmall
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                labelColor = MaterialTheme.colorScheme.primary,
                                leadingIconContentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.height(24.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Specs row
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
                    label = "${modelInfo.type.minRamGB}GB",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Status and warnings
            if (!modelInfo.canRun) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "⚠️ Insufficient RAM",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }
            
            if (modelInfo.type.requiresLicense) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📄 License required",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Progress or action
            if (modelInfo.isDownloading) {
                LinearProgressIndicator(
                    progress = { modelInfo.downloadProgress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Downloading ${modelInfo.downloadProgress}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ModelActionButton(
                    modelInfo = modelInfo,
                    onAction = onAction,
                    isSelectingModel = isSelectingModel
                )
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


@Composable
private fun ModelActionButton(
    modelInfo: ModelInfo,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when {
            modelInfo.isDownloaded && modelInfo.isSelected -> {
                Button(
                    onClick = { },
                    enabled = false,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Selected")
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) }
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            modelInfo.isDownloaded -> {
                Button(
                    onClick = { onAction(ModelPickerAction.SelectModel(modelInfo.type)) },
                    enabled = !isSelectingModel,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isSelectingModel) "Loading..." else "Switch to This Model")
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) }
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            modelInfo.canRun -> {
                Button(
                    onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download")
                }
            }
            else -> {
                OutlinedButton(
                    onClick = { },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Requires ${modelInfo.type.minRamGB}GB RAM")
                }
            }
        }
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
