package dev.robin.privacify.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppControlPolicyTest {
    @Test fun unprivilegedUninstallUsesTheSystemDialog() {
        val caps = AppCapabilities.resolve("auto", false, false, 34)
        assertEquals(UninstallMode.DIALOG, AppControlPolicy.uninstallMode(caps))
    }

    @Test fun privilegedUninstallUsesShell() {
        val caps = AppCapabilities.resolve("root", true, false, 34)
        assertEquals(UninstallMode.SHELL, AppControlPolicy.uninstallMode(caps))
    }

    @Test fun silentInstallRequiresABackend() {
        assertFalse(AppControlPolicy.isSilentInstallAvailable(AppCapabilities.resolve("auto", false, false, 34)))
        assertTrue(AppControlPolicy.isSilentInstallAvailable(AppCapabilities.resolve("shizuku", null, true, 34)))
    }
}
