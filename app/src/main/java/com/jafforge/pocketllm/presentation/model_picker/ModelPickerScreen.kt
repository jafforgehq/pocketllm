package com.jafforge.pocketllm.presentation.model_picker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
                        label = { Text("Popular") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            labelColor = MaterialTheme.colorScheme.onTertiary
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
                            enabled = false
                        ) {
                            Text("Need more RAM")
                        }
                    }
                }
            }
        }
    }
}