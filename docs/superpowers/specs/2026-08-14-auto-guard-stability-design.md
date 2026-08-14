# Auto Guard Stability: Verified State + Self-Heal Design

Date: 2026-08-14
Status: Approved

## Problem

Auto Guard (and Lockdown mode, dashboard toggles, widgets) relies on
`RealRootPrivacyController.setMicDisabled()` / `setCameraDisabled()` which:

1. Run the `service call sensor_privacy 10 ...` command (plus an alt command)
   and set the `StateFlow` value **optimistically** on success of the shell
   command — but never verify that the sensor switch actually changed state.
2. Have no retry when the command exits 0 but the state did not change
   (common when `su` is restricted while the device is locked on custom ROMs
   like Pixel OS, or when the binder interface differs).
3. Only `setLocationDisabled()` has a verify+retry loop (Approaches 1-8).

Result: the app believes sensors are blocked when they are not — a silent
privacy hole with no user-visible indication (per decision: silent retry,
logs only).

Secondary defect found during investigation: if the app process is killed
and the restore alarm (`PendingIntent.getService`) is what restarts it,
`onStartCommand` runs `ACTION_CHECK_RESTORE -> checkAndRestore()` while
`running == false`, which early-returns — the service stays alive but
**never resumes monitoring** until a manual restart.

## Goals

- Sensors are only reported (in state flows) as blocked when they are
  actually blocked (verified via shell query).
- Failed block/restore commands are retried silently with backoff; the
  situation self-heals on the existing restore cadence (idle-check 15s,
  alarm, USER_PRESENT, SCREEN_ON).
- Community behavior: no notifications/toasts on failures (user decision),
  only Logcat (`RealRootPrivacyController` / `AutomationService` tags).
- Process death + alarm restart resumes monitoring instead of dying
  silently.

## Non-Goals

- Notifications or UI for command failures.
- Persisting desired state across process death (out of scope; flow-based
  recovery covers restarts).
- Changing detection logic, debounce constants, or restore timings.

## Approach A: Controller-Level Verify + Retry

### 1. Shared verified-state read (single parser source of truth)

In `RealRootPrivacyController` (free module,
`app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt`):

- Extract the existing parsing from `syncState()` into one private function:

  ```kotlin
  private fun readSensorPrivacyState(sensorArg: String): Boolean // "microphone" | "camera"
  private fun readLocationBlockedState(): Boolean
  ```

- Keep the exact existing parser semantics:
  - mic/camera: `cmd sensor_privacy get-state 0 <sensor>` — blocked when
    output contains `"enabled"` or `"true"` (case-insensitive).
  - location: `settings get secure location_mode` (0 = off) plus
    `cmd location get-location-enabled` fallback — same logic as
    `syncState()` today.

- Add public `suspend fun refreshActualState()` that re-reads all three
  via `ShellUtils.runCommandWithFallbackOutput` on `Dispatchers.IO` and
  updates the three `MutableStateFlow`s to the actual values. `syncState()`
  delegates to it. Used by Auto Guard self-heal (`checkAndRestore`).

### 2. Verified mic/camera disable

Rework `setMicDisabled()` / `setCameraDisabled()`:

- Keep the current command sequence (primary `service call sensor_privacy
  10 ...` then alt `settings put global mic_lock|cam_lock`) but run it
  inside a `repeat(3)` retry loop:
  1. Run primary + alt command.
  2. Verify via `readSensorPrivacyState(...)`.
  3. If verified == requested, break; else `Thread.sleep(300)` and retry.
- After the loop, set `mutableXDisabled.value` to the **verified** actual
  state (not the requested one). E.g. requesting block but all attempts
  fail → flow stays `false` (truthful).
- Log each attempt/verify result at `Log.d` / `Log.w` when the final result
  mismatches the request.
- Small shared private helper used by both sensors:
  `runWithVerify(primaryCmd, altCmd, verifyQuery, requestedBlocked)`.

`setLocationDisabled()` keeps its existing 8-approach + verify structure
(unchanged behavior), but its final `mutableLocationDisabled.value` is set
from the same parser via `readLocationBlockedState()`.

### 3. Auto Guard self-heal verification

In `AutomationService.checkAndRestore()` (pro module):

- After the existing temp-restore expiry logic, before/after scheduling:
  if `userWantsMicKill` is true, call `rootPrivacyController.refreshActualState()`
  once, and for each sensor where the *wanted* state is blocked but the
  actual verified state is unblocked, re-run the corresponding
  `setXDisabled(true)` (which itself verifies + retries).
- Runs on the existing cadence only (idle-check every 15s, alarm
  `ACTION_CHECK_RESTORE`, `ACTION_USER_PRESENT`, `ACTION_SCREEN_ON`) — no
  new polling. All inside the existing `scope.launch { ... }` block.
- Log-only visibility (`Log.w("AutomationService", "Self-heal: re-applying
  mic block (verified=${actual})")`).

Note: `setXDisabled` also updates the flow to the verified value, and the
existing flow collectors in `startAutomation()` react to that value — no
changes needed there.

### 4. Alarm-path dead-service fix

In `onStartCommand`:

```kotlin
ACTION_CHECK_RESTORE -> {
    if (!running) startAutomation()
    checkAndRestore()
}
```

`startAutomation()` is already idempotent (`if (running) return`) and
re-reads prefs, re-registers receivers, and re-runs `startForeground`.

## Files

- `privacify_free/app/src/main/java/dev/robin/privacify/pro/root/RealRootPrivacyController.kt`
  — parser extraction, `refreshActualState()`, verified mic/camera set.
- `privacify_pro/app/src/main/java/dev/robin/privacify/pro/root/AutomationService.kt`
  — self-heal in `checkAndRestore()`, `ACTION_CHECK_RESTORE` start guard.
- No UI, manifest, or dependency changes.

## Testing

1. `assembleProDebug` build (JDK 17 override).
2. Device test (root): toggle mic block on → `cmd sensor_privacy get-state 0
   microphone` shows blocked; toggle off → shows enabled. Repeat for
   camera; verify flow switch state matches actual at all times.
3. Failure path: temporarily break `su` (e.g., revoke root grant or test
   with Shizuku uninstalled) → toggle block → Logcat shows attempt/retry
   logs, flow remains unblocked, dashboard switch shows unblocked within
   ~1s.
4. Self-heal: with root working, block mic, then manually
   `cmd sensor_privacy set-state 0 microphone 0` (simulating ROM reset) →
   within 15s idle-check the log shows self-heal re-applying the block, and
   get-state reports blocked again.
5. Process-kill: kill the app process while Auto Guard is running with a
   pending restore → confirm `ACTION_CHECK_RESTORE` alarm restarts
   monitoring (notification re-appears, switch state correct).

## Edge Cases

- `get-state` output unrecognized on a ROM → parser returns "not blocked"
  (same as today's `syncState`) → verify fails → retries run and the flow
  reports unblocked. Command spam is bounded (3 attempts per call).
- Both root and Shizuku missing → `runCommandWithFallback` returns the root
  attempt result (may be false) → same bounds apply.
- Self-heal cadence while device locked on Pixel OS: shell commands may
  fail during doze; self-heal simply retries on the next cadence tick —
  acceptable, silent.