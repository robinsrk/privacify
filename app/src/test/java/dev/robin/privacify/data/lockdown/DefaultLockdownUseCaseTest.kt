package dev.robin.privacify.data.lockdown

import dev.robin.privacify.domain.root.RootPrivacyController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultLockdownUseCaseTest {

	private class FakeStore(initialActive: Boolean = false) : LockdownStore {
		var storedActive = initialActive
		val dndCalls = mutableListOf<Boolean>()
		override fun isActive(): Boolean = storedActive
		override fun setActive(active: Boolean) { storedActive = active }
		override fun setDndEnabled(enable: Boolean) { dndCalls += enable }
	}

	private class FakeRootController(
		private val applyHardware: Boolean = true,
	) : RootPrivacyController {
		private val micIntent = MutableStateFlow(false)
		private val cameraIntent = MutableStateFlow(false)
		private val locationIntent = MutableStateFlow(false)
		private val micBlocked = MutableStateFlow(false)
		private val cameraBlocked = MutableStateFlow(false)
		private val locationBlocked = MutableStateFlow(false)
		private val readyFlow = MutableStateFlow(true)

		override val micDisabled: StateFlow<Boolean> = micIntent
		override val cameraDisabled: StateFlow<Boolean> = cameraIntent
		override val locationDisabled: StateFlow<Boolean> = locationIntent
		override val micBlockedNow: StateFlow<Boolean> = micBlocked
		override val cameraBlockedNow: StateFlow<Boolean> = cameraBlocked
		override val locationBlockedNow: StateFlow<Boolean> = locationBlocked
		override val ready: StateFlow<Boolean> = readyFlow

		override suspend fun setMicDisabled(disabled: Boolean) {
			micIntent.value = disabled
			if (applyHardware) micBlocked.value = disabled
		}

		override suspend fun setCameraDisabled(disabled: Boolean) {
			cameraIntent.value = disabled
			if (applyHardware) cameraBlocked.value = disabled
		}

		override suspend fun setLocationDisabled(disabled: Boolean) {
			locationIntent.value = disabled
			if (applyHardware) locationBlocked.value = disabled
		}

		override suspend fun setMicHardwareBlocked(blocked: Boolean, releaseWhileLocked: Boolean) {
			micBlocked.value = blocked
		}

		override suspend fun setCameraHardwareBlocked(blocked: Boolean) {
			cameraBlocked.value = blocked
		}

		override suspend fun setLocationHardwareBlocked(blocked: Boolean) {
			locationBlocked.value = blocked
		}

		override suspend fun refreshActualState() = Unit
	}

	@Test
	fun `enable lockdown publishes active only after all sensors are verified blocked`() = runBlocking {
		val store = FakeStore()
		val controller = FakeRootController()
		val useCase = DefaultLockdownUseCase(controller, store)

		assertTrue(useCase.enableLockdown())

		assertTrue(useCase.isActive.value)
		assertTrue(store.storedActive)
		assertTrue(controller.micDisabled.value && controller.cameraDisabled.value && controller.locationDisabled.value)
		assertEquals(listOf(true), store.dndCalls)
	}

	@Test
	fun `failed activation stays inactive and rolls back kill-switch intents`() = runBlocking {
		val store = FakeStore()
		val controller = FakeRootController(applyHardware = false)
		val useCase = DefaultLockdownUseCase(controller, store)

		assertFalse(useCase.enableLockdown())

		assertFalse(useCase.isActive.value)
		assertFalse(store.storedActive)
		assertFalse(controller.micDisabled.value)
		assertFalse(controller.cameraDisabled.value)
		assertFalse(controller.locationDisabled.value)
		assertEquals(listOf(true, false), store.dndCalls)
	}

	@Test
	fun `disable lockdown publishes inactive only after all sensors are verified unblocked`() = runBlocking {
		val store = FakeStore()
		val controller = FakeRootController()
		val useCase = DefaultLockdownUseCase(controller, store)
		assertTrue(useCase.enableLockdown())
		assertTrue(useCase.isActive.value)

		assertTrue(useCase.disableLockdown())

		assertFalse(useCase.isActive.value)
		assertFalse(store.storedActive)
		assertFalse(controller.micBlockedNow.value || controller.cameraBlockedNow.value || controller.locationBlockedNow.value)
	}
}
