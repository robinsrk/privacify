package dev.robin.privacify.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.expressive.LocalReduceMotion

@Composable
fun WeeklyBarChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    labels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")
) {
    val count = 7
    val normalized = List(count) { index -> values.getOrNull(index) ?: 0f }
    val max = (normalized.maxOrNull() ?: 0f).coerceAtLeast(1f)
    val primary = MaterialTheme.colorScheme.primary
    val barColors = List(count) { primary }

    val reduceMotion = LocalReduceMotion.current
    val animatedFractions = normalized.mapIndexed { index, value ->
        val fraction = (value / max).coerceIn(0f, 1f)
        val animated by animateFloatAsState(
            targetValue = fraction,
            animationSpec = if (reduceMotion) snap() else tween(durationMillis = 600, delayMillis = index * 50),
            label = "bar_$index"
        )
        animated
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val barCount = count
            val gap = size.width * 0.08f
            val totalGap = gap * (barCount + 1)
            val barWidth = (size.width - totalGap) / barCount
            val radius = barWidth * 0.3f
            animatedFractions.forEachIndexed { index, fraction ->
                val barHeight = size.height * fraction
                val x = gap + index * (barWidth + gap)
                val y = size.height - barHeight
                drawRoundRect(
                    color = barColors[index],
                    topLeft = androidx.compose.ui.geometry.Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            labels.take(7).forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun WeeklyBarChartInt(
    values: List<Int>,
    modifier: Modifier = Modifier,
    labels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")
) {
    WeeklyBarChart(
        values = values.map { it.toFloat() },
        modifier = modifier,
        labels = labels
    )
}
