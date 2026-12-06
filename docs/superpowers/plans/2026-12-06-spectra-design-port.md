# Spectra Design Port Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Reimplement Spectra's Material 3 Expressive design language in Privacify and apply it across every screen without changing feature logic.

**Architecture:** Build an original `dev.robin.privacify.ui.expressive` toolkit (motion, shapes, colors, bloom background, containment rows, controls, floating pill nav), wire theme/appearance state into the runtime theme root, then migrate each screen to the shared scaffold. ViewModels and repositories keep their responsibilities; only UI composition changes.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose BOM 2024.10.00, Material 3 1.5.0-alpha17, Navigation Compose 2.7.7, DataStore Preferences 1.0.0, `androidx.graphics:graphics-shapes` 1.1.0, JUnit 4.13.2.

**Spec:** `docs/superpowers/specs/2026-12-06-spectra-design-port-design.md`

## Global Constraints

- minSdk 26, targetSdk 34, compileSdk 36.
- Build command: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug assembleProDebug testDebugUnitTest`.
- Material 3 version is `1.5.0-alpha17`; Compose BOM is `2024.10.00`; Navigation Compose is `2.7.7`.
- Add `androidx.graphics:graphics-shapes:1.1.0` for bloom morphs; do not upgrade Compose/BOM.
- Use JDK 17 only; Java 26 breaks Kotlin compiler extension 1.5.10.
- Do not copy Spectra GPL source files, fonts, SFX assets, or drawables; reimplement behavior only.
- No new hardcoded hex colors outside theme files.
- All free-module changes compile in both `assembleDebug` and `assembleProDebug`.
- Pro-module UI changes (UpdateActivity) are committed separately in `privacify_pro/`.
- Do not change Auto Guard service logic, root/Shizuku logic, sensor detection, or ViewModel data sources.
- Onboarding has no bottom/floating nav bar.
- DataStore `ThemeRepository` is authoritative for mode/palette/font/AMOLED/color style/Monet.
- `UserPreferencesManager` owns bloom, nav labels, expressive shapes, reduce motion, haptics, and nav sounds.

## Review Focus

- System animator duration scale 0 or Reduce Motion on: every motion token must resolve to `snap`; pinned by `PetalMotionTest.reduceMotion_resolvesToSnap` (Task 2).
- API 26–30 with Monet on: must not call dynamic color or crash; pinned by `PetalColorStyleTest.monetRequiresApi31` (Task 2).
- Onboarding route: must hide the nav bar while detail routes show a back/title toolbar; pinned by `PetalNavigationModelTest.presentationClassification` (Task 5).
- Theme mode disagreement between legacy SharedPreferences and DataStore: one authority must win after process death; pinned by `ThemeModeMapperTest.roundTrip` plus the manual force-stop verification in Task 1/Task 9.
- Home search prefill: tapping Home search must land on Apps with the query applied; pinned by `PetalNavigationModelTest.appsQueryParsing` and the device check in Task 7.

---

## File structure

New files (all in free module unless noted):

- `app/src/main/java/dev/robin/privacify/data/theme/ThemeDataStore.kt` — shared `Context.themeDataStore`.
- `app/src/main/java/dev/robin/privacify/core/theme/ThemeModeMapper.kt` — `String` ↔ `AppThemeMode`.
- `app/src/main/java/dev/robin/privacify/core/theme/ThemeStateProvider.kt` — shared `ThemeRepository` instance.
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalMotion.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalShapes.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalColorStyle.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalThemeLocals.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalPageBackground.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalContainment.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalControls.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalHeader.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalNavigationModel.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalFloatingNavBar.kt`
- `app/src/main/java/dev/robin/privacify/ui/expressive/PetalPredictiveBack.kt`
- `app/src/test/java/dev/robin/privacify/core/theme/ThemeModeMapperTest.kt`
- `app/src/test/java/dev/robin/privacify/ui/expressive/PetalMotionTest.kt`
- `app/src/test/java/dev/robin/privacify/ui/expressive/PetalShapesTest.kt`
- `app/src/test/java/dev/robin/privacify/ui/expressive/PetalColorStyleTest.kt`
- `app/src/test/java/dev/robin/privacify/ui/expressive/PetalNavigationModelTest.kt`

Modified files are listed per task. UI-only tasks use build verification plus on-device checks where a device is available; pure decisions get JUnit tests.

---

### Task 1: Theme state foundation

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/data/theme/ThemeDataStore.kt`
- Create: `app/src/main/java/dev/robin/privacify/core/theme/ThemeModeMapper.kt`
- Create: `app/src/main/java/dev/robin/privacify/core/theme/ThemeStateProvider.kt`
- Modify: `app/src/main/java/dev/robin/privacify/data/theme/ThemeRepository.kt`
- Modify: `app/src/main/java/dev/robin/privacify/core/settings/UserPreferencesManager.kt`
- Modify: `app/src/main/java/dev/robin/privacify/core/theme/ThemePreferenceManager.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt` (remove local DataStore extension/use shared repository only)
- Test: `app/src/test/java/dev/robin/privacify/core/theme/ThemeModeMapperTest.kt`

**Interfaces:**
- Consumes: `AppThemeMode` from `core/theme`, `Context.themeDataStore`.
- Produces:
  - `internal fun String.toAppThemeMode(): AppThemeMode`
  - `internal fun AppThemeMode.toDataStoreValue(): String`
  - `object ThemeStateProvider { fun repository(context: Context): ThemeRepository }`
  - `ThemeRepository.colorStyle: Flow<String>` and `suspend fun setColorStyle(value: String)`
  - `ThemeRepository.monet: Flow<Boolean>` and `suspend fun setMonet(value: Boolean)`
  - `UserPreferencesManager` flows/setters: `bloomEnabled`, `navLabelsEnabled`, `expressiveShapesEnabled`, `reduceMotion`, `hapticsEnabled`, `navSoundsEnabled` (each `StateFlow<Boolean>` + `setX(Boolean)`).
  - `ThemePreferenceManager.themeMode` backed by `ThemeRepository.mode`.

- [ ] **Step 1: Write the failing test**

```kotlin
class ThemeModeMapperTest {
    @Test fun roundTrip() {
        for (mode in AppThemeMode.entries) assertEquals(mode, mode.toDataStoreValue().toAppThemeMode())
    }
    @Test fun unknownValueFallsBackToSystem() {
        assertEquals(AppThemeMode.System, "Nonsense".toAppThemeMode())
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests '*ThemeModeMapperTest'`
Expected: FAIL with unresolved references.

- [ ] **Step 3: Implement mapper, shared DataStore, and preference additions**

Define `Context.themeDataStore by preferencesDataStore(name = "theme_prefs")` once in `ThemeDataStore.kt`. Add `colorStyle`/`monet` keys with defaults `"Expressive"`/`true`. Add the six boolean flows/setters to `UserPreferencesManager` using `privacify_prefs` keys `ui_bloom`, `ui_nav_labels`, `ui_expressive_shapes`, `ui_reduce_motion`, `ui_haptics`, `ui_nav_sounds`. Make `ThemePreferenceManager` use `ThemeStateProvider.repository(context).mode` and write with `setMode`; remove its direct SharedPreferences `theme_mode` flow. Remove the private `themeDataStore` extension in `SettingsScreen` and import the shared one.

- [ ] **Step 4: Run tests and build**

Run: `./gradlew testDebugUnitTest assembleDebug`
Expected: mapper tests PASS; build succeeds.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java app/src/test/java
git commit -m "feat: centralize theme and expressive appearance preferences"
```

---

### Task 2: Motion, shapes, and color-style primitives

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/expressive/PetalMotion.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/expressive/PetalShapes.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/expressive/PetalColorStyle.kt`
- Create tests: `PetalMotionTest.kt`, `PetalShapesTest.kt`, `PetalColorStyleTest.kt`
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (graphics-shapes dependency)

**Interfaces:**
- Consumes: `MotionScheme.expressive()`, Material `ColorScheme`, Compose `Dp`.
- Produces:
  - `enum class PetalMotionKind { FAST, DEFAULT, SLOW }`
  - `fun <T> petalSpatial(kind: PetalMotionKind, reduceMotion: Boolean): FiniteAnimationSpec<T>`
  - `fun <T> petalEffects(kind: PetalMotionKind, reduceMotion: Boolean): FiniteAnimationSpec<T>`
  - `enum class PetalGroupPosition { TOP, MIDDLE, BOTTOM, SINGLE }`
  - `fun groupCornerRadii(position: PetalGroupPosition, radius: Dp): Pair<Dp, Dp>`
  - `const val PetalGroupGap: Dp = 3.dp`
  - `enum class PetalBadgeShape { PILL, COOKIE, CLOVER, FLOWER }`
  - `fun badgeShape(style: PetalBadgeShape): Shape`
  - `enum class ColorStyle { TONAL_SPOT, EXPRESSIVE, VIBRANT, MUTED }`
  - `fun ColorScheme.applyColorStyle(style: ColorStyle, darkTheme: Boolean): ColorScheme`
  - `fun useDynamicColor(monet: Boolean, apiLevel: Int): Boolean`

- [ ] **Step 1: Write failing tests**

Assert:
- `petalSpatial(DEFAULT, reduceMotion=true)` is a `Snap` spec and with `false` is not `Snap`.
- `groupCornerRadii(TOP, 28.dp) == 28.dp to 3.dp`; `MIDDLE == 3.dp to 3.dp`; `BOTTOM == 3.dp to 28.dp`; `SINGLE == 28.dp to 28.dp`.
- `applyColorStyle(TONAL_SPOT)` leaves `primaryContainer` unchanged; `EXPRESSIVE`, `VIBRANT`, `MUTED` change it.
- `useDynamicColor(true, 30) == false`; `useDynamicColor(true, 31) == true`; `useDynamicColor(false, 34) == false`.

- [ ] **Step 2: Run tests to verify failure**

Run: `./gradlew testDebugUnitTest --tests '*Petal*Test'`
Expected: FAIL with unresolved references.

- [ ] **Step 3: Implement primitives**

Use `MotionScheme.expressive()` specs and `snap()` for reduce motion. Implement color-style transforms with `lerp` on container colors, matching Spectra's behavior without copying its source. Add `graphicsShapes = "1.1.0"` and `androidx-graphics-shapes` to the version catalog, and `implementation(libs.androidx.graphics.shapes)` to `app/build.gradle.kts`.

- [ ] **Step 4: Run tests and build**

Run: `./gradlew testDebugUnitTest assembleDebug`
Expected: all new tests PASS; build succeeds.

- [ ] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/java/dev/robin/privacify/ui/expressive app/src/test/java/dev/robin/privacify/ui/expressive
git commit -m "feat: add expressive motion, shape, and color-style primitives"
```

---

### Task 3: Runtime theme root and composition locals

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/expressive/PetalThemeLocals.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt`
- Modify: `app/src/main/java/dev/robin/privacify/MainActivity.kt`

**Interfaces:**
- Consumes: Task 1 theme flows/prefs; Task 2 `ColorStyle.applyColorStyle`, `useDynamicColor`, motion tokens.
- Produces:
  - `val LocalBloomEnabled`, `LocalNavLabelsEnabled`, `LocalExpressiveShapesEnabled`, `LocalReduceMotion`, `LocalHapticsEnabled`, `LocalNavSoundsEnabled` (CompositionLocals with defaults).
  - `PrivacifyTheme(mode, palette, amoled, font, monet, colorStyle, bloom, navLabels, expressiveShapes, reduceMotion, haptics, navSounds, content)`.

- [ ] **Step 1: Add the overload and locals**

Keep the existing two overloads. Add a new overload that computes `darkTheme` from `mode`, chooses dynamic scheme only when `useDynamicColor(monet, Build.VERSION.SDK_INT)` is true, otherwise chooses the existing static palette schemes, applies `applyColorStyle`, applies AMOLED, uses `typographyFor(font)`, and provides the six CompositionLocals plus `LocalMotionScheme`.

- [ ] **Step 2: Wire MainActivity**

In `MainActivity.setContent`, collect mode/palette/font/amoled/colorStyle/monet from `ThemeStateProvider.repository(this)` and the six appearance toggles from `UserPreferencesManager`; call the new overload. Keep splash logic, `enableEdgeToEdge()`, and onboarding navigation unchanged.

- [ ] **Step 3: Verify theme matrix manually on device if available**

Expected: Light/Dark/System, palette changes, AMOLED, Monet on/off, and color-style chips visibly change the app; reduce motion setting exists and does not crash older APIs.

- [ ] **Step 4: Build and commit**

Run: `./gradlew assembleDebug assembleProDebug testDebugUnitTest`
Expected: PASS.
Commit: `git commit -m "feat: wire expressive theme settings into the runtime theme"`

---

### Task 4: Bloom background, expressive header, controls, and containment

**Files:**
- Create: `PetalPageBackground.kt`, `PetalHeader.kt`, `PetalControls.kt`, `PetalContainment.kt` under `ui/expressive/`.

**Interfaces:**
- Consumes: Task 2/3 tokens and locals.
- Produces:
  - `BloomPageBackground(enabled: Boolean, content: @Composable () -> Unit)`
  - `PetalHeader(title: String, subtitle: String?, actions: @Composable RowScope.() -> Unit = {}, search: @Composable (() -> Unit)? = null)`
  - `PetalSection(title: String, content: @Composable ColumnScope.() -> Unit)`
  - `PetalRowGroup(content: @Composable ColumnScope.() -> Unit)`
  - `PetalGroupRow(icon: ImageVector?, iconTint: Color?, title: String, subtitle: String?, position: PetalGroupPosition, trailing: @Composable () -> Unit, onClick: (() -> Unit)? = null)`
- `PetalToggleRow(icon: ImageVector?, iconTint: Color?, title: String, subtitle: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit, position: PetalGroupPosition)`
  - `PetalActionRow(icon: ImageVector?, iconTint: Color?, title: String, subtitle: String?, position: PetalGroupPosition, onClick: () -> Unit)`
  - `PetalStatusHeroCard(title: String, subtitle: String?, accent: Color, actionLabel: String?, onAction: (() -> Unit)?, decorativeShape: PetalBadgeShape)`
  - `PetalSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier)`
  - `PetalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier)`
  - `PetalTonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier)`
  - `PetalOutlinedButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier)`
  - `PetalChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)`
  - `PetalSlider(value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>, modifier: Modifier = Modifier)`
  - `PetalBottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit)`
  - `PetalDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit)`

- [ ] **Step 1: Implement components**

Use 16dp horizontal / 14dp vertical page padding and 18dp section spacing, 3dp row gaps, positional shapes from `groupCornerRadii`, rounded `Icons.*` badges, spring switch thumb, and `MotionScheme` specs from Task 2. Bloom uses `Morph` with reduced-motion static fallback and respects `LocalBloomEnabled`.

- [ ] **Step 2: Verify in isolation**

Run: `./gradlew assembleDebug`
Expected: build succeeds. On device if available, temporarily preview one section and confirm rows have no dividers and switches animate with spring.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/expressive app/build.gradle.kts
git commit -m "feat: add Spectra-style expressive UI components"
```

---

### Task 5: Floating pill navigation and transitions

**Files:**
- Create: `PetalNavigationModel.kt`, `PetalFloatingNavBar.kt`, `PetalPredictiveBack.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt`
- Test: `app/src/test/java/dev/robin/privacify/ui/expressive/PetalNavigationModelTest.kt`

**Interfaces:**
- Consumes: Task 3/4 tokens, `BottomNavDestination.items`, existing route strings.
- Produces:
  - `sealed interface PetalNavPresentation { data object Tabs; data class Detail(val title: String); data object Hidden }`
  - `fun navPresentation(route: String?): PetalNavPresentation`
  - `fun parseAppsQuery(route: String?): String?`
  - `fun appsRoute(query: String?): String`
  - `PetalFloatingNavBar(currentRoute: String?, detailTitle: String?, showLabels: Boolean, onNavigate: (String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write failing navigation tests**

Assert: `home`, `apps`, `apps?query=camera`, `analytics`, `settings` → `Tabs`; `lockdown`, `hosts_editor`, `sensor_history`, `exemptions`, `app_list/risk/high` → `Detail` with expected titles; `onboarding` → `Hidden`; `parseAppsQuery("apps?query=camera") == "camera"`; `parseAppsQuery("apps") == null`; `appsRoute("camera") == "apps?query=camera"`.

- [ ] **Step 2: Run tests to verify failure**

Run: `./gradlew testDebugUnitTest --tests '*PetalNavigationModelTest'`
Expected: FAIL with unresolved references.

- [ ] **Step 3: Implement nav model and bar**

The bar keeps four tabs, moving pill with lead/trail springs, selected-label expansion, icon tint interpolation, haptic feedback gated by `LocalHapticsEnabled`, and detail-mode shared-bounds morph to a back arrow + marquee title. `PetalPredictiveBack` uses Android 14+ back progress and degrades to normal back on older APIs. Use `navPresentation()` in `PrivacifyApp` for bottom-bar visibility and detail title. Register both `apps` and `apps?query={query}` composables. NavHost transitions use `petalSpatial`/`petalEffects`.

- [ ] **Step 4: Run tests/build and check device**

Run: `./gradlew testDebugUnitTest assembleDebug`
Expected: tests PASS, build succeeds. On device: tab switching pill animates; detail screen shows back/title; onboarding hides bar; back gesture works.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/expressive app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt app/src/test/java/dev/robin/privacify/ui/expressive
git commit -m "feat: add Spectra-style floating navigation and transitions"
```

---

### Task 6: Home screen migration

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/home/HomeScreen.kt`

**Interfaces:**
- Consumes: Task 4 components, Task 5 `appsRoute`.
- Produces: `HomeScreen(onNavigateToApps: () -> Unit = {}, onNavigateToHighRisk: () -> Unit = {}, onNavigateToMediumRisk: () -> Unit = {}, onNavigateToPermissions: () -> Unit = {}, onNavigateToSensorHistory: () -> Unit = {}, onNavigateToAppsSearch: (String) -> Unit = {})`.

- [ ] **Step 1: Rebuild Home composition**

Use `BloomPageBackground` + `Scaffold` with `PetalHeader`. Header search field calls `onNavigateToAppsSearch(query)`. Replace cards with `PetalStatusHeroCard` (keep `WavyPrivacyRing`/`OdometerText`), `PetalSection`, `PetalRowGroup`, `PetalGroupRow`, and expressive chips. Keep all current callbacks and ViewModel state.

- [ ] **Step 2: Add the navigation callback**

In `PrivacifyApp`, pass `onNavigateToAppsSearch = { query -> navController.navigate(appsRoute(query)) }` to `HomeScreen`. Do not add a Home app list.

- [ ] **Step 3: Verify**

Run: `./gradlew assembleDebug`. On device: score ring, chips, sensor tiles, and nav pill all use shared system; search navigates to Apps with prefilled query.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java
git commit -m "refactor(ui): migrate Home to expressive containment"
```

---

### Task 7: Apps, AppList, and AppDetail migration

**Files:**
- Modify: `AppsScreen.kt`, `AppListScreen.kt`, `AppDetailScreen.kt` in `presentation/apps/`.
- Modify: `PrivacifyApp.kt` route argument wiring.

**Interfaces:**
- Consumes: Task 4/5 components, `parseAppsQuery`.

- [ ] **Step 1: Add initial query support**

Produce `AppsScreen(initialQuery: String? = null)`. Seed its existing search state with `initialQuery` using `rememberSaveable`. `AppListScreen` keeps its `kind`/`value` arguments and uses the same shared components.

- [ ] **Step 2: Migrate layouts**

Use `PetalHeader`, `PetalSection`, `PetalRowGroup`, `PetalGroupRow`, `PetalChip`, and `PetalBottomSheet`/`PetalDialog` where appropriate. Preserve risk badges, app icons, sorting/filtering, and detail sheet content.

- [ ] **Step 3: Verify and commit**

Run: `./gradlew assembleDebug assembleProDebug`. On device: app list filtering, risk deep links, detail sheet, and Home search prefill all work.
Commit: `git commit -m "refactor(ui): migrate app screens to expressive containment"`

---

### Task 8: Analytics, SensorLog, Lockdown, Exemptions, HostsEditor migration

**Files:**
- Modify: `presentation/analytics/AnalyticsScreen.kt`, `presentation/sensorlog/SensorLogScreen.kt`, `presentation/lockdown/LockdownScreen.kt`, `presentation/settings/ExemptionsScreen.kt`, `presentation/settings/HostsEditorScreen.kt`.

**Interfaces:**
- Consumes: Task 4 components; existing ViewModels.

- [ ] **Step 1: Migrate each screen**

Use common header/section/row components; keep charts, risk colors, sensor timeline, lockdown pulse button, exemption list, and hosts editor logic unchanged. Do not add or alter data sources.

- [ ] **Step 2: Verify and commit**

Run: `./gradlew assembleDebug`. On device: all detail routes show back/title toolbar and content remains functional.
Commit: `git commit -m "refactor(ui): apply expressive design across secondary screens"`

---

### Task 9: Settings migration and appearance controls

**Files:**
- Modify: `presentation/settings/SettingsScreen.kt`, `presentation/settings/SettingsViewModel.kt` only for new toggle event forwarding if needed.

**Interfaces:**
- Consumes: Task 1 prefs, Task 3 theme root, Task 4 components.

- [ ] **Step 1: Add Appearance & Motion section**

Using `PetalSection`/`PetalToggleRow`/`PetalChip`, expose Monet, palette, color style, font, AMOLED, bloom, expressive shapes, nav labels, reduce motion, haptics, and nav sounds. Keep pro gating for Ember/Forest. Wire mode picker and General "App Theme" row to `ThemePreferenceManager` (DataStore authority).

- [ ] **Step 2: Persist check**

On device: toggle each new setting, force-stop app, relaunch, confirm values and runtime effects persist. Confirm General App Theme and Settings Theme Mode no longer disagree.

- [ ] **Step 3: Build and commit**

Run: `./gradlew assembleDebug assembleProDebug testDebugUnitTest`.
Commit: `git commit -m "feat: migrate Settings and add appearance motion controls"`

---

### Task 10: Onboarding and pro UpdateActivity styling

**Files:**
- Modify: `presentation/onboarding/OnboardingScreens.kt`
- Modify (pro repo): `privacify_pro/app/src/main/java/dev/robin/privacify/pro/update/UpdateActivity.kt`

**Interfaces:**
- Consumes: Task 4 components; no nav bar on onboarding.

- [ ] **Step 1: Restyle onboarding**

Keep pager/step logic and buttons; apply expressive header, shapes, motion tokens, and bloom. Do not add floating nav.

- [ ] **Step 2: Restyle UpdateActivity**

Use shared expressive card/button/dialog components while keeping update-check logic and pro-only placement unchanged. Commit this file separately in `privacify_pro/`.

- [ ] **Step 3: Verify and commit**

Run: `./gradlew assembleDebug assembleProDebug`.
Free commit: `git commit -m "refactor(ui): restyle onboarding with expressive components"`.
Pro commit: `git commit -m "refactor(ui): restyle pro update sheet"`.

---

### Task 11: Final verification and documentation

**Files:**
- Modify: `AGENTS.md` (outside git repos) and design doc if decisions changed.

- [ ] **Step 1: Full verification**

Run: `./gradlew clean assembleDebug assembleProDebug testDebugUnitTest`.
Expected: PASS. On device if available, walk every route and verify theme matrix, nav morph, reduce motion, persistence, and no Auto Guard regression.

- [ ] **Step 2: Update project notes and commit any doc changes**

Record final UI system location and verification in `AGENTS.md`; commit doc changes in their respective repo.

---

## Self-review notes

- Spec sections covered: theme root, toolkit, nav, screen refactors, settings, verification.
- Review Focus items pinned: reduce motion, API gate, onboarding nav, theme authority, Home search prefill.
- Type names are consistent across tasks (`PetalNavPresentation`, `appsRoute`, `parseAppsQuery`, `applyColorStyle`, `groupCornerRadii`).
- No task changes Auto Guard logic or ViewModel data sources.
