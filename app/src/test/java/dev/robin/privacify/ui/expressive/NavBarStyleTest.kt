package dev.robin.privacify.ui.expressive

import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarStyleTest {

    @Test
    fun default_standard() {
        assertEquals(NavBarStyle.STANDARD, parseNavBarStyle(null))
        assertEquals(NavBarStyle.STANDARD, parseNavBarStyle(""))
        assertEquals(NavBarStyle.STANDARD, parseNavBarStyle("standard"))
    }

    @Test
    fun ios_isCaseInsensitiveAndTrimmed() {
        assertEquals(NavBarStyle.IOS, parseNavBarStyle("ios"))
        assertEquals(NavBarStyle.IOS, parseNavBarStyle("IOS"))
        assertEquals(NavBarStyle.IOS, parseNavBarStyle("  iOS  "))
    }

    @Test
    fun unknown_fallsBackToStandard() {
        assertEquals(NavBarStyle.STANDARD, parseNavBarStyle("material"))
        assertEquals(NavBarStyle.STANDARD, parseNavBarStyle("glass"))
    }

    @Test
    fun persistedValues_roundTrip() {
        NavBarStyle.entries.forEach { style ->
            assertEquals(style, parseNavBarStyle(style.prefValue))
        }
    }
}
