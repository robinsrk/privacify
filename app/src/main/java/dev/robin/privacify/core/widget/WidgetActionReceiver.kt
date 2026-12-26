package dev.robin.privacify.core.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dev.robin.privacify.core.security.PrivacyControllersProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles the home-screen widget taps.
 *
 * Kept separate from the widget providers because those must stay exported for
 * the launcher's `APPWIDGET_UPDATE` broadcasts, while widget actions must only
 * be triggerable by PendingIntents this app created. This receiver is
 * `exported="false"`, so no other app can broadcast a kill-switch toggle to it.
 */
class WidgetActionReceiver : BroadcastReceiver() {

	override fun onReceive(context: Context, intent: Intent) {
		val action = intent.action ?: return
		if (action !in HANDLED_ACTIONS) return
		val pendingResult = goAsync()
		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			try {
				when (action) {
					ACTION_TOGGLE_LOCKDOWN -> toggleLockdown()
					ACTION_TOGGLE_MIC -> toggleMic()
					ACTION_TOGGLE_CAMERA -> toggleCamera()
					ACTION_TOGGLE_LOCATION -> toggleLocation()
				}
			} catch (e: Exception) {
				Log.e(TAG, "Widget action $action failed", e)
			} finally {
				LockdownWidgetProvider.updateAllWidgets(context)
				PrivacyControlsWidgetProvider.updateAllWidgets(context)
				pendingResult.finish()
			}
		}
	}

	private suspend fun toggleLockdown() {
		val useCase = PrivacyControllersProvider.lockdownUseCase
		if (useCase.isActive.value) useCase.disableLockdown() else useCase.enableLockdown()
	}

	private suspend fun toggleMic() {
		val controller = PrivacyControllersProvider.rootPrivacyController
		controller.setMicDisabled(!controller.micDisabled.value)
	}

	private suspend fun toggleCamera() {
		val controller = PrivacyControllersProvider.rootPrivacyController
		controller.setCameraDisabled(!controller.cameraDisabled.value)
	}

	private suspend fun toggleLocation() {
		val controller = PrivacyControllersProvider.rootPrivacyController
		controller.setLocationDisabled(!controller.locationDisabled.value)
	}

	companion object {
		private const val TAG = "WidgetActionReceiver"
		const val ACTION_TOGGLE_LOCKDOWN = "dev.robin.privacify.action.TOGGLE_LOCKDOWN"
		const val ACTION_TOGGLE_MIC = "dev.robin.privacify.action.TOGGLE_MIC"
		const val ACTION_TOGGLE_CAMERA = "dev.robin.privacify.action.TOGGLE_CAMERA"
		const val ACTION_TOGGLE_LOCATION = "dev.robin.privacify.action.TOGGLE_LOCATION"

		val HANDLED_ACTIONS = setOf(
			ACTION_TOGGLE_LOCKDOWN,
			ACTION_TOGGLE_MIC,
			ACTION_TOGGLE_CAMERA,
			ACTION_TOGGLE_LOCATION,
		)
	}
}
