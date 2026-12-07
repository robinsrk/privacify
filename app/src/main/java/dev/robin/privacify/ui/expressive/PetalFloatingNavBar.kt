package dev.robin.privacify.ui.expressive

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.robin.privacify.presentation.navigation.BottomNavDestination
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Radius of the docked navigation bar. */
private val ContainerShape = RoundedCornerShape(26.dp)

/** Radius of the selected-tab pill. */
private val SelectionPillShape = RoundedCornerShape(percent = 50)

private const val ContainerSharedKey = "petal_floating_nav_container"

/**
 * Docked navigation bar.
 *
 * Tab mode renders the four destinations. The active destination is a filled pill
 * carrying its icon and label; inactive destinations show their icon only, which
 * keeps the bar compact and the current location obvious.
 *
 * Detail mode morphs the same container into a back arrow plus the page title.
 *
 * Labels are shown only when both [showLabels] and [LocalNavLabelsEnabled] are
 * true. Sound and haptic feedback honour [LocalNavSoundsEnabled] and
 * [LocalHapticsEnabled].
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

/** Tab-mode content: four destinations, the selected one in a filled pill. */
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
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                    .weight(1f)
                    .clip(SelectionPillShape)
                    .then(
                        if (selected) {
                            Modifier.background(colorScheme.primaryContainer, SelectionPillShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(role = Role.Tab) {
                        if (navSoundsEnabled) {
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                        }
                        if (hapticsEnabled) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onNavigate(destination.route)
                    }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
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
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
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
            .height(64.dp)
            .padding(horizontal = 8.dp),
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

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = if (reduceMotion) TextOverflow.Ellipsis else TextOverflow.Clip,
            modifier = Modifier
                .weight(1f)
                .then(if (reduceMotion) Modifier else Modifier.basicMarquee(iterations = Int.MAX_VALUE)),
        )
    }
}
