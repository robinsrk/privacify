package dev.robin.privacify.domain.apps

import dev.robin.privacify.data.apps.BatchAction
import dev.robin.privacify.data.apps.BatchState
import dev.robin.privacify.data.apps.batchSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSelectionTest {
    private fun app(pkg: String, enabled: Boolean) = AppPrivacyInfo(
        packageName = pkg,
        appName = pkg,
        riskLevel = AppRiskLevel.Low,
        permissionsSummary = "",
        permissionIcons = emptyList(),
        enabled = enabled,
    )

    @Test fun mixedSelectionFreezesOnlyEnabledApps() {
        val plan = freezePlan(listOf(app("a", true), app("b", false)), setOf("a", "b"))!!
        assertTrue(plan.freeze)
        assertEquals(listOf("a"), plan.packages)
    }

    @Test fun allFrozenSelectionUnfreezesEverything() {
        val plan = freezePlan(listOf(app("a", false), app("b", false)), setOf("a", "b"))!!
        assertFalse(plan.freeze)
        assertEquals(setOf("a", "b"), plan.packages.toSet())
    }

    @Test fun emptyOrUnknownSelectionProducesNoPlan() {
        assertNull(freezePlan(listOf(app("a", true)), emptySet()))
        assertNull(freezePlan(listOf(app("a", true)), setOf("missing")))
    }

    @Test fun summaryReportsDoneAndFailedCounts() {
        val state = BatchState(running = false, action = BatchAction.FREEZE, total = 3, completed = 3, failures = listOf("b: no response"))
        assertEquals("2 done · 1 failed", batchSummary(state))
    }
}
