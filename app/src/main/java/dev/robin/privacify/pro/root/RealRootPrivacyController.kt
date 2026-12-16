package dev.robin.privacify.pro.root

import android.content.Context
import android.content.SharedPreferences
import dev.robin.privacify.core.utils.AppContextProvider
import dev.robin.privacify.domain.root.RootPrivacyController
import dev.robin.privacify.pro.utils.ShellUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Root/Shizuku implementation of the privacy kill switches.
 *
 * The `*Disabled` flows represent the user's intent (persisted across process
 * death). The `*BlockedNow` flows represent the last verified hardware state.
 * Auto Guard only changes the hardware state while a sensor is in use, so a
 * service crash can never make the app believe the user disabled the kill switch.
 */
class RealRootPrivacyController : RootPrivacyController {
    private val prefs: SharedPreferences =
        AppContextProvider.context.getSharedPreferences("privacify_prefs", Context.MODE_PRIVATE)

    private val mutableMicDisabled = MutableStateFlow(prefs.getBoolean(KEY_MIC_INTENT, false))
    private val mutableCameraDisabled = MutableStateFlow(prefs.getBoolean(KEY_CAMERA_INTENT, false))
    private val mutableLocationDisabled = MutableStateFlow(prefs.getBoolean(KEY_LOCATION_INTENT, false))

    private val mutableMicBlockedNow = MutableStateFlow(false)
    private val mutableCameraBlockedNow = MutableStateFlow(false)
    private val mutableLocationBlockedNow = MutableStateFlow(false)

    private val mutableReady = MutableStateFlow(false)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val micDisabled: StateFlow<Boolean> = mutableMicDisabled
    override val cameraDisabled: StateFlow<Boolean> = mutableCameraDisabled
    override val locationDisabled: StateFlow<Boolean> = mutableLocationDisabled

    override val micBlockedNow: StateFlow<Boolean> = mutableMicBlockedNow
    override val cameraBlockedNow: StateFlow<Boolean> = mutableCameraBlockedNow
    override val locationBlockedNow: StateFlow<Boolean> = mutableLocationBlockedNow

    override val ready: StateFlow<Boolean> = mutableReady

    @Volatile
    private var micStateKnown = false

    @Volatile
    private var cameraStateKnown = false

    @Volatile
    private var locationStateKnown = false

    private val appContext: Context = AppContextProvider.context

    init {
        scope.launch {
            try {
                // The shell may not be ready (or the device may be locked) when the
                // controller is first created. Retry adoption for a short while so an
                // upgrade from the old version cannot lose the user's kill switches.
                repeat(INIT_ATTEMPTS) { attempt ->
                    val ready = try {
                        syncState()
                    } catch (_: Exception) {
                        false
                    }
                    if (ready) return@launch
                    if (attempt < INIT_ATTEMPTS - 1) delay(INIT_RETRY_DELAY_MS)
                }
            } finally {
                // Auto Guard must not grant an allowance before the startup
                // enforcement has finished, or the enforcement would block the
                // sensor under the freshly opened allowance.
                mutableReady.value = true
            }
        }
    }

    /** Returns true when every persisted intent exists, so no retry is needed. */
    private suspend fun syncState(): Boolean {
        if (!ShellUtils.isBackendReady()) return false

        refreshActualState()
        adoptHardwareStateWhenNoIntentExists()
        enforcePersistedIntent()
        return prefs.contains(KEY_MIC_INTENT) &&
            prefs.contains(KEY_CAMERA_INTENT) &&
            prefs.contains(KEY_LOCATION_INTENT)
    }

    /** First run after an update: the existing hardware state is the user's intent. */
    private fun adoptHardwareStateWhenNoIntentExists() {
        val editor = prefs.edit()
        var changed = false
        if (micStateKnown && !prefs.contains(KEY_MIC_INTENT)) {
            editor.putBoolean(KEY_MIC_INTENT, mutableMicBlockedNow.value)
            mutableMicDisabled.value = mutableMicBlockedNow.value
            changed = true
        }
        if (cameraStateKnown && !prefs.contains(KEY_CAMERA_INTENT)) {
            editor.putBoolean(KEY_CAMERA_INTENT, mutableCameraBlockedNow.value)
            mutableCameraDisabled.value = mutableCameraBlockedNow.value
            changed = true
        }
        if (locationStateKnown && !prefs.contains(KEY_LOCATION_INTENT)) {
            editor.putBoolean(KEY_LOCATION_INTENT, mutableLocationBlockedNow.value)
            mutableLocationDisabled.value = mutableLocationBlockedNow.value
            changed = true
        }
        if (changed) editor.apply()
    }

    /**
     * Re-applies kill switches the user asked for. Never forces a sensor to be
     * unblocked on startup: the user may have changed the system setting while
     * the app was not running.
     */
    private suspend fun enforcePersistedIntent() {
        if (mutableMicDisabled.value && !mutableMicBlockedNow.value) {
            applyMicHardware(true)
        }
        if (mutableCameraDisabled.value && !mutableCameraBlockedNow.value) {
            applyCameraHardware(true)
        }
        // Location is the exception: once its master switch is off, Android
        // stops reporting the app that wants location, so blocking it here
        // would strand a navigation session after a service restart. A live
        // allowance marker tells Auto Guard to re-check and let the next poll
        // decide whether location is still used.
        val locationAllowanceActive = prefs.getBoolean(KEY_TEMP_LOCATION_ACTIVE, false)
        if (mutableLocationDisabled.value && !mutableLocationBlockedNow.value && !locationAllowanceActive) {
            applyLocationHardware(true)
        }
    }

    private fun readSensorPrivacyState(sensorId: Int): Boolean? {
        val out = ShellUtils.runCommandWithFallbackOutput("dumpsys sensor_privacy 2>/dev/null")
        return parseSensorPrivacyDumpsysState(out, sensorId)
    }

    /**
     * Android refuses sensor-privacy changes while the keyguard is secure and
     * not dismissed: the shell command still exits 0 and changes nothing. Skip
     * the write instead of pretending it worked; reconcile() re-applies it on
     * the next unlock.
     */
    private fun canChangeSensorPrivacy(): Boolean = try {
        val keyguard = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        keyguard?.isDeviceLocked != true
    } catch (_: Exception) {
        true
    }

    private fun readLocationMode(): String? {
        val mode = ShellUtils.runCommandWithFallbackOutput("settings get secure location_mode").trim()
        if (mode.isEmpty() || mode.equals("unknown", true) || mode.contains("error", true)) return null
        return mode
    }

    private fun readLocationBlockedState(): Boolean? {
        parseLocationModeBlocked(readLocationMode() ?: "")?.let { return it }
        val cmd = ShellUtils.runCommandWithFallbackOutput("cmd location get-location-enabled").trim()
        return when {
            cmd.contains("false", ignoreCase = true) -> true
            cmd.contains("true", ignoreCase = true) -> false
            // Unreadable output is not evidence of a block.
            else -> null
        }
    }

    override suspend fun refreshActualState() {
        withContext(Dispatchers.IO) {
            val results = ShellUtils.runCommandsWithFallbackOutput(
                "dumpsys sensor_privacy 2>/dev/null",
                "cmd sensor_privacy get-state 0 microphone 2>&1",
                "cmd sensor_privacy get-state 0 camera 2>&1",
                "settings get secure location_mode"
            )
            val dump = results.getOrElse(0) { "" }
            val micOut = results.getOrElse(1) { "" }
            val cameraOut = results.getOrElse(2) { "" }
            val locationMode = results.getOrElse(3) { "" }.trim()

            // dumpsys is the portable source; `cmd get-state` is a fallback for
            // ROMs that implement it and report a different dumpsys format.
            val micState = parseSensorPrivacyDumpsysState(dump, SENSOR_MIC)
                ?: parseSensorStateOutput(micOut)
            if (micState != null) {
                mutableMicBlockedNow.value = micState
                micStateKnown = true
            }

            val cameraState = parseSensorPrivacyDumpsysState(dump, SENSOR_CAMERA)
                ?: parseSensorStateOutput(cameraOut)
            if (cameraState != null) {
                mutableCameraBlockedNow.value = cameraState
                cameraStateKnown = true
            }

            parseLocationModeBlocked(locationMode)?.let {
                mutableLocationBlockedNow.value = it
                locationStateKnown = true
            }
        }
    }

    override suspend fun setMicDisabled(disabled: Boolean) {
        mutableMicDisabled.value = disabled
        prefs.edit().putBoolean(KEY_MIC_INTENT, disabled).apply()
        withContext(Dispatchers.IO) { applyMicHardware(disabled) }
    }

    override suspend fun setCameraDisabled(disabled: Boolean) {
        mutableCameraDisabled.value = disabled
        prefs.edit().putBoolean(KEY_CAMERA_INTENT, disabled).apply()
        withContext(Dispatchers.IO) { applyCameraHardware(disabled) }
    }

    override suspend fun setLocationDisabled(disabled: Boolean) {
        mutableLocationDisabled.value = disabled
        prefs.edit().putBoolean(KEY_LOCATION_INTENT, disabled).apply()
        withContext(Dispatchers.IO) { applyLocationHardware(disabled, temporaryAllow = false) }
    }

    override suspend fun setMicHardwareBlocked(blocked: Boolean, releaseWhileLocked: Boolean) {
        withContext(Dispatchers.IO) { applyMicHardware(blocked, releaseWhileLocked) }
    }

    override suspend fun setCameraHardwareBlocked(blocked: Boolean) {
        withContext(Dispatchers.IO) { applyCameraHardware(blocked) }
    }

    override suspend fun setLocationHardwareBlocked(blocked: Boolean) {
        withContext(Dispatchers.IO) { applyLocationHardware(blocked, temporaryAllow = !blocked) }
    }

    private suspend fun applyMicHardware(blocked: Boolean, releaseWhileLocked: Boolean = false) {
        // A block is always deferred while locked. A release is worth attempting
        // during a call: the Pro Xposed bridge lifts the platform's keyguard
        // guard for the microphone. Without the bridge the write changes nothing,
        // and the read-back below leaves the state as it was.
        if (!canChangeSensorPrivacy() && !(releaseWhileLocked && !blocked)) {
            android.util.Log.d(TAG, "mic blocked=$blocked deferred: device is locked")
            return
        }
        applySensorPrivacy(
            cmd = if (blocked) "cmd sensor_privacy enable 0 microphone"
            else "cmd sensor_privacy disable 0 microphone",
            serviceCall = "service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 ${if (blocked) 1 else 0}",
            sensorId = SENSOR_MIC,
            blocked = blocked,
            label = "mic"
        )?.let { mutableMicBlockedNow.value = it }
    }

    private suspend fun applyCameraHardware(blocked: Boolean) {
        if (!canChangeSensorPrivacy()) {
            android.util.Log.d(TAG, "camera blocked=$blocked deferred: device is locked")
            return
        }
        applySensorPrivacy(
            cmd = if (blocked) "cmd sensor_privacy enable 0 camera"
            else "cmd sensor_privacy disable 0 camera",
            serviceCall = "service call sensor_privacy 10 i32 0 i32 0 i32 2 i32 ${if (blocked) 1 else 0}",
            sensorId = SENSOR_CAMERA,
            blocked = blocked,
            label = "camera"
        )?.let { mutableCameraBlockedNow.value = it }
    }

    /**
     * Applies a sensor-privacy change and verifies it by reading the state back.
     *
     * A privileged command can exit 0 and change nothing (most notably while
     * the device is locked), so the state itself is the only proof. The
     * official `cmd sensor_privacy` is tried first, then the binder call used
     * by older ROMs.
     *
     * @return the verified state, or null when it could not be confirmed.
     */
    private suspend fun applySensorPrivacy(
        cmd: String,
        serviceCall: String,
        sensorId: Int,
        blocked: Boolean,
        label: String
    ): Boolean? {
        for (attempt in 1..2) {
            val primaryOut = ShellUtils.runCommandWithFallbackOutput("$cmd; dumpsys sensor_privacy 2>/dev/null")
            var verified = parseSensorPrivacyDumpsysState(primaryOut, sensorId)
            if (verified == blocked) {
                android.util.Log.d(TAG, "$label attempt $attempt verified=$verified")
                return verified
            }

            val fallbackOut = ShellUtils.runCommandWithFallbackOutput("$serviceCall; dumpsys sensor_privacy 2>/dev/null")
            verified = parseSensorPrivacyDumpsysState(fallbackOut, sensorId)
            android.util.Log.d(TAG, "$label attempt $attempt requested=$blocked verified=$verified")
            if (verified == blocked) return verified
            if (attempt < 2) delay(150)
        }
        android.util.Log.w(TAG, "$label did not reach blocked=$blocked (command accepted but ignored)")
        return null
    }

    /**
     * Location is toggled through the system setting. The previous mode and the
     * user's Wi-Fi/Bluetooth scanning choices are saved before blocking and
     * restored afterwards, so Auto Guard never clobbers the user's settings.
     *
     * @param temporaryAllow true for an Auto Guard temporary unblock (sensor in
     *   use); location must be turned on even if the user normally keeps it off.
     */
    private suspend fun applyLocationHardware(blocked: Boolean, temporaryAllow: Boolean = false) {
        if (blocked) {
            if (!prefs.contains(KEY_LOCATION_RESTORE_MODE)) {
                readLocationMode()?.let { currentMode ->
                    prefs.edit().putString(KEY_LOCATION_RESTORE_MODE, currentMode).apply()
                }
            }
            saveScanningSettingsIfNeeded()
        }

        val savedMode = prefs.getString(KEY_LOCATION_RESTORE_MODE, null)
        val targetMode = if (blocked) {
            "0"
        } else {
            when {
                temporaryAllow -> savedMode?.takeIf { it != "0" } ?: DEFAULT_LOCATION_MODE
                else -> savedMode ?: DEFAULT_LOCATION_MODE
            }
        }
        val targetEnabled = if (blocked) "false" else "true"

        val results = ShellUtils.runCommandsWithFallbackOutput(
            "settings put secure location_mode $targetMode",
            "settings --user current put secure location_mode $targetMode",
            "cmd location set-location-enabled $targetEnabled"
        )
        var mode = normalizeLocationMode(results.getOrElse(0) { "" }) ?: readLocationMode()

        if (mode != targetMode) {
            ShellUtils.runCommandsWithFallbackOutput(
                "content update --uri content://settings/secure --bind value:s:$targetMode --where \"name='location_mode'\"",
                "settings put global location_mode $targetMode"
            )
            if (blocked) {
                ShellUtils.runCommandWithFallback(
                    "sqlite3 /data/data/com.android.providers.settings/databases/settings.db \"UPDATE secure SET value='0' WHERE name='location_mode'\" 2>/dev/null || true"
                )
            }
            mode = readLocationMode() ?: mode
        }

        if (blocked) {
            ShellUtils.runCommandsWithFallbackOutput(
                "settings put global wifi_scan_always_enabled 0",
                "settings put global ble_scan_always_enabled 0"
            )
        } else {
            val wifi = prefs.getString(KEY_WIFI_SCAN, DEFAULT_WIFI_SCAN) ?: DEFAULT_WIFI_SCAN
            val bt = prefs.getString(KEY_BT_SCAN, DEFAULT_BT_SCAN) ?: DEFAULT_BT_SCAN
            ShellUtils.runCommandsWithFallbackOutput(
                "settings put global wifi_scan_always_enabled $wifi",
                "settings put global ble_scan_always_enabled $bt"
            )
        }

        if (mode == targetMode) {
            mutableLocationBlockedNow.value = blocked
        } else {
            android.util.Log.w(
                "RealRootPrivacyController",
                "location: requested blocked=$blocked mode=$targetMode actual=${mode ?: "unknown"}"
            )
            readLocationBlockedState()?.let { mutableLocationBlockedNow.value = it }
        }

        // After a permanent unblock the saved values describe a state that may
        // no longer be current; re-capture them the next time we block.
        if (!blocked && !temporaryAllow) {
            prefs.edit()
                .remove(KEY_LOCATION_RESTORE_MODE)
                .remove(KEY_SCAN_SETTINGS_SAVED)
                .apply()
        }
    }

    private fun saveScanningSettingsIfNeeded() {
        if (prefs.getBoolean(KEY_SCAN_SETTINGS_SAVED, false)) return
        val wifi = ShellUtils.runCommandWithFallbackOutput("settings get global wifi_scan_always_enabled")
            .trim().ifEmpty { DEFAULT_WIFI_SCAN }
        val bt = ShellUtils.runCommandWithFallbackOutput("settings get global ble_scan_always_enabled")
            .trim().ifEmpty { DEFAULT_BT_SCAN }
        prefs.edit()
            .putString(KEY_WIFI_SCAN, wifi)
            .putString(KEY_BT_SCAN, bt)
            .putBoolean(KEY_SCAN_SETTINGS_SAVED, true)
            .apply()
    }

    /** `settings put` prints nothing; the batch output is usually empty. */
    private fun normalizeLocationMode(value: String): String? {
        val trimmed = value.trim()
        return when (trimmed) {
            "0", "1", "2", "3" -> trimmed
            else -> null
        }
    }

    companion object {
        private const val TAG = "RealRootPrivacyController"
        private const val SENSOR_MIC = 1
        private const val SENSOR_CAMERA = 2
        private const val KEY_MIC_INTENT = "auto_guard_mic_kill_intent"
        private const val KEY_CAMERA_INTENT = "auto_guard_camera_kill_intent"
        private const val KEY_LOCATION_INTENT = "auto_guard_location_kill_intent"
        private const val KEY_TEMP_LOCATION_ACTIVE = "auto_guard_temp_location_active"
        private const val KEY_LOCATION_RESTORE_MODE = "auto_guard_location_restore_mode"
        private const val KEY_WIFI_SCAN = "auto_guard_wifi_scan_restore"
        private const val KEY_BT_SCAN = "auto_guard_bt_scan_restore"
        private const val KEY_SCAN_SETTINGS_SAVED = "auto_guard_scan_settings_saved"
        private const val DEFAULT_LOCATION_MODE = "3"
        private const val DEFAULT_WIFI_SCAN = "1"
        private const val DEFAULT_BT_SCAN = "0"
        private const val INIT_ATTEMPTS = 6
        private const val INIT_RETRY_DELAY_MS = 10_000L
    }
}
