package dev.robin.privacify.domain.root

import kotlinx.coroutines.flow.StateFlow

interface RootPrivacyController {
	/**
	 * User intent ("kill switch is on"), not the momentary hardware state.
	 * Auto Guard temporarily allows a sensor without changing these values, so
	 * the intent survives process death and service restarts.
	 */
	val micDisabled: StateFlow<Boolean>
	val cameraDisabled: StateFlow<Boolean>
	val locationDisabled: StateFlow<Boolean>

	/** Last verified hardware state (best effort). */
	val micBlockedNow: StateFlow<Boolean>
	val cameraBlockedNow: StateFlow<Boolean>
	val locationBlockedNow: StateFlow<Boolean>

	/**
	 * True once the persisted kill-switch intent has been adopted and enforced
	 * after process start. Auto Guard waits for this before it grants temporary
	 * releases, so the startup enforcement cannot overwrite an allowance.
	 */
	val ready: StateFlow<Boolean>

	suspend fun setMicDisabled(disabled: Boolean)
	suspend fun setCameraDisabled(disabled: Boolean)
	suspend fun setLocationDisabled(disabled: Boolean)

	/**
	 * Changes the hardware state without touching the persisted user intent.
	 * Used by Auto Guard to temporarily allow a sensor while it is being used.
	 *
	 * [releaseWhileLocked] lets a *release* be attempted while the keyguard is
	 * secure, which the platform normally refuses outright. Auto Guard sets it
	 * only while a call is in progress, where the Pro Xposed bridge lifts that
	 * guard for the microphone; without the bridge the write is a verified
	 * no-op and the state is left alone.
	 */
	suspend fun setMicHardwareBlocked(blocked: Boolean, releaseWhileLocked: Boolean = false)
	suspend fun setCameraHardwareBlocked(blocked: Boolean)
	suspend fun setLocationHardwareBlocked(blocked: Boolean)

	suspend fun refreshActualState()
}
