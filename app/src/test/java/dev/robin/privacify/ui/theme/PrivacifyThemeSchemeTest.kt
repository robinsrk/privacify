package dev.robin.privacify.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import dev.robin.privacify.ui.expressive.ColorStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PrivacifyThemeSchemeTest {

    // --- darkTheme computation from mode -----------------------------------

    @Test
    fun lightMode_isNotDark_regardlessOfSystem() {
        assertEquals(false, resolveDarkTheme("Light", systemDarkTheme = true))
        assertEquals(false, resolveDarkTheme("Light", systemDarkTheme = false))
    }

    @Test
    fun darkMode_isDark_regardlessOfSystem() {
        assertEquals(true, resolveDarkTheme("Dark", systemDarkTheme = true))
        assertEquals(true, resolveDarkTheme("Dark", systemDarkTheme = false))
    }

    @Test
    fun systemMode_followsSystemDarkTheme() {
        assertEquals(true, resolveDarkTheme("System", systemDarkTheme = true))
        assertEquals(false, resolveDarkTheme("System", systemDarkTheme = false))
    }

    @Test
    fun unknownMode_followsSystemDarkTheme() {
        assertEquals(true, resolveDarkTheme("Nonsense", systemDarkTheme = true))
        assertEquals(false, resolveDarkTheme("Nonsense", systemDarkTheme = false))
    }

    @Test
    fun modeMatching_isCaseInsensitive() {
        assertEquals(false, resolveDarkTheme("light", systemDarkTheme = true))
        assertEquals(true, resolveDarkTheme("dark", systemDarkTheme = false))
        assertEquals(true, resolveDarkTheme("SYSTEM", systemDarkTheme = true))
    }

    // --- scheme selection: static palette vs dynamic gate -------------------

    @Test
    fun staticPalette_usedWhenDynamicColorGateIsOff() {
        val scheme = resolveColorScheme(
            palette = "Ember",
            darkTheme = false,
            amoled = false,
            colorStyle = ColorStyle.TONAL_SPOT,
            useDynamic = false,
            dynamicScheme = null,
        )
        assertEquals(EmberSeed, scheme.primary)
    }

    @Test
    fun unknownPalette_fallsBackToTide() {
        val scheme = resolveColorScheme(
            palette = "Nonsense",
            darkTheme = false,
            amoled = false,
            colorStyle = ColorStyle.TONAL_SPOT,
            useDynamic = false,
            dynamicScheme = null,
        )
        assertEquals(TideSeed, scheme.primary)
        assertEquals(tideScheme(darkTheme = false, amoled = false).background, scheme.background)
    }

    @Test
    fun dynamicScheme_usedWhenGateOnAndSchemeProvided() {
        val dynamic = lightColorScheme(primary = Color(0xFF123456), primaryContainer = Color(0xFF654321))
        val scheme = resolveColorScheme(
            palette = "Forest",
            darkTheme = false,
            amoled = false,
            colorStyle = ColorStyle.TONAL_SPOT,
            useDynamic = true,
            dynamicScheme = dynamic,
        )
        assertEquals(Color(0xFF123456), scheme.primary)
        assertNotEquals(ForestSeed, scheme.primary)
    }

    @Test
    fun dynamicGateOn_withoutScheme_fallsBackToStaticPalette() {
        val scheme = resolveColorScheme(
            palette = "Forest",
            darkTheme = false,
            amoled = false,
            colorStyle = ColorStyle.TONAL_SPOT,
            useDynamic = true,
            dynamicScheme = null,
        )
        assertEquals(ForestSeed, scheme.primary)
    }

    // --- applyColorStyle + AMOLED ------------------------------------------

    @Test
    fun colorStyle_isAppliedToSelectedScheme() {
        val tonalSpot = resolveColorScheme(
            palette = "Tide", darkTheme = false, amoled = false,
            colorStyle = ColorStyle.TONAL_SPOT, useDynamic = false, dynamicScheme = null,
        )
        val vibrant = resolveColorScheme(
            palette = "Tide", darkTheme = false, amoled = false,
            colorStyle = ColorStyle.VIBRANT, useDynamic = false, dynamicScheme = null,
        )
        assertNotEquals(tonalSpot.primaryContainer, vibrant.primaryContainer)
    }

    @Test
    fun amoled_appliedInDarkTheme() {
        val scheme = resolveColorScheme(
            palette = "Tide", darkTheme = true, amoled = true,
            colorStyle = ColorStyle.TONAL_SPOT, useDynamic = false, dynamicScheme = null,
        )
        assertEquals(SurfaceDarkAmoled, scheme.surface)
        assertEquals(SurfaceDarkAmoled, scheme.background)
        assertEquals(SurfaceDarkAmoled, scheme.surfaceContainerLowest)
        assertNotEquals(SurfaceDarkAmoled, scheme.surfaceContainerLow)
        assertNotEquals(SurfaceDarkAmoled, scheme.surfaceContainer)
        assertNotEquals(SurfaceDarkAmoled, scheme.surfaceContainerHigh)
    }

    @Test
    fun amoled_leavesBackgroundUntouchedInLightTheme() {
        val scheme = resolveColorScheme(
            palette = "Tide", darkTheme = false, amoled = true,
            colorStyle = ColorStyle.TONAL_SPOT, useDynamic = false, dynamicScheme = null,
        )
        assertNotEquals(SurfaceDarkAmoled, scheme.background)
    }

    @Test
    fun amoled_notAppliedInLightTheme() {
        val scheme = resolveColorScheme(
            palette = "Tide", darkTheme = false, amoled = true,
            colorStyle = ColorStyle.TONAL_SPOT, useDynamic = false, dynamicScheme = null,
        )
        assertEquals(tideScheme(darkTheme = false, amoled = false).surface, scheme.surface)
    }

    // --- colorStyle string parsing -----------------------------------------

    @Test
    fun colorStyle_parsedFromRepositoryStrings() {
        assertEquals(ColorStyle.TONAL_SPOT, colorStyleOrDefault("TONAL_SPOT"))
        assertEquals(ColorStyle.EXPRESSIVE, colorStyleOrDefault("Expressive"))
        assertEquals(ColorStyle.VIBRANT, colorStyleOrDefault("VIBRANT"))
        assertEquals(ColorStyle.MUTED, colorStyleOrDefault("Muted"))
    }

    @Test
    fun colorStyle_unknownString_fallsBackToExpressive() {
        assertEquals(ColorStyle.EXPRESSIVE, colorStyleOrDefault("Nonsense"))
        assertEquals(ColorStyle.EXPRESSIVE, colorStyleOrDefault(""))
    }
}
