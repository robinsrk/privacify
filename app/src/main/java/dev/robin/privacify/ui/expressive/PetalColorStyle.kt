package dev.robin.privacify.ui.expressive

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp

/**
 * Named color treatments applied on top of the base [ColorScheme].
 *
 * * [TONAL_SPOT] is the unelevated baseline: containers are left exactly as generated.
 * * [EXPRESSIVE] nudges containers toward their source hue for a livelier feel.
 * * [VIBRANT] shifts containers further toward their source hue.
 * * [MUTED] pulls containers toward the surface so they recede.
 */
enum class ColorStyle { TONAL_SPOT, EXPRESSIVE, VIBRANT, MUTED }

/**
 * Returns a copy of this [ColorScheme] with [style] applied to the container colors.
 *
 * Only the container roles are transformed, and by bounded fractions, so the
 * companion `on*Container` colors keep readable contrast. [darkTheme] selects the
 * surface that muted containers blend toward: a low container tone in dark themes,
 * the lowest (usually lightest) tone in light themes.
 */
fun ColorScheme.applyColorStyle(style: ColorStyle, darkTheme: Boolean): ColorScheme =
    when (style) {
        ColorStyle.TONAL_SPOT -> this
        ColorStyle.EXPRESSIVE -> copy(
            primaryContainer = lerp(primaryContainer, primary, 0.14f),
            secondaryContainer = lerp(secondaryContainer, secondary, 0.16f),
            tertiaryContainer = lerp(tertiaryContainer, tertiary, 0.18f),
        )
        ColorStyle.VIBRANT -> copy(
            primaryContainer = lerp(primaryContainer, primary, 0.28f),
            secondaryContainer = lerp(secondaryContainer, secondary, 0.30f),
            tertiaryContainer = lerp(tertiaryContainer, tertiary, 0.32f),
        )
        ColorStyle.MUTED -> {
            val target = if (darkTheme) surfaceContainerLow else surfaceContainerLowest
            copy(
                primaryContainer = lerp(primaryContainer, target, 0.55f),
                secondaryContainer = lerp(secondaryContainer, target, 0.55f),
                tertiaryContainer = lerp(tertiaryContainer, target, 0.55f),
            )
        }
    }

/**
 * Whether a dynamic (Monet) color scheme may be used.
 *
 * Dynamic color is only available from Android 12 (API 31), so a user preference
 * for Monet must never be honoured on older devices.
 */
fun useDynamicColor(monet: Boolean, apiLevel: Int): Boolean = monet && apiLevel >= 31
