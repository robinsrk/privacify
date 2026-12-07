package dev.robin.privacify.ui.expressive

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.robin.privacify.presentation.navigation.BottomNavDestination
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Shape of the outer floating pill container. */
private val ContainerShape = RoundedCornerShape(percent = 50)

/** Shape of the moving selection pill inside the bar. */
private val SelectionPillShape = RoundedCornerShape(percent = 50)

/** Shape of each individual tab cell. */
private val TabShape = RoundedCornerShape(percent = 50)

/** Inset of the moving pill inside the selected tab cell. */
private val PillInset: Dp = 3.dp

/** Icon size inside each tab. */
private val TabIconSize: Dp = 24.dp

/** Horizontal padding inside each tab cell. */
private val TabHorizontalPadding: Dp = 14.dp

/** Vertical padding inside each tab cell. */
private val TabVerticalPadding: Dp = 10.dp

/** Spacing between icon and label inside a selected tab. */
private val TabContentSpacing: Dp = 6.dp

/** Shared-bounds key for the whole bar container; morphs tabs <-> detail. */
private const val ContainerSharedKey = "petal_floating_nav_container"

/**
 * Spectra-style floating pill navigation bar.
 *
 * Two modes, animated with shared bounds ([ExperimentalSharedTransitionApi]):
 *
 * * **Tab mode** — when no detail route is active, a row of [BottomNavDestination.items]
 *   renders with a moving selection pill. The pill's leading and trailing edges animate with
 *   separate **lead/trail springs** ([PetalMotionKind.FAST] lead / [PetalMotionKind.DEFAULT]
 *   trail) so the pill stretches toward the destination; both collapse to snap under
 *   [LocalReduceMotion]. The selected tab expands to reveal its label; icon tint interpolates
 *   between selected/unselected colors; pressing a tab performs haptic feedback **gated by
 *   [LocalHapticsEnabled]**.
 * * **Detail mode** — when [detailTitle] is non-null (or [navPresentation] of [currentRoute]
 *   is [PetalNavPresentation.Detail]), the bar morphs (shared bounds on the container) into a
 *   back arrow plus a single-line marquee ([basicMarquee]) title. [onBack] fires when the
 *   back arrow is tapped.
 *
 * **Label visibility:** labels render only when both [showLabels] is `true` **and**
 * [LocalNavLabelsEnabled] is `true`. [showLabels] is the caller's value; it is ANDed with
 * the [LocalNavLabelsEnabled] local. The `apps?query=...` variant still counts as the apps
 * tab ([navPresentation] maps it to [PetalNavPresentation.Tabs]).
 *
 * @param currentRoute current navigation route (concrete or pattern); `null` selects no tab.
 * @param detailTitle title shown in detail mode; `null` selects tab mode. When `null`, a
 *   [PetalNavPresentation.Detail] derived from [currentRoute] still selects detail mode.
 * @param showLabels caller's request for text labels under icons; ANDed with
 *   [LocalNavLabelsEnabled].
 * @param onNavigate invoked with the destination route string of a tapped tab.
 * @param onBack invoked when the detail-mode back arrow is tapped.
 * @param modifier applied to the bar.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PetalFloatingNavBar(
    currentRoute: String?,
    detailTitle: String?,
    showLabels: Boolean,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val navLabelsEnabled = LocalNavLabelsEnabled.current
    val navSoundsEnabled = LocalNavSoundsEnabled.current
    val colorScheme = MaterialTheme.colorScheme

    val effectiveShowLabels = showLabels && navLabelsEnabled

    val presentation = navPresentation(currentRoute)
    val derivedDetailTitle = (presentation as? PetalNavPresentation.Detail)?.title
    val isDetail = detailTitle != null || derivedDetailTitle != null
    val effectiveDetailTitle = detailTitle ?: derivedDetailTitle

    val tabs = BottomNavDestination.items
    val currentPath = currentRoute?.substringBefore('?')
    val selectedIndex = tabs.indexOfFirst { it.route == currentPath }.let { if (it < 0) 0 else it }

    SharedTransitionLayout(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = isDetail,
            transitionSpec = {
                (fadeIn(petalEffects(PetalMotionKind.DEFAULT, reduceMotion)) togetherWith
                    fadeOut(petalEffects(PetalMotionKind.DEFAULT, reduceMotion)))
                    .using(SizeTransform(clip = false))
            },
            label = "PetalFloatingNavBar",
        ) { detailMode ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedBounds(
                        sharedContentState = rememberSharedContentState(key = ContainerSharedKey),
                        animatedVisibilityScope = this@AnimatedContent,
                    ),
                shape = ContainerShape,
                color = colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
            ) {
                if (detailMode) {
                    DetailBar(
                        title = effectiveDetailTitle.orEmpty(),
                        hapticsEnabled = hapticsEnabled,
                        navSoundsEnabled = navSoundsEnabled,
                        onBack = onBack,
                    )
                } else {
                    TabsBar(
                        tabs = tabs,
                        selectedIndex = selectedIndex,
                        effectiveShowLabels = effectiveShowLabels,
                        hapticsEnabled = hapticsEnabled,
                        navSoundsEnabled = navSoundsEnabled,
                        reduceMotion = reduceMotion,
                        onNavigate = onNavigate,
                    )
                }
            }
        }
    }
}

/** Tab-mode content: four tabs with a moving selection pill. */
@Composable
private fun TabsBar(
    tabs: List<BottomNavDestination>,
    selectedIndex: Int,
    effectiveShowLabels: Boolean,
    hapticsEnabled: Boolean,
    navSoundsEnabled: Boolean,
    reduceMotion: Boolean,
    onNavigate: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val pillInsetPx = with(density) { PillInset.toPx() }

    val tabRects = remember { mutableStateListOf<Rect>().apply { repeat(tabs.size) { add(Rect.Zero) } } }

    val selectedRect = tabRects.getOrNull(selectedIndex) ?: Rect.Zero
    val hasSelection = selectedRect != Rect.Zero

    val leftTarget = if (hasSelection) selectedRect.left + pillInsetPx else 0f
    val rightTarget = if (hasSelection) selectedRect.right - pillInsetPx else 0f
    val topPx = if (hasSelection) selectedRect.top + pillInsetPx else 0f
    val pillHeightPx = if (hasSelection) (selectedRect.height - 2f * pillInsetPx).coerceAtLeast(0f) else 0f

    val pillLeft = remember { Animatable(leftTarget) }
    val pillRight = remember { Animatable(rightTarget) }
    var pillInitialized by remember { mutableStateOf(false) }

    val leadSpec: FiniteAnimationSpec<Float> = petalSpatial(PetalMotionKind.FAST, reduceMotion)
    val trailSpec: FiniteAnimationSpec<Float> = petalSpatial(PetalMotionKind.DEFAULT, reduceMotion)

    LaunchedEffect(leftTarget, rightTarget, reduceMotion, hasSelection) {
        if (!hasSelection) return@LaunchedEffect
        if (!pillInitialized || reduceMotion) {
            pillLeft.snapTo(leftTarget)
            pillRight.snapTo(rightTarget)
            pillInitialized = true
        } else {
            val movingRight = leftTarget > pillLeft.value + 0.5f
            coroutineScope {
                // Lead edge moves first/fast; trail edge follows slower -> stretch.
                launch { pillLeft.animateTo(leftTarget, if (movingRight) leadSpec else trailSpec) }
                launch { pillRight.animateTo(rightTarget, if (movingRight) trailSpec else leadSpec) }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Moving selection pill, drawn behind the tabs.
        if (hasSelection) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(pillLeft.value.roundToInt(), topPx.roundToInt()) }
                    .size(
                        width = with(density) { (pillRight.value - pillLeft.value).coerceAtLeast(0f).toDp() },
                        height = with(density) { pillHeightPx.toDp() },
                    )
                    .clip(SelectionPillShape)
                    .background(colorScheme.primaryContainer, SelectionPillShape),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, destination ->
                val selected = index == selectedIndex
                val label = stringResource(destination.labelRes)
                val iconTint by animateColorAsState(
                    targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                    animationSpec = petalEffects(PetalMotionKind.FAST, reduceMotion),
                    label = "PetalTabTint",
                )

                Row(
                    modifier = Modifier
                        .clip(TabShape)
                        .clickable(role = Role.Tab) {
                            if (navSoundsEnabled) {
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                            }
                            if (hapticsEnabled) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onNavigate(destination.route)
                        }
                        .onGloballyPositioned { coordinates ->
                            val rect = coordinates.boundsInParent()
                            if (index < tabRects.size && tabRects[index] != rect) {
                                tabRects[index] = rect
                            }
                        }
                        .padding(horizontal = TabHorizontalPadding, vertical = TabVerticalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(TabIconSize),
                    )

                    AnimatedVisibility(
                        visible = selected && effectiveShowLabels,
                        enter = expandHorizontally(
                            animationSpec = petalSpatial(PetalMotionKind.FAST, reduceMotion),
                        ) + fadeIn(animationSpec = petalEffects(PetalMotionKind.FAST, reduceMotion)),
                        exit = shrinkHorizontally(
                            animationSpec = petalSpatial(PetalMotionKind.FAST, reduceMotion),
                        ) + fadeOut(animationSpec = petalEffects(PetalMotionKind.FAST, reduceMotion)),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(TabContentSpacing))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onPrimaryContainer,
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

/** Detail-mode content: back arrow + marquee title. */
@Composable
private fun DetailBar(
    title: String,
    hapticsEnabled: Boolean,
    navSoundsEnabled: Boolean,
    onBack: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                if (navSoundsEnabled) view.playSoundEffect(SoundEffectConstants.CLICK)
                if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onBack()
            },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = if (reduceMotion) TextOverflow.Ellipsis else TextOverflow.Clip,
            modifier = Modifier
                .weight(1f)
                .then(if (reduceMotion) Modifier else Modifier.basicMarquee(iterations = Int.MAX_VALUE)),
        )
    }
}
