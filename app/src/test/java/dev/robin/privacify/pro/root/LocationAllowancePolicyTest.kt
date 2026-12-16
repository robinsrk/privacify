package dev.robin.privacify.pro.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for the location Auto Guard allowance.
 *
 * Location is blocked by turning the master switch off, so a blocked device
 * cannot report which app requested it. The switch coming back on is therefore
 * the request signal, and an allowance that is still in use must never expire.
 */
class LocationAllowancePolicyTest {

    @Test
    fun `location switched on while the kill switch is armed counts as a request`() {
        assertTrue(
            LocationAllowancePolicy.treatsExternalEnableAsRequest(
                killIntent = true,
                allowanceActive = false,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `no request is inferred without a kill intent`() {
        assertFalse(
            LocationAllowancePolicy.treatsExternalEnableAsRequest(
                killIntent = false,
                allowanceActive = false,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `no second request is inferred while an allowance is active`() {
        assertFalse(
            LocationAllowancePolicy.treatsExternalEnableAsRequest(
                killIntent = true,
                allowanceActive = true,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `a still blocked location is not a request`() {
        assertFalse(
            LocationAllowancePolicy.treatsExternalEnableAsRequest(
                killIntent = true,
                allowanceActive = false,
                hardwareBlocked = true,
            ),
        )
    }

    @Test
    fun `an observed location request opens an allowance`() {
        assertTrue(
            LocationAllowancePolicy.shouldGrant(
                killIntent = true,
                allowanceActive = false,
                inUse = true,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldGrant(
                killIntent = true,
                allowanceActive = false,
                inUse = false,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldGrant(
                killIntent = false,
                allowanceActive = false,
                inUse = true,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldGrant(
                killIntent = true,
                allowanceActive = true,
                inUse = true,
            ),
        )
    }

    @Test
    fun `an in-use location is never expired even past the hard cap`() {
        assertEquals(
            LocationAllowancePolicy.Expiry.NONE,
            LocationAllowancePolicy.expiry(
                readableNow = true,
                inUseNow = true,
                idleMs = 10 * 60_000,
                allowanceMs = 10 * 60_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an idle location is restored after the debounce`() {
        assertEquals(
            LocationAllowancePolicy.Expiry.IDLE,
            LocationAllowancePolicy.expiry(
                readableNow = true,
                inUseNow = false,
                idleMs = 5_001,
                allowanceMs = 10_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an idle location past the hard cap is restored`() {
        assertEquals(
            LocationAllowancePolicy.Expiry.HARD_CAP,
            LocationAllowancePolicy.expiry(
                readableNow = true,
                inUseNow = false,
                idleMs = 0,
                allowanceMs = 61_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an allowance below both limits is kept`() {
        assertEquals(
            LocationAllowancePolicy.Expiry.NONE,
            LocationAllowancePolicy.expiry(
                readableNow = true,
                inUseNow = false,
                idleMs = 1_000,
                allowanceMs = 20_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `a stale poll gap does not cut off an in-use location`() {
        // The 10s poll and the 5s debounce used to expire the allowance between
        // two polls: idle was already 5s while the app was still requesting.
        assertEquals(
            LocationAllowancePolicy.Expiry.NONE,
            LocationAllowancePolicy.expiry(
                readableNow = true,
                inUseNow = true,
                idleMs = 5_093,
                allowanceMs = 12_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an unreadable location dump never expires the allowance`() {
        // A shell that is still starting after a restart returns no output at
        // all, and "cannot read" used to be treated as "not in use" — which cut
        // a live navigation session a few seconds after the service came back.
        assertEquals(
            LocationAllowancePolicy.Expiry.NONE,
            LocationAllowancePolicy.expiry(
                readableNow = false,
                inUseNow = false,
                idleMs = 30_000,
                allowanceMs = 40_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `an unreadable dump past the hard cap still restores`() {
        assertEquals(
            LocationAllowancePolicy.Expiry.HARD_CAP,
            LocationAllowancePolicy.expiry(
                readableNow = false,
                inUseNow = false,
                idleMs = 0,
                allowanceMs = 61_000,
                debounceMs = 5_000,
                hardCapMs = 60_000,
            ),
        )
    }

    @Test
    fun `a persisted allowance survives a restart while the switch is open`() {
        // A blocked master switch cannot report the requesting app, so a restart
        // must not re-block a live navigation session: keep the allowance.
        assertTrue(
            LocationAllowancePolicy.shouldRestoreAfterRestart(
                storedAllowance = true,
                killIntent = true,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `a restart does not restore an allowance the user never used`() {
        assertFalse(
            LocationAllowancePolicy.shouldRestoreAfterRestart(
                storedAllowance = false,
                killIntent = true,
                hardwareBlocked = false,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldRestoreAfterRestart(
                storedAllowance = true,
                killIntent = false,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `a location already blocked during the restart is not re-opened`() {
        assertFalse(
            LocationAllowancePolicy.shouldRestoreAfterRestart(
                storedAllowance = true,
                killIntent = true,
                hardwareBlocked = true,
            ),
        )
    }

    @Test
    fun `unlocking into the app that was using location resumes the allowance`() {
        // Screen off drops every allowance. With location blocked the app cannot
        // request it again, so unlock has to re-open the allowance for the app
        // that was using location when the screen went off.
        assertTrue(
            LocationAllowancePolicy.shouldResumeAfterUnlock(
                resumePackage = "com.google.android.apps.maps",
                focusedPackage = "com.google.android.apps.maps",
                killIntent = true,
                allowanceActive = false,
                hardwareBlocked = true,
            ),
        )
    }

    @Test
    fun `unlocking into a different app does not resume location`() {
        assertFalse(
            LocationAllowancePolicy.shouldResumeAfterUnlock(
                resumePackage = "com.google.android.apps.maps",
                focusedPackage = "com.android.launcher",
                killIntent = true,
                allowanceActive = false,
                hardwareBlocked = true,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldResumeAfterUnlock(
                resumePackage = null,
                focusedPackage = "com.google.android.apps.maps",
                killIntent = true,
                allowanceActive = false,
                hardwareBlocked = true,
            ),
        )
    }

    @Test
    fun `no unlock resume without a kill intent or while already allowed`() {
        assertFalse(
            LocationAllowancePolicy.shouldResumeAfterUnlock(
                resumePackage = "com.google.android.apps.maps",
                focusedPackage = "com.google.android.apps.maps",
                killIntent = false,
                allowanceActive = false,
                hardwareBlocked = true,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.shouldResumeAfterUnlock(
                resumePackage = "com.google.android.apps.maps",
                focusedPackage = "com.google.android.apps.maps",
                killIntent = true,
                allowanceActive = true,
                hardwareBlocked = false,
            ),
        )
    }

    @Test
    fun `a location resume candidate is only honoured inside its window`() {
        assertTrue(
            LocationAllowancePolicy.isResumeCandidateValid(
                resumePackage = "com.google.android.apps.maps",
                untilMs = 1_000,
                nowMs = 999,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.isResumeCandidateValid(
                resumePackage = "com.google.android.apps.maps",
                untilMs = 1_000,
                nowMs = 1_001,
            ),
        )
        assertFalse(
            LocationAllowancePolicy.isResumeCandidateValid(
                resumePackage = null,
                untilMs = 1_000,
                nowMs = 999,
            ),
        )
    }
}
