# Installing APKs and bundles opened from other apps

Date: 2026-12-10
Branch: `feature/app-control`
Status: implemented and device-verified (see implementation notes at the end)

## Intent

Privacify can install an APK, but only from its own in-app picker, and only a
single `.apk`. Bundles are refused outright, and the app never appears in a
file manager's chooser.

People download APKs, `.apks`, `.apkm` and `.xapk` files in browsers, chat apps
and file managers. The goal is: tap such a file, pick **Privacify** in the
"Open with" chooser, get a bottom sheet with everything worth knowing about the
package, install it silently through root or Shizuku (or hand off to the system
installer when neither is available), and be able to push the install into the
background and get a notification when it finishes.

## Goals

- Privacify appears in the chooser for `.apk`, `.apks`, `.apkm`, `.xapk`.
- A bottom sheet shows icon, name, package, version, file size, split count,
  min/target SDK, and the install method that will be used.
- Installing over an existing app shows what changes: old version to new
  version, added and removed requested permissions, size delta.
- Install method follows the existing Shell backend preference: Auto picks
  root, then Shizuku, then the system installer; an explicit Root or Shizuku
  preference is honoured even if the other backend is available.
- "Move to background" keeps the install running with a progress notification,
  and a completion notification is posted (respecting the notifications
  setting).
- An "Installation" section in Settings for the install-related preferences.
- Unit tests for the pure logic and a device pass over each format and each
  backend.

## Non-goals

- No support for arbitrary `.zip` files: a zip that contains no APK is refused
  in the sheet, never installed.
- No ABI/density split selection logic: every same-package `.apk` member of a
  bundle is installed and the platform decides.
- No OBB installation. A bundle that carries OBB data is installed without it,
  and the sheet says so.
- No download-from-URL installs, no install queues, no batch installs.
- No independent signature verification: the platform installer remains the
  authority on signatures.
- Not registering for `ACTION_INSTALL_PACKAGE`; that intent belongs to the
  system installer.
- No downgrade support.

## Anti-goals

- A sheet that drags the whole Privacify UI to the front behind it.
- Reporting a silent install as successful without verifying the result.
- Losing the ability to fall back to the system installer when a silent
  attempt fails.
- Two competing "install method" settings that can disagree.
- Letting an install depend on, or disturb, the shared persistent shell that
  Auto Guard relies on.

## Constraints

- The feature lives in the free module. No reference to pro code.
- The free manifest currently declares no foreground-service permissions
  (they were moved to the pro manifest). This feature needs them back in the
  free manifest; the pro manifest keeps its own declarations and the merger
  tolerates the overlap.
- `POST_NOTIFICATIONS` is already declared; it is a runtime permission on
  API 33+.
- UI comes from the existing expressive toolkit (`PetalBottomSheet`,
  `PetalButton`, `PetalDialog`, `PetalToggleRow`) and `PrivacifyTheme`.
- Building requires JDK 17.
- Installs must not go through the shared persistent root shell. Its commands
  are bounded at 5–8 s, a timeout destroys the shell, and
  `runRootCommandResult` retries once — which would truncate, kill or double-run
  a large `pm install-multiple`. Installs use their own long-running execution
  path with a several-minute bound, no automatic retry, and a timeout treated
  as *unknown*, resolved by reading the installed version code.

## Approaches

**A. A dedicated exported dialog activity that starts a foreground service.**
`InstallRequestActivity` (transparent dialog theme) receives the `VIEW`
intent, copies the file into cache, reads the package metadata, and renders the
sheet. Confirming starts `InstallService`, a foreground service that owns the
extract-and-install work and publishes progress through an in-memory store.
"Move to background" simply finishes the activity; the service keeps going and
the notification carries the outcome. Chosen.

**B. Route the intent into `MainActivity` and show the sheet there.** Reuses
the existing Compose host, but pulls the full app forward behind the sheet,
leaves a task back stack the user did not ask for, and keeps install state
tied to an activity that can be killed. Rejected.

**C. Install from a receiver or a notification-only flow.** No confirmation
UI, no place to show the version/permission delta, and background execution
limits make it fragile. Rejected.

Only A satisfies "small standalone dialog" plus "can continue in the
background".

## Design

### Entry point

`InstallRequestActivity`:

- `android:exported="true"`, `android:excludeFromRecents="true"`,
  `android:noHistory="true"`, `android:launchMode="singleTask"`,
  `android:theme="@style/Theme.Privacify.InstallSheet"` (transparent window,
  no action bar, no splash icon).
- Intent filters, all on `action.VIEW` with `category.DEFAULT`, for
  `scheme="content"` and `scheme="file"`:
  - `application/vnd.android.package-archive` — the APK case, matches from any
    provider including id-based `content://` URIs.
  - `application/zip`, `application/x-zip-compressed`,
    `application/octet-stream` — the bundle case.
- The zip/octet-stream filters deliberately have **no `pathPattern`**. Browsers
  and the Downloads provider hand out id-based URIs
  (`content://com.android.providers.downloads.documents/document/msf%3A1234`)
  with no extension, so extension-based filters would never match the
  "downloaded it in a browser" case the feature exists for. The cost is that
  Privacify is offered for archives that are not bundles; the sheet detects
  that on open and refuses politely instead of installing anything.
- Only the first URI is used when a sender attaches several.

### Sheet

Opened content, in order:

1. App icon (loaded from the extracted base APK), app label, package name.
2. Version line: `1.0 (1)` for a fresh install; `3.2.1 (30201) → 3.3.0 (30300)`
   for an update; "Reinstall (same version)" when the version code matches;
   "Downgrade (3.3.0 → 3.2.1)" with Install disabled when the incoming version
   code is lower.
3. Details: file name, size, split count (bundles only), minSdk/targetSdk,
   install method label.
4. "What changes" block (updates only, hidden when the "show update changes"
   preference is off): newly requested permissions, removed permissions
   (collapsed to a count when more than four), size delta.
5. Warning rows when they apply: bundle carries OBB data that will not be
   installed; bundle members belong to a package other than the base.
6. Buttons: **Install** (primary), **Cancel** (secondary).
7. While running: indeterminate progress with the current step ("Preparing",
   "Extracting", "Installing"), **Move to background**, and no Cancel.
8. Result: success dismisses after a short delay; failure keeps the sheet with
   the reason and a **Try system installer** button.

Back while running behaves like Move to background, not cancel.

Blocked states, where Install is absent and the sheet explains itself instead:
archive with no APK inside; members that disagree on package name; a bundle
when the effective backend is System, because the platform installer cannot
install `.apks`/`.apkm`/`.xapk`; downgrade.

### Install pipeline

`PackageFile` classifies the incoming URI. `.apk` (by extension or APK MIME) is
a single file; `.apks`, `.apkm`, `.xapk` are archives. Classification only
chooses the parsing path — the archive path is also used for an
extension-less `application/zip`/`octet-stream`, because that is what browsers
send.

`InstallRequestActivity` copies the incoming URI into
`cache/install/<requestId>/source` before it starts the service, and attempts
`takePersistableUriPermission` best-effort where the provider allows it. The
copy is what makes backgrounding safe: the read grant is tied to the activity's
task, which `noHistory` tears down the moment the sheet closes, so the service
must never touch the original URI. While this runs the sheet shows
"Preparing".

`InstallService` (foreground, type `dataSync`) then performs:

1. Archives: extract every entry ending in `.apk` into the request directory,
   guarding against zip-slip, absurd entry counts and oversized expansions.
   Non-APK members (`toc.pb`, `meta.sai`, `info.json`, icons, OBBs) are
   inspected but not installed.
2. Read metadata from `base.apk`, or from the only member when there is one.
   Refuse when members declare a package other than the base package.
3. Resolve the effective backend from the existing `AppCapabilities` and the
   `shell_type` preference.
4. Root: `pm install -r` for one APK, `pm install-multiple -r` for a bundle.
   Shizuku: copy members to `files-external/install-tmp/`, then the same
   commands. No backend: a single APK is handed to the system installer through
   FileProvider (`ACTION_VIEW` + `application/vnd.android.package-archive`); a
   bundle never reaches this step because the sheet blocks it.
5. Verify: the package exists and, for an update, the installed version code
   equals the new one. A silent failure reports the shell's reason; a timeout
   is not a verdict, it is settled by the verification read.
6. Clean up the request directory in `finally`.

Guardrails: self, launcher and critical packages are refused through
`isActionBlocked`; an archive that resolves to Privacify itself is refused; an
unreadable URI produces a sheet error without starting the service.

### Background and notifications

- `InstallProgressStore` is a process singleton holding
  `StateFlow<Map<String, InstallState>>` keyed by request id, so the activity
  and the service never depend on each other's lifetime.
- The service posts a low-importance, `setOnlyAlertOnce` progress
  notification on the "Installs" channel (id `installs`), updated with the
  current step.
- On completion it replaces it with a result notification: "Installed
  <name> 3.3.0" or "Couldn't install <name>" plus the reason. Tapping a
  success opens the app's detail sheet in Privacify; tapping a failure opens
  Privacify.
- Result notifications honour the existing global "Notifications" preference
  and a new install-specific one. When `POST_NOTIFICATIONS` is denied on
  API 33+, the install still runs and the result reaches the sheet when it is
  still on screen.

### Settings

New **Installation** section in Settings, between General and Advanced:

- **Install notifications** (default on) — post the result notification.
- **Continue in background** (default off) — when on, tapping Install closes
  the sheet as soon as the copy finishes and the install proceeds in the
  background.
- **Show update changes** (default on) — the permission and version delta
  block in the sheet.
- **Install method** — a read-only row showing the effective method (Auto /
  Root / Shizuku / System) with the resolved backend beneath it, tapping
  through to Advanced's existing Shell backend control. It is a status
  display, not a second setting: `shell_type` stays the only source of truth,
  so the two screens cannot disagree and choosing "System" cannot silently
  disable silent uninstall or Auto Guard.

Preferences live in `UserPreferencesManager` under `install_notifications`,
`install_auto_background`, `install_show_changes`. `AppCapabilities`,
`ShellUtils` and the Advanced section are unchanged.

### Files

- `data/apps/PackageFile.kt` — extension/MIME classification, member rules.
- `data/apps/BundleExtractor.kt` — zip extraction with zip-slip and size
  guards, returns APK members plus an inventory of ignored members.
- `data/apps/InstallProgressStore.kt` — request-id keyed state.
- `data/apps/PackageInstaller.kt` — metadata read, permission diff, install
  execution and verification, on its own long-timeout runner.
- `data/apps/LongInstallRunner.kt` — long-bounded process execution for
  root/Shizuku installs; independent of `ShellRunner`'s persistent shell.
- `service/InstallService.kt` — foreground service, notification, lifecycle.
- `presentation/install/InstallRequestActivity.kt`,
  `InstallSheet.kt`, `InstallRequestViewModel.kt`.
- `presentation/settings/SettingsScreen.kt` — Installation section.
- `core/settings/UserPreferencesManager.kt` — three new flags.
- `AndroidManifest.xml` — activity, service, filters, permissions.
- `res/values/themes.xml` — `Theme.Privacify.InstallSheet`.

### Tests

Unit:

- Classification each extension, upper case, unknown extension with APK MIME,
  unknown extension with zip MIME, plain zip.
- Bundle member selection: only `.apk` entries, `toc.pb`/`meta.sai`/
  `info.json` ignored, `base.apk` preferred, OBB member reported as ignored,
  member with a foreign package reported.
- Permission diff: added, removed, unchanged, and a package with no
  permissions.
- Version line formatting for fresh, update, downgrade and reinstall.
- Method resolution through the existing `AppCapabilities` matrix, unchanged
  by this feature, plus the sheet's blocked-state selection (no APK in
  archive, foreign package, System plus bundle, downgrade).

Device:

- From a file manager, choose Privacify for an `.apk`, `.apks` and `.apkm`
  (root path), verifying the installed version code.
- The same archive reached from a browser's id-based `content://` URI, to
  prove the filters and the copy-before-service step.
- Single APK with the method forced to System, verifying the system installer
  opens; bundle with System, verifying the sheet blocks it.
- Background install: tap Move to background, confirm the progress and result
  notifications and that the app is installed.
- Settings toggles take effect: notifications off posts nothing, continue in
  background skips the waiting sheet, show update changes hides the block.
- Refusals: a plain zip, Privacify's own package, a critical package, an
  unreadable file.

## Left to the builder

- Exact notification copy and icons.
- Whether extraction reports per-entry progress.
- Whether the sheet shows a signature or installer-of-origin line.
- Exact long-install timeout value.

## Implementation notes (as built)

Where the code differs from the design above, and why.

- **Preview and inspection live in `InstallPreview.kt`.** `PackageInspector`
  reads `base.apk` for identity, version, SDK range and the permission delta,
  and draws the launcher icon. The pure helpers beside it (`versionLine`,
  `blockedReason`, `humanSize`, `backendLabel`, `installLanded`) carry the
  sheet's decisions so they can be unit-tested without Android.
- **Verification compares the package's last-update stamp, not just the
  version code.** A reinstall keeps the version code, and `pm install` can
  report `Success` for a session the platform rejects afterwards
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` was observed exactly like this on
  device). `installLanded()` therefore requires the version code to match the
  file *and* `lastUpdateTime` to move; a timeout stays a failure only if that
  stamp did not move either.
- **The request directory survives a hand-off and a failure.**
  `InstallRequestActivity` is `noHistory`, so cleaning up when the view model
  clears deleted the APK while the system installer was still reading the
  granted URI ("There's a problem with the app file"). Files are now kept when
  the install is handed to the system installer and when a silent install
  fails (so "Try system installer" can retry the same files), and each new
  request sweeps request folders older than an hour
  (`InstallRequestViewModel.cleanStale`). On success the service deletes the
  folder as before.
- **Notification taps open `MainActivity`.** The design called for the app's
  detail sheet; there is no deep link to it yet, so the notification opens the
  app. This is the one knowingly open gap.
- **`PetalButton` gained an `enabled` parameter** so a blocked install shows a
  disabled Install button instead of hiding it.
- **Service details:** foreground service type `dataSync`, channel `installs`,
  progress notification id `4201`, result notification id `4202`, one service
  instance per request (`START_NOT_STICKY`, `stopSelf(startId)`).
- **The Install method row** shows the resolved backend label only (Auto, Root,
  Shizuku or System installer); it is a status display, not a control, and
  `shell_type` remains the only setting.
- **Failed result copy** is the platform's own reason when it is available
  (`INSTALL_FAILED_UPDATE_INCOMPATIBLE: ...`), otherwise the shell's first line.

