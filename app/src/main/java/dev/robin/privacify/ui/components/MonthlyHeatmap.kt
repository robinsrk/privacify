package dev.robin.privacify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

@Composable
fun MonthlyHeatmap(
    scores: List<Int>,
    onDayClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = List(35) { index -> scores.getOrNull(index)?.coerceIn(0, 100) ?: 0 }
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(cells) { index, score ->
            val fraction = score / 100f
            val cellColor = lerp(surfaceVariant, primary, fraction)
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(cellColor)
                    .clickable { onDayClick(index) }
            )
        }
    }
}

@Composable
fun MonthlyHeatmapSimple(
    scores: List<Int>,
    modifier: Modifier = Modifier,
    onDayClick: (Int) -> Unit = {}
) {
    MonthlyHeatmap(scores = scores, onDayClick = onDayClick, modifier = modifier)
}
