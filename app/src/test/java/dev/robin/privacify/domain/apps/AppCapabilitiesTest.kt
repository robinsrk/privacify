package dev.robin.privacify.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCapabilitiesTest {
    @Test fun autoPrefersRootWhenReady() {
        val caps = AppCapabilities.resolve("auto", true, true, 34)
        assertEquals(ShellBackend.ROOT, caps.effectiveBackend)
    }

    @Test fun autoFallsBackToShizuku() {
        val caps = AppCapabilities.resolve("auto", false, true, 34)
        assertEquals(ShellBackend.SHIZUKU, caps.effectiveBackend)
    }

    @Test fun shizukuPreferenceIgnoresWorkingRoot() {
        val caps = AppCapabilities.resolve("shizuku", true, false, 34)
        assertEquals(ShellBackend.NONE, caps.effectiveBackend)
        assertTrue(caps.rootReady == true)
        assertFalse(caps.shizukuReady)
    }

    @Test fun rootPreferenceWaitsForProbe() {
        val caps = AppCapabilities.resolve("root", null, true, 34)
        assertEquals(ShellBackend.NONE, caps.effectiveBackend)
        assertEquals(null, caps.rootReady)
    }

    @Test fun clearCacheNeedsApi30ForShizukuButNotRoot() {
        assertFalse(AppCapabilities.resolve("shizuku", null, true, 29).canClearCache)
        assertTrue(AppCapabilities.resolve("shizuku", null, true, 30).canClearCache)
        assertTrue(AppCapabilities.resolve("root", true, false, 29).canClearCache)
    }

    @Test fun clearCacheIsUnavailableWithoutABackendAtAnyApiLevel() {
        assertFalse(AppCapabilities.resolve("auto", false, false, 29).canClearCache)
        assertFalse(AppCapabilities.resolve("auto", false, false, 30).canClearCache)
        assertFalse(AppCapabilities.resolve("auto", false, false, 34).canClearCache)
    }
}
