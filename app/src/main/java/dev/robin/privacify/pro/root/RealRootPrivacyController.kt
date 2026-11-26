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

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val micDisabled: StateFlow<Boolean> = mutableMicDisabled
    override val cameraDisabled: StateFlow<Boolean> = mutableCameraDisabled
    override val locationDisabled: StateFlow<Boolean> = mutableLocationDisabled

    override val micBlockedNow: StateFlow<Boolean> = mutableMicBlockedNow
    override val cameraBlockedNow: StateFlow<Boolean> = mutableCameraBlockedNow
    override val locationBlockedNow: StateFlow<Boolean> = mutableLocationBlockedNow

    @Volatile
    private var getStateSupportedCache: Boolean? = null

    @Volatile
    private var micStateKnown = false

    @Volatile
    private var cameraStateKnown = false

    @Volatile
    private var locationStateKnown = false

    init {
        scope.launch {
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
        if (mutableLocationDisabled.value && !mutableLocationBlockedNow.value) {
            applyLocationHardware(true)
        }
    }

    private fun readSensorPrivacyState(sensorArg: String): Boolean? {
        val out = ShellUtils.runCommandWithFallbackOutput("cmd sensor_privacy get-state 0 $sensorArg")
        return parseSensorStateOutput(out)
    }

    private fun isSensorPrivacyGetStateSupported(): Boolean {
        getStateSupportedCache?.let { return it }
        val out = ShellUtils.runCommandWithFallbackOutput("cmd sensor_privacy get-state 0 microphone 2>&1")
        if (out.isBlank()) {
            // Shell failure, not evidence that get-state is unsupported.
            return false
        }
        val supported = parseSensorStateOutput(out) != null
        getStateSupportedCache = supported
        return supported
    }

    private fun readLocationMode(): String? {
        val mode = ShellUtils.runCommandWithFallbackOutput("settings get secure location_mode").trim()
        if (mode.isEmpty() || mode.equals("unknown", true) || mode.contains("error", true)) return null
        return mode
    }

    private fun readLocationBlockedState(): Boolean? {
        parseLocationModeBlocked(readLocationMode() ?: "")?.let { return it }
        val cmd = ShellUtils.runCommandWithFallbackOutput("cmd location get-location-enabled").trim()
        if (cmd.isEmpty()) return null
        return !cmd.contains("true", ignoreCase = true)
    }

    override suspend fun refreshActualState() {
        withContext(Dispatchers.IO) {
            val results = ShellUtils.runCommandsWithFallbackOutput(
                "cmd sensor_privacy get-state 0 microphone",
                "cmd sensor_privacy get-state 0 camera",
                "settings get secure location_mode"
            )
            val micOut = results.getOrElse(0) { "" }
            val cameraOut = results.getOrElse(1) { "" }
            val locationMode = results.getOrElse(2) { "" }.trim()

            val micState = parseSensorStateOutput(micOut)
            if (micState != null) {
                getStateSupportedCache = true
                mutableMicBlockedNow.value = micState
                micStateKnown = true
            } else if (micOut.isNotBlank()) {
                getStateSupportedCache = false
            }

            parseSensorStateOutput(cameraOut)?.let {
                mutableCameraBlockedNow.value = it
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

    override suspend fun setMicHardwareBlocked(blocked: Boolean) {
        withContext(Dispatchers.IO) { applyMicHardware(blocked) }
    }

    override suspend fun setCameraHardwareBlocked(blocked: Boolean) {
        withContext(Dispatchers.IO) { applyCameraHardware(blocked) }
    }

    override suspend fun setLocationHardwareBlocked(blocked: Boolean) {
        withContext(Dispatchers.IO) { applyLocationHardware(blocked, temporaryAllow = !blocked) }
    }

    private suspend fun applyMicHardware(blocked: Boolean) {
        val state = if (blocked) "1" else "0"
        if (!isSensorPrivacyGetStateSupported()) {
            val ok1 = ShellUtils.runCommandWithFallback("service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 $state")
            val ok2 = ShellUtils.runCommandWithFallback(
                if (blocked) "cmd sensor_privacy enable 0 microphone"
                else "cmd sensor_privacy disable 0 microphone"
            )
            if (ok1 || ok2) mutableMicBlockedNow.value = blocked
            android.util.Log.d("RealRootPrivacyController", "mic fast-path (get-state unsupported) set to $blocked ok=${ok1 || ok2}")
            return
        }

        val serviceCmd = "service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 $state"
        val altCmd = "settings put global mic_lock $state"
        val applied = runWithVerify(serviceCmd, altCmd, { readSensorPrivacyState("microphone") }, blocked, "mic")
        if (applied) mutableMicBlockedNow.value = blocked
        else readSensorPrivacyState("microphone")?.let { mutableMicBlockedNow.value = it }
    }

    private suspend fun applyCameraHardware(blocked: Boolean) {
        val state = if (blocked) "1" else "0"
        if (!isSensorPrivacyGetStateSupported()) {
            val ok1 = ShellUtils.runCommandWithFallback("service call sensor_privacy 10 i32 0 i32 0 i32 2 i32 $state")
            val ok2 = ShellUtils.runCommandWithFallback(
                if (blocked) "cmd sensor_privacy enable 0 camera"
                else "cmd sensor_privacy disable 0 camera"
            )
            if (ok1 || ok2) mutableCameraBlockedNow.value = blocked
            android.util.Log.d("RealRootPrivacyController", "camera fast-path (get-state unsupported) set to $blocked ok=${ok1 || ok2}")
            return
        }

        val serviceCmd = "service call sensor_privacy 10 i32 0 i32 0 i32 2 i32 $state"
        val altCmd = "settings put global cam_lock $state"
        val applied = runWithVerify(serviceCmd, altCmd, { readSensorPrivacyState("camera") }, blocked, "camera")
        if (applied) mutableCameraBlockedNow.value = blocked
        else readSensorPrivacyState("camera")?.let { mutableCameraBlockedNow.value = it }
    }

    private suspend fun runWithVerify(
        primaryCmd: String,
        altCmd: String,
        verify: () -> Boolean?,
        requestedBlocked: Boolean,
        tag: String
    ): Boolean {
        for (attempt in 1..3) {
            ShellUtils.runCommandWithFallback(primaryCmd)
            var verified = verify()
            if (verified != requestedBlocked) {
                ShellUtils.runCommandWithFallback(altCmd)
                verified = verify()
            }
            android.util.Log.d(
                "RealRootPrivacyController",
                "$tag attempt $attempt: requested=$requestedBlocked verified=$verified"
            )
            if (verified == requestedBlocked) return true
            if (attempt < 3) delay(150)
        }
        android.util.Log.w(
            "RealRootPrivacyController",
            "$tag failed to reach requested state=$requestedBlocked after 3 attempts"
        )
        return false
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
        private const val KEY_MIC_INTENT = "auto_guard_mic_kill_intent"
        private const val KEY_CAMERA_INTENT = "auto_guard_camera_kill_intent"
        private const val KEY_LOCATION_INTENT = "auto_guard_location_kill_intent"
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
