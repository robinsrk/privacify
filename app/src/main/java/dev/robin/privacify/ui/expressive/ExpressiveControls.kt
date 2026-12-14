package dev.robin.privacify.ui.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.robin.privacify.ui.theme.PrivateShapes
import dev.robin.privacify.ui.theme.PrivateShapeValues
import dev.robin.privacify.ui.theme.emphasizedLabelLarge

/**
 * Button sizes from the M3 expressive size set.
 *
 * A button is a full-round pill at rest and morphs to a squarer corner while
 * pressed; larger buttons morph to a larger corner, which is what keeps the
 * change proportional at every size.
 */
enum class ExpressiveButtonSize(
    val height: Dp,
    val pressedCorner: Dp,
    val iconSize: Dp,
    val horizontalPadding: Dp,
) {
    SMALL(height = 40.dp, pressedCorner = 8.dp, iconSize = 20.dp, horizontalPadding = 16.dp),
    MEDIUM(height = 56.dp, pressedCorner = 12.dp, iconSize = 24.dp, horizontalPadding = 24.dp),
    LARGE(height = 96.dp, pressedCorner = 16.dp, iconSize = 32.dp, horizontalPadding = 48.dp),
}

/**
 * M3 switch with the published 52x32 track and 24dp selected handle.
 *
 * The switch is a component-level control, so it keeps Material's own tuned
 * motion rather than a bespoke animation. Haptics honour [LocalHapticsEnabled].
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current

    if (!enabled) {
        ReadOnlySwitch(checked = checked, modifier = modifier)
        return
    }

    Switch(
        checked = checked,
        onCheckedChange = { newValue ->
            if (hapticsEnabled) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            onCheckedChange(newValue)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colorScheme.onPrimary,
            checkedTrackColor = colorScheme.primary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = colorScheme.outline,
            uncheckedTrackColor = colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = colorScheme.outline,
            // A toggle that is switched on but not interactive still has to read
            // as on: Material's default disabled track (onSurface at 12%) is all
            // but invisible on a dark background.
        ),
    )
}

/**
 * Read-only switch for a row whose state cannot be changed right now.
 *
 * Material's own disabled switch drops the handle in the middle of the track,
 * so an active kill switch looks switched off. This draws the same pill but
 * keeps the handle where the state puts it; the state is exposed to TalkBack.
 */
@Composable
private fun ReadOnlySwitch(checked: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val trackColor = if (checked) {
        scheme.primary.copy(alpha = 0.4f)
    } else {
        scheme.surfaceContainerHighest
    }
    val thumbColor = if (checked) {
        scheme.onPrimary.copy(alpha = 0.88f)
    } else {
        scheme.onSurfaceVariant.copy(alpha = 0.7f)
    }

    Row(
        modifier = modifier
            .semantics {
                stateDescription = if (checked) "On" else "Off"
            }
            .size(width = 52.dp, height = 32.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(2.dp, scheme.outlineVariant, CircleShape)
            .padding(4.dp),
        horizontalArrangement = if (checked) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(thumbColor, CircleShape),
        )
    }
}

/**
 * Buttons that morph from a pill to a squarer shape while pressed.
 *
 * The pressed shape is a spatial change, so it runs on the fast spatial spring;
 * reduce-motion snaps it. Icons are 20dp and leading, per the M3 button spec.
 */
@Composable
private fun MorphingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: ExpressiveButtonSize = ExpressiveButtonSize.SMALL,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    border: BorderStroke? = null,
    tonal: Boolean = false,
    outlined: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val restCorner = size.height / 2
    val corner by animateDpAsState(
        targetValue = if (pressed) size.pressedCorner else restCorner,
        animationSpec = expressiveSpatial(ExpressiveMotionKind.FAST, reduceMotion),
        label = "expressiveButtonCorner",
    )
    val shape = RoundedCornerShape(corner)
    val click = {
        if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }
    val contentPadding = PaddingValues(
        horizontal = size.horizontalPadding,
        vertical = 8.dp,
    )

    val contentBlock: @Composable RowScope.() -> Unit = {
        val iconLabelSpace = if (size == ExpressiveButtonSize.LARGE) 12.dp else 8.dp
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(size.iconSize),
            )
            Spacer(modifier = Modifier.width(iconLabelSpace))
        }
        content()
        if (trailingIcon != null) {
            Spacer(modifier = Modifier.width(iconLabelSpace))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(size.iconSize),
            )
        }
    }

    when {
        tonal -> FilledTonalButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minHeight = size.height),
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.containerColor,
                contentColor = colors.contentColor,
                disabledContainerColor = colors.disabledContainerColor,
                disabledContentColor = colors.disabledContentColor,
            ),
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = contentBlock,
        )

        outlined -> OutlinedButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minHeight = size.height),
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = colors.contentColor,
                disabledContentColor = colors.disabledContentColor,
            ),
            border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = contentBlock,
        )

        else -> Button(
            onClick = click,
            modifier = modifier.defaultMinSize(minHeight = size.height),
            enabled = enabled,
            shape = shape,
            colors = colors,
            border = border,
            contentPadding = contentPadding,
            interactionSource = interactionSource,
            content = contentBlock,
        )
    }
}

/** Filled button — the single high-emphasis action on a screen. */
@Composable
fun ExpressiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: ExpressiveButtonSize = ExpressiveButtonSize.SMALL,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    MorphingButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = size,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    ) {
        Text(text = text, style = MaterialTheme.typography.emphasizedLabelLarge)
    }
}

/** Tonal button — medium emphasis, for supporting actions. */
@Composable
fun ExpressiveTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: ExpressiveButtonSize = ExpressiveButtonSize.SMALL,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    MorphingButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = size,
        tonal = true,
        trailingIcon = trailingIcon,
        colors = ButtonDefaults.filledTonalButtonColors(),
        leadingIcon = leadingIcon,
    ) {
        Text(text = text, style = MaterialTheme.typography.emphasizedLabelLarge)
    }
}

/** Outlined button — the escape hatch of a flow. */
@Composable
fun ExpressiveOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: ExpressiveButtonSize = ExpressiveButtonSize.SMALL,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    MorphingButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        size = size,
        outlined = true,
        trailingIcon = trailingIcon,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        leadingIcon = leadingIcon,
    ) {
        Text(text = text, style = MaterialTheme.typography.emphasizedLabelLarge)
    }
}

/**
 * Filter chip (32dp tall) with a quiet unselected state and a secondary-container
 * selected state. Selection is indicated by both fill and a checkmark slot in the
 * caller when needed — colour alone is never the only cue.
 */
@Composable
fun ExpressiveChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val hapticFeedback = LocalHapticFeedback.current

    val effectsSpec: FiniteAnimationSpec<Color> =
        expressiveEffects(ExpressiveMotionKind.FAST, reduceMotion)
    val containerColor by animateColorAsState(
        targetValue = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = effectsSpec,
        label = "expressiveChipContainer",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = effectsSpec,
        label = "expressiveChipLabel",
    )

    FilterChip(
        selected = selected,
        onClick = {
            if (hapticsEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.emphasizedLabelLarge,
                color = labelColor,
            )
        },
        modifier = modifier,
        shape = PrivateShapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colorScheme.surfaceContainerHigh,
            labelColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = containerColor,
            selectedLabelColor = labelColor,
        ),
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = labelColor,
                )
            }
        },
        border = null,
    )
}

/** Standard slider with a compact 20dp thumb. */
@Composable
fun ExpressiveSlider(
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
