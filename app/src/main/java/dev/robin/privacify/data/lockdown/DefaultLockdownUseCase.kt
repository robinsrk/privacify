package dev.robin.privacify.data.lockdown

import android.content.Context
import android.util.Log
import dev.robin.privacify.core.utils.AppContextProvider
import dev.robin.privacify.domain.lockdown.LockdownStatePolicy
import dev.robin.privacify.domain.lockdown.LockdownUseCase
import dev.robin.privacify.domain.root.RootPrivacyController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Persistence and DND plumbing for lockdown, kept injectable for tests. */
interface LockdownStore {
	fun isActive(): Boolean
	fun setActive(active: Boolean)
	fun setDndEnabled(enable: Boolean)
}

internal class AndroidLockdownStore(private val context: Context) : LockdownStore {
	private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

	override fun isActive(): Boolean = prefs.getBoolean(KEY_LOCKDOWN_ACTIVE, false)

	override fun setActive(active: Boolean) {
		prefs.edit().putBoolean(KEY_LOCKDOWN_ACTIVE, active).apply()
	}

	override fun setDndEnabled(enable: Boolean) {
		try {
			val notificationManager =
				context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
			if (notificationManager.isNotificationPolicyAccessGranted) {
				val filter = if (enable) {
					android.app.NotificationManager.INTERRUPTION_FILTER_NONE
				} else {
					android.app.NotificationManager.INTERRUPTION_FILTER_ALL
				}
				notificationManager.setInterruptionFilter(filter)
				Log.d(TAG, "DND set to: $filter")
			} else {
				Log.d(TAG, "Notification policy access not granted")
			}
		} catch (e: Exception) {
			Log.e(TAG, "Failed to set DND", e)
		}
	}

	private companion object {
		const val TAG = "LockdownUseCase"
		const val PREFS_NAME = "lockdown_prefs"
		const val KEY_LOCKDOWN_ACTIVE = "lockdown_active"
	}
}

class DefaultLockdownUseCase internal constructor(
	private val rootPrivacyController: RootPrivacyController,
	private val store: LockdownStore,
) : LockdownUseCase {

	constructor(rootPrivacyController: RootPrivacyController) : this(
		rootPrivacyController,
		AndroidLockdownStore(
			AppContextProvider.context ?: throw IllegalStateException("AppContextProvider not initialized")
		),
	)

	companion object {
		private const val TAG = "LockdownUseCase"
	}

	private val mutex = Mutex()

	// Only a verified state is published; the persisted flag is restored in init.
	private val _lockdownActiveFlow = MutableStateFlow(false)
	override val isActive: StateFlow<Boolean> = _lockdownActiveFlow.asStateFlow()

	init {
		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			if (store.isActive()) {
				Log.d(TAG, "Restoring lockdown state...")
				applyLockdownState(true)
			}
		}
	}

	override suspend fun enableLockdown(): Boolean = applyLockdownState(true)

	override suspend fun disableLockdown(): Boolean = applyLockdownState(false)

	fun isEnabled(): Boolean = _lockdownActiveFlow.value

	private suspend fun applyLockdownState(enabled: Boolean): Boolean = mutex.withLock {
		val previousIntents = LockdownIntents(
			mic = rootPrivacyController.micDisabled.value,
			camera = rootPrivacyController.cameraDisabled.value,
			location = rootPrivacyController.locationDisabled.value,
		)
		try {
			rootPrivacyController.setMicDisabled(enabled)
			rootPrivacyController.setCameraDisabled(enabled)
			rootPrivacyController.setLocationDisabled(enabled)
			store.setDndEnabled(enabled)
			// Re-read the hardware instead of trusting the commands: a locked
			// device or an unavailable shell accepts the call and changes nothing.
			rootPrivacyController.refreshActualState()
			val verified = LockdownStatePolicy.isVerified(
				desiredActive = enabled,
				micBlocked = rootPrivacyController.micBlockedNow.value,
				cameraBlocked = rootPrivacyController.cameraBlockedNow.value,
				locationBlocked = rootPrivacyController.locationBlockedNow.value,
			)
			if (verified) {
				store.setActive(enabled)
				_lockdownActiveFlow.value = enabled
				Log.d(TAG, "Lockdown verified: active=$enabled")
				true
			} else {
				Log.w(
					TAG,
					"Lockdown not verified for active=$enabled " +
						"(mic=${rootPrivacyController.micBlockedNow.value}, " +
						"camera=${rootPrivacyController.cameraBlockedNow.value}, " +
						"location=${rootPrivacyController.locationBlockedNow.value})",
				)
				// Do not leave the kill-switch intents changed when the requested
				// lockdown state could not be verified.
				rootPrivacyController.setMicDisabled(previousIntents.mic)
				rootPrivacyController.setCameraDisabled(previousIntents.camera)
				rootPrivacyController.setLocationDisabled(previousIntents.location)
				store.setDndEnabled(_lockdownActiveFlow.value)
				false
			}
		} catch (e: Exception) {
			Log.e(TAG, "Failed to apply lockdown state: $enabled", e)
			false
		}
	}

	private data class LockdownIntents(
		val mic: Boolean,
		val camera: Boolean,
		val location: Boolean,
	)
}
