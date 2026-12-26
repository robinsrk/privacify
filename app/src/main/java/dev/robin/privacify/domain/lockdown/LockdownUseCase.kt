package dev.robin.privacify.domain.lockdown

import kotlinx.coroutines.flow.StateFlow

interface LockdownUseCase {
	/** Applies lockdown and returns true once the sensor block is verified. */
	suspend fun enableLockdown(): Boolean

	/** Lifts lockdown and returns true once the sensors are verified unblocked. */
	suspend fun disableLockdown(): Boolean

	/** Verified lockdown state shared by every screen, widget and tile. */
	val isActive: StateFlow<Boolean>
}
