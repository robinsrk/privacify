# Dynamic Material 3 Theme Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make every accent in Privacify derive from the Android system dynamic palette (Material You) by replacing ~144 hardcoded color usages with semantic `ColorScheme` role accessors, and make dark-mode fallback surfaces tonal (never pure black).

**Architecture:** Add extension properties on `ColorScheme` in a new file `ui/theme/PrivacifyColors.kt` (`micColor`, `cameraColor`, `locationColor`, `riskHighColor`, `riskMediumColor`, `riskLowColor`, `lockdownColor`, `successColor`, `sensorGradient`) mapped to M3 roles (error/tertiary/secondary/primary). Screens call `MaterialTheme.colorScheme.<accessor>` — no imports needed for accessors. Update `Theme.kt` fallback dark surfaces; delete dead constants from `Color.kt`.

**Tech Stack:** Kotlin 1.9.22, Jetpack Compose (BOM 2024.02.01, material3), Gradle 8.5, AGP 8.2.0. Build: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug` (JDK 17 required).

**Working dir for all commands:** `privacify_free/` (the git repo).

**Spec:** `docs/superpowers/specs/2026-08-13-dynamic-material3-theme-design.md`

---

### Task 1: Create semantic color accessors

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/theme/PrivacifyColors.kt`

- [ ] **Step 1: Create `PrivacifyColors.kt`**

```kotlin
package dev.robin.privacify.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

val ColorScheme.micColor: Color get() = error
val ColorScheme.cameraColor: Color get() = tertiary
val ColorScheme.locationColor: Color get() = secondary
val ColorScheme.riskHighColor: Color get() = error
val ColorScheme.riskMediumColor: Color get() = tertiary
val ColorScheme.riskLowColor: Color get() = primary
val ColorScheme.lockdownColor: Color get() = error
val ColorScheme.successColor: Color get() = primary
val ColorScheme.sensorGradient: List<Color> get() = listOf(primary, tertiary)
```

- [ ] **Step 2: Verify it compiles**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/theme/PrivacifyColors.kt
git commit -m "Add semantic ColorScheme role accessors for dynamic theming"
```

---

### Task 2: Tonal dark surfaces in Theme.kt (not pure black)

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt:89-98` (surface constants in `DarkColorScheme`)

- [ ] **Step 1: Lighten the fallback `DarkColorScheme` surfaces**

In `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt` (and `Color.kt` where the constants live — see Task 11), replace these values in `Color.kt` (the constants `DarkColorScheme` references):

```kotlin
val SurfaceDark = Color(0xFF141218)            // → Color(0xFF1C1B1F)
val SurfaceContainerLowestDark = Color(0xFF0F0D13) // → Color(0xFF141218)
val SurfaceContainerLowDark = Color(0xFF1D1B20) // → Color(0xFF211F26)
val SurfaceContainerDark = Color(0xFF211F26)   // → Color(0xFF262A31)
val SurfaceContainerHighDark = Color(0xFF2B2930) // → Color(0xFF2B3038)
val SurfaceContainerHighestDark = Color(0xFF36343B) // → Color(0xFF363A41)
val SurfaceDimDark = Color(0xFF141218)          // → Color(0xFF1C1B1F)
val SurfaceBrightDark = Color(0xFF3B383E)       // → Color(0xFF42474E)
```

- [ ] **Step 2: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/theme/Color.kt
git commit -m "Use tonal M3 dark surfaces in fallback scheme instead of near-black"
```

---

### Task 3: DesignSystem.kt — Auto Guard card

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/components/DesignSystem.kt:60-61,476,554,622`

- [ ] **Step 1: Remove the two theme imports**

Delete lines:
```kotlin
import dev.robin.privacify.ui.theme.AutoGuardGlow
import dev.robin.privacify.ui.theme.AutoGuardPrimary
```

- [ ] **Step 2: Replace the three usages**

| Location | Old | New |
|---|---|---|
| line ~476, ~622 (`containerColor = AutoGuardPrimary`) | `AutoGuardPrimary` | `MaterialTheme.colorScheme.primary` |
| line ~554 (`colors = listOf(AutoGuardPrimary, AutoGuardGlow.copy(alpha = 0.6f))`) | `listOf(AutoGuardPrimary, AutoGuardGlow.copy(alpha = 0.6f))` | `MaterialTheme.colorScheme.sensorGradient` |

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/components/DesignSystem.kt
git commit -m "Drive Auto Guard card colors from dynamic color scheme"
```

---

### Task 4: HomeScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/home/HomeScreen.kt:57-66,164-166,286,294,302,327,433,440,447`

- [ ] **Step 1: Remove the theme color imports (lines 57-66)**

Delete all of:
```kotlin
import dev.robin.privacify.ui.theme.AmberVibrant
import dev.robin.privacify.ui.theme.BlueVibrant
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.LockdownRed
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.RedVibrant
import dev.robin.privacify.ui.theme.ScoreGreen
import dev.robin.privacify.ui.theme.ScoreOrange
import dev.robin.privacify.ui.theme.ScoreRed
```

- [ ] **Step 2: Replace usages**

| Old | New |
|---|---|
| `highRiskCount > 0 -> ScoreRed` | `highRiskCount > 0 -> MaterialTheme.colorScheme.riskHighColor` |
| `mediumRiskCount > 0 -> ScoreOrange` | `mediumRiskCount > 0 -> MaterialTheme.colorScheme.riskMediumColor` |
| `else -> ScoreGreen` | `else -> MaterialTheme.colorScheme.riskLowColor` |
| `activeColor = RedVibrant,` (Mic card) | `activeColor = MaterialTheme.colorScheme.micColor,` |
| `activeColor = OrangeVibrant,` (Camera card) | `activeColor = MaterialTheme.colorScheme.cameraColor,` |
| `activeColor = AmberVibrant,` (Location card) | `activeColor = MaterialTheme.colorScheme.locationColor,` |
| `isActive -> LockdownRed` | `isActive -> MaterialTheme.colorScheme.lockdownColor` |
| `color = BlueVibrant` (Apps stat) | `color = MaterialTheme.colorScheme.primary` |
| `color = OrangeVibrant` (Permissions stat) | `color = MaterialTheme.colorScheme.tertiary` |
| `color = if (highRiskCount > 0) RedVibrant else GreenVibrant` | `color = if (highRiskCount > 0) MaterialTheme.colorScheme.riskHighColor else MaterialTheme.colorScheme.riskLowColor` |

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/home/HomeScreen.kt
git commit -m "Use dynamic color scheme accents on Home screen"
```

---

### Task 5: AnalyticsScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt:59-64,161-165,244-246,343,353,360,374,465-467`

- [ ] **Step 1: Remove theme color imports (lines 59-64)**

Delete all of:
```kotlin
import dev.robin.privacify.ui.theme.AmberVibrant
import dev.robin.privacify.ui.theme.BlueVibrant
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.PurpleVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```

- [ ] **Step 2: Replace permission bar colors (lines 161-165)**

| Old | New |
|---|---|
| `PermissionBar(label = "Location", ... color = BlueVibrant, ...)` | `color = MaterialTheme.colorScheme.locationColor` |
| `PermissionBar(label = "Camera", ... color = GreenVibrant, ...)` | `color = MaterialTheme.colorScheme.cameraColor` |
| `PermissionBar(label = "Microphone", ... color = RedVibrant, ...)` | `color = MaterialTheme.colorScheme.micColor` |
| `PermissionBar(label = "Contacts", ... color = OrangeVibrant, ...)` | `color = MaterialTheme.colorScheme.secondary` |
| `PermissionBar(label = "SMS/Phone", ... color = PurpleVibrant, ...)` | `color = MaterialTheme.colorScheme.tertiary` |

- [ ] **Step 3: Replace risk badge colors (lines 244-246)**

| Old | New |
|---|---|
| `RiskBadge(label = "High", ... color = RedVibrant, ...)` | `color = MaterialTheme.colorScheme.riskHighColor` |
| `RiskBadge(label = "Medium", ... color = OrangeVibrant, ...)` | `color = MaterialTheme.colorScheme.riskMediumColor` |
| `RiskBadge(label = "Low", ... color = GreenVibrant, ...)` | `color = MaterialTheme.colorScheme.riskLowColor` |

- [ ] **Step 4: Replace High Risk rows and mini-timeline colors**

| Old | New |
|---|---|
| `RedVibrant.copy(alpha = 0.06f)` (line 343) | `MaterialTheme.colorScheme.riskHighColor.copy(alpha = 0.06f)` |
| `RedVibrant.copy(alpha = 0.15f)` (line 353) | `MaterialTheme.colorScheme.riskHighColor.copy(alpha = 0.15f)` |
| `color = RedVibrant` (line 360, first-letter avatar) | `color = MaterialTheme.colorScheme.riskHighColor` |
| `PrivacifyBadge(text = "HIGH", color = RedVibrant)` (line 374) | `PrivacifyBadge(text = "HIGH", color = MaterialTheme.colorScheme.riskHighColor)` |
| `SensorEvent.TYPE_MIC -> RedVibrant` (line 465) | `SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.micColor` |
| `SensorEvent.TYPE_CAMERA -> OrangeVibrant` (line 466) | `SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.cameraColor` |
| `SensorEvent.TYPE_LOCATION -> AmberVibrant` (line 467) | `SensorEvent.TYPE_LOCATION -> MaterialTheme.colorScheme.locationColor` |

- [ ] **Step 5: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt
git commit -m "Use dynamic color scheme accents on Analytics screen"
```

---

### Task 6: AppsScreen.kt + AppDetailScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt:57-59,220-222,307-320`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt:62-64,145-147,384-386,426-427,435,462,485,495,501,559,567-568,587,594`

- [ ] **Step 1: Remove imports from both files**

AppsScreen.kt:
```kotlin
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```
AppDetailScreen.kt:
```kotlin
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```

- [ ] **Step 2: AppsScreen.kt replacements**

| Old | New |
|---|---|
| `AppRiskLevel.High -> RedVibrant` (line 220) | `AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor` |
| `AppRiskLevel.Medium -> OrangeVibrant` (line 221) | `AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor` |
| `AppRiskLevel.Low -> GreenVibrant` (line 222) | `AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor` |
| `RedVibrant.copy(alpha = 0.15f)` / `RedVibrant` (lines 307-308) | `MaterialTheme.colorScheme.riskHighColor.copy(alpha = 0.15f)` / `MaterialTheme.colorScheme.riskHighColor` |
| `OrangeVibrant.copy(alpha = 0.15f)` / `OrangeVibrant` (lines 313-314) | `MaterialTheme.colorScheme.riskMediumColor.copy(alpha = 0.15f)` / `MaterialTheme.colorScheme.riskMediumColor` |
| `GreenVibrant.copy(alpha = 0.15f)` / `GreenVibrant` (lines 319-320) | `MaterialTheme.colorScheme.riskLowColor.copy(alpha = 0.15f)` / `MaterialTheme.colorScheme.riskLowColor` |

- [ ] **Step 3: AppDetailScreen.kt replacements**

| Old | New |
|---|---|
| `AppRiskLevel.High -> RedVibrant` (line 145) | `AppRiskLevel.High -> MaterialTheme.colorScheme.riskHighColor` |
| `AppRiskLevel.Medium -> OrangeVibrant` (line 146) | `AppRiskLevel.Medium -> MaterialTheme.colorScheme.riskMediumColor` |
| `AppRiskLevel.Low -> GreenVibrant` (line 147) | `AppRiskLevel.Low -> MaterialTheme.colorScheme.riskLowColor` |
| same three mappings at lines 384-386 | same replacements |
| `if (isGranted) RedVibrant.copy(alpha = 0.12f) else GreenVibrant.copy(alpha = 0.12f)` (lines 426-427) | `if (isGranted) MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)` |
| `color = if (isGranted) RedVibrant else GreenVibrant` (line 435) | `color = if (isGranted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.successColor` |
| `Text("Execute", color = RedVibrant, ...)` (line 462) | `color = MaterialTheme.colorScheme.error` |
| `color = RedVibrant` (line 485) | `color = MaterialTheme.colorScheme.error` |
| `.background(RedVibrant)` (line 495) | `.background(MaterialTheme.colorScheme.error)` |
| `color = RedVibrant` (line 501) | `color = MaterialTheme.colorScheme.error` |
| `.background(RedVibrant.copy(alpha = 0.06f * alpha))` (line 559) | `.background(MaterialTheme.colorScheme.error.copy(alpha = 0.06f * alpha))` |
| `tint = RedVibrant` / `background = RedVibrant.copy(alpha = 0.12f)` (lines 567-568) | `tint = MaterialTheme.colorScheme.error` / `background = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)` |
| `.background(RedVibrant.copy(alpha = 0.12f))` (line 587) | `.background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))` |
| `color = RedVibrant` (line 594) | `color = MaterialTheme.colorScheme.error` |

- [ ] **Step 4: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/
git commit -m "Use dynamic color scheme accents in Apps screens"
```

---

### Task 7: SensorLogScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/sensorlog/SensorLogScreen.kt:57-60,409,424,451,490,505,578-580`

- [ ] **Step 1: Remove theme color imports (lines 57-60)**

```kotlin
import dev.robin.privacify.ui.theme.AmberVibrant
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```

- [ ] **Step 2: Replace usages**

| Old | New |
|---|---|
| `.background(GreenVibrant)` (line 409, STARTED dot) | `.background(MaterialTheme.colorScheme.successColor)` |
| `.background(RedVibrant)` (line 424, STOPPED dot) | `.background(MaterialTheme.colorScheme.error)` |
| `color = GreenVibrant` (line 451) | `color = MaterialTheme.colorScheme.successColor` |
| `color = RedVibrant` (line 490) | `color = MaterialTheme.colorScheme.error` |
| `color = GreenVibrant,` (line 505) | `color = MaterialTheme.colorScheme.successColor,` |
| `SensorEvent.TYPE_MIC -> RedVibrant` (line 578) | `SensorEvent.TYPE_MIC -> MaterialTheme.colorScheme.micColor` |
| `SensorEvent.TYPE_CAMERA -> OrangeVibrant` (line 579) | `SensorEvent.TYPE_CAMERA -> MaterialTheme.colorScheme.cameraColor` |
| `SensorEvent.TYPE_LOCATION -> AmberVibrant` (line 580) | `SensorEvent.TYPE_LOCATION -> MaterialTheme.colorScheme.locationColor` |

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/sensorlog/SensorLogScreen.kt
git commit -m "Use dynamic color scheme accents in sensor history log"
```

---

### Task 8: LockdownScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/lockdown/LockdownScreen.kt:55-60,131,138,145,156,170,176,185,208,282,295,303`

- [ ] **Step 1: Remove theme color imports (lines 55-60)**

```kotlin
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.LockdownRed
import dev.robin.privacify.ui.theme.AmberVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```

(Keep any other imports on those lines — verify each line is exactly one import; the five listed are the ones to delete.)

- [ ] **Step 2: Replace usages**

| Old | New |
|---|---|
| `activeColor = RedVibrant,` (Mic card, line 131) | `activeColor = MaterialTheme.colorScheme.micColor,` |
| `activeColor = OrangeVibrant,` (Camera card, line 138) | `activeColor = MaterialTheme.colorScheme.cameraColor,` |
| `activeColor = AmberVibrant,` (Location card, line 145) | `activeColor = MaterialTheme.colorScheme.locationColor,` |
| `.background(RedVibrant.copy(alpha = 0.08f))` (line 156) | `.background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))` |
| `.background(RedVibrant.copy(alpha = 0.2f))` (line 170) | `.background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))` |
| `tint = RedVibrant` (line 176) | `tint = MaterialTheme.colorScheme.error` |
| `color = RedVibrant` (line 185) | `color = MaterialTheme.colorScheme.error` |
| `targetValue = if (activated) LockdownRed else MaterialTheme.colorScheme.primary` (line 208) | `targetValue = if (activated) MaterialTheme.colorScheme.lockdownColor else MaterialTheme.colorScheme.primary` |
| `if (active) GreenVibrant.copy(alpha = 0.12f)` (line 282) | `if (active) MaterialTheme.colorScheme.successColor.copy(alpha = 0.12f)` |
| `tint = if (active) GreenVibrant else MaterialTheme.colorScheme.onSurfaceVariant` (line 295) | `tint = if (active) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurfaceVariant` |
| `color = if (active) GreenVibrant else MaterialTheme.colorScheme.onSurface` (line 303) | `color = if (active) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.onSurface` |

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/lockdown/LockdownScreen.kt
git commit -m "Use dynamic color scheme accents in Lockdown screen"
```

---

### Task 9: OnboardingScreens.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/onboarding/OnboardingScreens.kt:88-93,625-626,651,692,698,704,710`

- [ ] **Step 1: Remove theme color imports (lines 88-93)**

```kotlin
import dev.robin.privacify.ui.theme.AutoGuardPrimary
import dev.robin.privacify.ui.theme.BlueVibrant
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.OrangeVibrant
import dev.robin.privacify.ui.theme.PurpleVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```

- [ ] **Step 2: Replace usages**

| Old | New |
|---|---|
| `val iconTint = if (checked) GreenVibrant else ...` (line 625) | `val iconTint = if (checked) MaterialTheme.colorScheme.successColor else ...` |
| `val iconBg = if (checked) GreenVibrant.copy(alpha = 0.12f) else ...` (line 626) | `val iconBg = if (checked) MaterialTheme.colorScheme.successColor.copy(alpha = 0.12f) else ...` |
| `PrivacifyBadge(text = "ADVANCED", color = OrangeVibrant)` (line 651) | `PrivacifyBadge(text = "ADVANCED", color = MaterialTheme.colorScheme.tertiary)` |
| `color = PurpleVibrant` (line 692) | `color = MaterialTheme.colorScheme.tertiary` |
| `color = BlueVibrant` (line 698) | `color = MaterialTheme.colorScheme.secondary` |
| `color = RedVibrant` (line 704) | `color = MaterialTheme.colorScheme.error` |
| `color = AutoGuardPrimary` (line 710) | `color = MaterialTheme.colorScheme.primary` |

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/onboarding/OnboardingScreens.kt
git commit -m "Use dynamic color scheme accents in onboarding"
```

---

### Task 10: SettingsScreen.kt + HostsEditorScreen.kt

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt:74-78,177,259-260,295-296,385-386,399-400,447,451-453,460,477-478,494,526,548-549`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/HostsEditorScreen.kt:44,182`

- [ ] **Step 1: Remove imports**

SettingsScreen.kt:
```kotlin
import dev.robin.privacify.ui.theme.AutoGuardPrimary
import dev.robin.privacify.ui.theme.BlueVibrant
import dev.robin.privacify.ui.theme.GreenVibrant
import dev.robin.privacify.ui.theme.PurpleVibrant
import dev.robin.privacify.ui.theme.RedVibrant
```
HostsEditorScreen.kt:
```kotlin
import dev.robin.privacify.ui.theme.GreenVibrant
```

- [ ] **Step 2: Replace usages in SettingsScreen.kt**

| Old | New |
|---|---|
| `PrivacifyBadge(text = "FEATURED", color = AutoGuardPrimary)` (line 177) | `color = MaterialTheme.colorScheme.primary` |
| `iconTint = AutoGuardPrimary,` + `iconBackground = AutoGuardPrimary.copy(alpha = 0.12f)` (lines 259-260 and 295-296) | `iconTint = MaterialTheme.colorScheme.primary,` + `iconBackground = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)` |
| `iconTint = BlueVibrant,` + `iconBackground = BlueVibrant.copy(alpha = 0.12f)` (lines 385-386) | `iconTint = MaterialTheme.colorScheme.secondary,` + `iconBackground = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)` |
| `iconTint = PurpleVibrant,` + `iconBackground = PurpleVibrant.copy(alpha = 0.12f)` (lines 399-400) | `iconTint = MaterialTheme.colorScheme.tertiary,` + `iconBackground = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)` |
| `color = if (state.rootAvailable) GreenVibrant else RedVibrant` (line 447) | `color = if (state.rootAvailable) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.error` |
| `state.shizukuReady -> GreenVibrant` / `else -> RedVibrant` (lines 451-453) | `state.shizukuReady -> MaterialTheme.colorScheme.successColor` / `else -> MaterialTheme.colorScheme.error` |
| `PrivacifyChip(text = "Root/Shizuku", color = PurpleVibrant)` (line 460) | `color = MaterialTheme.colorScheme.tertiary` |
| `tint = PurpleVibrant,` + `background = PurpleVibrant.copy(alpha = 0.12f)` (lines 477-478) | `tint = MaterialTheme.colorScheme.tertiary,` + `background = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)` |
| `if (isSelected) PurpleVibrant` (line 494) | `if (isSelected) MaterialTheme.colorScheme.tertiary` |
| `color = if (state.activeShellMethod == "Root") GreenVibrant else PurpleVibrant` (line 526) | `color = if (state.activeShellMethod == "Root") MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary` |
| `iconTint = if (state.batteryOptimizationGranted) GreenVibrant else PurpleVibrant` (line 548) | `iconTint = if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary` |
| `iconBackground = (if (...) GreenVibrant else PurpleVibrant).copy(alpha = 0.12f)` (line 549) | `iconBackground = (if (state.batteryOptimizationGranted) MaterialTheme.colorScheme.successColor else MaterialTheme.colorScheme.tertiary).copy(alpha = 0.12f)` |

- [ ] **Step 3: Replace usage in HostsEditorScreen.kt**

| Old | New |
|---|---|
| `containerColor = GreenVibrant,` (line 182, save button) | `containerColor = MaterialTheme.colorScheme.successColor,` |

- [ ] **Step 4: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/settings/
git commit -m "Use dynamic color scheme accents in Settings"
```

---

### Task 11: Delete dead color constants

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt`

- [ ] **Step 1: Confirm no remaining references**

Run: `rg -rn -g "*.kt" "AutoGuardPrimary|AutoGuardSecondary|AutoGuardGlow|LockdownRed|LockdownRedDark|GreenVibrant|GreenVibrantDark|RedVibrant|OrangeVibrant|AmberVibrant|PurpleVibrant|BlueVibrant|ScoreGreen|ScoreOrange|ScoreRed|GradientStart|GradientMid|GradientEnd|SeedColor" app/src/main/java privacify_pro/app/src/main/java`
Expected: only hits inside `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt` (the definitions themselves).

- [ ] **Step 2: Delete the constants from `Color.kt`**

Delete every val in these families from `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt` (keep all `*Light` / `*Dark` fallback scheme constants):
`SeedColor`, `AutoGuardPrimary`, `AutoGuardSecondary`, `AutoGuardGlow`, `LockdownRed`, `LockdownRedDark`, `GreenVibrant`, `GreenVibrantDark`, `RedVibrant`, `OrangeVibrant`, `AmberVibrant`, `PurpleVibrant`, `BlueVibrant`, `ScoreGreen`, `ScoreOrange`, `ScoreRed`, `GradientStart`, `GradientMid`, `GradientEnd`.

The file should then start at `val PrimaryLight` and contain only the fallback scheme constants (updated dark surface values from Task 2).

- [ ] **Step 3: Verify compile**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew :app:compileProDebugKotlin`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/theme/Color.kt
git commit -m "Remove dead hardcoded accent color constants"
```

---

### Task 12: Full build + pro module check

**Files:** none (verification only)

- [ ] **Step 1: Verify pro module has no references to deleted constants**

Run: `rg -rn -g "*.kt" "Vibrant|LockdownRed|ScoreRed|ScoreOrange|ScoreGreen|AutoGuardPrimary|AutoGuardGlow|GradientStart" privacify_pro/app/src/main`
Expected: no output (pro module never used these; confirm).

- [ ] **Step 2: Full assemble build**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
Expected: `BUILD SUCCESSFUL`

- [ ] **Step 3: Visual verification on device (when connected)**

- Install: `./gradlew installProDebug` or `adb install -r app/build/outputs/apk/pro/debug/app-pro-debug.apk`
- Check: light + dark mode; sensor cards show error/tertiary/secondary hues; score card status color matches; Auto Guard card uses primary gradient; change wallpaper → app accents change; dark mode has no pure-black surfaces.
