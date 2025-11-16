package com.jafforge.pocketllm.presentation.chat.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jafforge.pocketllm.domain.model.ModelSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    settings: ModelSettings,
    onDismiss: () -> Unit,
    onSave: (ModelSettings) -> Unit
) {
    var temperature by remember { mutableFloatStateOf(settings.temperature) }
    var topK by remember { mutableIntStateOf(settings.topK) }
    var topP by remember { mutableFloatStateOf(settings.topP) }
    var maxTokens by remember { mutableIntStateOf(settings.maxTokens) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Model Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Temperature Slider
            SettingSlider(
                label = "Temperature",
                value = temperature,
                valueRange = ModelSettings.MIN_TEMPERATURE..ModelSettings.MAX_TEMPERATURE,
                onValueChange = { temperature = it },
                valueText = "%.2f".format(temperature),
                description = "Controls randomness. Higher = more creative"
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Top-K Slider
            SettingSlider(
                label = "Top-K",
                value = topK.toFloat(),
                valueRange = ModelSettings.MIN_TOP_K.toFloat()..ModelSettings.MAX_TOP_K.toFloat(),
                onValueChange = { topK = it.roundToInt() },
                valueText = topK.toString(),
                description = "Number of tokens to consider",
                steps = 99
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Top-P Slider
            SettingSlider(
                label = "Top-P",
                value = topP,
                valueRange = ModelSettings.MIN_TOP_P..ModelSettings.MAX_TOP_P,
                onValueChange = { topP = it },
                valueText = "%.2f".format(topP),
                description = "Nucleus sampling threshold"
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Max Tokens Slider
            SettingSlider(
                label = "Max Tokens",
                value = maxTokens.toFloat(),
                valueRange = ModelSettings.MIN_MAX_TOKENS.toFloat()..ModelSettings.MAX_MAX_TOKENS.toFloat(),
                onValueChange = { maxTokens = it.roundToInt() },
                valueText = maxTokens.toString(),
                description = "Maximum response length",
                steps = 15
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        temperature = ModelSettings.DEFAULT.temperature
                        topK = ModelSettings.DEFAULT.topK
                        topP = ModelSettings.DEFAULT.topP
                        maxTokens = ModelSettings.DEFAULT.maxTokens
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset")
                }

                Button(
                    onClick = {
                        onSave(
                            ModelSettings(
                                temperature = temperature,
                                topK = topK,
                                topP = topP,
                                maxTokens = maxTokens
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: String,
    description: String,
    steps: Int = 0
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
