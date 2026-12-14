package dev.robin.privacify.domain.apps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppProtectionTest {
    private val context = ProtectionContext(
        selfPackage = "dev.robin.privacify",
        launcherPackage = "com.example.launcher",
    )

    @Test fun selfIsBlockedForMutatingActions() {
        AppAction.entries.filter { it != AppAction.EXPORT && it != AppAction.OPEN_INFO }.forEach {
            assertTrue(isActionBlocked("dev.robin.privacify", it, context))
        }
    }

    @Test fun selfAllowsExportAndAppInfo() {
        assertFalse(isActionBlocked("dev.robin.privacify", AppAction.EXPORT, context))
        assertFalse(isActionBlocked("dev.robin.privacify", AppAction.OPEN_INFO, context))
    }

    @Test fun launcherAndCriticalPackagesAreBlocked() {
        assertTrue(isActionBlocked("com.example.launcher", AppAction.UNINSTALL, context))
        assertTrue(isActionBlocked("com.android.systemui", AppAction.FORCE_STOP, context))
        assertTrue(isActionBlocked("android", AppAction.CLEAR_DATA, context))
        assertTrue(isActionBlocked("com.example.launcher", AppAction.SENSOR, context))
        assertTrue(isActionBlocked("com.android.settings", AppAction.REVOKE, context))
        assertTrue(isActionBlocked("com.example.launcher", AppAction.INSTALL, context))
    }

    @Test fun ordinaryAppIsAllowed() {
        assertFalse(isActionBlocked("com.example.app", AppAction.CLEAR_CACHE, context))
        assertFalse(isActionBlocked("com.example.app", AppAction.SENSOR, context))
        assertFalse(isActionBlocked("com.example.app", AppAction.REVOKE, context))
        assertFalse(isActionBlocked("com.example.app", AppAction.INSTALL, context))
    }
}
