package com.jafforge.pocketllm.presentation.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.R
import com.jafforge.pocketllm.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEducation: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.settings_back)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            contentPadding = PaddingValues(vertical = Spacing.lg)
        ) {
            item {
                SettingsSection(titleRes = R.string.settings_section_appearance) {
                    ThemeCard(
                        selectedTheme = uiState.selectedTheme,
                        onThemeSelected = viewModel::updateTheme
                    )
                }
            }
            
            item {
                SettingsSection(titleRes = R.string.settings_section_ai) {
                    TemperatureCard(
                        temperature = uiState.temperature,
                        onTemperatureChanged = viewModel::updateTemperature
                    )
                }
            }

            item {
                SettingsSection(titleRes = R.string.settings_section_advanced) {
                    PowerUserToggleCard(
                        powerUserMode = uiState.powerUserMode,
                        onToggle = viewModel::updatePowerUserMode
                    )
                    Spacer(modifier = Modifier.height(Spacing.md))
                    LicensedModelsToggleCard(
                        enabled = uiState.showLicensedModels,
                        onToggle = viewModel::updateShowLicensedModels
                    )
                }
            }
            
            if (uiState.powerUserMode) {
                item {
                    AdvancedSettingsCard(
                        topK = uiState.topK,
                        topP = uiState.topP,
                        maxTokens = uiState.maxTokens,
                        onTopKChanged = viewModel::updateTopK,
                        onTopPChanged = viewModel::updateTopP,
                        onMaxTokensChanged = viewModel::updateMaxTokens,
                        onResetDefaults = viewModel::resetAdvancedToDefaults
                    )
                }
            }
            
            item {
                SettingsSection(titleRes = R.string.settings_section_learn) {
                    EducationCard(
                        onNavigateToEducation = onNavigateToEducation
                    )
                }
            }
            
            item {
                SettingsSection(titleRes = R.string.settings_section_model_info) {
                    ModelStatsCard(
                        currentModel = uiState.currentModel,
                        totalTokens = uiState.totalTokensUsed,
                        averageResponseTime = uiState.averageResponseTime
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    @StringRes titleRes: Int,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = stringResource(id = titleRes),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = Spacing.sm)
        )
        content()
    }
}

@Composable
private fun ThemeCard(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Text(
                    text = stringResource(id = R.string.settings_theme),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                ThemeMode.values().forEach { theme ->
                    val labelRes = when (theme) {
                        ThemeMode.LIGHT -> R.string.settings_theme_light
                        ThemeMode.DARK -> R.string.settings_theme_dark
                        ThemeMode.SYSTEM -> R.string.settings_theme_system
                    }
                    FilterChip(
                        onClick = { onThemeSelected(theme) },
                        label = { Text(stringResource(id = labelRes)) },
                        selected = selectedTheme == theme,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TemperatureCard(
    temperature: Float,
    onTemperatureChanged: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.settings_creativity),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(id = R.string.settings_creativity_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "%.1f".format(temperature),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            Column {
                Slider(
                    value = temperature,
                    onValueChange = onTemperatureChanged,
                    valueRange = 0.0f..2.0f,
                    steps = 19
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(id = R.string.settings_focus_low),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(id = R.string.settings_focus_high),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LicensedModelsToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.settings_licensed_models_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(id = R.string.settings_licensed_models_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle
                )
            }
            if (!enabled) {
                Text(
                    text = stringResource(id = R.string.settings_licensed_models_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ModelStatsCard(
    currentModel: String,
    totalTokens: Int,
    averageResponseTime: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Text(
                    text = stringResource(id = R.string.settings_model_stats),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                StatRow(
                    label = stringResource(id = R.string.settings_current_model),
                    value = currentModel.ifEmpty { stringResource(id = R.string.settings_not_available) }
                )
                StatRow(
                    label = stringResource(id = R.string.settings_total_tokens),
                    value = totalTokens.toString()
                )
                StatRow(
                    label = stringResource(id = R.string.settings_avg_response_time),
                    value = if (averageResponseTime > 0) {
                        stringResource(id = R.string.settings_ms, averageResponseTime)
                    } else {
                        stringResource(id = R.string.settings_not_available)
                    }
                )
            }
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PowerUserToggleCard(
    powerUserMode: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.settings_power_user),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(id = R.string.settings_power_user_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = powerUserMode,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

@Composable
private fun AdvancedSettingsCard(
    topK: Int,
    topP: Float,
    maxTokens: Int,
    onTopKChanged: (Int) -> Unit,
    onTopPChanged: (Float) -> Unit,
    onMaxTokensChanged: (Int) -> Unit,
    onResetDefaults: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(Spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.settings_advanced_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(id = R.string.settings_advanced_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(onClick = onResetDefaults) {
                    Text(stringResource(id = R.string.settings_reset))
                }
            }
            
            Spacer(modifier = Modifier.height(Spacing.lg))
            
            // TopK Slider
            AdvancedSlider(
                title = stringResource(id = R.string.settings_top_k_title),
                description = stringResource(id = R.string.settings_top_k_desc),
                value = topK.toFloat(),
                valueRange = 1f..100f,
                steps = 99,
                displayValue = topK.toString(),
                onValueChange = { onTopKChanged(it.toInt()) }
            )
            
            Spacer(modifier = Modifier.height(Spacing.md))
            
            // TopP Slider  
            AdvancedSlider(
                title = stringResource(id = R.string.settings_top_p_title),
                description = stringResource(id = R.string.settings_top_p_desc),
                value = topP,
                valueRange = 0.1f..1.0f,
                steps = 17,
                displayValue = "%.2f".format(topP),
                onValueChange = onTopPChanged
            )
            
            Spacer(modifier = Modifier.height(Spacing.md))
            
            // Max Tokens Slider
            AdvancedSlider(
                title = stringResource(id = R.string.settings_max_tokens_title),
                description = stringResource(id = R.string.settings_max_tokens_desc),
                value = maxTokens.toFloat(),
                valueRange = 256f..2048f,
                steps = 7, // 256, 512, 768, 1024, 1280, 1536, 1792, 2048
                displayValue = maxTokens.toString(),
                onValueChange = { onMaxTokensChanged(it.toInt()) }
            )
        }
    }
}

@Composable
private fun EducationCard(
    onNavigateToEducation: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToEducation() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.settings_learn_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(id = R.string.settings_learn_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = "Navigate to education",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdvancedSlider(
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    displayValue: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = displayValue,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        
        Spacer(modifier = Modifier.height(Spacing.sm))
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}
