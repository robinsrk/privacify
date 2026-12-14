# App Control Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add uninstall, install, freeze/unfreeze, clear cache/data, force stop, share APK and batch app actions to Privacify, with root/Shizuku prompted on demand.

**Architecture:** One `AppControlRepository` (system APIs for unprivileged work, `ShellUtils` for privileged work) behind a single interface, with pure command/policy helpers for tests, an application-scoped batch coordinator, and UI in the existing Apps tab and app detail sheet.

**Tech Stack:** Kotlin, Jetpack Compose (existing Petal components), Android `PackageManager`/`PackageInstaller` intents, Shizuku/`ShellUtils`, JUnit 4 (`testDebugUnitTest`).

**Spec:** `docs/superpowers/specs/2026-12-09-app-control-design.md`

## Global Constraints

- minSdk 26, targetSdk 34, current Compose BOM; do not add dependencies.
- JDK 17: `export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home`.
- `ShellUtils` is the only privileged backend; never spawn `su` directly.
- All changes live in `privacify_free/`; no pro-module references.
- Mutating actions must be serialised, run on `Dispatchers.IO`, and verified by re-reading state.
- Dialog/system-installer flows return `Requested`, never `Success`.
- No action may run on Privacify itself, the current launcher, or `android`, `com.android.systemui`, `com.android.settings`, `com.android.phone`, `com.android.permissioncontroller`.
- Fixed copy style: plain English, existing Petal components, no new theme tokens.

## Review Focus

1. **No backend or a locked device** — a gated action must show the privilege sheet or fail within the command timeout; opening Apps or app detail must never fire `su`. Pinned by `AppCapabilitiesTest` (resolution never claims a backend it cannot use) and the Task 11 manual check on a device with no backend.
2. **Protected targets** — mutating actions on self/launcher/system packages must be refused and excluded from batch selection. Pinned by `AppProtectionTest` and `AppSelectionTest`.
3. **Package changes outside the app** — system-dialog uninstall and the system installer must not create ghost rows or fake success. Pinned by `AppActionResultUiTest.requestedDoesNotOptimisticallyRefresh` and `PackageChangesTest`.
4. **Split APKs** — export must produce a complete `.apks` bundle, and install must reject bundles instead of half-installing them. Pinned by `ApkExporterTest` (naming, subject, split detection) and the Task 11 manual share of a split app.
5. **Mixed selection freeze** — one action must be deterministic: unfreeze only when every selected app is frozen. Pinned by `AppSelectionTest`.

---

### Task 1: Command builders and output parsers

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/data/apps/AppControlCommands.kt`
- Test: `app/src/test/java/dev/robin/privacify/data/apps/AppControlCommandsTest.kt`

**Interfaces:**
- Produces: `AppControlCommands.uninstall/freeze/unfreeze/clearCache/clearData/forceStop/install/sensorAccess/revoke`, `parsePmOutcome(output): PmOutcome`, `parseAppOpsMode(output): AppOpsMode`.

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppControlCommandsTest {
    @Test fun uninstallUsesUserZero() {
        assertEquals("pm uninstall --user 0 com.example.app", AppControlCommands.uninstall("com.example.app"))
    }

    @Test fun freezeAndUnfreeze() {
        assertEquals("pm disable-user --user 0 com.example.app", AppControlCommands.freeze("com.example.app"))
        assertEquals("pm enable --user 0 com.example.app", AppControlCommands.unfreeze("com.example.app"))
    }

    @Test fun clearCacheUsesCacheOnlyFromApi30() {
        assertEquals("pm clear --cache-only com.example.app", AppControlCommands.clearCache("com.example.app", 30))
        assertEquals("rm -rf /data/user/0/com.example.app/cache/*", AppControlCommands.clearCache("com.example.app", 29))
    }

    @Test fun installQuotesThePath() {
        assertEquals(
            "pm install -r \"/tmp/x app.apk\"",
            AppControlCommands.install("/tmp/x app.apk"),
        )
    }

    @Test fun sensorAccessTogglesEverySensitiveOp() {
        val blocked = AppControlCommands.sensorAccess("com.example.app", true)
        listOf("CAMERA", "RECORD_AUDIO", "COARSE_LOCATION", "FINE_LOCATION", "BODY_SENSORS").forEach {
            assertTrue(blocked.contains("appops set com.example.app $it ignore"))
        }
        val allowed = AppControlCommands.sensorAccess("com.example.app", false)
        assertTrue(allowed.contains("appops set com.example.app CAMERA allow"))
    }

    @Test fun parsePmOutcomes() {
        assertEquals(PmOutcome.Success, parsePmOutcome("Success\n"))
        assertEquals(PmOutcome.Failure("INSTALL_FAILED_VERSION_DOWNGRADE"), parsePmOutcome("Failure [INSTALL_FAILED_VERSION_DOWNGRADE]"))
        assertEquals(PmOutcome.Failure("package not found"), parsePmOutcome("Failure package not found"))
        assertEquals(PmOutcome.Unknown, parsePmOutcome(""))
        assertEquals(PmOutcome.Unknown, parsePmOutcome("something else"))
    }

    @Test fun parseAppOpsModes() {
        assertEquals(AppOpsMode.IGNORE, parseAppOpsMode("CAMERA: ignore; time=+1s ago"))
        assertEquals(AppOpsMode.ALLOW, parseAppOpsMode("CAMERA: allow; time=+1s ago"))
        assertEquals(AppOpsMode.DEFAULT, parseAppOpsMode("CAMERA: default; time=+1s ago"))
        assertEquals(AppOpsMode.UNKNOWN, parseAppOpsMode(""))
    }
}
```

- [ ] **Step 2: Run it and confirm it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.data.apps.AppControlCommandsTest"`
Expected: FAIL — unresolved `AppControlCommands`, `PmOutcome`, `parseAppOpsMode`.

- [ ] **Step 3: Implement the builders and parsers**

Create `app/src/main/java/dev/robin/privacify/data/apps/AppControlCommands.kt` with exactly these declarations; the tests above pin every body.

```kotlin
package dev.robin.privacify.data.apps

object AppControlCommands {
    fun uninstall(packageName: String): String
    fun freeze(packageName: String): String          // pm disable-user --user 0
    fun unfreeze(packageName: String): String        // pm enable --user 0
    fun clearCache(packageName: String, sdkInt: Int): String  // API 30+ pm clear --cache-only; else rm -rf .../cache/*
    fun clearData(packageName: String): String
    fun forceStop(packageName: String): String
    fun install(apkPath: String): String             // quotes the path
    fun sensorAccess(packageName: String, blocked: Boolean): String  // one appops set per op, "; " joined
    fun revoke(packageName: String, permission: String): String
}

sealed interface PmOutcome {
    data object Success : PmOutcome
    data class Failure(val reason: String) : PmOutcome   // reasons keep their brackets stripped
    data object Unknown : PmOutcome
}

fun parsePmOutcome(output: String): PmOutcome

enum class AppOpsMode { IGNORE, ALLOW, DEFAULT, UNKNOWN }

fun parseAppOpsMode(output: String): AppOpsMode   // reads the token after ':' in "CAMERA: ignore; time=..."
```

`sensorAccess` covers `CAMERA`, `RECORD_AUDIO`, `COARSE_LOCATION`, `FINE_LOCATION`, `BODY_SENSORS`; a test asserts each command appears.

- [ ] **Step 4: Run the test again**

Run the same command as Step 2.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/data/apps/AppControlCommands.kt app/src/test/java/dev/robin/privacify/data/apps/AppControlCommandsTest.kt
git commit -m "feat(app-control): add command builders and output parsers"
```

---

### Task 2: Domain contract, capabilities and protection

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/domain/apps/AppControl.kt`
- Create: `app/src/main/java/dev/robin/privacify/domain/apps/AppCapabilities.kt`
- Create: `app/src/main/java/dev/robin/privacify/domain/apps/AppProtection.kt`
- Create: `app/src/main/java/dev/robin/privacify/domain/apps/AppControlPolicy.kt`
- Test: `app/src/test/java/dev/robin/privacify/domain/apps/AppCapabilitiesTest.kt`
- Test: `app/src/test/java/dev/robin/privacify/domain/apps/AppProtectionTest.kt`
- Test: `app/src/test/java/dev/robin/privacify/domain/apps/AppControlPolicyTest.kt`

**Interfaces:**
- Produces: `ShellBackend`, `AppControlCapabilities`, `AppActionResult`, `ExportedApk`, `AppControlRepository`, `AppAction`, `ProtectionContext`, `isActionBlocked(...)`, `AppCapabilities.resolve(...)`, `AppControlPolicy.uninstallMode/isSilentInstallAvailable`.
- Consumes: nothing.

- [ ] **Step 1: Write the failing tests**

```kotlin
package dev.robin.privacify.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCapabilitiesTest {
    @Test fun autoPrefersRootWhenReady() {
        val caps = AppCapabilities.resolve("auto", true, true, 34)
        assertEquals(ShellBackend.ROOT, caps.effectiveBackend)
    }

    @Test fun autoFallsBackToShizuku() {
        val caps = AppCapabilities.resolve("auto", false, true, 34)
        assertEquals(ShellBackend.SHIZUKU, caps.effectiveBackend)
    }

    @Test fun shizukuPreferenceIgnoresWorkingRoot() {
        val caps = AppCapabilities.resolve("shizuku", true, false, 34)
        assertEquals(ShellBackend.NONE, caps.effectiveBackend)
        assertTrue(caps.rootReady == true)
        assertFalse(caps.shizukuReady)
    }

    @Test fun rootPreferenceWaitsForProbe() {
        val caps = AppCapabilities.resolve("root", null, true, 34)
        assertEquals(ShellBackend.NONE, caps.effectiveBackend)
        assertEquals(null, caps.rootReady)
    }

    @Test fun clearCacheNeedsApi30ForShizukuButNotRoot() {
        assertFalse(AppCapabilities.resolve("shizuku", null, true, 29).canClearCache)
        assertTrue(AppCapabilities.resolve("shizuku", null, true, 30).canClearCache)
        assertTrue(AppCapabilities.resolve("root", true, false, 29).canClearCache)
    }

    @Test fun clearCacheIsUnavailableWithoutABackendAtAnyApiLevel() {
        listOf(29, 30, 34).forEach { sdk ->
            assertFalse(AppCapabilities.resolve("auto", false, false, sdk).canClearCache)
        }
    }
}

class AppProtectionTest {
    private val context = ProtectionContext(
        selfPackage = "dev.robin.privacify",
        launcherPackage = "com.example.launcher",
    )

    @Test fun selfIsBlockedForMutatingActions() {
        AppAction.entries.filter { it != AppAction.EXPORT && it != AppAction.OPEN_INFO }.forEach {
            assertTrue(isActionBlocked("dev.robin.privacify", it, context))
        }
    }

    @Test fun selfAllowsExportAndAppInfo() {
        assertFalse(isActionBlocked("dev.robin.privacify", AppAction.EXPORT, context))
        assertFalse(isActionBlocked("dev.robin.privacify", AppAction.OPEN_INFO, context))
    }

    @Test fun launcherAndCriticalPackagesAreBlocked() {
        assertTrue(isActionBlocked("com.example.launcher", AppAction.UNINSTALL, context))
        assertTrue(isActionBlocked("com.android.systemui", AppAction.FORCE_STOP, context))
        assertTrue(isActionBlocked("android", AppAction.CLEAR_DATA, context))
    }

    @Test fun ordinaryAppIsAllowed() {
        assertFalse(isActionBlocked("com.example.app", AppAction.CLEAR_CACHE, context))
    }
}

class AppControlPolicyTest {
    @Test fun unprivilegedUninstallUsesTheSystemDialog() {
        val caps = AppCapabilities.resolve("auto", false, false, 34)
        assertEquals(UninstallMode.DIALOG, AppControlPolicy.uninstallMode(caps))
    }

    @Test fun privilegedUninstallUsesShell() {
        val caps = AppCapabilities.resolve("root", true, false, 34)
        assertEquals(UninstallMode.SHELL, AppControlPolicy.uninstallMode(caps))
    }

    @Test fun silentInstallRequiresABackend() {
        assertFalse(AppControlPolicy.isSilentInstallAvailable(AppCapabilities.resolve("auto", false, false, 34)))
        assertTrue(AppControlPolicy.isSilentInstallAvailable(AppCapabilities.resolve("shizuku", null, true, 34)))
    }
}
```

- [ ] **Step 2: Run them and confirm they fail**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.domain.apps.*"`
Expected: FAIL — unresolved domain types.

- [ ] **Step 3: Implement the contract and pure helpers**

`AppControl.kt`:

```kotlin
package dev.robin.privacify.domain.apps

import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

enum class ShellBackend { ROOT, SHIZUKU, NONE }

data class AppControlCapabilities(
    val preference: String,
    val rootReady: Boolean?,
    val shizukuReady: Boolean,
    val effectiveBackend: ShellBackend,
    val canClearCache: Boolean,
)

sealed interface AppActionResult {
    data class Success(val message: String) : AppActionResult
    data class Requested(val message: String) : AppActionResult
    data class NeedsPrivilege(val reason: String) : AppActionResult
    data class Unsupported(val message: String) : AppActionResult
    data class Failure(val message: String) : AppActionResult
}

data class ExportedApk(val uri: Uri, val splitBundle: Boolean)

interface AppControlRepository {
    val capabilities: StateFlow<AppControlCapabilities>
    suspend fun refreshCapabilities(probeRoot: Boolean = false)
    suspend fun ensurePrivileged(): AppActionResult

    suspend fun uninstall(packageName: String): AppActionResult
    suspend fun freeze(packageName: String, freeze: Boolean): AppActionResult
    suspend fun clearCache(packageName: String): AppActionResult
    suspend fun clearData(packageName: String): AppActionResult
    suspend fun forceStop(packageName: String): AppActionResult

    suspend fun installApk(uri: Uri, silent: Boolean): AppActionResult
    suspend fun exportApk(packageName: String): Result<ExportedApk>
    fun appInfoIntent(packageName: String): Intent

    suspend fun sensorAccess(packageName: String): Boolean?
    suspend fun setSensorAccess(packageName: String, blocked: Boolean): AppActionResult
    suspend fun revokePermissions(packageName: String): AppActionResult
}
```

`AppCapabilities.kt`:

```kotlin
package dev.robin.privacify.domain.apps

object AppCapabilities {
    fun resolve(
        preference: String,
        rootReady: Boolean?,
        shizukuReady: Boolean,
        sdkInt: Int,
    ): AppControlCapabilities {
        val pref = preference.lowercase()
        val effective = when (pref) {
            "root" -> if (rootReady == true) ShellBackend.ROOT else ShellBackend.NONE
            "shizuku" -> if (shizukuReady) ShellBackend.SHIZUKU else ShellBackend.NONE
            else -> when {
                rootReady == true -> ShellBackend.ROOT
                shizukuReady -> ShellBackend.SHIZUKU
                else -> ShellBackend.NONE
            }
        }
        return AppControlCapabilities(
            preference = pref,
            rootReady = rootReady,
            shizukuReady = shizukuReady,
            effectiveBackend = effective,
            canClearCache = effective == ShellBackend.ROOT ||
                (effective == ShellBackend.SHIZUKU && sdkInt >= 30),
        )
    }
}
```

`AppProtection.kt`:

```kotlin
package dev.robin.privacify.domain.apps

enum class AppAction { UNINSTALL, FREEZE, CLEAR_DATA, CLEAR_CACHE, FORCE_STOP, EXPORT, OPEN_INFO }

data class ProtectionContext(
    val selfPackage: String,
    val launcherPackage: String?,
    val criticalPackages: Set<String> = DEFAULT_CRITICAL,
) {
    companion object {
        val DEFAULT_CRITICAL = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.permissioncontroller",
        )
    }
}

fun isActionBlocked(packageName: String, action: AppAction, context: ProtectionContext): Boolean {
    val mutating = action != AppAction.EXPORT && action != AppAction.OPEN_INFO
    if (!mutating) return false
    return packageName == context.selfPackage ||
        packageName == context.launcherPackage ||
        packageName in context.criticalPackages
}
```

`AppControlPolicy.kt`:

```kotlin
package dev.robin.privacify.domain.apps

enum class UninstallMode { DIALOG, SHELL }

object AppControlPolicy {
    fun uninstallMode(capabilities: AppControlCapabilities): UninstallMode =
        if (capabilities.effectiveBackend == ShellBackend.NONE) UninstallMode.DIALOG else UninstallMode.SHELL

    fun isSilentInstallAvailable(capabilities: AppControlCapabilities): Boolean =
        capabilities.effectiveBackend != ShellBackend.NONE
}
```

- [ ] **Step 4: Run the tests again**

Run the same command as Step 2.
Expected: PASS (3 test classes).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/domain/apps/AppControl.kt app/src/main/java/dev/robin/privacify/domain/apps/AppCapabilities.kt app/src/main/java/dev/robin/privacify/domain/apps/AppProtection.kt app/src/main/java/dev/robin/privacify/domain/apps/AppControlPolicy.kt app/src/test/java/dev/robin/privacify/domain/apps/
git commit -m "feat(app-control): add the domain contract, capabilities and protection rules"
```

---

### Task 3: Privileged repository and provider

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/data/apps/ShellRunner.kt`
- Create: `app/src/main/java/dev/robin/privacify/data/apps/AndroidAppControlRepository.kt`
- Create: `app/src/main/java/dev/robin/privacify/core/provider/AppControlProvider.kt`
- Test: none beyond Task 1/2 parsers; this task is verified by compilation and Task 11.

**Interfaces:**
- Consumes: `AppControlRepository`, `AppCapabilities.resolve`, `AppControlPolicy`, `AppControlCommands`, `parsePmOutcome`, `AppOpsMode`, `ProtectionContext`.
- Produces: `AppControlProvider.get(context): AppControlRepository`, `ShellRunner` and `ShellUtilsRunner`.

- [ ] **Step 1: Add the shell runner seam**

```kotlin
package dev.robin.privacify.data.apps

import dev.robin.privacify.pro.utils.ShellUtils

interface ShellRunner {
    fun preference(): String
    fun isRootAvailable(): Boolean
    fun isShizukuReady(): Boolean
    fun run(command: String): String
}

class ShellUtilsRunner : ShellRunner {
    override fun preference(): String = ShellUtils.shellTypePreference
    override fun isRootAvailable(): Boolean = try { ShellUtils.isRootAvailable() } catch (_: Exception) { false }
    override fun isShizukuReady(): Boolean = try { ShellUtils.isShizukuReady() } catch (_: Exception) { false }
    override fun run(command: String): String = try { ShellUtils.runCommandWithFallbackOutput(command) } catch (_: Exception) { "" }
}
```

- [ ] **Step 2: Implement `AndroidAppControlRepository` for privileged actions**

Constructor: `class AndroidAppControlRepository(context: Context, private val shell: ShellRunner = ShellUtilsRunner()) : AppControlRepository`.

Behaviour to implement exactly:

- `capabilities` starts from `AppCapabilities.resolve(shell.preference(), null, shell.isShizukuReady(), Build.VERSION.SDK_INT)` and is a `MutableStateFlow`.
- `refreshCapabilities(probeRoot)` runs on `Dispatchers.IO`, reads `shell.preference()`, `shell.isShizukuReady()`, and only calls `shell.isRootAvailable()` when `probeRoot` is true; keep the previous `rootReady` otherwise. Update the flow.
- `ensurePrivileged()` calls `refreshCapabilities(probeRoot = true)` and returns `AppActionResult.Success("")` when `effectiveBackend != NONE`, else `NeedsPrivilege("This action needs root or Shizuku")`.
- Resolve `ProtectionContext` once in `init` with `context.packageName`, the launcher via `PackageManager.resolveActivity(Intent(ACTION_MAIN).addCategory(CATEGORY_HOME), MATCH_DEFAULT_ONLY)?.activityInfo?.packageName`, and `ProtectionContext.DEFAULT_CRITICAL`.
- Every mutating method: run inside a private `Mutex`, on `Dispatchers.IO`, call `isActionBlocked` and return `Unsupported("Protected app")` when blocked, then `ensurePrivileged()` semantics (probe root on attempt), then run the command with `shell.run`, parse `parsePmOutcome`, and verify:
  - `freeze`: read `packageManager.getApplicationInfo(pkg, 0).enabled`; expected `!freeze`; message "App frozen"/"App unfrozen".
  - `clearCache`: require `capabilities.value.canClearCache`; otherwise `Unsupported("Clearing cache needs root on this Android version")`; on API 30+ verify `PmOutcome.Success`, but on the API 26–29 root `rm -rf` path accept empty output as success because `rm` prints nothing; message "Cache cleared".
  - `clearData`: verify `PmOutcome.Success`; message "App data cleared".
  - `forceStop`: verify nothing — `am force-stop` prints no output, so a `PmOutcome` check would fail on every device; return `Success("Force-stop requested")` per the spec's "best effort; report requested".
  - `uninstall`: if `AppControlPolicy.uninstallMode(capabilities.value) == DIALOG`, start `Intent(ACTION_DELETE, Uri.parse("package:$pkg"))` with `FLAG_ACTIVITY_NEW_TASK` and return `Requested("Uninstall requested")`. Otherwise run `pm uninstall`, and if it fails and the app is disabled, run `unfreeze` and retry once, then verify `getPackageInfo` throws `NameNotFoundException`; message "App uninstalled".
- `sensorAccess(pkg)`: privileged only; run `appops get $pkg CAMERA`, return `null` when the backend is unavailable or the mode is unknown, `true` for `IGNORE`, `false` for `ALLOW`/`DEFAULT`.
- `setSensorAccess(pkg, blocked)`: privileged; run `AppControlCommands.sensorAccess`, then re-read `sensorAccess(pkg)` and succeed only when it matches; message "Sensor access blocked"/"Sensor access restored".
- `revokePermissions(pkg)`: read `PackageInfo` with `GET_PERMISSIONS`, keep requested permissions whose flags contain `REQUESTED_PERMISSION_GRANTED`, filter to `dangerous` via `getPermissionInfo(...).protectionLevel and PROTECTION_DANGEROUS != 0`, run `pm revoke` per permission, re-read and succeed when none remain granted; message "Revoked N permissions".
- `setSensorAccess` and `revokePermissions` also return `Unsupported("Protected app")` when `pkg == context.packageName`: the spec's "Privacify itself is blocked for mutating actions" covers them even though the matrix only lists the four batch actions.
- `failureOrUnknown(prefix, output)` helper: `PmOutcome.Failure(reason)` → `Failure("$prefix: $reason")`, `Unknown` → `Failure("$prefix: no response")`.

- [ ] **Step 3: Add the provider**

```kotlin
package dev.robin.privacify.core.provider

import android.content.Context
import dev.robin.privacify.data.apps.AndroidAppControlRepository
import dev.robin.privacify.domain.apps.AppControlRepository

object AppControlProvider {
    @Volatile private var instance: AppControlRepository? = null

    fun get(context: Context): AppControlRepository =
        instance ?: synchronized(this) {
            instance ?: AndroidAppControlRepository(context.applicationContext).also { instance = it }
        }
}
```

- [ ] **Step 4: Compile**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL (install/export may return `Unsupported` placeholders in this task; Task 4 fills them).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/data/apps/ShellRunner.kt app/src/main/java/dev/robin/privacify/data/apps/AndroidAppControlRepository.kt app/src/main/java/dev/robin/privacify/core/provider/AppControlProvider.kt
git commit -m "feat(app-control): add the privileged repository and provider"
```

---

### Task 4: Install, export and FileProvider

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/data/apps/ApkExporter.kt`
- Modify: `app/src/main/java/dev/robin/privacify/data/apps/AndroidAppControlRepository.kt`
- Create: `app/src/main/res/xml/file_paths.xml`
- Modify: `app/src/main/AndroidManifest.xml`
- Test: `app/src/test/java/dev/robin/privacify/data/apps/ApkExporterTest.kt`

**Interfaces:**
- Consumes: `ExportedApk`, `AppControlRepository.installApk/exportApk`.
- Produces: `ApkExporter(context).export(packageName): Result<ExportedApk>`, `exportFileName(packageName, splitBundle)`, `shareSubject(appLabel, splitBundle)`, `isSplitApp(splitSourceDirs)`.

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkExporterTest {
    @Test fun plainAppsExportAnApk() {
        assertEquals("com.example.app.apk", exportFileName("com.example.app", false))
    }

    @Test fun splitAppsExportAnApksBundle() {
        assertEquals("com.example.app.apks", exportFileName("com.example.app", true))
    }

    @Test fun bundleSubjectSaysItIsASplitBundle() {
        assertTrue(shareSubject("Example", true).contains("split"))
        assertEquals("Example", shareSubject("Example", false))
    }

    @Test fun anAppIsSplitWhenItHasSplitApks() {
        assertFalse(isSplitApp(null))
        assertFalse(isSplitApp(emptyArray()))
        assertTrue(isSplitApp(arrayOf("/data/app/x/split_config.arm64.apk")))
    }
}
```

- [ ] **Step 2: Run it and confirm it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.data.apps.ApkExporterTest"`
Expected: FAIL — unresolved `exportFileName`.

- [ ] **Step 3: Implement the exporter**

`ApkExporter.kt`:

```kotlin
package dev.robin.privacify.data.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.core.content.FileProvider
import dev.robin.privacify.domain.apps.ExportedApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal fun exportFileName(packageName: String, splitBundle: Boolean): String =
    if (splitBundle) "$packageName.apks" else "$packageName.apk"

internal fun shareSubject(appLabel: String, splitBundle: Boolean): String =
    if (splitBundle) "$appLabel (split APK bundle)" else appLabel

internal fun isSplitApp(splitSourceDirs: Array<String>?): Boolean = !splitSourceDirs.isNullOrEmpty()

class ApkExporter(private val context: Context) {
    suspend fun export(packageName: String): Result<ExportedApk> = withContext(Dispatchers.IO) {
        try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            val base = File(info.sourceDir)
            val splits = info.splitSourceDirs.orEmpty().map(::File).filter { it.isFile }
            val dir = File(context.cacheDir, "share").apply {
                deleteRecursively()
                mkdirs()
            }
            val out = File(dir, exportFileName(packageName, splits.isNotEmpty()))
            if (splits.isEmpty()) {
                base.copyTo(out, overwrite = true)
            } else {
                ZipOutputStream(out.outputStream()).use { zip ->
                    (listOf(base) + splits).forEach { apk ->
                        zip.putNextEntry(ZipEntry(apk.name))
                        apk.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", out)
            Result.success(ExportedApk(uri, splits.isNotEmpty()))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
```

- [ ] **Step 4: Wire install/export in the repository**

In `AndroidAppControlRepository`:

- `exportApk(pkg)` delegates to `ApkExporter(context).export(pkg)`.
- `installApk(uri, silent)`:
  - ask the `ContentResolver` for the display name; if it does not end in `.apk` (case-insensitive) return `Unsupported("Split APK bundles aren't supported yet. Pick a single .apk file.")` before copying anything;
  - copy the stream to `cacheDir/install/picked.apk`;
  - read the package via `packageManager.getPackageArchiveInfo(path, 0)?.packageName`; refuse `context.packageName` and unknown packages with `Failure("Not a valid APK")`;
  - if `!silent || !AppControlPolicy.isSilentInstallAvailable(capabilities.value)` start `ACTION_VIEW` with the FileProvider URI, APK mime and `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK`, return `Requested("Installer opened")`;
  - otherwise: root → `pm install -r <cache path>`; Shizuku → copy the file to `getExternalFilesDir("install-tmp")`, `pm install -r <that path>`, delete after;
  - verify the package exists and its `longVersionCode` changed or the package is new; on failure return the parsed `pm` reason.
- `appInfoIntent(pkg)` returns `Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(FLAG_ACTIVITY_NEW_TASK)`.

- [ ] **Step 5: Add the FileProvider and permissions**

`res/xml/file_paths.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="share" path="share/" />
    <cache-path name="install" path="install/" />
</paths>
```

Manifest additions inside `<application>` and before it:

```xml
<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
<uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />
...
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

- [ ] **Step 6: Run the exporter test and build both variants**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.data.apps.ApkExporterTest" assembleDebug assembleProDebug`
Expected: tests PASS, both builds SUCCESSFUL.

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/data/apps/ApkExporter.kt app/src/main/java/dev/robin/privacify/data/apps/AndroidAppControlRepository.kt app/src/main/res/xml/file_paths.xml app/src/main/AndroidManifest.xml app/src/test/java/dev/robin/privacify/data/apps/ApkExporterTest.kt
git commit -m "feat(app-control): install APKs and export complete APK sets"
```

---

### Task 5: Frozen state and package-change refreshes

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/domain/apps/AppPrivacyInfo.kt`
- Create: `app/src/main/java/dev/robin/privacify/data/apps/PackageChanges.kt`
- Modify: `app/src/main/java/dev/robin/privacify/data/apps/SystemPermissionScanner.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt` (`refresh()`)
- Modify: `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsViewModel.kt` (`refresh()`)
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt`, `AppListScreen.kt`, `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt` (`LifecycleEventEffect`)
- Test: `app/src/test/java/dev/robin/privacify/data/apps/PackageChangesTest.kt`

**Interfaces:**
- Produces: `AppPrivacyInfo.enabled: Boolean`, `packageEventRequiresRefresh(action: String?): Boolean`.

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.data.apps

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageChangesTest {
    @Test fun installUninstallAndChangeRefreshTheList() {
        listOf(
            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REMOVED,
            Intent.ACTION_PACKAGE_REPLACED,
            Intent.ACTION_PACKAGE_CHANGED,
        ).forEach { assertTrue(packageEventRequiresRefresh(it)) }
    }

    @Test fun unrelatedActionsDoNotRefresh() {
        assertFalse(packageEventRequiresRefresh(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(packageEventRequiresRefresh(null))
    }
}
```

- [ ] **Step 2: Run it and confirm it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.data.apps.PackageChangesTest"`
Expected: FAIL — unresolved `packageEventRequiresRefresh`.

- [ ] **Step 3: Implement the helper and the scanner changes**

`PackageChanges.kt`:

```kotlin
package dev.robin.privacify.data.apps

import android.content.Intent

internal fun packageEventRequiresRefresh(action: String?): Boolean = when (action) {
    Intent.ACTION_PACKAGE_ADDED,
    Intent.ACTION_PACKAGE_REMOVED,
    Intent.ACTION_PACKAGE_REPLACED,
    Intent.ACTION_PACKAGE_CHANGED -> true
    else -> false
}
```

`AppPrivacyInfo`: add `val enabled: Boolean = true` as the last property.

`SystemPermissionScanner`:

- Add `enabled = appInfo.enabled` in the constructed `AppPrivacyInfo`.
- In `init`, register a receiver with the application context:

```kotlin
ContextCompat.registerReceiver(
    context,
    object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (packageEventRequiresRefresh(intent?.action)) {
                scope.launch { loadInstalledApps() }
            }
        }
    },
    IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_REPLACED)
        addAction(Intent.ACTION_PACKAGE_CHANGED)
        addDataScheme("package")
    },
    ContextCompat.RECEIVER_NOT_EXPORTED,
)
```

- [ ] **Step 4: Refresh on resume**

The broadcast can be missed while a system installer or uninstall dialog owns the screen, so add a resume hook:

- `AppsViewModel` and `AnalyticsViewModel`: `fun refresh() { viewModelScope.launch { scanner.refresh() } }`.
- In `AppsScreen`, `AppListScreen` and `AnalyticsScreen`: `LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }` (`androidx.lifecycle.compose.LifecycleEventEffect`, already available via `androidx-lifecycle-runtime-compose`).

This is the recovery path after `ACTION_DELETE` and the system installer, which return before the package state changes.

- [ ] **Step 5: Run the test and build**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.data.apps.PackageChangesTest" assembleDebug`
Expected: PASS, BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/domain/apps/AppPrivacyInfo.kt app/src/main/java/dev/robin/privacify/data/apps/PackageChanges.kt app/src/main/java/dev/robin/privacify/data/apps/SystemPermissionScanner.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsViewModel.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt app/src/test/java/dev/robin/privacify/data/apps/PackageChangesTest.kt
git commit -m "feat(app-control): track frozen state and refresh on package changes"
```

---

### Task 6: Selection rules and the batch coordinator

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/domain/apps/AppSelection.kt`
- Create: `app/src/main/java/dev/robin/privacify/data/apps/AppControlCoordinator.kt`
- Test: `app/src/test/java/dev/robin/privacify/domain/apps/AppSelectionTest.kt`

**Interfaces:**
- Consumes: `AppPrivacyInfo`, `AppControlRepository`, `AppActionResult`.
- Produces: `FreezePlan(freeze, packages)`, `freezePlan(apps, selected)`, `BatchAction`, `BatchState`, `AppControlCoordinator` with `state/start/cancel/dismiss`, `batchSummary(state): String`.

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.domain.apps

import dev.robin.privacify.data.apps.BatchAction
import dev.robin.privacify.data.apps.BatchState
import dev.robin.privacify.data.apps.batchSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSelectionTest {
    private fun app(pkg: String, enabled: Boolean) = AppPrivacyInfo(
        packageName = pkg,
        appName = pkg,
        riskLevel = AppRiskLevel.Low,
        permissionsSummary = "",
        permissionIcons = emptyList(),
        enabled = enabled,
    )

    @Test fun mixedSelectionFreezesOnlyEnabledApps() {
        val plan = freezePlan(listOf(app("a", true), app("b", false)), setOf("a", "b"))!!
        assertTrue(plan.freeze)
        assertEquals(listOf("a"), plan.packages)
    }

    @Test fun allFrozenSelectionUnfreezesEverything() {
        val plan = freezePlan(listOf(app("a", false), app("b", false)), setOf("a", "b"))!!
        assertFalse(plan.freeze)
        assertEquals(setOf("a", "b"), plan.packages.toSet())
    }

    @Test fun emptyOrUnknownSelectionProducesNoPlan() {
        assertNull(freezePlan(listOf(app("a", true)), emptySet()))
        assertNull(freezePlan(listOf(app("a", true)), setOf("missing")))
    }
}
```

Also add to the same file (or a second test) for the summary:

```kotlin
@Test fun summaryReportsDoneAndFailedCounts() {
    val state = BatchState(running = false, action = BatchAction.FREEZE, total = 3, completed = 3, failures = listOf("b: no response"))
    assertEquals("2 done · 1 failed", batchSummary(state))
}
```

- [ ] **Step 2: Run it and confirm it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.domain.apps.AppSelectionTest"`
Expected: FAIL — unresolved `freezePlan`, `BatchState`.

- [ ] **Step 3: Implement selection and the coordinator**

`AppSelection.kt`:

```kotlin
package dev.robin.privacify.domain.apps

data class FreezePlan(val freeze: Boolean, val packages: List<String>)

fun freezePlan(apps: List<AppPrivacyInfo>, selected: Set<String>): FreezePlan? {
    val targets = apps.filter { it.packageName in selected }
    if (targets.isEmpty()) return null
    return if (targets.all { !it.enabled }) {
        FreezePlan(freeze = false, packages = targets.map { it.packageName })
    } else {
        val enabled = targets.filter { it.enabled }.map { it.packageName }
        if (enabled.isEmpty()) null else FreezePlan(freeze = true, packages = enabled)
    }
}
```

`AppControlCoordinator.kt`:

```kotlin
package dev.robin.privacify.data.apps

import dev.robin.privacify.domain.apps.AppActionResult
import dev.robin.privacify.domain.apps.AppControlRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicBoolean

enum class BatchAction { UNINSTALL, FREEZE, CLEAR_CACHE, FORCE_STOP }

data class BatchState(
    val running: Boolean = false,
    val action: BatchAction? = null,
    val total: Int = 0,
    val completed: Int = 0,
    val currentPackage: String? = null,
    val failures: List<String> = emptyList(),
    val finished: Boolean = false,
)

fun batchSummary(state: BatchState): String {
    val done = state.completed - state.failures.size
    return if (state.failures.isEmpty()) "$done done" else "$done done · ${state.failures.size} failed"
}

class AppControlCoordinator(private val repository: AppControlRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cancelling = AtomicBoolean(false)
    private val mutableState = MutableStateFlow(BatchState())
    val state: StateFlow<BatchState> = mutableState

    fun start(action: BatchAction, packages: List<String>, freeze: Boolean = true) { ... }

    // start(): set running state, then for each package check cancelling,
    // call the matching repository method, count failures with
    // "pkg: message", update progress, and finish with finished = true.
    // UNINSTALL, CLEAR_CACHE, FORCE_STOP map to their repository calls;
    // FREEZE calls freeze(pkg, freeze).

    fun cancel() { cancelling.set(true) }
    fun dismiss() { mutableState.value = BatchState() }
}
```

Implement `start` with an internal `Job`, guard against a second start while running, and reset `cancelling` at the start.

- [ ] **Step 4: Run the tests again**

Run the same command as Step 2.
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/domain/apps/AppSelection.kt app/src/main/java/dev/robin/privacify/data/apps/AppControlCoordinator.kt app/src/test/java/dev/robin/privacify/domain/apps/AppSelectionTest.kt
git commit -m "feat(app-control): add deterministic selection rules and a batch coordinator"
```

---

### Task 7: App detail view-model and result policy

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/presentation/apps/AppActionResultUi.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailViewModel.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt` (only `PermissionDetail` gains `permission`, and `AppDetailInfo` gains `enabled`)
- Test: `app/src/test/java/dev/robin/privacify/presentation/apps/AppActionResultUiTest.kt`

**Interfaces:**
- Consumes: `AppControlRepository`, `AppControlProvider`, `SystemPermissionScanner`.
- Produces: `AppActionResultUi(toast, pendingReason, refresh, closeSheet)`, `uiForActionResult(result)`, `AppDetailViewModel.perform(actionId)`, `pending: StateFlow<String?>`, `pendingReason: StateFlow<String?>`, `capabilities`, `sensorBlocked`, `onPendingPrivilege`, `dismissPending`, `onOpen`.

- [ ] **Step 1: Write the failing test**

```kotlin
package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppActionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppActionResultUiTest {
    @Test fun successRefreshesAndToasts() {
        val ui = uiForActionResult(AppActionResult.Success("App frozen"))
        assertEquals("App frozen", ui.toast)
        assertTrue(ui.refresh)
        assertFalse(ui.closeSheet)
    }

    @Test fun requestedDoesNotOptimisticallyRefresh() {
        val ui = uiForActionResult(AppActionResult.Requested("Uninstall requested"))
        assertEquals("Uninstall requested", ui.toast)
        assertFalse(ui.refresh)
        assertTrue(ui.closeSheet)
    }

    @Test fun needsPrivilegeKeepsTheActionPending() {
        val ui = uiForActionResult(AppActionResult.NeedsPrivilege("Freezing needs root"))
        assertEquals(null, ui.toast)
        assertEquals("Freezing needs root", ui.pendingReason)
    }

    @Test fun failuresAndUnsupportedOnlyToast() {
        assertEquals("Blocked", uiForActionResult(AppActionResult.Unsupported("Blocked")).toast)
        assertEquals("No response", uiForActionResult(AppActionResult.Failure("No response")).toast)
    }
}
```

- [ ] **Step 2: Run it and confirm it fails**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.presentation.apps.AppActionResultUiTest"`
Expected: FAIL — unresolved `uiForActionResult`.

- [ ] **Step 3: Implement the result mapping and the view-model**

`AppActionResultUi.kt`:

```kotlin
package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppActionResult

data class AppActionResultUi(
    val toast: String? = null,
    val pendingReason: String? = null,
    val refresh: Boolean = false,
    val closeSheet: Boolean = false,
)

fun uiForActionResult(result: AppActionResult): AppActionResultUi = when (result) {
    is AppActionResult.Success -> AppActionResultUi(toast = result.message, refresh = true)
    is AppActionResult.Requested -> AppActionResultUi(toast = result.message, closeSheet = true)
    is AppActionResult.NeedsPrivilege -> AppActionResultUi(pendingReason = result.reason)
    is AppActionResult.Unsupported -> AppActionResultUi(toast = result.message)
    is AppActionResult.Failure -> AppActionResultUi(toast = result.message)
}
```

`AppDetailViewModel` rewrite:

- Constructor: `(packageName: String, appContext: Context, packageManager: PackageManager, repository: AppControlRepository, scanner: PermissionScanner)`. `appContext` is stored (not a leak: the factory passes `applicationContext`) and is only used to start intents.
- Keep `state`, `actionResult`, `clearActionResult`, `loadAppDetails` (add `enabled = pkgInfo.applicationInfo.enabled`, and `PermissionDetail(permission = perm, name = shortName, ...)`).
- Remove `RootManager`, `isRooted`; expose `capabilities: StateFlow<AppControlCapabilities> = repository.capabilities`.
- Add `sensorBlocked = MutableStateFlow<Boolean?>(null)`; `pending = MutableStateFlow<String?>(null)`; `pendingReason = MutableStateFlow<String?>(null)`.
- `onOpen()`: launch `repository.refreshCapabilities(false)` and `sensorBlocked.value = repository.sensorAccess(packageName)`.
- `perform(actionId)` dispatches: `uninstall`, `freeze` (uses current `state.value?.enabled` → `freeze = enabled`), `clear_cache`, `clear_data`, `force_stop`, `share`, `open_info`, `sensor`, `revoke`.
  - `share`: `repository.exportApk` → on success set `_shareRequest.value = ExportedApk` (add `val shareRequest: StateFlow<ExportedApk?>` and `clearShareRequest()`); failure → toast.
  - `open_info`: `appContext.startActivity(repository.appInfoIntent(packageName))` (the intent already carries `FLAG_ACTIVITY_NEW_TASK`).
  - Others: `val ui = uiForActionResult(repository.xxx())`; apply toast; if `ui.pendingReason != null` set `pending = actionId` and `pendingReason`; if `ui.closeSheet` set `closeSheet.value = true` (add `val closeSheet: StateFlow<Boolean>`, `ackClose()`); if `ui.refresh` reload.
- `onPendingPrivilege()`: call `repository.refreshCapabilities(probeRoot = true)`; if `capabilities.value.effectiveBackend != NONE` re-run `perform(pending)`, clear pending.
- The view-model collects `repository.capabilities` for its lifetime and auto-retries a pending action the moment `effectiveBackend != NONE` and `pending != null`. This is what makes the Shizuku grant work: the permission result arrives *after* the tap, so `refreshCapabilities` must also run when `MainActivity`'s Shizuku listener fires (it already refreshes `RootManagerProvider`; make it call `AppControlProvider.get(context).refreshCapabilities(false)` too, which the collector then turns into the retry).
- `dismissPending()` clears both.
- Factory builds `AppControlProvider.get(context)` and `SystemPermissionScanner.getInstance(context)`.

- [ ] **Step 4: Run the test and build**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests "dev.robin.privacify.presentation.apps.AppActionResultUiTest" assembleDebug`
Expected: PASS, BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/AppActionResultUi.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailViewModel.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt app/src/test/java/dev/robin/privacify/presentation/apps/AppActionResultUiTest.kt
git commit -m "feat(app-control): drive app detail actions from the repository"
```

---

### Task 8: Privilege request sheet

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/presentation/apps/PrivilegeRequestSheet.kt`

**Interfaces:**
- Consumes: `AppControlCapabilities`, `ShellBackend`, `MainActivity.requestShizukuPermission()`, Petal components.
- Produces: `PrivilegeRequestSheet(reason, capabilities, onGrantShizuku, onCheckRoot, onOpenShellSettings, onDismiss)`.

- [ ] **Step 1: Write the composable**

Use `PetalBottomSheet` with:

- a title "Root or Shizuku needed" and the `reason` as body,
- a `PetalRowGroup` with two `PetalActionRow`-style rows:
  - Shizuku — subtitle from `capabilities.shizukuReady` ("Ready") or "Permission not granted"; row action calls `onGrantShizuku`.
  - Root — subtitle "Ready" / "Not granted" / "Not checked" from `capabilities.rootReady`; action calls `onCheckRoot`.
- a `PetalOutlinedButton("Open shell settings")` calling `onOpenShellSettings`.
- dismiss through the sheet's `onDismiss`.

Keep the row copy exactly: "Shizuku", "Root", "Grant Shizuku", "Check root", "Open shell settings".

- [ ] **Step 2: Build**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/PrivilegeRequestSheet.kt
git commit -m "feat(app-control): add the privilege request sheet"
```

---

### Task 9: App detail management UI

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt`

**Interfaces:**
- Consumes: `AppDetailViewModel` state, `PrivilegeRequestSheet`, `PetalActionRow`, `PetalDialog`.
- Produces: no new public API; the sheet and route share one stateful composable.

- [ ] **Step 1: Add the shared stateful detail composable**

Replace the duplicated route/sheet bodies with one private composable used by both:

```kotlin
@Composable
private fun StatefulAppDetail(
    viewModel: AppDetailViewModel,
    onDismiss: () -> Unit,
)
```

It collects `state`, `capabilities`, `sensorBlocked`, `pendingReason`, `shareRequest`, `closeSheet`; shows toasts for `actionResult`; calls `viewModel.onOpen()` in `LaunchedEffect(Unit)`; launches the share chooser when `shareRequest != null`; calls `onDismiss` when `closeSheet`; and renders the content.

- [ ] **Step 2: Pass capabilities and state into the content**

`AppDetailContent(app, capabilities, sensorBlocked, onAction)`; `AdvancedControls` uses `capabilities` instead of `isRooted`.

Identity card: when `app.enabled == false`, show a "Frozen" pill next to the risk marker.

- [ ] **Step 3: Add the Manage section**

Above Advanced, a `PetalSection` with `PetalRowGroup` rows:

- Freeze/Unfreeze — title `if (app.enabled) "Freeze app" else "Unfreeze app"`, subtitle "Suspend until you unfreeze it", action `"freeze"`.
- Force stop — "Stop the app now", action `"force_stop"`.
- Clear cache — "Delete temporary files", action `"clear_cache"`.
- Clear data — "Delete all app data", action `"clear_data"`, error tint.
- Uninstall — "Remove this app", action `"uninstall"`, error tint.
- Share APK — "Send the APK file", action `"share"`.
- Open app info — "System app settings", action `"open_info"`.

- [ ] **Step 4: Confirmations and privilege wiring**

- A single `pendingConfirm: String?` state; for `clear_data` and `uninstall` show a `PetalDialog` naming the app and package with Cancel/Confirm. Confirm calls `viewModel.perform(id)`.
- When `pendingReason != null`, show `PrivilegeRequestSheet`; `onGrantShizuku` calls `MainActivity.instance?.requestShizukuPermission()` (the view-model retries automatically when the grant lands); `onCheckRoot` calls `viewModel.onPendingPrivilege()`; `onOpenShellSettings` opens the shell section route if one exists, otherwise Settings (`"settings"`) with a toast.
- `onDismiss` clears via `viewModel.dismissPending()`.

- [ ] **Step 5: Advanced section**

Keep "Force revoke permissions" but call `"revoke"` (the view-model now revokes raw permissions). Replace the one-way sensor row with `if (sensorBlocked == true) "Restore sensor access" else "Block sensor access"` calling `"sensor"`.

- [ ] **Step 6: Build and verify on device**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug`
Install, open an app detail sheet, and confirm: Manage rows render, a destructive row shows the dialog, a privileged row on a no-backend state opens the privilege sheet, the Frozen pill appears after a freeze.

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt
git commit -m "feat(app-control): add the app detail manage section"
```

---

### Task 10: Apps list selection, batch bar and APK install

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt`

**Interfaces:**
- Consumes: `AppControlCoordinator`, `BatchAction`, `BatchState`, `freezePlan`, `AppControlPolicy`, `ProtectionContext`, `AppControlProvider`, `PrivilegeRequestSheet`.
- Produces: `AppsUiState(selectionMode, selected)`, `AppsViewModel` selection/batch methods, `AppRow` long-press parameters.

- [ ] **Step 1: Extend the view-model**

`AppsUiState` adds `selectionMode: Boolean = false` and `selected: Set<String> = emptySet()`.

Constructor: `(scanner: PermissionScanner, repository: AppControlRepository, coordinator: AppControlCoordinator, protection: ProtectionContext)`.

Methods:

- `enterSelection(pkg)` — ignore protected packages; sets mode and `selected = setOf(pkg)`.
- `toggleSelection(pkg)` — ignore protected; adds/removes.
- `exitSelection()` — clears both.
- `filteredApps` keeps protecting nothing; the row renders disabled for protected when in selection mode.
- `batchState: StateFlow<BatchState> = coordinator.state`.
- `pendingBatch: MutableStateFlow<BatchAction?>(null)` and `pendingBatchReason`.
- `startBatch(action: BatchAction)` — builds the target list:
  - `FREEZE`: `freezePlan(state.apps, selected)`; if null return; call `coordinator.start(FREEZE, plan.packages, plan.freeze)`.
  - others: selected packages.
  - Before privileged work, launch `repository.refreshCapabilities(true)`; if `effectiveBackend == NONE`, set `pendingBatch` and reason "This batch needs root or Shizuku"; otherwise start.
- `onBatchPrivilege()` — refresh capabilities; if ready, re-run the pending batch; clear pending. Also collect `repository.capabilities` in `init` and start the pending batch automatically once a backend becomes available, so a Shizuku grant that lands after the tap still runs the batch.
- `dismissBatchPrivilege()`.
- `dismissBatchResult()` — coordinator.dismiss(); exitSelection().

Factory builds `AppControlProvider.get(context)`, `AppControlCoordinator(repository)`, and a `ProtectionContext` with the launcher package resolved once.

- [ ] **Step 2: Extend `AppRow`**

```kotlin
internal fun AppRow(
    app: AppPrivacyInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
)
```

Use `Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)` (add `@OptIn(ExperimentalFoundationApi::class)` when the compiler requires it). Trailing: when `selectionMode`, `Icons.Filled.CheckCircle`/`Icons.Outlined.RadioButtonUnchecked`; otherwise the Frozen pill (when `!app.enabled`) followed by the risk badge.

- [ ] **Step 3: Install action in the header**

Add to `PetalHeader(actions = { IconButton(onClick = { pickApk.launch(APK_MIME_TYPES) }) { Icon(Icons.Outlined.InstallMobile, contentDescription = "Install APK") } })`.

`APK_MIME_TYPES = arrayOf("application/vnd.android.package-archive", "application/octet-stream")`.

`rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::onApkPicked) }`.

`vm.installChoice: StateFlow<Uri?>`; when non-null show a `PetalDialog` with "Install with system installer" and "Install silently" buttons; both call `viewModel.install(uri, silent)` and clear the choice.

- [ ] **Step 4: Selection mode in the Apps screen**

- Long-press an `AppRow` calls `viewModel.enterSelection(pkg)`; in selection mode tap toggles.
- Header subtitle becomes "N selected" and the actions slot shows a close (`Icons.Filled.Close`) calling `exitSelection`.
- Risk filter chips stay visible but selection persists.
- After the list, when `selectionMode`, render `BatchActionBar` (new private composable in `AppsScreen.kt`): count, close, four icon buttons (Uninstall `Icons.Outlined.Delete`, Freeze/Unfreeze `Icons.Outlined.Block`/`Icons.Outlined.LockOpen`, Clear cache `Icons.Outlined.CleaningServices`, Force stop `Icons.Outlined.StopCircle`). The freeze button is enabled only when `freezePlan(...) != null`. Disable all while `batchState.running`; show a `LinearProgressIndicator` and a Cancel button during a run.
- When `pendingBatchReason != null`, show `PrivilegeRequestSheet` and wire the same grant/check actions to `viewModel.onBatchPrivilege()`.
- When `batchState.finished`, show a `PetalDialog` with `batchSummary(batchState)` and a list of up to five failure lines; dismiss calls `dismissBatchResult()`.
- System back exits selection mode when active (use `BackHandler(enabled = state.selectionMode) { exitSelection() }`).

- [ ] **Step 5: AppListScreen rows**

Pass `onLongClick = null` and defaults so `AppListScreen` keeps compiling; no batch mode there. Frozen pill shows automatically through `AppRow`.

- [ ] **Step 6: Build and verify on device**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug assembleProDebug`
Install and check: long-press enters selection, mixed selection shows "Freeze", batch bar runs a cache clear, summary appears, install opens the picker, frozen apps show the pill, back exits selection.

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt
git commit -m "feat(app-control): add batch selection and APK install to the apps list"
```

---

### Task 11: Full verification and polish

**Files:**
- Modify: none expected; fix whatever the verification finds.

- [ ] **Step 1: Run the complete build and test suite**

Run: `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug assembleProDebug`
Expected: BUILD SUCCESSFUL; all unit tests pass (96 existing + new ones).

- [ ] **Step 2: Verify on the Redmi**

Install the pro debug APK and check, in order: uninstall via the system dialog and confirm the row disappears on return; freeze/unfreeze round trip with the pill and read-back; clear cache with a before/after size; clear data; force stop; share APK for a normal app and a split app; install a fresh APK and an update through the system installer; silent install with root; a batch of mixed apps with a failure line; the privilege sheet on Shizuku and on no backend.

- [ ] **Step 3: Fix regressions**

For each failure, fix, rebuild, and re-test. Do not mark the task complete while a listed check fails.

- [ ] **Step 4: Commit the fixes**

```bash
git add -A
git commit -m "fix(app-control): address verification findings"
```

Only commit if Step 3 changed files.
