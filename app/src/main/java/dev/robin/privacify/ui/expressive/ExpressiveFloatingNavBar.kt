package dev.robin.privacify.ui.expressive

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.dp
import dev.robin.privacify.presentation.navigation.BottomNavDestination
import dev.robin.privacify.ui.theme.emphasizedTitleMedium

/**
 * Flexible navigation bar (M3 Expressive).
 *
 * The container spans the full window width, uses `surface container` with no
 * shadow, and every destination keeps its label. The active destination is
 * marked by the M3 active indicator pill in `secondary container` with an
 * `on-secondary-container` filled icon and a `secondary` label, exactly as the
 * flexible navigation bar colour roles specify.
 *
 * Detail routes morph the same bar into a back affordance plus the page title, so
 * the bottom edge of the app keeps one stable, predictable object.
 */
@Composable
fun ExpressiveFloatingNavBar(
    currentRoute: String?,
    detailTitle: String?,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val navLabelsEnabled = LocalNavLabelsEnabled.current

    val presentation = navPresentation(currentRoute)
    val derivedDetailTitle = (presentation as? ExpressiveNavPresentation.Detail)?.title
    val isDetail = detailTitle != null || derivedDetailTitle != null
    val effectiveDetailTitle = detailTitle ?: derivedDetailTitle

    AnimatedContent(
        targetState = isDetail,
        transitionSpec = {
            (fadeIn(expressiveEffects(ExpressiveMotionKind.DEFAULT, reduceMotion)) togetherWith
                fadeOut(expressiveEffects(ExpressiveMotionKind.DEFAULT, reduceMotion)))
                .using(SizeTransform(clip = false))
        },
        label = "ExpressiveFloatingNavBar",
        modifier = modifier.fillMaxWidth(),
    ) { detailMode ->
        if (detailMode) {
            DetailBar(title = effectiveDetailTitle.orEmpty(), onBack = onBack)
        } else {
            TabsBar(
                currentRoute = currentRoute,
                showLabels = showLabels && navLabelsEnabled,
                onNavigate = onNavigate,
            )
        }
    }
}

/** Tab mode: the M3 flexible navigation bar with one item per destination. */
@Composable
private fun TabsBar(
    currentRoute: String?,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hapticsEnabled = LocalHapticsEnabled.current
    val navSoundsEnabled = LocalNavSoundsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current

    val tabs = BottomNavDestination.items
    val currentPath = currentRoute?.substringBefore('?')
    val selectedIndex = tabs.indexOfFirst { it.route == currentPath }.let { if (it < 0) 0 else it }

    val reduceMotion = LocalReduceMotion.current

    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        containerColor = colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        tabs.forEachIndexed { index, destination ->
            val selected = index == selectedIndex
            // The icon grows into the active indicator on the fast spatial
            // spring; the bar is the app's most-used control, so it should feel
            // like it reacts to the touch.
            val iconScale by animateFloatAsState(
                targetValue = if (selected) 1.12f else 1f,
                animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
                label = "navIconScale",
            )

            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (navSoundsEnabled) view.playSoundEffect(SoundEffectConstants.CLICK)
                    if (hapticsEnabled) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onNavigate(destination.route)
                },
                icon = {
                    Icon(
                        imageVector = if (selected) {
                            destination.selectedIcon
                        } else {
                            destination.unselectedIcon
                        },
                        contentDescription = null,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                },
                label = if (showLabels) {
                    {
                        Text(
                            text = stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    null
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colorScheme.onSecondaryContainer,
                    selectedTextColor = colorScheme.secondary,
                    indicatorColor = colorScheme.secondaryContainer,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

/** Detail mode: back affordance plus the title of the page being viewed. */
@Composable
private fun DetailBar(title: String, onBack: () -> Unit) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val navSoundsEnabled = LocalNavSoundsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    // The title scrolls only when it overflows and only while reduced motion is
    // off, so a long page name is always readable without a layout jump.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                if (navSoundsEnabled) view.playSoundEffect(SoundEffectConstants.CLICK)
                if (hapticsEnabled) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onBack()
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.emphasizedTitleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = if (reduceMotion) TextOverflow.Ellipsis else TextOverflow.Clip,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (reduceMotion) {
                        Modifier
                    } else {
                        Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    }
                ),
        )
    }
}
