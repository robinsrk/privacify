package dev.robin.privacify.presentation.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DashboardStatusTest {

	@Test
	fun `high score does not claim system integrity`() {
		val status = dashboardStatusForScore(100)
		assertFalse(status.contains("integrity", ignoreCase = true))
		assertFalse(status.contains("verified", ignoreCase = true))
		assertFalse(status.contains("unauthorized", ignoreCase = true))
		assertEquals("Low risk based on scanned app permissions.", status)
	}

	@Test
	fun `score bands keep their risk guidance`() {
		assertEquals("Moderate risk detected. Review high permission apps.", dashboardStatusForScore(75))
		assertEquals("High risk detected. Lockdown recommended.", dashboardStatusForScore(74))
	}
}
