package dev.robin.privacify.ui.expressive

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
 *
 * The [LocalNavBarStyle] preference selects between this standard full-width M3
 * bar and the floating iOS glass bar.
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
    val navBarStyle = LocalNavBarStyle.current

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
            val title = effectiveDetailTitle.orEmpty()
            if (navBarStyle == NavBarStyle.IOS) {
                IosDetailBar(title = title, onBack = onBack)
            } else {
                DetailBar(title = title, onBack = onBack)
            }
        } else {
            val labels = showLabels && navLabelsEnabled
            if (navBarStyle == NavBarStyle.IOS) {
                IosTabsBar(
                    currentRoute = currentRoute,
                    showLabels = labels,
                    onNavigate = onNavigate,
                )
            } else {
                TabsBar(
                    currentRoute = currentRoute,
                    showLabels = labels,
                    onNavigate = onNavigate,
                )
            }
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

/**
 * iOS tab bar: a floating, translucent glass capsule inset from the screen edges.
 *
 * A selection pill slides between items on the default spatial spring, icons
 * lift with a fast spring and pick up the selected tint through an effects
 * animation. Every one of those collapses to a snap when reduced motion is on.
 */
@Composable
private fun IosTabsBar(
    currentRoute: String?,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hapticsEnabled = LocalHapticsEnabled.current
    val navSoundsEnabled = LocalNavSoundsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    val tabs = BottomNavDestination.items
    val currentPath = currentRoute?.substringBefore('?')
    val selectedIndex = tabs.indexOfFirst { it.route == currentPath }.let { if (it < 0) 0 else it }

    val pillFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = expressiveSpatial(ExpressiveMotionKind.DEFAULT, reduceMotion),
        label = "iosNavPill",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
                .iosGlassPill(colorScheme),
        ) {
            val itemWidth = maxWidth / tabs.size

            // Sliding selection pill sits behind the tabs.
            Box(
                modifier = Modifier
                    .offset { IntOffset((itemWidth * pillFraction).roundToPx(), 0) }
                    .padding(vertical = 6.dp, horizontal = 6.dp)
                    .width(itemWidth - 12.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer.copy(alpha = 0.92f)),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, destination ->
                    val selected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()

                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            pressed -> 0.88f
                            selected -> 1.1f
                            else -> 1f
                        },
                        animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
                        label = "iosNavIconScale",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            colorScheme.onSecondaryContainer
                        } else {
                            colorScheme.onSurfaceVariant
                        },
                        animationSpec = expressiveEffects(ExpressiveMotionKind.FAST, reduceMotion),
                        label = "iosNavTint",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = selected,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (navSoundsEnabled) {
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                    }
                                    if (hapticsEnabled) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    onNavigate(destination.route)
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) {
                                destination.selectedIcon
                            } else {
                                destination.unselectedIcon
                            },
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        if (showLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(destination.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** iOS detail bar: a floating glass back-and-title capsule. */
@Composable
private fun IosDetailBar(title: String, onBack: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val hapticsEnabled = LocalHapticsEnabled.current
    val navSoundsEnabled = LocalNavSoundsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(WindowInsets.navigationBars.asPaddingValues())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(60.dp)
                .iosGlassPill(colorScheme)
                .padding(start = 6.dp, end = 20.dp),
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
                    tint = colorScheme.primary,
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.emphasizedTitleMedium,
                color = colorScheme.onSurface,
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
}

/**
 * Translucent glass capsule: soft shadow, gradient fill that lets the page
 * background bleed through, and a hairline top highlight.
 */
private fun Modifier.iosGlassPill(colorScheme: ColorScheme): Modifier {
    val isDark = colorScheme.surface.luminance() < 0.5f
    return this
        .shadow(
            elevation = 16.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.45f),
            spotColor = Color.Black.copy(alpha = 0.45f),
        )
        .clip(CircleShape)
        .background(
            Brush.verticalGradient(
                listOf(
                    colorScheme.surfaceContainerHighest.copy(alpha = if (isDark) 0.82f else 0.78f),
                    colorScheme.surfaceContainerLow.copy(alpha = if (isDark) 0.66f else 0.62f),
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isDark) 0.34f else 0.65f),
                    Color.White.copy(alpha = if (isDark) 0.06f else 0.15f),
                )
            ),
            shape = CircleShape,
        )
}
