# Privacify — Spectra-design port

Date: 2026-12-06
Status: Draft for approval

## Intent

Privacify should look and behave like the Spectra app's design system, not just use a few similar colors. The user asked for the design pattern: expressive motion, floating navigation bar, containment/card layout, animated backgrounds, and the related appearance settings. The Auto Guard features and all business logic must remain unchanged.

Reference: <https://github.com/shreyagarwal72/Spectra>. Spectra is GPL-3.0, so its source files and assets must **not** be copied into Privacify. Privacify will contain original implementations of the same design patterns.

## Goals

- Establish one shared Material 3 Expressive design system used by every Privacify screen.
- Match Spectra's recognizable visual language:
  - animated bloom/morph background,
  - floating pill navigation with a moving pill, expanding selected label, and a detail-mode back/title toolbar,
  - spring-based motion tokens with a reduce-motion path,
  - grouped containment rows with positional shapes and colored icon badges,
  - large expressive headers, search field, hero cards, chips, and status pills.
- Wire existing theme preferences (palette, font, AMOLED, mode) into the actual runtime theme.
- Add appearance/motion settings that control the new visual system.
- Keep the existing routes, ViewModels, repositories, pro/free gating, sensor history, and Auto Guard behavior intact.

## Non-goals

- Do not port Spectra's 40 system-tweak features, Shizuku/Hail systems, widgets, or services.
- Do not copy Spectra's GPL source files, fonts, SFX assets, or drawables.
- Do not change kill-switch/sensor detection logic or permission logic.
- Do not add a 5th navigation tab just because Spectra has one; Privacify keeps Home, Apps, Analytics, Settings.
- Do not make the app dependent on a connected device at build time.

## Anti-goals

- A reskin that only changes colors while screens keep using unrelated card styles.
- A nav bar that looks like the pill but still uses the current fade-only transitions and hidden detail bar.
- Settings toggles that do nothing at runtime.
- A change that destabilizes the recently fixed Auto Guard service.

## Constraints

- Kotlin/Jetpack Compose, minSdk 26, targetSdk 34, Material 3 `1.5.0-alpha17`, Compose BOM `2024.10.00`, Navigation Compose `2.7.7`.
- Build requires JDK 17 via `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home`.
- Free module is `privacify_free/`; pro sources are injected only for tasks containing `Pro`. UI changes must stay in the free module and compile in both variants.
- Add `androidx.graphics.shapes` (version compatible with the current Compose BOM) only if the morph background requires it; otherwise use an original Compose Canvas approximation.
- Existing theme preferences already live in `ThemeRepository` (DataStore: palette, font, amoled, mode). Existing general preferences live in `UserPreferencesManager` (SharedPreferences).
- Splash/edge-to-edge and MainActivity's `PrivacifyTheme(darkTheme)` call must be preserved while adding runtime theme state.

### Decisions made during design review

- **Authoritative theme mode:** `ThemeRepository` (DataStore) wins. `ThemePreferenceManager`, the General "App Theme" row, and the Settings theme-mode picker will all read/write the same repository; the legacy SharedPreferences `theme_mode` write is removed so no two stores disagree.
- **Monet / palette / color style:** when Monet is on (API 31+), the wallpaper-derived dynamic scheme is the base; when off or on older APIs, the selected static palette is the base. The persisted color style is then applied as a scheme transform (Tonal Spot = unchanged; Expressive/Vibrant/Muted = tint/container adjustments), matching Spectra's behavior without needing HCT scheme generation. The Monet toggle is disabled with a short explanation on API 26–30.
- **Analytics data:** UI-only restyle. Existing derived values (permission totals, app counts) stay; no new history repository is introduced and no fake/random values are added.
- **Home search:** tapping it navigates to Apps with a prefilled query via an optional `apps?query=...` argument; Apps reads it into its existing local search state. Home itself gains no new list/ViewModel state.
- **Onboarding:** no floating nav bar. It keeps the shared theme, motion, shapes, and controls, but retains its own full-screen step flow and buttons.

## Approaches considered

1. **Core design-system port (rejected by user)** — implement a smaller shared subset and apply it to main screens. Faster and safer, but would not be "fully like Spectra".
2. **Full Spectra design-system port (chosen)** — implement an original but complete equivalent of Spectra's M3E toolkit, navigation, transitions, and settings, then refactor every existing screen to it. Best match to the request; larger but bounded because Privacify has only ~10 screens.
3. **Navigation and motion only (rejected by user)** — floating pill nav plus transitions only. Lowest risk, visibly incomplete.

## Design

### 1. Package and theme root

Create a new package `dev.robin.privacify.ui.expressivify` (or equivalent clearly Privacify-owned name) containing the reusable design toolkit. Do not place copied Spectra code in the project.

Extend `ThemePreferenceManager`/a new theme state holder so `MainActivity` can collect `mode`, `palette`, `font`, `amoled`, and the new UI toggles, then call the existing extended `PrivacifyTheme(mode, palette, amoled, font, ...)` overload. The currently unused extended overload becomes the production theme root. Dynamic color/Monet and AMOLED must visibly affect the app.

### 2. Shared design toolkit

Implement original components with Spectra-equivalent behavior:

- **Motion tokens** — `PetalSpring`-style object backed by `MotionScheme.expressive()`, exposing default/fast/slow spatial and effect specs; all specs collapse to `snap` when reduce motion is on (system animator duration scale 0 or new app setting).
- **Bloom background** — `BloomPageBackground`: animated, tinted organic shapes behind content, using `androidx.graphics.shapes.Morph` if available, with reduced-motion fallback to a static shape.
- **Shapes** — expressive pill/cookie/clover/flower silhouettes for icon badges; positional group shapes `TOP`, `MIDDLE`, `BOTTOM`, `SINGLE` with 3dp vertical gaps and no dividers.
- **Containment** — scaffold, section headers, row groups, group rows, toggle rows, slider rows, action rows, status hero cards, and compact info rows.
- **Controls** — animated switch, icon switch, button family (filled/tonal/outlined/split), filter/segmented chips, slider, bottom sheet, dialog, and pull-to-refresh wrapper.
- **Header/typography** — large playful page title + subtitle + action icons; optional search field; use the existing variable fonts.
- **Predictive back** — Android 14+ back progress container; graceful no-op on older versions.

### 3. Navigation

Replace the current `Scaffold.bottomBar` and simple NavHost fades with a floating pill nav bar:

- Four tabs: Home, Apps, Analytics, Settings, each with rounded/outline icons.
- Selected pill uses a moving pill whose leading edge and trailing edge animate with different springs; selected item expands to reveal its label.
- Icon tint is interpolated based on pill coverage; nav interactions give subtle haptic feedback when enabled.
- On detail routes (`lockdown`, `hosts_editor`, `sensor_history`, `exemptions`, `app_list/*`), the bar transforms via shared bounds into a centered back arrow + marquee title; the last selected tab remains held.
- NavHost enters/exits use spatial/effect motion tokens; shared pill/header transitions replace plain fades.
- Keep the existing route names and `popUpTo/launchSingleTop/restoreState` behavior.

### 4. Screen refactor

Refactor every existing screen to the shared scaffold/containment system while preserving ViewModels and data:

- **Home** — expressive header with search, status hero (privacy score/wavy ring), category chips, grouped protection/status/settings sections, sensor tiles.
- **Apps / AppList / AppDetail** — grouped filter chips and rows with colored icon badges; detail sheet uses shared expressive surfaces.
- **Analytics** — keep charts and achievements as they are, but restyle into cards/sections; do not add fake/random values.
- **Settings** — convert all sections to grouped rows and add new appearance controls.
- **SensorLog / Exemptions / HostsEditor / Lockdown / Onboarding** — same scaffold, nav behavior, and controls.

### 5. Settings additions

Add an **Appearance & Motion** section:

- Dynamic Color (Monet) — on/off.
- Palette — Tide/Zen free; Ember/Forest keep existing pro gating.
- Color style chips — Tonal Spot / Expressive / Vibrant / Muted; persisted this time and applied to the base scheme as described above.
- Font — existing font selection.
- AMOLED Black.
- Bloom Background.
- Expressive Shapes.
- Nav Labels.
- Reduce Motion.
- Haptic Feedback.
- Navigation Sounds — subtle system click feedback only; no copied Spectra SFX assets.

Persist new toggles in `UserPreferencesManager`; keep palette/font/amoled/mode in `ThemeRepository`. All toggles must be read by the theme/toolkit/nav at runtime.

### 6. Verification and acceptance

- `clean assembleDebug assembleProDebug testDebugUnitTest` passes with JDK 17.
- On a connected device if available: verify light/dark/AMOLED, palette/font changes, bloom toggle, reduce motion, nav label expansion, detail back/title morph, and that all screens use grouped containment.
- Verify Auto Guard routes/screens still work and no pro/free compile regression.
- No new hardcoded hex colors outside theme files; no copied GPL code or assets.

## Builder latitude

Exact spring constants, blur implementation, shape paths, spacing refinements, and component file splits are builder decisions as long as they use the shared motion tokens and produce the Spectra-equivalent behavior described above.

## Approval gate

Implementation starts only after the user approves this design document.
