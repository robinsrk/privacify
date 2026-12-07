package dev.robin.privacify.ui.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Track width of [PetalSwitch]. */
private val PetalSwitchWidth = 52.dp

/** Track height of [PetalSwitch]. */
private val PetalSwitchHeight = 32.dp

/** Thumb diameter of [PetalSwitch]. */
private val PetalSwitchThumbSize = 24.dp

/** Inset of the thumb inside the track. */
private val PetalSwitchThumbPadding = 4.dp

/** Shape used for expressive buttons. */
private val PetalButtonShape = RoundedCornerShape(percent = 50)

/** Shape used for [PetalChip]. */
private val PetalChipShape = RoundedCornerShape(percent = 50)

/** Shape used for the track of [PetalSwitch]. */
private val PetalSwitchTrackShape = CircleShape

/**
 * Expressive on/off switch with a spring-animated thumb.
 *
 * The thumb slides between off and on using [petalSpatial] ([PetalMotionKind.FAST]) and collapses
 * to an instant snap when [LocalReduceMotion] is set; track and thumb colors cross-fade with
 * [petalEffects]. Haptic feedback on toggle honours [LocalHapticsEnabled]. Uses
 * [MaterialTheme.colorScheme] roles (`primary`/`onPrimary` checked, `surfaceContainerHighest`/
 * `outline` unchecked).
 */
@Composable
fun PetalSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current

    val spatialSpec = petalSpatial<Float>(PetalMotionKind.FAST, reduceMotion)
    val effectsSpec = petalEffects<Color>(PetalMotionKind.FAST, reduceMotion)

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spatialSpec,
        label = "petalSwitchThumb",
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) colorScheme.primary else colorScheme.surfaceContainerHighest,
        animationSpec = effectsSpec,
        label = "petalSwitchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colorScheme.onPrimary else colorScheme.outline,
        animationSpec = effectsSpec,
        label = "petalSwitchThumbColor",
    )

    val thumbTravel = PetalSwitchWidth - PetalSwitchThumbSize - PetalSwitchThumbPadding * 2

    Box(
        modifier = modifier
            .size(width = PetalSwitchWidth, height = PetalSwitchHeight)
            .clip(PetalSwitchTrackShape)
            .background(trackColor, PetalSwitchTrackShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { newValue ->
                    if (hapticsEnabled) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onCheckedChange(newValue)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .padding(start = PetalSwitchThumbPadding)
                .offset { IntOffset((progress * thumbTravel.toPx()).roundToInt(), 0) }
                .size(PetalSwitchThumbSize)
                .clip(CircleShape)
                .background(thumbColor, CircleShape),
        )
    }
}

/**
 * Filled expressive button wrapping Material 3 [Button] with expressive (pressed-morphing) shapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PetalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    Button(
        onClick = {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier,
        shapes = ButtonDefaults.shapes(shape = PetalButtonShape),
    ) {
        Text(text = text)
    }
}

/**
 * Tonal expressive button wrapping Material 3 [FilledTonalButton] with expressive shapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PetalTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    FilledTonalButton(
        onClick = {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier,
        shapes = ButtonDefaults.shapes(shape = PetalButtonShape),
    ) {
        Text(text = text)
    }
}

/**
 * Outlined expressive button wrapping Material 3 [OutlinedButton] with expressive shapes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PetalOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    OutlinedButton(
        onClick = {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier,
        shapes = ButtonDefaults.shapes(shape = PetalButtonShape),
    ) {
        Text(text = text)
    }
}

/**
 * Expressive filter chip wrapping Material 3 [FilterChip].
 *
 * Selected state is animated (container/label colors cross-fade with [petalEffects], collapsing to
 * a snap under [LocalReduceMotion]); chips use an expressive pill shape. Haptic feedback on click
 * honours [LocalHapticsEnabled].
 */
@Composable
fun PetalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current

    val effectsSpec = petalEffects<Color>(PetalMotionKind.FAST, reduceMotion)

    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHighest,
        animationSpec = effectsSpec,
        label = "petalChipContainer",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = effectsSpec,
        label = "petalChipLabel",
    )

    FilterChip(
        selected = selected,
        onClick = {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        label = { Text(text = label, color = labelColor) },
        modifier = modifier,
        shape = PetalChipShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colorScheme.surfaceContainerHighest,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = containerColor,
            selectedLabelColor = labelColor,
        ),
    )
}

/**
 * Expressive slider wrapping Material 3 [Slider] with an expressive rounded track + thumb.
 */
@Composable
fun PetalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        interactionSource = interactionSource,
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interactionSource,
                thumbSize = DpSize(20.dp, 20.dp),
            )
        },
        valueRange = valueRange,
    )
}
