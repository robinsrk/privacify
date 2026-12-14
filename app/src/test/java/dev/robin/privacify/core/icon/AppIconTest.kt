package dev.robin.privacify.core.icon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconTest {

    @Test
    fun `every declared icon resolves from its id`() {
        AppIcon.entries.forEach { icon ->
            assertEquals(icon, AppIcon.fromId(icon.id))
        }
    }

    @Test
    fun `unknown and missing ids fall back to the incognito icon`() {
        assertEquals(AppIcon.INCOGNITO, AppIcon.fromId(null))
        assertEquals(AppIcon.INCOGNITO, AppIcon.fromId(""))
        assertEquals(AppIcon.INCOGNITO, AppIcon.fromId("not-an-icon"))
        assertEquals(AppIcon.INCOGNITO, AppIcon.defaultIcon)
    }

    @Test
    fun `the default icon is the only one available without pro`() {
        assertTrue(AppIcon.entries.filterNot { it.proOnly }.single() == AppIcon.defaultIcon)
        assertTrue(AppIcon.entries.filter { it.proOnly }.isNotEmpty())
    }

    @Test
    fun `ids are unique and alias suffixes never collide`() {
        assertEquals(AppIcon.entries.size, AppIcon.entries.map { it.id }.toSet().size)
        assertEquals(AppIcon.entries.size, AppIcon.entries.map { it.aliasSuffix }.toSet().size)
        AppIcon.entries.forEach { icon ->
            assertNotEquals("", icon.label.trim())
            assertTrue(icon.aliasSuffix.startsWith("."))
        }
    }

    @Test
    fun `only the default icon is enabled out of the box`() {
        assertTrue(AppIcon.entries.filter { it.enabledByDefault } == listOf(AppIcon.INCOGNITO))
    }
}
