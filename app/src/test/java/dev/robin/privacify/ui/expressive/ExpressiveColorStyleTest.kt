package dev.robin.privacify.ui.expressive

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveColorStyleTest {

    private val lightScheme = lightColorScheme()
    private val darkScheme = darkColorScheme()

    @Test
    fun tonalSpot_leavesPrimaryContainerUnchanged() {
        assertSame(
            lightScheme,
            lightScheme.applyColorStyle(ColorStyle.TONAL_SPOT, darkTheme = false)
        )
        assertEquals(
            lightScheme.primaryContainer,
            lightScheme.applyColorStyle(ColorStyle.TONAL_SPOT, darkTheme = false).primaryContainer
        )
    }

    @Test
    fun expressive_changesPrimaryContainer() {
        assertNotEquals(
            lightScheme.primaryContainer,
            lightScheme.applyColorStyle(ColorStyle.EXPRESSIVE, darkTheme = false).primaryContainer
        )
    }

    @Test
    fun vibrant_changesPrimaryContainer() {
        assertNotEquals(
            lightScheme.primaryContainer,
            lightScheme.applyColorStyle(ColorStyle.VIBRANT, darkTheme = false).primaryContainer
        )
    }

    @Test
    fun muted_changesPrimaryContainer() {
        assertNotEquals(
            lightScheme.primaryContainer,
            lightScheme.applyColorStyle(ColorStyle.MUTED, darkTheme = false).primaryContainer
        )
    }

    @Test
    fun styledContainers_changeInDarkThemeToo() {
        listOf(ColorStyle.EXPRESSIVE, ColorStyle.VIBRANT, ColorStyle.MUTED).forEach { style ->
            assertNotEquals(
                darkScheme.primaryContainer,
                darkScheme.applyColorStyle(style, darkTheme = true).primaryContainer
            )
        }
    }

    @Test
    fun styles_changeAllContainerFamilies() {
        listOf(ColorStyle.EXPRESSIVE, ColorStyle.VIBRANT, ColorStyle.MUTED).forEach { style ->
            val styled = lightScheme.applyColorStyle(style, darkTheme = false)
            assertNotEquals(lightScheme.primaryContainer, styled.primaryContainer)
            assertNotEquals(lightScheme.secondaryContainer, styled.secondaryContainer)
            assertNotEquals(lightScheme.tertiaryContainer, styled.tertiaryContainer)
        }
    }

    @Test
    fun useDynamicColor_requiresApi31() {
        assertFalse(useDynamicColor(monet = true, apiLevel = 30))
        assertTrue(useDynamicColor(monet = true, apiLevel = 31))
        assertFalse(useDynamicColor(monet = false, apiLevel = 34))
    }
}
