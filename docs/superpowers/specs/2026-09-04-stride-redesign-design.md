# Privacify Stride Redesign — Design Spec
**Date:** 2026-09-04
**Approach:** A — Faithful Stride Transplant (Full App Redesign, no legacy retained)
**Reference:** https://github.com/NikhilKain/stride (Material 3 Expressive 1.5.0-alpha17, Kotlin + Compose)

## 1. Goal
Replace Privacify's entire UI with Stride's Material 3 Expressive design system — same cards, spacing, typography, palettes, animations and motion — remapped from step-counting domain to privacy domain. No old designs retained. User approved `minSdk 24→26`.

## 2. Current State
- Privacify: purple seed `#6750A4`, `composeBom 2024.02.01`, stable `material3`, `minSdk 24`, custom `PrivacifyShapes` + `MdSpacing`, purple risk palette, static cards, no wavy/morphing.
- Stride: teal Tide `#00A88E`, `material3 1.5.0-alpha17`, `MotionScheme.expressive()`, `WavyProgressIndicator`, odometer, weekly bars + monthly heatmap, morphing shapes for achievements, 4 palettes (Tide/Zen/Ember/Forest), 5 color styles, 7 variable fonts + Google Sans Flex, Light/Dark/System/AMOLED, share gradient cards, Live Updates island.

## 3. Non-Goals
- Keep any legacy Privacify card/layout.
- Copy Stride GPL code verbatim — reimplement patterns.
- Preserve `minSdk 24` or stable-only M3.

## 4. Design Tokens & Theming
### 4.1 Color
- Seed: Tide Teal `#00A88E`. Palettes: Tide, Zen (free), Ember, Forest (pro-gated via `ProFeature.isAutoGuardAvailable()`-style check; free builds show locked with Patreon upsell).
- Color styles: Tonal Spot, Vibrant, Expressive, Neutral, Monochrome.
- Modes: Light / Dark / System / Pure-Black AMOLED (`surface = #000000`).
- Dynamic Color (Material You) toggle — when on, seed derived from wallpaper via `dynamicLight/DarkColorScheme`.
- Stored in DataStore: `theme_palette`, `theme_color_style`, `theme_font`, `theme_amoled`, `theme_dynamic`, `theme_mode`.

### 4.2 Typography
- Bundle 7 variable fonts: Nunito, Inter, Outfit, Lexend, Manrope, Space Grotesk, Google Sans Flex in `res/font/`. `FontFamily` registry + `ThemeViewModel` font picker (dropdown like Stride). Default: Google Sans Flex.

### 4.3 Shape & Spacing
- Shapes: `ExpressiveLargeIncreased 20dp`, `ExtraLargeIncreased 32dp`, `ExtraExtraLarge 48dp`; `RoundedCornerShape` for expressive cards. Morphing shapes via `Morph` for risk chips and achievement badges.
- Spacing scale: `4/8/16/24/32` (Stride scale) replaces `MdSpacing`.

### 4.4 Motion
- Global `MotionScheme.expressive()`. Shared transitions on navigation.

## 5. Screen Mappings
### 5.1 Dashboard (Home) — Hero
- Top: `WavyProgressIndicator` ring around centered odometer. Ring progress = `privacyScore/100`, color = riskHigh/Med/Low; animates via `spring(stiffness=400)`. Odometer = `AnimatedContent` per digit with `slideInVertically + fade`.
- Row below: 3 sensor blocks (Mic/Camera/Location today counts from `SensorLogRepository` + `DashboardViewModel`) — Stride's distance/calories/minutes mapping. Tappable → Sensor History filtered.
- Cards: `PrivacifyAutoGuardCard` as Stride goal card (32dp, `surfaceContainerHigh`), `QuickStatsCard` and `ProtectionSection` as expressive rows.
- History: weekly bar chart (7 days, Canvas bars, 50ms stagger) = daily at-risk hits; monthly heatmap (GitHub-style grid) = daily privacy score, tappable. Both replace Stride's weekly/monthly views.
- FAB: Expressive FAB for Scan Now; BottomAppBar style from Stride.

### 5.2 Apps / Permission Scanner
- List: Expressive cards (32dp, `surfaceContainerHigh`) with app icon in morphing shape container, risk chip morphing. Top: filter chips (`FilterChip` expressive) + search. Header hosts weekly bars + heatmap scoped to permission.

### 5.3 App Detail
- Hero: large icon in morphing shape + small wavy risk ring. Sections: Permissions (Expressive `ListItem` cards), sensor timeline (vertical stepper), risk breakdown.

### 5.4 Analytics
- Weekly bars breakdown by permission type, monthly heatmap, streak row (consecutive secure days), 14 privacy achievements with morphing shapes (First Scan, 7-Day Shield ... 1M Scans).

### 5.5 Lockdown / Auto Guard / Settings / Onboarding / Sensor History
- All migrated to 28/32/48dp expressive cards, `LargeIncreased` buttons.
- Settings: adds Stride's Theming section — palette grid (4), color style picker, font dropdown, AMOLED switch, theme mode.
- Onboarding: ViewPager like Stride welcome, wavy illustration placeholder.
- Sensor History: date-grouped (Today/Yesterday/date) but with Stride chips and expressive list.

### 5.6 Share Cards
- Gradient share cards (Story 1080x1920, Post 1080x1350, Square 1080x1080) via `Canvas` bitmap render — privacy score + sensor stats, like Stride's 3-way share.

## 6. Component Inventory
- New: `WavyPrivacyRing`, `OdometerText`, `WeeklyBarChart`, `MonthlyHeatmap`, `MorphingRiskChip`, `AchievementBadge`, `PalettePicker`, `FontPicker`, `ShareCardRenderer`.
- Updated: `PrivacyScoreCard`, `SensorCard`, `PrivacifyAutoGuardCard`, `QuickStatsCard`, `ProtectionSection`, all list items, `PrivacifyApp` nav transitions.

## 7. Build & Dependencies
- `minSdk 24→26`, `targetSdk 34→36` (for expressive + Health Connect parity), `composeBom 2024.02.01→2024.10+`, `material3 1.5.0-alpha17`, add `material3-expressive` artifact, `activityCompose 1.8.2→1.9+` if needed, JDK 17 unchanged. Bundle fonts in `res/font/`. Update `libs.versions.toml`.

## 8. Data Flow
- Existing: `DashboardViewModel` → `DashboardState` (privacyScore, risk counts, sensor counts). Extend to expose `weeklyHits: List<Int>` (7) and `monthlyScores: List<Int>` (30) derived from `SensorLogRepository` + permission scan history. No new backend; JSON file log remains.

## 9. Error Handling & Fallbacks
- Font/palette load failure → fallback to Tide + Google Sans Flex.
- AMOLED on light mode ignored.
- Wavy indicator on unsupported API → fallback to standard `CircularProgressIndicator`.
- Dynamic color unavailable (< S) → use seed palette.

## 10. Testing
- Screenshot tests for hero ring at 0/50/100, palette/font combinations, AMOLED vs dark.
- Unit: palette/style selection persistence, weekly/monthly aggregation.

## 11. Risks
- Alpha `1.5.0-alpha17` churn — pin version as Stride does, isolate expressive imports.
- GPL boundary — reimplement, no copy-paste; keep Apache-2.0.
- Bundle size from 7 fonts (~2-3MB) — enable `isMinifyEnabled` already true.

## 12. Out of Scope (Future)
- Live Updates island overlay (Android 16) — defer.
- GPS/maps equivalent — N/A for privacy.
