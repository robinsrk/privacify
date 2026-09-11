package dev.robin.privacify.pro.root

import dev.robin.privacify.domain.root.RootPrivacyController
import dev.robin.privacify.pro.utils.ShellUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RealRootPrivacyController : RootPrivacyController {
    private val mutableMicDisabled = MutableStateFlow(false)
    private val mutableCameraDisabled = MutableStateFlow(false)
    private val mutableLocationDisabled = MutableStateFlow(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val micDisabled: StateFlow<Boolean> = mutableMicDisabled
    override val cameraDisabled: StateFlow<Boolean> = mutableCameraDisabled
    override val locationDisabled: StateFlow<Boolean> = mutableLocationDisabled

    init {
        scope.launch { syncState() }
    }

    private suspend fun syncState() {
        try {
            val hasRoot = ShellUtils.isRootAvailable()
            val hasShizuku = ShellUtils.isShizukuAvailable() && ShellUtils.isShizukuGranted()
            if (hasRoot || hasShizuku) {
                refreshActualState()
            }
        } catch (_: Exception) {
        }
    }

    private fun readSensorPrivacyState(sensorArg: String): Boolean {
        val out = ShellUtils.runCommandWithFallbackOutput("cmd sensor_privacy get-state 0 $sensorArg")
        if (out.isBlank() || out.contains("Unknown", ignoreCase = true) || out.contains("error", ignoreCase = true)) return false
        return parseSensorPrivacyOutput(out)
    }
    private var getStateSupportedCache: Boolean? = null
    private fun isSensorPrivacyGetStateSupported(): Boolean {
        getStateSupportedCache?.let { return it }
        val out = ShellUtils.runCommandWithFallbackOutput("cmd sensor_privacy get-state 0 microphone 2>&1")
        val supported = !(out.isBlank() || out.contains("Unknown", ignoreCase = true) || out.contains("error", ignoreCase = true))
        getStateSupportedCache = supported
        return supported
    }

    private fun readLocationBlockedState(): Boolean =
        parseLocationBlockedState(
            ShellUtils.runCommandWithFallbackOutput("settings get secure location_mode").trim(),
            ShellUtils.runCommandWithFallbackOutput("cmd location get-location-enabled")
        )

    override suspend fun refreshActualState() {
        withContext(Dispatchers.IO) {
            mutableMicDisabled.value = readSensorPrivacyState("microphone")
            mutableCameraDisabled.value = readSensorPrivacyState("camera")
            mutableLocationDisabled.value = readLocationBlockedState()
        }
    }

    override suspend fun setMicDisabled(disabled: Boolean) {
        withContext(Dispatchers.IO) {
            if (!isSensorPrivacyGetStateSupported()) {
                val state = if (disabled) "1" else "0"
                ShellUtils.runCommandWithFallback("service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 $state")
                ShellUtils.runCommandWithFallback(if (disabled) "cmd sensor_privacy enable 0 microphone" else "cmd sensor_privacy disable 0 microphone")
                mutableMicDisabled.value = disabled
                android.util.Log.d("RealRootPrivacyController", "mic fast-path (get-state unsupported) set to $disabled")
                return@withContext
            }
            val state = if (disabled) "1" else "0"
            val serviceCmd = "service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 $state"
            val altCmd = "settings put global mic_lock ${if (disabled) "1" else "0"}"
            runWithVerify(serviceCmd, altCmd, { readSensorPrivacyState("microphone") }, disabled, "mic")
            mutableMicDisabled.value = readSensorPrivacyState("microphone")
        }
    }

    override suspend fun setCameraDisabled(disabled: Boolean) {
        withContext(Dispatchers.IO) {
            if (!isSensorPrivacyGetStateSupported()) {
                val state = if (disabled) "1" else "0"
                ShellUtils.runCommandWithFallback("service call sensor_privacy 10 i32 0 i32 0 i32 2 i32 $state")
                ShellUtils.runCommandWithFallback(if (disabled) "cmd sensor_privacy enable 0 camera" else "cmd sensor_privacy disable 0 camera")
                mutableCameraDisabled.value = disabled
                android.util.Log.d("RealRootPrivacyController", "camera fast-path (get-state unsupported) set to $disabled")
                return@withContext
            }
            val state = if (disabled) "1" else "0"
            val serviceCmd = "service call sensor_privacy 10 i32 0 i32 0 i32 2 i32 $state"
            val altCmd = "settings put global cam_lock ${if (disabled) "1" else "0"}"
            runWithVerify(serviceCmd, altCmd, { readSensorPrivacyState("camera") }, disabled, "camera")
            mutableCameraDisabled.value = readSensorPrivacyState("camera")
        }
    }

    private suspend fun runWithVerify(
        primaryCmd: String,
        altCmd: String,
        verify: () -> Boolean,
        requestedBlocked: Boolean,
        tag: String
    ): Boolean {
        for (attempt in 1..3) {
            ShellUtils.runCommandWithFallback(primaryCmd)
            if (verify() != requestedBlocked) {
                ShellUtils.runCommandWithFallback(altCmd)
            }
            val verified = verify()
            android.util.Log.d("RealRootPrivacyController", "$tag attempt $attempt: requested=$requestedBlocked verified=$verified")
            if (verified == requestedBlocked) return true
            if (attempt < 3) Thread.sleep(300)
        }
        android.util.Log.w("RealRootPrivacyController", "$tag failed to reach requested state=$requestedBlocked after 3 attempts")
        return false
    }

    override suspend fun setLocationDisabled(disabled: Boolean) {
        withContext(Dispatchers.IO) {
            mutableLocationDisabled.value = disabled

            val mode = if (disabled) "0" else "3"
            val modeLabel = if (disabled) "0 (off)" else "3 (high accuracy)"
            android.util.Log.d("RealRootPrivacyController", "setLocationDisabled($disabled) — target location_mode=$modeLabel")

            // Always run ALL approaches — some may fail silently, some may work

            // Approach 1: settings put secure (most reliable on rooted devices)
            android.util.Log.d("RealRootPrivacyController", "Approach 1: settings put secure location_mode $mode")
            ShellUtils.runCommandWithFallback("settings put secure location_mode $mode")
            Thread.sleep(100)

            // Approach 2: settings --user current (explicit user context)
            android.util.Log.d("RealRootPrivacyController", "Approach 2: settings --user current put secure location_mode $mode")
            ShellUtils.runCommandWithFallback("settings --user current put secure location_mode $mode")
            Thread.sleep(100)

            // Approach 3: content update via ContentProvider
            android.util.Log.d("RealRootPrivacyController", "Approach 3: content update --uri content://settings/secure")
            ShellUtils.runCommandWithFallback("content update --uri content://settings/secure --bind value:s:$mode --where \"name='location_mode'\"")
            Thread.sleep(100)

            // Approach 4: cmd location (works on some custom ROMs)
            val cmd4 = if (disabled) "cmd location set-location-enabled false"
            else "cmd location set-location-enabled true"
            android.util.Log.d("RealRootPrivacyController", "Approach 4: $cmd4")
            ShellUtils.runCommandWithFallback(cmd4)
            Thread.sleep(100)

            // Approach 5: settings put global (alternative storage)
            android.util.Log.d("RealRootPrivacyController", "Approach 5: settings put global location_mode $mode")
            ShellUtils.runCommandWithFallback("settings put global location_mode $mode")
            Thread.sleep(100)

            // Approach 6: device_config (Android 12+ privacy namespace)
            val cmd6 = if (disabled) "cmd device_config put privacy location_control_disabled true"
            else "cmd device_config put privacy location_control_disabled false"
            android.util.Log.d("RealRootPrivacyController", "Approach 6: $cmd6")
            ShellUtils.runCommandWithFallback(cmd6)

            // Approach 7: Disable WiFi/Bluetooth scanning (eliminates network-based location)
            if (disabled) {
                android.util.Log.d("RealRootPrivacyController", "Approach 7: disable wifi/bt scanning")
                ShellUtils.runCommandWithFallback("settings put global wifi_scan_always_enabled 0")
                ShellUtils.runCommandWithFallback("settings put global ble_scan_always_enabled 0")
            } else {
                ShellUtils.runCommandWithFallback("settings put global wifi_scan_always_enabled 1")
                ShellUtils.runCommandWithFallback("settings put global ble_scan_always_enabled 1")
            }
            Thread.sleep(100)

            // Approach 8: Direct SQLite (last resort)
            if (disabled) {
                android.util.Log.d("RealRootPrivacyController", "Approach 8: sqlite3 direct DB write")
                ShellUtils.runCommandWithFallback("sqlite3 /data/data/com.android.providers.settings/databases/settings.db \"UPDATE secure SET value='0' WHERE name='location_mode'\" 2>/dev/null || true")
                ShellUtils.runCommandWithFallback("sqlite3 /data/data/com.android.providers.settings/databases/settings.db \"UPDATE global SET value='0' WHERE name='location_mode'\" 2>/dev/null || true")
            }

            // Verify and retry
            for (attempt in 1..5) {
                val current = ShellUtils.runCommandWithFallbackOutput("settings get secure location_mode 2>/dev/null || settings get secure location_mode 2>&1 || echo unknown").trim()
                val currentGlobal = ShellUtils.runCommandWithFallbackOutput("settings get global location_mode 2>/dev/null || echo unknown").trim()
                val verifyOk = if (disabled) current == "0" else current == "3" || current == "2" || current == "1"
                android.util.Log.d("RealRootPrivacyController", "Verify attempt $attempt: secure=$current global=$currentGlobal target=$modeLabel ok=$verifyOk")
                if (verifyOk) break
                // Retry the most reliable approach
                ShellUtils.runCommandWithFallback("settings put secure location_mode $mode")
                ShellUtils.runCommandWithFallback("settings --user current put secure location_mode $mode")
                Thread.sleep(500)
            }
        }
    }
}