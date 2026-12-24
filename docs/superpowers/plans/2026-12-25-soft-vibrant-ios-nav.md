# Soft Vibrant + Bottom Sheets + iOS Navbar Implementation Plan

> **For agentic workers:** Execute task-by-task, verifying tests and build after each task.

**Goal:** Apply the Soft Vibrant theme across the app, render all dialogs as bottom sheets, and add an animated translucent floating "iOS" navigation bar style with a Settings option.

**Architecture:** Central design tokens in `ui/theme` and `ui/expressive` drive rounding and color. `ExpressiveDialog` delegates to the existing `ExpressiveBottomSheet`. Navigation style is a persisted preference exposed through a CompositionLocal and consumed by `ExpressiveFloatingNavBar`.

**Tech Stack:** Kotlin, Jetpack Compose, Material 3 Expressive, SharedPreferences, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-25-soft-vibrant-ios-nav-design.md`

## Global Constraints

- Build with JDK 17: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home`.
- Run free and Pro Gradle tasks separately.
- Keep Monet, palette and colour-style settings working.
- Reduce-motion must collapse new animations to snaps.
- KDoc comments must match the new values and behaviour.

---

### Task 1: Rounder shapes and vibrant palette

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Shape.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveControls.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/PrivacifyColors.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveColorStyle.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveContainment.kt`
- Test: `app/src/test/java/dev/robin/privacify/ui/expressive/ExpressiveShapesTest.kt`

- [x] Update shape token values (listItem 20, listItemActive 28, card 24, sheet/dialog 32, iconTile 16, buttonPressed 12, shape scale upward).
- [x] Make `ExpressiveChip` a full pill and update comments.
- [x] Brighten palette seeds, dark accents, sensor accents and status colours; raise `tileContainer()` alpha to 0.22.
- [x] Increase surface tint and container saturation in `Theme.kt` / `ExpressiveColorStyle.kt`.
- [x] Update `ExpressiveShapesTest` to assert the new token values; run tests and build.

### Task 2: Dialogs become bottom sheets

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveContainment.kt`

- [x] Replace `ExpressiveDialog` implementation with a delegation to `ExpressiveBottomSheet(skipPartiallyExpanded = true)`; remove `BasicAlertDialog` and `ExpressiveDialogShape`.
- [x] Verify every dialog call site still compiles and sheets handle existing scrollable content.

### Task 3: Nav bar style model, persistence and theme wiring

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/expressive/NavBarStyle.kt`
- Test: `app/src/test/java/dev/robin/privacify/ui/expressive/NavBarStyleTest.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveThemeLocals.kt`
- Modify: `app/src/main/java/dev/robin/privacify/core/settings/UserPreferencesManager.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt`
- Modify: `app/src/main/java/dev/robin/privacify/MainActivity.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/install/InstallRequestActivity.kt`

- [x] Write failing parser tests (`"ios"`, `"IOS"`, blank/unknown → STANDARD, default STANDARD).
- [x] Add `NavBarStyle` enum + parser, `LocalNavBarStyle`, preference getter/setter, theme param/provision.
- [x] Collect/pass preference in `MainActivity` and `InstallRequestActivity`; update `PrivacifyThemeFromPreferences`.
- [x] Run tests.

### Task 4: iOS floating glass nav bar + Settings picker

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/expressive/ExpressiveFloatingNavBar.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt`

- [x] Branch `ExpressiveFloatingNavBar` on `LocalNavBarStyle.current`.
- [x] Implement floating translucent capsule with gradient, hairline border, shadow, sliding selection indicator, icon scale/tint springs; matching detail capsule.
- [x] Add Navigation bar picker in Settings → Appearance.
- [x] Run free tests + build; run Pro build separately.

### Task 5: Device QA

- [x] Install free debug build; verify Home/Apps/Analytics/Settings shapes + vibrancy in dark and light.
- [x] Verify all dialog call sites present as bottom sheets (Pro dialog, Apps confirm/result/install choice, app detail confirm, exemptions picker, sensor clear, onboarding guides, discount popup).
- [x] Switch Settings → Appearance → Navigation bar to iOS; verify floating glass bar, animated sliding indicator, detail capsule, reduced-motion snap.
- [x] Restore night mode, check logcat for Privacify crashes.

Device QA (Redmi 2311DRK48I, Android 16): verified Home, Apps, Analytics,
Settings, Lockdown detail, app-detail sheet and Pro dialog on the free debug
build. Bottom sheets render with 32dp top corners, drag handle and scrim; the iOS
nav bar floats as a translucent capsule with a sliding selection pill and its
detail variant shows the back arrow and title. Checked dark/light, Monet on and
off (Tide palette), then restored Standard, Monet on and night mode `yes`; no
Privacify crashes in logcat.
