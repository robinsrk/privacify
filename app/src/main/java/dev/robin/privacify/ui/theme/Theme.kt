package dev.robin.privacify.ui.theme

import android.content.res.Configuration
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.robin.privacify.core.settings.UserPreferencesManager
import dev.robin.privacify.core.theme.ThemeStateProvider
import dev.robin.privacify.data.theme.ThemeRepository
import dev.robin.privacify.ui.expressive.ColorStyle
import dev.robin.privacify.ui.expressive.LocalHapticsEnabled
import dev.robin.privacify.ui.expressive.LocalNavBarStyle
import dev.robin.privacify.ui.expressive.LocalNavLabelsEnabled
import dev.robin.privacify.ui.expressive.LocalNavSoundsEnabled
import dev.robin.privacify.ui.expressive.LocalReduceMotion
import dev.robin.privacify.ui.expressive.applyColorStyle
import dev.robin.privacify.ui.expressive.parseNavBarStyle
import dev.robin.privacify.ui.expressive.useDynamicColor
import kotlinx.coroutines.delay

/**
 * Neutral dark scheme. Every surface role comes from the graphite ramp so cards,
 * sheets and the page background stay distinguishable without borrowing the
 * accent hue.
 */
private val DarkColorScheme = darkColorScheme(
    primary = TidePrimaryDark,
    onPrimary = TideOnPrimaryDark,
    primaryContainer = TideContainerDark,
    onPrimaryContainer = TideOnContainerDark,
    secondary = Color(0xFFB9C6C3),
    onSecondary = Color(0xFF15191A),
    secondaryContainer = Color(0xFF283534),
    onSecondaryContainer = Color(0xFFD7E4E1),
    tertiary = Color(0xFFB9C0DA),
    onTertiary = Color(0xFF1B2033),
    tertiaryContainer = Color(0xFF303850),
    onTertiaryContainer = Color(0xFFDCE1F9),
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceContainerDark,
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
    inversePrimary = Color(0xFF00695F),
)

/** Neutral light scheme mirroring [DarkColorScheme]. */
private val LightColorScheme = lightColorScheme(
    primary = TideSeed,
    onPrimary = TideOnPrimaryLight,
    primaryContainer = TideContainerLight,
    onPrimaryContainer = TideOnContainerLight,
    secondary = Color(0xFF4C5C59),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E6E2),
    onSecondaryContainer = Color(0xFF0E1F1C),
    tertiary = Color(0xFF555C79),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDDE2FA),
    onTertiaryContainer = Color(0xFF141A2C),
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceContainerLight,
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
    inversePrimary = TidePrimaryDark,
)

/**
 * AMOLED keeps the page truly black while leaving the container steps slightly
 * lifted, so grouped cards still read as surfaces instead of disappearing.
 */
private fun applyAmoled(scheme: ColorScheme): ColorScheme = scheme.copy(
    background = SurfaceDarkAmoled,
    surface = SurfaceDarkAmoled,
    surfaceDim = SurfaceDarkAmoled,
    surfaceContainerLowest = SurfaceDarkAmoled,
    surfaceContainerLow = Color(0xFF0B0B0E),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF19191E),
    surfaceContainerHighest = Color(0xFF202026),
)

private fun applyAmoledIf(scheme: ColorScheme, darkTheme: Boolean, amoled: Boolean): ColorScheme =
    if (darkTheme && amoled) applyAmoled(scheme) else scheme

/**
 * Mixes a small amount of the accent into the neutral surfaces.
 *
 * The result stays graphite/off-white but picks up the faintest hint of the
 * palette hue, which keeps the UI cohesive without turning every card into a
 * tinted slab.
 */
private fun ColorScheme.withNeutralSurfaces(darkTheme: Boolean): ColorScheme {
    val accent = primary
    // M3 Expressive schemes carry visible chroma in the containers. The page
    // stays close to neutral so status colours and content keep their meaning,
    // while grouped surfaces pick up enough hue to read as "tinted" rather
    // than grey.
    val surfaceAmount = if (darkTheme) 0.040f else 0.020f
    val containerAmount = if (darkTheme) 0.090f else 0.055f

    fun tint(base: Color, amount: Float) = lerp(base, accent, amount)

    val dark = darkTheme
    return copy(
        background = tint(if (dark) SurfaceDark else SurfaceLight, surfaceAmount),
        surface = tint(if (dark) SurfaceDark else SurfaceLight, surfaceAmount),
        surfaceDim = tint(if (dark) SurfaceDimDark else SurfaceDimLight, surfaceAmount),
        surfaceBright = tint(if (dark) SurfaceBrightDark else SurfaceBrightLight, surfaceAmount),
        surfaceContainerLowest = tint(if (dark) SurfaceContainerLowestDark else SurfaceContainerLowestLight, surfaceAmount),
        surfaceContainerLow = tint(if (dark) SurfaceContainerLowDark else SurfaceContainerLowLight, containerAmount),
        surfaceContainer = tint(if (dark) SurfaceContainerDark else SurfaceContainerLight, containerAmount),
        surfaceContainerHigh = tint(if (dark) SurfaceContainerHighDark else SurfaceContainerHighLight, containerAmount),
        surfaceContainerHighest = tint(if (dark) SurfaceContainerHighestDark else SurfaceContainerHighestLight, containerAmount),
        surfaceVariant = tint(if (dark) SurfaceContainerDark else SurfaceContainerLight, containerAmount),
        onSurface = if (dark) OnSurfaceDark else OnSurfaceLight,
        onBackground = if (dark) OnSurfaceDark else OnSurfaceLight,
        onSurfaceVariant = if (dark) OnSurfaceVariantDark else OnSurfaceVariantLight,
        outline = if (dark) OutlineDark else OutlineLight,
        outlineVariant = if (dark) OutlineVariantDark else OutlineVariantLight,
    )
}

/** Builds a palette scheme from a seed and its hand-tuned container pair. */
private fun accentScheme(
    darkTheme: Boolean,
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
): ColorScheme {
    val base = if (darkTheme) DarkColorScheme else LightColorScheme
    val secondary = lerp(primary, if (darkTheme) OnSurfaceDark else OnSurfaceLight, 0.34f)
    val secondaryContainer = lerp(base.surfaceContainerHigh, primary, if (darkTheme) 0.34f else 0.24f)
    val tertiary = lerp(primary, if (darkTheme) Color(0xFFAFC0FF) else Color(0xFF5262A8), 0.55f)

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = if (darkTheme) Color(0xFF15191A) else Color(0xFFFFFFFF),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = if (darkTheme) OnSurfaceDark else OnSurfaceLight,
        tertiary = tertiary,
        onTertiary = if (darkTheme) Color(0xFF101A3D) else Color(0xFFFFFFFF),
        tertiaryContainer = lerp(base.surfaceContainerHigh, tertiary, if (darkTheme) 0.36f else 0.28f),
        onTertiaryContainer = if (darkTheme) OnSurfaceDark else OnSurfaceLight,
        inversePrimary = primary,
    )
}

private fun tideBase(darkTheme: Boolean): ColorScheme =
    accentScheme(
        darkTheme = darkTheme,
        primary = if (darkTheme) TidePrimaryDark else TideSeed,
        onPrimary = if (darkTheme) TideOnPrimaryDark else TideOnPrimaryLight,
        primaryContainer = if (darkTheme) TideContainerDark else TideContainerLight,
        onPrimaryContainer = if (darkTheme) TideOnContainerDark else TideOnContainerLight,
    )

private fun emberBase(darkTheme: Boolean): ColorScheme =
    accentScheme(
        darkTheme = darkTheme,
        primary = if (darkTheme) Color(0xFFFFB59E) else EmberSeed,
        onPrimary = if (darkTheme) Color(0xFF5A1808) else Color(0xFFFFFFFF),
        primaryContainer = if (darkTheme) Color(0xFF7A2E18) else Color(0xFFFFD9CE),
        onPrimaryContainer = if (darkTheme) Color(0xFFFFDBD1) else Color(0xFF3B0A00),
    )

private fun forestBase(darkTheme: Boolean): ColorScheme =
    accentScheme(
        darkTheme = darkTheme,
        primary = if (darkTheme) Color(0xFF7EE2A8) else ForestSeed,
        onPrimary = if (darkTheme) Color(0xFF00391F) else Color(0xFFFFFFFF),
        primaryContainer = if (darkTheme) Color(0xFF0F5838) else Color(0xFFC2F5D8),
        onPrimaryContainer = if (darkTheme) Color(0xFFC3F1D6) else Color(0xFF00210F),
    )

private fun zenBase(darkTheme: Boolean): ColorScheme =
    accentScheme(
        darkTheme = darkTheme,
        primary = if (darkTheme) Color(0xFFC4CEFF) else ZenSeed,
        onPrimary = if (darkTheme) Color(0xFF202B54) else Color(0xFFFFFFFF),
        primaryContainer = if (darkTheme) Color(0xFF3A4778) else Color(0xFFDDE3FF),
        onPrimaryContainer = if (darkTheme) Color(0xFFDCE2FF) else Color(0xFF131B38),
    )

private fun ColorScheme.neutralized(darkTheme: Boolean): ColorScheme = withNeutralSurfaces(darkTheme)

fun tideScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(tideBase(darkTheme).neutralized(darkTheme), darkTheme, amoled)

fun emberScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(emberBase(darkTheme).neutralized(darkTheme), darkTheme, amoled)

fun forestScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(forestBase(darkTheme).neutralized(darkTheme), darkTheme, amoled)

fun zenScheme(darkTheme: Boolean, amoled: Boolean): ColorScheme =
    applyAmoledIf(zenBase(darkTheme).neutralized(darkTheme), darkTheme, amoled)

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
 * [palette] is chosen. Surface roles are then flattened onto the neutral ramp,
 * [applyColorStyle] runs on the containers, and AMOLED handling is applied last
 * so it wins over every surface role.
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
    val neutral = base.neutralized(darkTheme)
    val styled = neutral.applyColorStyle(colorStyle, darkTheme)
    return applyAmoledIf(styled, darkTheme, amoled)
}

val LocalMotionScheme = staticCompositionLocalOf { MotionScheme.standard() }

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

    val reduceMotion by userPreferences.reduceMotion.collectAsState()
    val haptics by userPreferences.hapticsEnabled.collectAsState()
    val navLabels by userPreferences.navLabelsEnabled.collectAsState()
    val navSounds by userPreferences.navSoundsEnabled.collectAsState()
    val navBarStyle by userPreferences.navBarStyle.collectAsState()

    PrivacifyTheme(
        mode = mode,
        palette = palette,
        amoled = amoled,
        font = font,
        monet = monet,
        colorStyle = colorStyle,
        navLabels = navLabels,
        reduceMotion = reduceMotion,
        haptics = haptics,
        navSounds = navSounds,
        navBarStyle = navBarStyle,
        content = content,
    )
}

/**
 * Compatibility overload for one-off activities that do not collect the appearance state
 * (for example the pro update sheet) and for previews/testing.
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
    val darkTheme = resolveDarkTheme(mode, isSystemInDarkTheme())
    val colorScheme: ColorScheme = when (palette) {
        "Ember" -> emberScheme(darkTheme, amoled)
        "Forest" -> forestScheme(darkTheme, amoled)
        "Zen" -> zenScheme(darkTheme, amoled)
        else -> tideScheme(darkTheme, amoled)
    }
    val typography = typographyFor(font)
    ApplySystemBarAppearance(darkTheme)
    CompositionLocalProvider(LocalMotionScheme provides MotionScheme.standard()) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PrivacifyShapes,
            content = content
        )
    }
}

/**
 * Runtime theme root.
 *
 * Resolves [mode], [palette], [amoled], [font], [monet] and [colorStyle]
 * against the system dark setting, picks a dynamic (Monet) scheme only when
 * [useDynamicColor] allows it, then flattens surface roles onto the neutral
 * ramp, applies [applyColorStyle] and AMOLED. Also provides the appearance
 * toggles ([LocalNavLabelsEnabled], [LocalReduceMotion], [LocalHapticsEnabled],
 * [LocalNavSoundsEnabled]) plus [LocalMotionScheme].
 */
@Composable
fun PrivacifyTheme(
    mode: String,
    palette: String,
    amoled: Boolean,
    font: String,
    monet: Boolean,
    colorStyle: String,
    bloom: Boolean = false,
    navLabels: Boolean = true,
    expressiveShapes: Boolean = true,
    reduceMotion: Boolean = false,
    haptics: Boolean = true,
    navSounds: Boolean = false,
    navBarStyle: String = "standard",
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
    // Springs are the M3 Expressive default. Individual animations still snap
    // when the user asks for reduced motion (see expressiveSpatial()).
    val motionScheme = MotionScheme.expressive()
    ApplySystemBarAppearance(darkTheme)

    CompositionLocalProvider(
        LocalMotionScheme provides motionScheme,
        LocalNavLabelsEnabled provides navLabels,
        LocalNavBarStyle provides parseNavBarStyle(navBarStyle),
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

/** Keeps status-bar icons readable against the resolved background. */
@Composable
private fun ApplySystemBarAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val controller = (view.context as? android.app.Activity)
        ?.window
        ?.let { window -> WindowCompat.getInsetsController(window, view) }

    SideEffect {
        controller?.isAppearanceLightStatusBars = !darkTheme
        controller?.isAppearanceLightNavigationBars = !darkTheme
    }

    // The window launches with the icon tint that matches the system night mode
    // (see `system_bar_icons_dark`). HyperOS only recolours the bars when that
    // value actually changes, so a theme forced against the system setting needs
    // one short toggle once the window is up.
    val systemIsDark = (view.context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    LaunchedEffect(darkTheme, controller, systemIsDark) {
        controller ?: return@LaunchedEffect
        if (darkTheme == systemIsDark) return@LaunchedEffect
        delay(600)
        controller.isAppearanceLightStatusBars = darkTheme
        controller.isAppearanceLightNavigationBars = darkTheme
        delay(40)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }
}
