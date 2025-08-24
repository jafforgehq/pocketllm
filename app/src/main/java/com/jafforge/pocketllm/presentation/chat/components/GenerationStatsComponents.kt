package com.jafforge.pocketllm.presentation.chat.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jafforge.pocketllm.domain.model.CreativityLevel
import com.jafforge.pocketllm.domain.model.GenerationStats
import com.jafforge.pocketllm.domain.model.ThinkingState

@Composable
fun ThinkingIndicator(
    thinkingState: ThinkingState,
    modifier: Modifier = Modifier
) {
    val elapsedSeconds = (thinkingState.elapsedMs / 1000.0).format(1)
    
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Animated emoji
            AnimatedEmoji(emoji = thinkingState.emoji)
            
            Text(
                text = thinkingState.message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            
            Text(
                text = "• ${elapsedSeconds}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun AnimatedEmoji(emoji: String) {
    val infiniteTransition = rememberInfiniteTransition(label = "thinking")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_scale"
    )
    
    Text(
        text = emoji,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

@Composable
fun GenerationStatsCard(
    stats: GenerationStats,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = modifier.clickable { isExpanded = !isExpanded },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // Quick stats row
            QuickStatsRow(stats = stats, isExpanded = isExpanded)
            
            // Expandable detailed stats
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DetailedStats(stats = stats)
                }
            }
        }
    }
}

@Composable
private fun QuickStatsRow(
    stats: GenerationStats,
    isExpanded: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Response time
            StatChip(
                icon = "⚡",
                text = stats.responseTimeSeconds
            )
            
            // Creativity level
            StatChip(
                icon = stats.creativityLevel.emoji,
                text = stats.temperature.format(1)
            )
            
            // Token estimate
            StatChip(
                icon = "📝",
                text = "~${stats.estimatedTokens}"
            )
        }
        
        Icon(
            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun StatChip(
    icon: String,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = icon,
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DetailedStats(stats: GenerationStats) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StatRow("Model", stats.modelType)
        StatRow("Message #", "${stats.messageNumber}")
        StatRow("Word count", "${stats.wordCount}")
        StatRow("Characters", "${stats.characterCount}")
        StatRow("Session messages", "${stats.totalSessionMessages}")
        StatRow("Avg response time", "${(stats.averageResponseTime / 1000.0).format(1)}s")
        
        if (stats.sessionDurationMinutes > 0) {
            StatRow("Session duration", "${stats.sessionDurationMinutes}min")
        }
        
        CreativityIndicator(stats.creativityLevel)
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CreativityIndicator(level: CreativityLevel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Creativity level",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = level.emoji,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = level.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun Double.format(decimals: Int): String = "%.${decimals}f".format(this)
private fun Float.format(decimals: Int): String = "%.${decimals}f".format(this)