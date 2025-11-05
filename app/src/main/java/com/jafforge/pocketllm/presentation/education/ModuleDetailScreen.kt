package com.jafforge.pocketllm.presentation.education

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jafforge.pocketllm.domain.model.ContentType
import com.jafforge.pocketllm.domain.model.LearningExample
import com.jafforge.pocketllm.domain.model.LearningModule
import com.jafforge.pocketllm.domain.model.LearningSection
import com.jafforge.pocketllm.R
import com.jafforge.pocketllm.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleDetailScreen(
    moduleId: String,
    onNavigateBack: () -> Unit,
    viewModel: ModuleDetailViewModel = hiltViewModel()
) {
    val module by viewModel.getModule(moduleId).collectAsStateWithLifecycle()

    LaunchedEffect(moduleId) { viewModel.loadModule(moduleId) }

    module?.let { learningModule ->
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(learningModule.title) },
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
                    .padding(paddingValues)
                    .padding(horizontal = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.xl),
                contentPadding = PaddingValues(vertical = Spacing.xl)
            ) {
                item { ModuleHeader(learningModule) }
                learningModule.sections.forEach { section ->
                    item { SectionCard(section) }
                }
            }
        }
    }
}

@Composable
private fun ModuleHeader(module: LearningModule) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(
            text = module.icon,
            style = MaterialTheme.typography.displaySmall
        )
        Text(
            text = module.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = module.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(
                id = R.string.education_module_reading,
                module.formattedTime,
                module.difficulty.displayName
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun SectionCard(section: LearningSection) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = section.content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        when (section.type) {
            ContentType.CHAT_EXAMPLE -> ExamplesSection(section.examples)
            else -> if (section.tips.isNotEmpty()) TipsSection(section.tips)
        }
    }
}

@Composable
private fun TipsSection(tips: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        tips.forEach { tip ->
            Text(
                text = stringResource(id = R.string.education_tip_item, tip),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ExamplesSection(examples: List<LearningExample>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        examples.forEach { example ->
            Text(
                text = stringResource(id = R.string.education_example_prompt, example.prompt),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(id = R.string.education_example_response, example.response),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = stringResource(id = R.string.education_example_reasoning, example.explanation),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
