package dev.robin.privacify.ui.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Horizontal page padding used by every screen. */
val PetalPageHorizontalPadding: Dp = 20.dp

/** Vertical page padding above the first element. */
val PetalPageVerticalPadding: Dp = 4.dp

/** Spacing between top-level page sections; pairs with [PetalSection]. */
val PetalSectionSpacing: Dp = 24.dp

/**
 * Full-page surface for every screen.
 *
 * A flat, neutral background with one consistent gutter, so headers, section
 * labels and cards line up across the app.
 */
@Composable
fun PetalPage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = PetalPageHorizontalPadding,
                    vertical = PetalPageVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(PetalSectionSpacing),
        ) {
            content()
        }
    }
}
