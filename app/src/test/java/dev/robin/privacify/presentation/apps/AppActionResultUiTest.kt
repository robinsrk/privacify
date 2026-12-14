package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppActionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppActionResultUiTest {
    @Test fun successRefreshesAndToasts() {
        val ui = uiForActionResult(AppActionResult.Success("App frozen"))
        assertEquals("App frozen", ui.toast)
        assertTrue(ui.refresh)
        assertFalse(ui.closeSheet)
    }

    @Test fun requestedDoesNotOptimisticallyRefresh() {
        val ui = uiForActionResult(AppActionResult.Requested("Uninstall requested"))
        assertEquals("Uninstall requested", ui.toast)
        assertFalse(ui.refresh)
        assertTrue(ui.closeSheet)
    }

    @Test fun needsPrivilegeKeepsTheActionPending() {
        val ui = uiForActionResult(AppActionResult.NeedsPrivilege("Freezing needs root"))
        assertEquals(null, ui.toast)
        assertEquals("Freezing needs root", ui.pendingReason)
    }

    @Test fun failuresAndUnsupportedOnlyToast() {
        assertEquals("Blocked", uiForActionResult(AppActionResult.Unsupported("Blocked")).toast)
        assertEquals("No response", uiForActionResult(AppActionResult.Failure("No response")).toast)
    }
}
