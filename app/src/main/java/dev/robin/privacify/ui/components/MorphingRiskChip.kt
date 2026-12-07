package dev.robin.privacify.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.expressive.LocalReduceMotion

@Composable
fun MorphingRiskChip(
    label: String,
    risk: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 28.dp else 16.dp,
        animationSpec = if (reduceMotion) snap() else spring(
            dampingRatio = 0.8f,
            stiffness = 300f
        ),
        label = "morph_radius"
    )
    val colors = when (risk.lowercase()) {
        "high" -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
            labelColor = MaterialTheme.colorScheme.error
        )
        "medium" -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
            labelColor = MaterialTheme.colorScheme.tertiary
        )
        else -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            labelColor = MaterialTheme.colorScheme.primary
        )
    }
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold
            )
        },
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        colors = colors,
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = when (risk.lowercase()) {
                "high" -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                "medium" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
                else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            },
            selectedBorderColor = when (risk.lowercase()) {
                "high" -> MaterialTheme.colorScheme.error
                "medium" -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.primary
            }
        )
    )
}

@Composable
fun MorphingRiskChip(
    risk: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MorphingRiskChip(
        label = risk,
        risk = risk,
        selected = selected,
        onClick = onClick,
        modifier = modifier
    )
}
