package dev.robin.privacify.data.apps

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallProgressStoreTest {

	@After
	fun cleanUp() {
		InstallProgressStore.clearFinished()
		InstallProgressStore.clear("request-a")
		InstallProgressStore.clear("request-b")
	}

	@Test
	fun `state is published per request`() {
		InstallProgressStore.put("request-a", InstallState.Running(InstallStage.EXTRACTING))
		InstallProgressStore.put("request-b", InstallState.Running(InstallStage.INSTALLING))

		assertEquals(
			InstallState.Running(InstallStage.EXTRACTING),
			InstallProgressStore.stateOf("request-a"),
		)
		assertEquals(
			InstallState.Running(InstallStage.INSTALLING),
			InstallProgressStore.stateOf("request-b"),
		)
	}

	@Test
	fun `finished requests are dropped but running ones are kept`() {
		InstallProgressStore.put("request-a", InstallState.Running(InstallStage.INSTALLING))
		InstallProgressStore.put("request-b", InstallState.Installed("com.example", "Example", "1.0"))

		InstallProgressStore.clearFinished()

		assertTrue(InstallProgressStore.stateOf("request-a") is InstallState.Running)
		assertNull(InstallProgressStore.stateOf("request-b"))
	}

	@Test
	fun `a failure keeps its reason`() {
		InstallProgressStore.put("request-a", InstallState.Failed("INSTALL_FAILED_VERSION_DOWNGRADE"))
		val state = InstallProgressStore.stateOf("request-a")
		assertTrue(state is InstallState.Failed)
		assertEquals("INSTALL_FAILED_VERSION_DOWNGRADE", (state as InstallState.Failed).reason)
	}
}
