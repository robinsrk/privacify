# Dynamic Material 3 Theme (System Colors) — Design

Date: 2026-08-13
Status: Approved (user approved design, mapping to M3 color roles)

## Goal

Make the Privacify theme fully dynamic: all accents derive from the Android
system dynamic palette (Material You), and dark mode uses tonal surfaces
(never pure black). Currently the app enables `dynamicColor = true` on
Android 12+, but every visible accent is a hardcoded fixed color
(`RedVibrant`, `OrangeVibrant`, `BlueVibrant`, `LockdownRed`, `ScoreRed`,
`AutoGuardPrimary`, gradient constants, etc.) used across 11 files (~144
call sites), so the UI ignores the wallpaper.

## Non-Goals

- No layout or screen-structure changes.
- No new features.
- No changes to typography or shapes.
- No behavior changes in ViewModels/services.

## Note (final review, 2026-08-13)

The approved mapping row "Contacts/SMS → secondary" was refined during
implementation for visual distinction and hue fidelity: original
`PurpleVibrant` usages (SMS/Phone bar, root/advanced/scan-frequency items)
map to `tertiary`, original `BlueVibrant` usages (Location, Contacts) map to
`secondary`. `SeedColor` was removed (it was already dead code at baseline).
On the Auto Guard card and Pro dialog, foreground is `onPrimary`/`onPrimary`
alpha variants instead of hardcoded white to preserve contrast against the
dynamic `primary` container in dark mode.

## Approach

Semantic role accessors: add extension properties on `ColorScheme` in the
theme layer (`colorScheme.micColor`, `colorScheme.cameraColor`, ...) mapped to
Material 3 color roles. All screens reference these accessors instead of
hardcoded colors. Single source of truth — re-mapping a semantic color later
is a one-line change, and every accent follows the system wallpaper.

## 1. Semantic mapping to M3 color roles

| Semantic | Old color | New role |
|---|---|---|
| Mic, High Risk, Lockdown, At Risk, score-red | `RedVibrant` / `LockdownRed` / `ScoreRed` | `error` |
| Camera, Medium Risk, score-orange, Permissions count | `OrangeVibrant` / `ScoreOrange` | `tertiary` |
| Location, amber, Contacts | `AmberVibrant` / `BlueVibrant` | `secondary` |
| SMS/Phone, root/advanced, Purple | `PurpleVibrant` | `tertiary` |
| Low Risk, Secure, score-green, Apps count | `GreenVibrant` / `ScoreGreen` / `BlueVibrant` | `primary` |
| Auto Guard card + gradients | `AutoGuardPrimary` / `GradientStart/Mid/End` | gradient `primary → tertiary`; glow → `primaryContainer` |
| Mic/Camera/Location sensor card "active" colors | `RedVibrant` / `OrangeVibrant` / `AmberVibrant` | `error` / `tertiary` / `secondary` |

### New file: `ui/theme/PrivacifyColors.kt`

```kotlin
val ColorScheme.micColor: Color get() = error
val ColorScheme.cameraColor: Color get() = tertiary
val ColorScheme.locationColor: Color get() = secondary
val ColorScheme.riskHighColor: Color get() = error
val ColorScheme.riskMediumColor: Color get() = tertiary
val ColorScheme.riskLowColor: Color get() = primary
val ColorScheme.lockdownColor: Color get() = error
val ColorScheme.sensorGradient: List<Color> get() = listOf(primary, tertiary)
```

Remove now-unused constants from `Color.kt` (the `*Vibrant`, `Score*`,
`LockdownRed`, `AutoGuard*`, `Gradient*` families). Keep seed + fallback
scheme constants.

## 2. Dark mode surfaces — "not pure black"

- Android 12+: keep `dynamicLightColorScheme` / `dynamicDarkColorScheme`
  (already enabled in `PrivacifyTheme`). Surfaces and accents follow the
  system.
- Pre-12 fallback: lighten the `DarkColorScheme` surfaces from near-black
  (`0xFF141218` family) to standard M3 tonal dark (`0xFF1C1B1F` family:
  `SurfaceDark = 0xFF1C1B1F`, `SurfaceContainerLowestDark = 0xFF141218`,
  `SurfaceContainerLowDark = 0xFF211F26`, `SurfaceContainerDark = 0xFF262A31`,
  `SurfaceContainerHighDark = 0xFF2B3038`, `SurfaceContainerHighestDark =
  0xFF363A41`, `SurfaceDimDark = 0xFF1C1B1F`, `SurfaceBrightDark = 0xFF42474E`).

## 3. Files to update (mechanical swap, no layout changes)

- `ui/components/DesignSystem.kt` — Auto Guard card (`AutoGuardPrimary`,
  `AutoGuardGlow`), SensorCard default stays `primary`
- `presentation/home/HomeScreen.kt` — PrivacyScoreCard colors, QuickStats
  StatItems, SensorCards, LockdownRow
- `presentation/analytics/AnalyticsScreen.kt` — PermissionBars, RiskBadges,
  HighRisk rows
- `presentation/apps/AppsScreen.kt`, `AppListScreen.kt`,
  `AppDetailScreen.kt` — RiskBadge, permission rows
- `presentation/sensorlog/SensorLogScreen.kt` — sensor type colors
- `presentation/lockdown/LockdownScreen.kt` — lockdown red, gradients
- `presentation/onboarding/OnboardingScreens.kt` — gradients
- `presentation/settings/SettingsScreen.kt`, `HostsEditorScreen.kt` — minor
  accents
- `ui/theme/Theme.kt` — fallback dark surfaces (section 2)

## 4. Verification

- `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
  must succeed.
- On-device (when connected): light + dark mode; accents shift when the
  wallpaper changes; no pure-black surfaces in dark mode.
- Sensor/risk semantic colors preserved: mic/red-ish, camera/orange-ish,
  location/amber-ish via error/tertiary/secondary roles.

## Risks

- On Android < 12, accents come from the fixed purple seed palette (no
  dynamic colors available) — expected and acceptable.
- `error` role for mic/risk means "danger" hue follows the theme's error
  tone; on light wallpapers with pale error tones the color may look muted.
  Acceptable per approved mapping.
