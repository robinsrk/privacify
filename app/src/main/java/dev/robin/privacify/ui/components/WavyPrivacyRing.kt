package dev.robin.privacify.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.snap
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.components.OdometerText
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.theme.riskHighColor
import dev.robin.privacify.ui.theme.riskLowColor
import dev.robin.privacify.ui.theme.riskMediumColor

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WavyPrivacyRing(
    score: Int,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 400f),
        label = "privacy_progress"
    )
    val ringColor = when {
        clamped < 40 -> MaterialTheme.colorScheme.riskHighColor
        clamped < 75 -> MaterialTheme.colorScheme.riskMediumColor
        else -> MaterialTheme.colorScheme.riskLowColor
    }
    Box(
        modifier = modifier
            .size(180.dp)
            .semantics { contentDescription = "Privacy score $clamped" },
        contentAlignment = Alignment.Center
    ) {
        CircularWavyProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(180.dp),
            color = ringColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
        OdometerText(
            value = clamped,
            style = MaterialTheme.typography.displayLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
        )
    }
}

@Composable
private fun WavyPrivacyRingFallback(
    score: Int,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val reduceMotion = LocalReduceMotion.current
    val progress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 400f),
        label = "privacy_progress_fallback"
    )
    val ringColor = when {
        clamped < 40 -> MaterialTheme.colorScheme.riskHighColor
        clamped < 75 -> MaterialTheme.colorScheme.riskMediumColor
        else -> MaterialTheme.colorScheme.riskLowColor
    }
    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.size(180.dp),
            color = ringColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            strokeWidth = 8.dp
        )
        Text(
            text = clamped.toString(),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.ExtraBold,
            color = ringColor
        )
    }
}
