package dev.robin.privacify.data.apps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallVerdictTest {

	private fun stamp(
		code: Long = 20,
		name: String? = "2.0",
		updated: Long = 1_000,
	) = PackageStamp(versionCode = code, versionName = name, lastUpdateTime = updated)

	@Test
	fun `a fresh install lands`() {
		assertTrue(installLanded(before = null, after = stamp(), expectedVersionCode = 20))
	}

	@Test
	fun `a reinstall with the same version code lands`() {
		assertTrue(
			installLanded(
				before = stamp(updated = 1_000),
				after = stamp(updated = 2_000),
				expectedVersionCode = 20,
			),
		)
	}

	@Test
	fun `an untouched package did not land even though the version matches`() {
		assertFalse(
			installLanded(
				before = stamp(updated = 1_000),
				after = stamp(updated = 1_000),
				expectedVersionCode = 20,
			),
		)
	}

	@Test
	fun `a different version code did not land`() {
		assertFalse(
			installLanded(
				before = stamp(code = 10, updated = 1_000),
				after = stamp(code = 10, updated = 1_000),
				expectedVersionCode = 20,
			),
		)
	}

	@Test
	fun `an uninstalled package did not land`() {
		assertFalse(installLanded(before = stamp(), after = null, expectedVersionCode = 20))
	}
}
