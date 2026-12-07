package dev.robin.privacify.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val BarAreaHeight = 84.dp
private val BarMinHeight = 6.dp
private val BarGap = 10.dp

/**
 * Seven-bar activity chart.
 *
 * Every day keeps a short baseline stub so quiet days still read as data points
 * instead of empty space, while the labels are the real weekdays ending today.
 */
@Composable
fun WeeklyBarChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    labels: List<String> = lastSevenDayLabels(),
) {
    val normalized = List(7) { index -> (values.getOrNull(index) ?: 0f).coerceAtLeast(0f) }
    val max = normalized.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    val barColor = MaterialTheme.colorScheme.primary
    val stubColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val reduceMotion = LocalReduceMotion.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BarGap),
    ) {
        normalized.forEachIndexed { index, value ->
            val fraction = (value / max).coerceIn(0f, 1f)
            val isEmpty = value <= 0f
            val targetHeight =
                if (isEmpty) BarMinHeight else BarMinHeight + (BarAreaHeight - BarMinHeight) * fraction
            val barHeight by animateDpAsState(
                targetValue = targetHeight,
                animationSpec = if (reduceMotion) snap() else tween(durationMillis = 500, delayMillis = index * 40),
                label = "barHeight_$index",
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(BarAreaHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(barHeight)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(if (isEmpty) stubColor else barColor),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = labels.getOrNull(index) ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun WeeklyBarChartInt(
    values: List<Int>,
    modifier: Modifier = Modifier,
    labels: List<String> = lastSevenDayLabels(),
) {
    WeeklyBarChart(
        values = values.map { it.toFloat() },
        modifier = modifier,
        labels = labels,
    )
}

private fun lastSevenDayLabels(): List<String> {
    val format = SimpleDateFormat("EEEEE", Locale.getDefault())
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, -6)
    return List(7) {
        format.format(calendar.time).also { calendar.add(Calendar.DAY_OF_YEAR, 1) }
    }
}
