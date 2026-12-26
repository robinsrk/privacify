package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppControlCommandsTest {
    @Test fun uninstallUsesUserZero() {
        assertEquals("pm uninstall --user 0 'com.example.app'", AppControlCommands.uninstall("com.example.app"))
    }

    @Test fun freezeAndUnfreeze() {
        assertEquals("pm disable-user --user 0 'com.example.app'", AppControlCommands.freeze("com.example.app"))
        assertEquals("pm enable --user 0 'com.example.app'", AppControlCommands.unfreeze("com.example.app"))
    }

    @Test fun clearCacheUsesCacheOnlyFromApi30() {
        assertEquals("pm clear --cache-only 'com.example.app'", AppControlCommands.clearCache("com.example.app", 30))
        assertEquals("rm -rf '/data/user/0/com.example.app/cache'/*", AppControlCommands.clearCache("com.example.app", 29))
    }

    @Test fun installQuotesThePath() {
        assertEquals(
            "pm install -r '/tmp/x app.apk'",
            AppControlCommands.install("/tmp/x app.apk"),
        )
        assertEquals(
            "pm install-multiple -r '/tmp/a.apk' '/tmp/b c.apk'",
            AppControlCommands.installMultiple(listOf("/tmp/a.apk", "/tmp/b c.apk")),
        )
    }

    @Test fun shellQuoteNeutralisesCommandSubstitution() {
        assertEquals(
            "'com.example'\\''; touch /sdcard/pwned; echo '\\'''",
            AppControlCommands.shellQuote("com.example'; touch /sdcard/pwned; echo '"),
        )
        assertEquals(
            "'com.\$(id).apk'",
            AppControlCommands.shellQuote("com.\$(id).apk"),
        )
    }

    @Test fun everyDynamicArgumentIsQuoted() {
        val hostilePackage = "com.example; touch /sdcard/pwned #"
        val hostilePermission = "android.permission.CAMERA'; id; echo '"
        val hostilePath = "/tmp/evil'\"\$(id).apk"

        listOf(
            AppControlCommands.uninstall(hostilePackage),
            AppControlCommands.freeze(hostilePackage),
            AppControlCommands.unfreeze(hostilePackage),
            AppControlCommands.clearCache(hostilePackage, 30),
            AppControlCommands.clearCache(hostilePackage, 29),
            AppControlCommands.clearData(hostilePackage),
            AppControlCommands.forceStop(hostilePackage),
            AppControlCommands.sensorAccess(hostilePackage, true),
            AppControlCommands.sensorAccessState(hostilePackage),
            AppControlCommands.revoke(hostilePackage, hostilePermission),
            AppControlCommands.revoke("com.example.app", hostilePermission),
            AppControlCommands.install(hostilePath),
            AppControlCommands.installMultiple(listOf(hostilePath)),
        ).forEach { command ->
            assertTrue("unquoted command: $command", command.contains("'"))
        }

        val revoke = AppControlCommands.revoke(hostilePackage, hostilePermission)
        assertTrue(revoke.endsWith(" 'android.permission.CAMERA'\\''; id; echo '\\'''"))
        val install = AppControlCommands.install(hostilePath)
        assertTrue(install.endsWith(" '/tmp/evil'\\''\"\$(id).apk'"))
        assertEquals(
            "appops get 'com.example.app' CAMERA",
            AppControlCommands.sensorAccessState("com.example.app"),
        )
    }

    @Test fun sensorAccessTogglesEverySensitiveOp() {
        val blocked = AppControlCommands.sensorAccess("com.example.app", true)
        listOf("CAMERA", "RECORD_AUDIO", "COARSE_LOCATION", "FINE_LOCATION", "BODY_SENSORS").forEach {
            assertTrue(blocked.contains("appops set 'com.example.app' $it ignore"))
        }
        val allowed = AppControlCommands.sensorAccess("com.example.app", false)
        assertTrue(allowed.contains("appops set 'com.example.app' CAMERA allow"))
    }

    @Test fun parsePmOutcomes() {
        assertEquals(PmOutcome.Success, parsePmOutcome("Success\n"))
        assertEquals(PmOutcome.Failure("INSTALL_FAILED_VERSION_DOWNGRADE"), parsePmOutcome("Failure [INSTALL_FAILED_VERSION_DOWNGRADE]"))
        assertEquals(PmOutcome.Failure("package not found"), parsePmOutcome("Failure package not found"))
        assertEquals(PmOutcome.Unknown, parsePmOutcome(""))
        assertEquals(PmOutcome.Unknown, parsePmOutcome("something else"))
    }

    @Test fun parseAppOpsModes() {
        assertEquals(AppOpsMode.IGNORE, parseAppOpsMode("CAMERA: ignore; time=+1s ago"))
        assertEquals(AppOpsMode.ALLOW, parseAppOpsMode("CAMERA: allow; time=+1s ago"))
        assertEquals(AppOpsMode.DEFAULT, parseAppOpsMode("CAMERA: default; time=+1s ago"))
        assertEquals(AppOpsMode.UNKNOWN, parseAppOpsMode(""))
    }
}
