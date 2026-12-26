package dev.robin.privacify.domain.lockdown

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockdownStatePolicyTest {

	@Test
	fun `active requires all three sensors blocked`() {
		assertTrue(LockdownStatePolicy.isVerified(true, true, true, true))
		assertFalse(LockdownStatePolicy.isVerified(true, false, true, true))
		assertFalse(LockdownStatePolicy.isVerified(true, true, false, true))
		assertFalse(LockdownStatePolicy.isVerified(true, true, true, false))
	}

	@Test
	fun `inactive requires all three sensors unblocked`() {
		assertTrue(LockdownStatePolicy.isVerified(false, false, false, false))
		assertFalse(LockdownStatePolicy.isVerified(false, true, false, false))
		assertFalse(LockdownStatePolicy.isVerified(false, false, true, false))
		assertFalse(LockdownStatePolicy.isVerified(false, false, false, true))
	}
}
