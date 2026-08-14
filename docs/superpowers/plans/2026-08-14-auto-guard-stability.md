# Auto Guard Stability Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make Auto Guard's kill-switch commands verified and self-healing so failed root/Shizuku commands can never leave sensors silently unprotected, and fix the silent monitoring-death after process kill + alarm restart.

**Architecture:** Extract the sensor-state parsing from `RealRootPrivacyController.syncState()` into pure, unit-testable functions; add a `refreshActualState()` interface method that re-reads and publishes verified real state; rework `setMicDisabled`/`setCameraDisabled` with a verify+retry loop that publishes only the verified result; add a self-heal step to `AutomationService.checkAndRestore()` and start-guard the `ACTION_CHECK_RESTORE` alarm path.

**Tech Stack:** Kotlin, Android Service + AlarmManager, `cmd sensor_privacy` / `settings` shell commands, JUnit 4 (unit tests), kotlinx.coroutines.

**Spec:** `docs/superpowers/specs/2026-08-14-auto-guard-stability-design.md`

---

## File Map

| File | Responsibility |
|---|---|
| `app/src/main/java/dev/robin/privacify/pro/root/SensorPrivacyStateParser.kt` (create) | Pure parser functions for sensor_privacy / location state strings |
| `app/src/test/java/dev/robin/privacify/pro/root/SensorPrivacyStateParserTest.kt` (create) | JUnit tests for the parsers |
| `app/src/main/java/dev/robin/privacify/domain/root/RootPrivacyController.kt` (modify) | Add `refreshActualState()` to the interface |
| `app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt` (modify) | Delegates to parsers; verified retry for mic/camera; `refreshActualState()` |
| `privacify_pro/app/src/main/java/dev/robin/privacify/pro/root/AutomationService.kt` (modify) | Self-heal verify in `checkAndRestore()`; `ACTION_CHECK_RESTORE` start guard |

---

### Task 1: Extract parsers with failing tests

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/pro/root/SensorPrivacyStateParser.kt`
- Test: `app/src/test/java/dev/robin/privacify/pro/root/SensorPrivacyStateParserTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.pro.root

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorPrivacyStateParserTest {

    @Test
    fun sensorPrivacyEnabledOutputIsBlocked() {
        assertTrue(parseSensorPrivacyOutput("Sensors: enabled"))
        assertTrue(parseSensorPrivacyOutput("true"))
        assertTrue(parseSensorPrivacyOutput("ENABLED"))
    }

    @Test
    fun sensorPrivacyDisabledOutputIsNotBlocked() {
        assertFalse(parseSensorPrivacyOutput("Sensors: disabled"))
        assertFalse(parseSensorPrivacyOutput("false"))
        assertFalse(parseSensorPrivacyOutput(""))
    }

    @Test
    fun unknownOutputIsNotBlocked() {
        assertFalse(parseSensorPrivacyOutput("unrecognized rom output"))
    }

    @Test
    fun locationBlockedWhenModeOffAndCmdOff() {
        assertTrue(parseLocationBlockedState("0", "false"))
    }

    @Test
    fun locationNotBlockedWhenModeOn() {
        assertFalse(parseLocationBlockedState("3", "false"))
        assertFalse(parseLocationBlockedState("2", "false"))
        assertFalse(parseLocationBlockedState("1", "false"))
    }

    @Test
    fun locationNotBlockedWhenCmdSaysOn() {
        assertFalse(parseLocationBlockedState("0", "true"))
    }

    @Test
    fun locationNotBlockedWhenModeUnknown() {
        assertFalse(parseLocationBlockedState("", ""))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest` (from repo root `privacify_free/`)
Expected: FAIL — `Unresolved reference: parseSensorPrivacyOutput`

- [ ] **Step 3: Write the parsers**

```kotlin
package dev.robin.privacify.pro.root

internal fun parseSensorPrivacyOutput(output: String): Boolean =
    output.contains("enabled", ignoreCase = true) || output.contains("true", ignoreCase = true)

internal fun parseLocationBlockedState(locationModeOutput: String, cmdLocationOutput: String): Boolean {
    val isLocationOn = locationModeOutput == "3" || locationModeOutput == "2" || locationModeOutput == "1"
    val cmdSaysOn = cmdLocationOutput.contains("true", ignoreCase = true)
    return !isLocationOn && !cmdSaysOn
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest`
Expected: PASS — `BUILD SUCCESSFUL`, all 7 parser tests green

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/pro/root/SensorPrivacyStateParser.kt app/src/test/java/dev/robin/privacify/pro/root/SensorPrivacyStateParserTest.kt
git commit -m "Add sensor privacy state parsers with unit tests"
```

---

### Task 2: Add refreshActualState to controller interface and implementation

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/domain/root/RootPrivacyController.kt`
- Modify: `app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt:13-47`

- [ ] **Step 1: Add the interface method**

`app/src/main/java/dev/robin/privacify/domain/root/RootPrivacyController.kt` — add after `setLocationDisabled`:

```kotlin
		suspend fun refreshActualState()
```

- [ ] **Step 2: Refactor RealRootPrivacyController**

Replace the whole `syncState()` body (lines 27-47) and add private readers:

```kotlin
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

    private fun readSensorPrivacyState(sensorArg: String): Boolean =
        parseSensorPrivacyOutput(ShellUtils.runCommandWithFallbackOutput("cmd sensor_privacy get-state 0 $sensorArg"))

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
```

(`syncState` becomes `suspend`; it is only invoked from `scope.launch { syncState() }` in `init`, so no call-site changes needed.)

- [ ] **Step 3: Verify compilation**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/domain/root/RootPrivacyController.kt app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt
git commit -m "Add verified state refresh to root privacy controller"
```

---

### Task 3: Verified retry for mic and camera block commands

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt:49-87`

- [ ] **Step 1: Replace setMicDisabled and setCameraDisabled**

Replace lines 49-87 with:

```kotlin
    override suspend fun setMicDisabled(disabled: Boolean) {
        withContext(Dispatchers.IO) {
            val state = if (disabled) "1" else "0"
            val serviceCmd = "service call sensor_privacy 10 i32 0 i32 0 i32 1 i32 $state"
            val altCmd = "settings put global mic_lock ${if (disabled) "1" else "0"}"
            runWithVerify(serviceCmd, altCmd, { readSensorPrivacyState("microphone") }, disabled, "mic")
            mutableMicDisabled.value = readSensorPrivacyState("microphone")
        }
    }

    override suspend fun setCameraDisabled(disabled: Boolean) {
        withContext(Dispatchers.IO) {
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
```

Note: `setLocationDisabled` stays as-is except its trailing `mutableLocationDisabled.value` line — leave it unchanged in this task.

- [ ] **Step 2: Verify build and unit tests**

Run:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug testDebugUnitTest
```
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt
git commit -m "Verify mic and camera switch state with retry before publishing"
```

---

### Task 4: Auto Guard self-heal and alarm start guard

**Files:**
- Modify: `privacify_pro/app/src/main/java/dev/robin/privacify/pro/root/AutomationService.kt:155-163` and `:1100-1167`

- [ ] **Step 1: Guard the ACTION_CHECK_RESTORE alarm path**

Replace `onStartCommand`'s when-branch:

```kotlin
            ACTION_CHECK_RESTORE -> checkAndRestore()
```

with:

```kotlin
            ACTION_CHECK_RESTORE -> {
                if (!running) startAutomation()
                checkAndRestore()
            }
```

- [ ] **Step 2: Add self-heal verification to checkAndRestore**

In `checkAndRestore()` (pro module), inside the existing `scope.launch { ... }` block, after the three `temporarilyDisabled*` blocks and before the `if (anyRemaining)` check, insert:

```kotlin
            runCatching {
                rootPrivacyController.refreshActualState()
                val micOk = !temporarilyDisabledMicKill || rootPrivacyController.micDisabled.value
                if (wantsMicBlocked && !micOk) {
                    android.util.Log.w("AutomationService", "Self-heal: re-applying mic block (verified=${rootPrivacyController.micDisabled.value})")
                    rootPrivacyController.setMicDisabled(true)
                }
                val camOk = !temporarilyDisabledCameraKill || rootPrivacyController.cameraDisabled.value
                if (wantsCameraBlocked && !camOk) {
                    android.util.Log.w("AutomationService", "Self-heal: re-applying camera block (verified=${rootPrivacyController.cameraDisabled.value})")
                    rootPrivacyController.setCameraDisabled(true)
                }
                val locOk = !temporarilyDisabledLocationKill || rootPrivacyController.locationDisabled.value
                if (wantsLocationBlocked && !locOk) {
                    android.util.Log.w("AutomationService", "Self-heal: re-applying location block (verified=${rootPrivacyController.locationDisabled.value})")
                    rootPrivacyController.setLocationDisabled(true)
                }
            }
```

Guard against redundant re-blocks: the `temporarilyDisabled*Kill` check means we never re-block while the sensor is intentionally unblocked for a legitimate in-use app.

- [ ] **Step 3: Verify build**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

Note: `privacify_pro/` is NOT tracked by git (per AGENTS.md — included via build source sets). The `AutomationService.kt` change is shipped by building `assembleProDebug`. Only free-module files are committed here; if no free-module files changed in this task, skip the commit step.

```bash
git add -A
git commit -m "Self-heal blocked state and resume monitoring after alarm restart"
```

---

### Task 5: Full verification pass

**Files:** none (verification only)

- [ ] **Step 1: Full clean build with unit tests**

Run:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug testDebugUnitTest
```
Expected: `BUILD SUCCESSFUL`, parser tests green

- [ ] **Step 2: Sweep for parser consistency**

Run: `rg -n "enabled\", ignoreCase|get-state 0|settings get secure location_mode" app/src/main/java ../privacify_pro/app/src/main/java`
Expected: the only `contains("enabled"...)` / location_mode parsing remains inside `SensorPrivacyStateParser.kt` usage (via `RealRootPrivacyController`); no duplicated parsing logic left anywhere else.

- [ ] **Step 3: Review diff**

Run: `git diff --stat && git status --short`
Expected: only the expected source/test files changed (free module), no stray files.

- [ ] **Step 4: Device test checklist** (requires device connected; skip with note if unavailable)

1. Root toggle: dashboard mic toggle on → `adb shell cmd sensor_privacy get-state 0 microphone` shows blocked; toggle off → shows enabled. Camera likewise.
2. Failure path: revoke root (or disable Shizuku grant), toggle block → Logcat shows `attempt 1..3` lines + `failed to reach requested state` warning, dashboard switch reflects real (unblocked) state.
3. Self-heal: block mic, then `adb shell cmd sensor_privacy set-state 0 microphone 0` manually → within an idle-check cycle Logcat shows `Self-heal: re-applying mic block` and state returns blocked.
4. Process kill: `adb shell am kill dev.robin.privacify` with Auto Guard running → restore alarm (5s debounce) restarts monitoring; notification reappears.

- [ ] **Step 5: Commit any device-driven fixes** (only if steps 1-3 found issues)

```bash
git add -A
git commit -m "Fix issues found during Auto Guard stability device verification"
```