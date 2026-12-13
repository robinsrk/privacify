package dev.robin.privacify.ui.expressive

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Horizontal page gutter used by every screen. */
val ExpressivePageHorizontalPadding: Dp = 24.dp

/** Vertical page padding above the first element. */
val ExpressivePageVerticalPadding: Dp = 12.dp

/** Spacing between top-level page sections; pairs with [ExpressiveSection]. */
val ExpressiveSectionSpacing: Dp = 32.dp

/**
 * Full-page surface for every screen.
 *
 * The page is the calm plane: a flat, neutral background with one generous
 * gutter, so the large type and the tinted containers inside it carry the
 * hierarchy without fighting the background.
 *
 * A page arrives with a short settle — content fades and rises a few dp on the
 * expressive spring. It is a single transform on the page column, so scrolling,
 * weighted children and lazy lists keep working exactly as before.
 */
@Composable
fun ExpressivePage(
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ExpressivePageHorizontalPadding,
        vertical = ExpressivePageVerticalPadding,
    ),
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { arrived = true }
    val settle by animateFloatAsState(
        targetValue = if (arrived) 1f else 0f,
        animationSpec = expressiveSpatial(ExpressiveMotionKind.DEFAULT, reduceMotion),
        label = "expressivePageSettle",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = settle
                    translationY = (1f - settle) * 24.dp.toPx()
                }
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(ExpressiveSectionSpacing),
        ) {
            content()
        }
    }
}
