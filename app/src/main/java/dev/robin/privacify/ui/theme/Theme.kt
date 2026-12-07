package dev.robin.privacify.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.ui.expressive.ColorStyle
import dev.robin.privacify.ui.expressive.LocalBloomEnabled
import dev.robin.privacify.ui.expressive.LocalExpressiveShapesEnabled
import dev.robin.privacify.ui.expressive.LocalHapticsEnabled
import dev.robin.privacify.ui.expressive.LocalNavLabelsEnabled
import dev.robin.privacify.ui.expressive.LocalNavSoundsEnabled
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.applyColorStyle
import dev.robin.privacify.ui.expressive.useDynamicColor

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    surfaceDim = SurfaceDimDark,
    surfaceBright = SurfaceBrightDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    inversePrimary = InversePrimaryDark,
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    surfaceDim = SurfaceDimLight,
    surfaceBright = SurfaceBrightLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    inversePrimary = InversePrimaryLight,
)

private fun applyAmoled(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = SurfaceDarkAmoled,
    surface = SurfaceDarkAmoled,
    surfaceDim = SurfaceDarkAmoled,
    surfaceBright = SurfaceDarkAmoled,
    surfaceContainerLowest = SurfaceDarkAmoled,
    surfaceContainerLow = SurfaceDarkAmoled,
    surfaceContainer = SurfaceDarkAmoled,
    surfaceContainerHigh = SurfaceDarkAmoled,
    surfaceContainerHighest = SurfaceDarkAmoled,
)

private fun applyAmoledIf(scheme: ColorScheme, darkTheme: Boolean, amoled: Boolean): ColorScheme =
    if (darkTheme && amoled) applyAmoled(scheme) else scheme

private fun tideBase(darkTheme: Boolean): ColorScheme =
    if (darkTheme) DarkColorScheme else LightColorScheme

private fun emberBase(darkTheme: Boolean): ColorScheme =
    tideBase(darkTheme).copy(primary = EmberSeed, primaryContainer = EmberSeed.copy(alpha = 0.24f))

private fun forestBase(darkTheme: Boolean): ColorScheme =
    tideBase(darkTheme).copy(primary = ForestSeed, primaryContainer = ForestSeed.copy(alpha = 0.24f))

private fun zenBase(darkTheme: Boolean): ColorScheme =
    tideBase(darkTheme).copy(primary = ZenSeed, primaryContainer = ZenSeed.copy(alpha = 0.24f))

fun tideScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(tideBase(darkTheme), darkTheme, amoled)

fun emberScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(emberBase(darkTheme), darkTheme, amoled)

fun forestScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(forestBase(darkTheme), darkTheme, amoled)

fun zenScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(zenBase(darkTheme), darkTheme, amoled)

/** Static palette scheme without [applyAmoled]; base for [resolveColorScheme]. */
private fun rawPaletteScheme(palette: String, darkTheme: Boolean): ColorScheme = when (palette) {
    "Ember" -> emberBase(darkTheme)
    "Forest" -> forestBase(darkTheme)
    "Zen" -> zenBase(darkTheme)
    else -> tideBase(darkTheme)
}

/**
 * Computes `darkTheme` from a persisted theme [mode].
 *
 * `"Light"` → `false`, `"Dark"` → `true`; anything else (including `"System"`
 * and unknown values) follows [systemDarkTheme]. Matching is case-insensitive.
 */
fun resolveDarkTheme(mode: String, systemDarkTheme: Boolean): Boolean = when (mode.trim().lowercase()) {
    "light" -> false
    "dark" -> true
    else -> systemDarkTheme
}

/**
 * Parses a persisted color-style string into [ColorStyle].
 *
 * Accepts the enum name case-insensitively (`"EXPRESSIVE"`, `"Expressive"`,
 * `"expressive"`) plus display spellings; unknown or empty values fall back to
 * [ColorStyle.EXPRESSIVE], matching `ThemeRepository.DEFAULT_COLOR_STYLE`.
 */
fun colorStyleOrDefault(value: String): ColorStyle {
    val normalized = value.trim().replace(' ', '_').replace('-', '_').uppercase()
    return when (normalized) {
        "TONAL_SPOT", "TONALSPOT", "TONAL" -> ColorStyle.TONAL_SPOT
        "VIBRANT" -> ColorStyle.VIBRANT
        "MUTED" -> ColorStyle.MUTED
        else -> ColorStyle.EXPRESSIVE
    }
}

/**
 * Resolves the final [ColorScheme].
 *
 * A dynamic (Monet) scheme is used only when [useDynamic] is true *and* a
 * [dynamicScheme] was produced (callers only build one when
 * [useDynamicColor] allows it); otherwise the static palette scheme for
 * [palette] is chosen. [applyColorStyle] is applied next, then AMOLED surface
 * handling in dark theme, preserving role separation.
 */
fun resolveColorScheme(
    palette: String,
    darkTheme: Boolean,
    amoled: Boolean,
    colorStyle: ColorStyle,
    useDynamic: Boolean,
    dynamicScheme: ColorScheme? = null,
): ColorScheme {
    val base = if (useDynamic && dynamicScheme != null) dynamicScheme else rawPaletteScheme(palette, darkTheme)
    val styled = base.applyColorStyle(colorStyle, darkTheme)
    return applyAmoledIf(styled, darkTheme, amoled)
}

val LocalMotionScheme = staticCompositionLocalOf { MotionScheme.expressive() }

/**
 * Runtime theme root that reads the persisted appearance state itself.
 *
 * Equivalent to what `MainActivity` wires up, for secondary activities that are launched outside
 * the main nav graph (currently the pro update sheet) and should still honour the user's theme.
 */
@Composable
fun PrivacifyThemeFromPreferences(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val themeRepository = remember(context) { ThemeStateProvider.repository(context) }
    val userPreferences = remember(context) { UserPreferencesManager.getInstance(context) }

    val mode by themeRepository.mode.collectAsState(initial = ThemeRepository.DEFAULT_MODE)
    val palette by themeRepository.palette.collectAsState(initial = ThemeRepository.DEFAULT_PALETTE)
    val amoled by themeRepository.amoled.collectAsState(initial = ThemeRepository.DEFAULT_AMOLED)
    val font by themeRepository.font.collectAsState(initial = ThemeRepository.DEFAULT_FONT)
    val colorStyle by themeRepository.colorStyle.collectAsState(initial = ThemeRepository.DEFAULT_COLOR_STYLE)
    val monet by themeRepository.monet.collectAsState(initial = ThemeRepository.DEFAULT_MONET)

    val bloom by userPreferences.bloomEnabled.collectAsState()
    val navLabels by userPreferences.navLabelsEnabled.collectAsState()
    val expressiveShapes by userPreferences.expressiveShapesEnabled.collectAsState()
    val reduceMotion by userPreferences.reduceMotion.collectAsState()
    val haptics by userPreferences.hapticsEnabled.collectAsState()
    val navSounds by userPreferences.navSoundsEnabled.collectAsState()

    PrivacifyTheme(
        mode = mode,
        palette = palette,
        amoled = amoled,
        font = font,
        monet = monet,
        colorStyle = colorStyle,
        bloom = bloom,
        navLabels = navLabels,
        expressiveShapes = expressiveShapes,
        reduceMotion = reduceMotion,
        haptics = haptics,
        navSounds = navSounds,
        content = content,
    )
}

/**
 * Compatibility overload for one-off activities that do not collect the appearance state
 * (for example the pro update sheet) and for previews/testing.
 *
 * It delegates to the full runtime root so this overload shares one implementation with the rest of
 * the app: [monet] maps
 * onto the same `useDynamicColor` API gate, and the static palette/color-style/AMOLED pipeline is
 * reused instead of a second ad-hoc scheme.
 */
@Composable
fun PrivacifyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    PrivacifyTheme(
        mode = if (darkTheme) "Dark" else "Light",
        palette = ThemeRepository.DEFAULT_PALETTE,
        amoled = false,
        font = ThemeRepository.DEFAULT_FONT,
        monet = dynamicColor,
        colorStyle = ThemeRepository.DEFAULT_COLOR_STYLE,
        content = content,
    )
}

@Composable
fun PrivacifyTheme(
    mode: String,
    palette: String,
    amoled: Boolean,
    font: String,
    content: @Composable () -> Unit
) {
    val darkTheme = when (mode) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme: ColorScheme = when (palette) {
        "Ember" -> emberScheme(darkTheme, amoled)
        "Forest" -> forestScheme(darkTheme, amoled)
        "Zen" -> zenScheme(darkTheme, amoled)
        else -> tideScheme(darkTheme, amoled)
    }
    val typography = typographyFor(font)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    CompositionLocalProvider(LocalMotionScheme provides MotionScheme.expressive()) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PrivacifyShapes,
            content = content
        )
    }
}

/**
 * Expressive runtime theme root.
 *
 * Resolves [mode], [palette], [amoled], [font], [monet] and [colorStyle]
 * against the system dark setting, picks a dynamic (Monet) scheme only when
 * [useDynamicColor] allows it, applies [applyColorStyle] + AMOLED, uses
 * [typographyFor], and provides the six appearance toggles
 * ([LocalBloomEnabled], [LocalNavLabelsEnabled], [LocalExpressiveShapesEnabled],
 * [LocalReduceMotion], [LocalHapticsEnabled], [LocalNavSoundsEnabled]) plus
 * [LocalMotionScheme]. The splash/edge-to-edge handling of the caller is
 * untouched.
 */
@Composable
fun PrivacifyTheme(
    mode: String,
    palette: String,
    amoled: Boolean,
    font: String,
    monet: Boolean,
    colorStyle: String,
    bloom: Boolean = true,
    navLabels: Boolean = true,
    expressiveShapes: Boolean = true,
    reduceMotion: Boolean = false,
    haptics: Boolean = true,
    navSounds: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = resolveDarkTheme(mode, isSystemInDarkTheme())
    val dynamicColor = useDynamicColor(monet, Build.VERSION.SDK_INT)
    val context = LocalContext.current
    val dynamicScheme: ColorScheme? = if (dynamicColor) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val colorScheme = resolveColorScheme(
        palette = palette,
        darkTheme = darkTheme,
        amoled = amoled,
        colorStyle = colorStyleOrDefault(colorStyle),
        useDynamic = dynamicColor,
        dynamicScheme = dynamicScheme,
    )
    val typography = typographyFor(font)
    val motionScheme = MotionScheme.expressive()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    CompositionLocalProvider(
        LocalMotionScheme provides motionScheme,
        LocalBloomEnabled provides bloom,
        LocalNavLabelsEnabled provides navLabels,
        LocalExpressiveShapesEnabled provides expressiveShapes,
        LocalReduceMotion provides reduceMotion,
        LocalHapticsEnabled provides haptics,
        LocalNavSoundsEnabled provides navSounds,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PrivacifyShapes,
            motionScheme = motionScheme,
            content = content
        )
    }
}
