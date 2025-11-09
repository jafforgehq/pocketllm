package com.jafforge.pocketllm.presentation.model_picker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.R
import com.jafforge.pocketllm.domain.model.ModelInfo
import com.jafforge.pocketllm.domain.model.ModelType
import com.jafforge.pocketllm.presentation.model_picker.ModelPickerAction.SetFilter
import com.jafforge.pocketllm.presentation.permission.NotificationPermissionDialog
import com.jafforge.pocketllm.presentation.model_picker.ModelFilter
import com.jafforge.pocketllm.ui.theme.CornerRadii
import com.jafforge.pocketllm.ui.theme.Spacing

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
    val filterOptions = remember { listOf(ModelFilter.All, ModelFilter.Downloaded, ModelFilter.Recommended) }
    val filteredModels = remember(uiState.models, uiState.selectedFilter) {
        when (uiState.selectedFilter) {
            ModelFilter.All -> uiState.models
            ModelFilter.Downloaded -> uiState.models.filter { it.isDownloaded }
            ModelFilter.Recommended -> uiState.models.filter { it.isRecommended }
        }
    }
    val performanceModels = remember(filteredModels) {
        filteredModels.filter {
            it.type == ModelType.GEMMA_3N_E2B_IT ||
                it.type == ModelType.QWEN_2_5_3B ||
                it.type == ModelType.DEEPSEEK_R1_QWEN_1_5B_Q8
        }
    }
    val efficientModels = remember(filteredModels) {
        filteredModels.filter {
            it.type == ModelType.GEMMA3_1B_IT_Q8 || it.type == ModelType.GEMMA3_1B_IT_Q4
        }
    }
    val hasResults = performanceModels.isNotEmpty() || efficientModels.isNotEmpty()
    val qwenModel = uiState.models.firstOrNull { it.type == ModelType.QWEN_2_5_3B }
    val activeModel = uiState.models.firstOrNull { it.isSelected }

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
                title = { Text(stringResource(id = R.string.model_picker_title)) },
                navigationIcon = {
                    onNavigateBack?.let { navigateBack ->
                        IconButton(onClick = navigateBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.model_picker_back)
                            )
                        }
                    }
                },
                actions = {
                    Box {
                            IconButton(onClick = { showMenu.value = !showMenu.value }) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = stringResource(id = R.string.model_picker_menu)
                                )
                        }
                        DropdownMenu(
                            expanded = showMenu.value,
                            onDismissRequest = { showMenu.value = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.model_picker_settings)) },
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
                .padding(horizontal = Spacing.lg, vertical = Spacing.lg)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            activeModel?.let { model ->
                ActiveModelSummary(modelInfo = model)
            }

            qwenModel?.let {
                RecommendedModelCallout(isDownloaded = it.isDownloaded)
            }

            if (!uiState.showLicensedModels) {
                AdvancedModelsLockedHint(onOpenSettings = onNavigateToSettings)
            }

            FilterControls(
                options = filterOptions,
                selected = uiState.selectedFilter,
                onSelect = { filter -> viewModel.onAction(SetFilter(filter)) }
            )

            when {
                uiState.isLoading -> {
                    LoadingModels()
                }
                uiState.error != null -> {
                    ModelPickerError(message = uiState.error!!)
                }
                hasResults -> {
                    ModernModelPicker(
                        performanceModels = performanceModels,
                        efficiencyModels = efficientModels,
                        onAction = viewModel::onAction,
                        isSelectingModel = uiState.isSelectingModel
                    )
                }
                else -> {
                    FilterEmptyState(selectedFilter = uiState.selectedFilter)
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

@Composable
private fun ActiveModelSummary(modelInfo: ModelInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = stringResource(id = R.string.model_picker_active_model_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(id = R.string.model_picker_active_model_label, modelInfo.type.displayName),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(id = R.string.model_picker_active_model_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecommendedModelCallout(isDownloaded: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(id = R.string.model_picker_recommended_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!isDownloaded) {
                Text(
                    text = stringResource(id = R.string.model_picker_status_download_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AdvancedModelsLockedHint(onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(id = R.string.model_picker_advanced_models_locked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(text = stringResource(id = R.string.model_picker_go_to_settings))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterControls(
    options: List<ModelFilter>,
    selected: ModelFilter,
    onSelect: (ModelFilter) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        options.forEach { filter ->
            val labelRes = when (filter) {
                ModelFilter.All -> R.string.model_picker_filter_all
                ModelFilter.Downloaded -> R.string.model_picker_filter_downloaded
                ModelFilter.Recommended -> R.string.model_picker_filter_recommended
            }
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(text = stringResource(id = labelRes)) }
            )
        }
    }
}

@Composable
private fun LoadingModels() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(id = R.string.model_picker_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModelPickerError(message: String) {
    val displayMessage = message.ifBlank {
        stringResource(id = R.string.model_picker_error_generic)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = displayMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(id = R.string.model_picker_status_download_prompt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FilterEmptyState(selectedFilter: ModelFilter) {
    val messageRes = when (selectedFilter) {
        ModelFilter.All -> R.string.model_picker_filter_empty_all
        ModelFilter.Downloaded -> R.string.model_picker_filter_empty_downloaded
        ModelFilter.Recommended -> R.string.model_picker_filter_empty_recommended
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = stringResource(id = messageRes),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// SmartStartHero removed per minimal onboarding

@Composable
private fun ModernModelPicker(
    performanceModels: List<ModelInfo>,
    efficiencyModels: List<ModelInfo>,
    onAction: (ModelPickerAction) -> Unit,
    isSelectingModel: Boolean
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        contentPadding = PaddingValues(bottom = Spacing.xl)
    ) {
        if (performanceModels.isNotEmpty()) {
            item {
                ModelCategorySection(
                    title = stringResource(id = R.string.model_picker_section_performance),
                    description = stringResource(id = R.string.model_picker_section_performance_desc),
                    models = performanceModels,
                    onAction = onAction,
                    isSelectingModel = isSelectingModel,
                    gradientColors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }
        
        if (efficiencyModels.isNotEmpty()) {
            item {
                ModelCategorySection(
                    title = stringResource(id = R.string.model_picker_section_efficient),
                    description = stringResource(id = R.string.model_picker_section_efficient_desc),
                    models = efficiencyModels,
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CornerRadii.md),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        brush = Brush.horizontalGradient(gradientColors)
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = pluralStringResource(
                            id = R.plurals.model_picker_models_count,
                            count = models.size,
                            models.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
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

    val targetContainerColor = when {
        modelInfo.isSelected -> MaterialTheme.colorScheme.primaryContainer
        modelInfo.errorMessage != null -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        label = "modelCardContainer"
    )

    val cardBorder = if (modelInfo.isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md)
        ) {
            HeaderSection(modelInfo)

            Spacer(modifier = Modifier.height(Spacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ModelSpec(
                    icon = Icons.Default.Info,
                    label = stringResource(
                        id = R.string.model_picker_size_label,
                        modelInfo.type.fileSizeMB
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModelSpec(
                    icon = Icons.Default.Settings,
                    label = stringResource(
                        id = R.string.model_picker_ram_label,
                        modelInfo.type.minRamGB
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (modelInfo.type.requiresLicense) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(id = R.string.model_picker_license_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = when {
                    modelInfo.errorMessage != null -> stringResource(
                        id = R.string.model_picker_status_download_failed,
                        modelInfo.errorMessage
                    )
                    modelInfo.isDownloaded -> stringResource(id = R.string.model_picker_status_ready)
                    modelInfo.isDownloading && modelInfo.downloadProgress > 0 -> stringResource(
                        id = R.string.model_picker_status_downloading_progress,
                        modelInfo.downloadProgress
                    )
                    modelInfo.isDownloading -> stringResource(id = R.string.model_picker_status_downloading_preparing)
                    !modelInfo.canRun -> stringResource(
                        id = R.string.model_picker_status_requires_ram,
                        modelInfo.type.minRamGB
                    )
                    else -> stringResource(id = R.string.model_picker_status_download_prompt)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    modelInfo.errorMessage != null -> MaterialTheme.colorScheme.error
                    modelInfo.isDownloaded -> MaterialTheme.colorScheme.secondary
                    modelInfo.isDownloading -> MaterialTheme.colorScheme.primary
                    !modelInfo.canRun -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(Spacing.md))

            when {
                modelInfo.errorMessage != null -> ErrorActions(modelInfo, onAction)
                modelInfo.isDownloaded -> IdleModelActions(modelInfo, onAction, isSelectingModel)
                modelInfo.isDownloading -> DownloadInProgressSection(modelInfo)
                else -> IdleModelActions(modelInfo, onAction, isSelectingModel)
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

            AnimatedVisibility(visible = showDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = getModelDescription(modelInfo.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!modelInfo.canRun) {
                        Text(
                            text = stringResource(
                                id = R.string.model_picker_ram_warning,
                                modelInfo.type.minRamGB
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Text(
                        text = stringResource(
                            id = R.string.model_picker_ideal_for,
                            modelInfo.type.displayName
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(onClick = { showDetails = !showDetails }) {
                val label = if (showDetails) {
                    stringResource(id = R.string.model_picker_hide_details)
                } else {
                    stringResource(id = R.string.model_picker_show_details)
                }
                Icon(
                    imageVector = if (showDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(label)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HeaderSection(modelInfo: ModelInfo) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = modelInfo.type.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            if (modelInfo.isSelected) {
                Spacer(modifier = Modifier.width(Spacing.sm))
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (modelInfo.isRecommended || modelInfo.isSelected) {
            FlowRow(
                modifier = Modifier.padding(top = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                if (modelInfo.isRecommended) {
                    SuggestionChip(
                        onClick = { },
                        label = {
                            Text(
                                text = stringResource(id = R.string.model_picker_chip_recommended),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        icon = {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }

                if (modelInfo.isSelected) {
                    SuggestionChip(
                        onClick = { },
                        label = {
                            Text(
                                text = stringResource(id = R.string.model_picker_chip_active),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        icon = {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            labelColor = MaterialTheme.colorScheme.primary,
                            iconContentColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadInProgressSection(
    modelInfo: ModelInfo
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        LinearProgressIndicator(
            progress = { modelInfo.downloadProgress.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = stringResource(id = R.string.model_picker_status_keep_open),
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
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            text = stringResource(id = R.string.model_picker_error_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Button(
                onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) },
                modifier = Modifier.weight(1f),
                enabled = modelInfo.canRun
            ) {
                Text(stringResource(id = R.string.model_picker_retry_download))
            }
            OutlinedButton(
                onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(id = R.string.model_picker_delete_file))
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
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(stringResource(id = R.string.model_picker_in_use))
            }
        }
        modelInfo.isDownloaded -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Button(
                    onClick = { onAction(ModelPickerAction.SelectModel(modelInfo.type)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isSelectingModel) {
                            stringResource(id = R.string.model_picker_switching)
                        } else {
                            stringResource(id = R.string.model_picker_use_model)
                        }
                    )
                }
                OutlinedButton(
                    onClick = { onAction(ModelPickerAction.DeleteModel(modelInfo.type)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(id = R.string.model_picker_delete_model))
                }
            }
        }
        !modelInfo.canRun -> {
            OutlinedButton(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        id = R.string.model_picker_status_requires_ram,
                        modelInfo.type.minRamGB
                    )
                )
            }
        }
        else -> {
            Button(
                onClick = { onAction(ModelPickerAction.DownloadModel(modelInfo.type)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(stringResource(id = R.string.model_picker_download))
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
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
        ModelType.DEEPSEEK_R1_QWEN_1_5B_Q8 -> "Reasoning-focused model distilled from DeepSeek R1 for more thoughtful answers"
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
    val scrollState = rememberScrollState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.model_picker_license_required),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = stringResource(id = R.string.model_picker_token_body, modelType.displayName),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(id = R.string.model_picker_license_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept
            ) {
                Text(stringResource(id = R.string.model_picker_license_accept))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(stringResource(id = R.string.model_picker_cancel))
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
    val scrollState = rememberScrollState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.model_picker_token_required),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = stringResource(
                        id = R.string.model_picker_license_body,
                        modelType.displayName
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                
                if (showInstructions) {
                    Text(
                        text = stringResource(id = R.string.model_picker_token_instructions_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(id = R.string.model_picker_token_instructions),
                        style = MaterialTheme.typography.bodySmall
                    )
                    
                    TextButton(
                        onClick = { showInstructions = false }
                    ) {
                        Text(stringResource(id = R.string.model_picker_hide_instructions))
                    }
                } else {
                    TextButton(
                        onClick = { showInstructions = true }
                    ) {
                        Text(stringResource(id = R.string.model_picker_show_instructions))
                    }
                }
                
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text(stringResource(id = R.string.model_picker_token_label)) },
                    placeholder = { Text(stringResource(id = R.string.model_picker_token_placeholder)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Text(
                    text = stringResource(id = R.string.model_picker_token_storage_hint),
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
                Text(stringResource(id = R.string.model_picker_save_download))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(stringResource(id = R.string.model_picker_cancel))
            }
        }
    )
}
