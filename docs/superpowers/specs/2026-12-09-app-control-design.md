# Privacify — App control (milestone 1)

Date: 2026-12-09
Status: Draft for approval

## Intent

Privacify is a privacy-first app, and the next step is full app management. This is the first of four milestones:

1. **App control** (this document) — uninstall, install, freeze/unfreeze, clear cache, clear data, force stop, share APK, open system app info, plus batch selection.
2. App information — version, UID, SDK levels, installer, dates, sizes, permission editing, app ops.
3. App internals — activities/services/receivers/providers, manifest, signatures, exported components.
4. Power tools — profiles, system-app debloater, backup/restore.

Everything that works without root runs directly. Everything that needs root or Shizuku stays available, but tapping it asks the user to enable the backend instead of showing a dead row.

## Goals

- Per-app management from the existing app detail sheet: uninstall, freeze/unfreeze, clear cache, clear data, force stop, share APK, open the system app-info page.
- Install a single APK from storage, through the system installer when unprivileged and silently when root/Shizuku is ready.
- Batch selection in the Apps list with uninstall, freeze/unfreeze, clear cache and force stop.
- One reusable privilege sheet (Shizuku permission request, root check, link to shell settings) that retries the pending action after access is granted.
- Show frozen state in the list and in app detail, and refresh state after every action, including actions completed in the system installer or uninstall dialog.
- Route the existing "Advanced · root only" actions (revoke permissions, block sensors) through the same engine, with the same privilege prompt and a way back.

## Non-goals

- System apps are not listed in this milestone; they arrive with the debloater in milestone 4.
- No new navigation destination or tab. Management lives in the existing Apps tab and app detail sheet.
- No install of APK bundles/splits (APKS, XAPK, APKM), backup/restore, component explorer, logcat, file manager or terminal.
- No changes to Auto Guard, the update checker, the theme system or the pro module.
- No new dependencies.

## Anti-goals

- Optimistic state. A frozen app must read back as frozen before the UI says so, and a dialog-based uninstall is reported as *requested*, never as done.
- A privileged command running without an explicit root/Shizuku prompt, or a shell type the user did not choose.
- Destructive actions without confirmation, or any mutating action on Privacify itself or a protected system package.
- Two sources of truth for "frozen" (UI-only state that survives a process death).

## Constraints

- Kotlin/Compose, minSdk 26, targetSdk 34, current Compose BOM. JDK 17 for builds.
- `ShellUtils` is the only privileged backend. It already handles root and Shizuku, timeouts, batching and the user's shell preference; do not spawn `su` directly anywhere.
- The free module (`privacify_free/`) owns this work so both variants get it; no pro references.
- `SystemPermissionScanner` currently returns user apps only, caches them in a `StateFlow`, and only refreshes when a caller asks.
- App detail is a `PetalBottomSheet` shared by Apps, AppList and Analytics, so changes there appear on all three.
- No FileProvider exists yet; sharing and silent install need one.
- `PACKAGE_USAGE_STATS` is already declared. `REQUEST_INSTALL_PACKAGES` and `REQUEST_DELETE_PACKAGES` are not.
- Commands must survive a device that is locked or has no backend: return a clear failure, never hang.
- On this project's Pixel OS device a locked-device `su` can stall for the command timeout, so root must never be probed as a side effect of opening a screen.

## Approaches considered

1. **One app-control engine wired into the existing screens (chosen).** A repository with two backends (system APIs, ShellUtils) behind one interface, the scanner extended with state, actions in the app detail sheet and batch selection in the Apps list. Reuses the sheet already shared by three screens and needs no new navigation.
2. **A separate "Manage" tab (rejected).** Its own list, filters and batch. Roomier, but duplicates app search and list rendering, gives two routes to the same app, and adds a fifth destination for the same first release.
3. **Tabbed App Manager detail screen first (rejected).** Rebuild app detail as Info/Actions/Permissions tabs before adding actions. Best long-term shape, but slows the requested actions and defers batch; the tabbed layout is a better fit for milestone 2, when the information exists.

App control ships in both free and Pro builds. Root and Shizuku already work in free, and the product is privacy-first, so gating basic app control would not add value. Auto Guard and the update sheet stay Pro.

## Design

### 1. Domain model

Extend `AppPrivacyInfo` with the state actions need:

```kotlin
data class AppPrivacyInfo(
    val packageName: String,
    val appName: String,
    val riskLevel: AppRiskLevel,
    val permissionsSummary: String,
    val permissionIcons: List<String>,
    val enabled: Boolean = true,   // false = frozen by the user
)
```

Sizes, versions and installer are milestone 2 and are loaded lazily there, not in the list. System apps stay filtered out of the scanner in this milestone.

Add to `domain/apps`:

```kotlin
enum class ShellBackend { ROOT, SHIZUKU, NONE }

data class AppControlCapabilities(
    val preference: String,          // "auto" | "root" | "shizuku", from ShellUtils
    val rootReady: Boolean?,         // null = not probed yet
    val shizukuReady: Boolean,
    val effectiveBackend: ShellBackend, // backend a privileged action would use right now
    val canClearCache: Boolean,      // effective backend + Android version
)

sealed interface AppActionResult {
    data class Success(val message: String) : AppActionResult
    data class Requested(val message: String) : AppActionResult  // handled by a system dialog
    data class NeedsPrivilege(val reason: String) : AppActionResult
    data class Unsupported(val message: String) : AppActionResult
    data class Failure(val message: String) : AppActionResult
}

data class ExportedApk(val uri: Uri, val splitBundle: Boolean)

interface AppControlRepository {
    val capabilities: StateFlow<AppControlCapabilities>

    /** Cheap refresh: Shizuku status and the preference. Probes root only when asked. */
    suspend fun refreshCapabilities(probeRoot: Boolean = false)

    suspend fun uninstall(packageName: String): AppActionResult       // silent when privileged
    suspend fun freeze(packageName: String, freeze: Boolean): AppActionResult
    suspend fun clearCache(packageName: String): AppActionResult
    suspend fun clearData(packageName: String): AppActionResult
    suspend fun forceStop(packageName: String): AppActionResult

    suspend fun installApk(uri: Uri, silent: Boolean): AppActionResult
    suspend fun exportApk(packageName: String): Result<ExportedApk>
    fun appInfoIntent(packageName: String): Intent

    suspend fun setSensorAccess(packageName: String, blocked: Boolean): AppActionResult
    suspend fun revokePermissions(packageName: String): AppActionResult
}
```

`AndroidAppControlRepository` implements it in `data/apps`, is an application singleton (like the scanner), and exposes the capabilities as state.

Capabilities answer "what would happen now", not "which preference is selected": with preference `shizuku` and shizuku not granted, `effectiveBackend` is `NONE` even if root works, because the user chose Shizuku. The privilege sheet still shows both backend rows, each with its own readiness, so the user can switch.

### 2. Command map

| Action | Unprivileged | Privileged (root or Shizuku) | Verified by |
|---|---|---|---|
| Uninstall | `ACTION_DELETE` package intent (system dialog) | `pm uninstall --user 0 <pkg>` | `getPackageInfo` throws `NameNotFoundException` |
| Install | `PackageInstaller` / `ACTION_VIEW` APK intent | root: `pm install -r <cache path>`; Shizuku: copy to app external files, `pm install -r <path>` | package present, version code changed (or new package) |
| Freeze | unavailable | `pm disable-user --user 0 <pkg>` | `ApplicationInfo.enabled == false`, fallback `pm list packages -d` |
| Unfreeze | unavailable | `pm enable --user 0 <pkg>` | `ApplicationInfo.enabled == true` |
| Clear cache | unavailable | API 30+: `pm clear --cache-only <pkg>`; API 26–29: root only, `rm -rf /data/user/0/<pkg>/cache/*` | command output; cached size (when usage access is granted) |
| Clear data | unavailable | `pm clear <pkg>` | output starts with `Success` |
| Force stop | unavailable (system app-info offers it) | `am force-stop <pkg>` | best effort; report "requested" |
| Share APK | export from `sourceDir` (+ splits) → cache, FileProvider chooser | same | exported file exists and is non-empty |
| App info | `ACTION_APPLICATION_DETAILS_SETTINGS` | same | n/a |
| Block sensors | unavailable | `appops set <pkg> <op> ignore/allow` for camera, mic, coarse/fine location, body sensors | re-read `appops get` |
| Revoke permissions | unavailable | `pm revoke <pkg> <raw permission>` per granted runtime permission | re-read grant state |

Rules that go with the table:

- `pm` prints `Success`/`Failure [reason]`; parse it and surface the reason verbatim in the failure message.
- A frozen app is unfrozen before uninstall when the first `pm uninstall` fails, and re-frozen if the retry also fails (OEM ROMs disagree on uninstalling disabled packages).
- Privileged install on Shizuku copies the picked file to `/sdcard/Android/data/<app>/files/install-tmp/` because shell cannot read app-private storage. If that path is not readable on a device, the fallback is a Shizuku `newProcess` with the APK streamed to stdin; the repository hides the choice.
- Clear cache is refused with `Unsupported` for Shizuku on API 26–29 rather than silently doing a data wipe.
- Force stop has no reliable read-back; the UI reports "Force-stop requested" instead of "Stopped".
- Revocation uses the raw permission name. `PermissionDetail` gains a `permission: String` field so the display label is never turned back into a permission string (the current label-to-name mapping is broken for several entries).

### 3. Capabilities, root probing and the privilege sheet

- `ShellUtils.shellTypePreference` is respected: "Auto" may use either backend, "Root"/"Shizuku" never fall back to the other.
- Cheap refresh (Shizuku binder/permission, preference) runs when the sheet opens, when the app resumes, and after a Shizuku result.
- Root is probed only when the privilege sheet opens, the user taps **Check root**, or a privileged action is attempted. Until then `rootReady` is `null` and the root row reads "Not checked".
- App detail stops using `RootManagerProvider` so opening an app no longer fires `su`; RootManager stays for the screens that already use it, and Settings keeps its current shell status UI.
- A privileged action first calls `ensurePrivileged()` (probes root if needed, re-reads Shizuku) and returns `NeedsPrivilege` when no effective backend is available.

New `PrivilegeRequestSheet` (Petal bottom sheet), shown when an action returns `NeedsPrivilege`:

- One line of context: "Freezing needs root or Shizuku."
- Shizuku row: ready / permission not granted / not running, with a **Grant Shizuku** action (`MainActivity.requestShizukuPermission()`).
- Root row: ready / not granted / not checked, with a **Check root** action.
- **Open shell settings** opens Settings → shell backend.
- The sheet keeps the pending action and runs it once capabilities become available; a cancelled sheet drops it.

### 4. App detail sheet

Add a **Manage** section above the existing Advanced section. Rows:

- **Freeze** / **Unfreeze** (state-aware label, changes on result; a frozen app can be unfrozen here even if it was disabled in system settings)
- **Force stop**
- **Clear cache**
- **Clear data** (destructive)
- **Uninstall** (destructive)
- **Share APK**
- **Open app info**

The identity card shows a "Frozen" badge when disabled. Destructive rows use a confirmation dialog naming the app and the package; clear-cache does not need one.

The existing Advanced section keeps **Force revoke permissions** and turns **Block sensor access** into a state-aware **Block** / **Restore** pair (read from `appops get`) so the action is no longer one-way. Both use `ShellUtils` and the privilege sheet and are not otherwise expanded in this milestone.

### 5. Apps list

- **Install APK**: an icon action in the existing `PetalHeader` actions slot (`Icons.Outlined.InstallMobile`) opens `OpenDocument` filtered to APKs. If the backend is ready, a small choice sheet offers *System installer* or *Install silently*; otherwise it goes straight to the system installer. Bundle files are rejected with a clear message.
- **Selection mode**: long-press an app row enters it. Tapping toggles selection; the risk badge is replaced by a check; the header shows "N selected" with a close action; system back exits. A bar above the docked nav offers Uninstall, Freeze/Unfreeze, Clear cache and Force stop.
- **Mixed selection**: the freeze action reads "Unfreeze" only when every selected app is already frozen; otherwise it reads "Freeze" and freezes the enabled ones (already-frozen apps are no-ops). This keeps one deterministic action and is unit-tested.
- **Protected apps** are excluded from selection (checkbox disabled) rather than failing during execution.
- **Frozen row**: a "Frozen" pill sits before the risk badge.
- Batch actions finish with a summary ("11 done · 1 failed: …"). The batch runs in an application-scoped coordinator, so leaving the Apps tab does not cancel it and the summary is still there on return. A cancel action stops between items; the item in flight completes.

### 6. Scanner and state

- `SystemPermissionScanner` reads `ApplicationInfo.enabled` per package, registers a context receiver for `PACKAGE_ADDED`, `PACKAGE_REMOVED`, `PACKAGE_REPLACED` and `PACKAGE_CHANGED`, and refreshes on those. Apps, AppList and Analytics refresh on resume as a safety net.
- Dialog-based uninstall and the system installer cannot be verified in-process: they return `Requested`, the sheet closes, and the list updates when the broadcast or the resume refresh arrives.
- After any successful in-process action the detail reloads and the scanner refreshes. Frozen apps remain in the list (they are still installed).
- `AppsViewModel` gains selection state (`selectedPackages`, `selectionMode`) and delegates batches to the coordinator. `AppDetailViewModel` gains the actions, results and capability state; it calls the shared repository, not `su`.

### 7. Safety

`AppProtection` is a per-action check, not a single list:

| Package | Uninstall | Freeze | Clear data/cache | Force stop | Export / app info |
|---|---|---|---|---|---|
| Privacify itself | blocked | blocked | blocked | blocked | allowed |
| Critical system packages | blocked | blocked | blocked | blocked | allowed |
| Current launcher | blocked | blocked | blocked | blocked | allowed |
| Everything else | allowed | allowed | allowed | allowed | allowed |

The critical list is `android`, `com.android.systemui`, `com.android.settings`, `com.android.phone`, `com.android.permissioncontroller`. The launcher is resolved once through `ACTION_MAIN`/`CATEGORY_HOME`. Blocked actions return `Unsupported` with a short reason, and batch selection omits them.

Clear data and uninstall require confirmation; batch destructive actions show the count and package names first. The package is re-read before acting; a package that disappears mid-batch counts as failed with "app not installed". All operations run on `Dispatchers.IO`; mutating actions are serialised through the repository.

### 8. Install details

- Pick with SAF, copy into app cache, read the package from `getPackageArchiveInfo` before installing, and refuse our own package.
- Unprivileged install uses the system installer (`ACTION_VIEW`, APK mime, `FLAG_GRANT_READ_URI_PERMISSION`), which also handles the unknown-sources prompt.
- Silent install uses the root/Shizuku paths above and reports the `pm` failure text.
- Single APK only; if the file is not a valid APK the action fails before any install attempt.
- The picked file stays in cache until the next install; it is not kept as a library.

### 9. Share/export

- Non-split apps export the base APK. Split apps export a zip of the base plus every `splitSourceDirs` entry, named `<app>.apks`, and the share subject says it is a split bundle. Installing bundles is a later milestone, but the export is complete and not silently broken.
- Exported files go to a `share/` subdirectory in cache (FileProvider `cache-path`). Old exports are cleared when a new one is made.

### 10. Manifest and resources

- Add `REQUEST_INSTALL_PACKAGES` and `REQUEST_DELETE_PACKAGES` to the free manifest.
- Add a non-exported `FileProvider` (`dev.robin.privacify.fileprovider`) with `res/xml/file_paths.xml` covering `cache-path` and `external-files-path`.
- No new Gradle dependencies.

### 11. Tests

Unit tests (existing JUnit setup):

- Command builders and parsers: uninstall, freeze/unfreeze, clear cache by SDK level, install, `pm` output parsing, `appops` read-back, raw-permission revocation.
- `AppProtection` matrix, including self, critical and launcher resolution.
- Capability resolution: Auto/Root/Shizuku, root unprobed vs ready, API 30 clear-cache boundary.
- Selection/batch reducer: mixed freeze/unfreeze, protected selection, summary counts.
- `AppDetailViewModel` maps `NeedsPrivilege` to the sheet, `Requested` closes the sheet, and success refreshes.

Manual verification on the Redmi (root), with Shizuku-only and no backend if possible: single uninstall (dialog and silent), freeze/unfreeze round trip, clear cache measured before/after, clear data, force stop, share APK (split and non-split), install new and update (system and silent), batch with mixed success, a system-dialog action followed by an automatic list refresh, and the privilege sheet on a device with no backend.

## Decisions made during design review

- Capabilities describe the effective backend and expose both backend states; the sheet shows both rows.
- Root is never probed just by opening Apps or app detail; app detail drops `RootManagerProvider`.
- Package broadcasts plus resume refresh keep the list honest for dialog-based install/uninstall.
- Split apps export a `.apks` zip instead of a non-installable base APK.
- Protection is an action × package matrix, and batch selection excludes protected apps.
- Block-sensor becomes reversible; permission revocation uses raw permission names.
- Mixed batch freeze is deterministic (unfreeze only when all are frozen); batches are application-scoped and cancellable between items.

## What is left to the builder

- Copy, icons and the exact sheet layout inside the existing Petal components.
- Whether the install choice is a sheet or two buttons in the confirmation.
- The fallback path for Shizuku silent install if the external temp file is unreadable on a device.
- Progress presentation for long batches (inline bar vs dialog spinner).

## Milestones after this

- **2 — App information**: version/UID/SDK/installer/dates, APK/data/cache sizes, permission grant/deny, app-ops editor; likely turns app detail into tabs.
- **3 — App internals**: components, manifest, signatures, exported-component control.
- **4 — Power tools**: profiles, system-app debloater, backup/restore, multi-select presets.
