package dev.robin.privacify.data.apps

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageChangesTest {
    @Test fun installUninstallAndChangeRefreshTheList() {
        listOf(
            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REMOVED,
            Intent.ACTION_PACKAGE_REPLACED,
            Intent.ACTION_PACKAGE_CHANGED,
        ).forEach { assertTrue(packageEventRequiresRefresh(it)) }
    }

    @Test fun unrelatedActionsDoNotRefresh() {
        assertFalse(packageEventRequiresRefresh(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(packageEventRequiresRefresh(null))
    }
}
