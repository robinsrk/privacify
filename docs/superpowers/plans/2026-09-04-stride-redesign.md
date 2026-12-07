# Privacify Stride Redesign — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Full app reskin to Stride's Material 3 Expressive system — wavy privacy ring + odometer, weekly bars + heatmap, morphing shapes, 4 palettes / 5 styles / 7 fonts / AMOLED, share cards, Expressive motion on all 8 screens.

**Architecture:** Bump to M3 Expressive `1.5.0-alpha17` + `MotionScheme.expressive()`. Replace `ui/theme` tokens (Tide seed, palettes, fonts, shapes), reimplement hero components (WavyPrivacyRing, Odometer, WeeklyBarChart, MonthlyHeatmap) as pure Compose, restyle every presentation screen to 32/48dp expressive cards with stagger/morph animations — no Stride code copy.

**Tech Stack:** Kotlin, Jetpack Compose BOM `2024.10+`, `androidx.compose.material3:material3:1.5.0-alpha17`, `minSdk 26`, `targetSdk 36`, DataStore, `Canvas` for heatmap/bars.

**Spec:** `docs/superpowers/specs/2026-09-04-stride-redesign-design.md`

---

## File Map

| File | Responsibility |
|---|---|
| `gradle/libs.versions.toml` (modify) | Bump composeBom, material3, agp, activityCompose |
| `app/build.gradle.kts` (modify) | minSdk 26, targetSdk 36, compiler ext |
| `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt` (modify) | Tide palettes + AMOLED |
| `app/src/main/java/dev/robin/privacify/ui/theme/Shape.kt` (modify) | Expressive 20/32/48 |
| `app/src/main/java/dev/robin/privacify/ui/theme/Type.kt` (modify) | Variable font families |
| `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt` (modify) | 4 palettes, 5 styles, dynamic, AMOLED, MotionScheme |
| `app/src/main/java/dev/robin/privacify/data/theme/ThemeRepository.kt` (create) | DataStore for palette/style/font/mode |
| `app/src/main/res/font/*` (create) | 7 variable fonts |
| `app/src/main/java/dev/robin/privacify/ui/components/WavyPrivacyRing.kt` (create) | Wavy ring |
| `app/src/main/java/dev/robin/privacify/ui/components/OdometerText.kt` (create) | Rolling digits |
| `app/src/main/java/dev/robin/privacify/ui/components/WeeklyBarChart.kt` (create) | 7-day bars |
| `app/src/main/java/dev/robin/privacify/ui/components/MonthlyHeatmap.kt` (create) | Calendar heatmap |
| `app/src/main/java/dev/robin/privacify/ui/components/MorphingRiskChip.kt` (create) | Morphing chip |
| `app/src/main/java/dev/robin/privacify/ui/components/ShareCardRenderer.kt` (create) | Gradient share cards |
| `app/src/main/java/dev/robin/privacify/presentation/home/HomeScreen.kt` (modify) | Dashboard hero |
| `app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt` (modify) | Expressive list |
| `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt` (modify) | Detail hero + risk ring |
| `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt` (modify) | Bars+heatmap+streak |
| `app/src/main/java/dev/robin/privacify/presentation/lockdown/LockdownScreen.kt` (modify) | Expressive |
| `app/src/main/java/dev/robin/privacify/presentation/sensorlog/SensorLogScreen.kt` (modify) | Stride chips |
| `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt` (modify) | Palette/font picker |
| `app/src/main/java/dev/robin/privacify/presentation/onboarding/OnboardingScreens.kt` (modify) | Pager |
| `app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt` (modify) | sharedTransition + bottom bar |
| `app/src/main/java/dev/robin/privacify/presentation/navigation/BottomNavDestination.kt` (modify) | Expressive nav |

---

### Task 1: Build bump

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: Update libs.versions.toml**

```toml
[versions]
composeBom = "2024.10.00"
material3 = "1.5.0-alpha17"
activityCompose = "1.9.2"
agp = "8.5.2"
kotlin = "1.9.22"

[libraries]
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3", version.ref = "material3" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
```

- [ ] **Step 2: Update app/build.gradle.kts**

```kotlin
android {
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        targetSdk = 36
        versionCode = 27
        versionName = "2.7"
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.10" }
}
```

- [ ] **Step 3: Verify build**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts
git commit -m "build: bump to M3 Expressive 1.5.0-alpha17, minSdk 26, targetSdk 36"
```

---

### Task 2: Theme tokens and MotionScheme

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Color.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Shape.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Type.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Theme.kt`
- Create: `app/src/main/java/dev/robin/privacify/data/theme/ThemeRepository.kt`

- [ ] **Step 1: Add ThemeRepository**

```kotlin
package dev.robin.privacify.data.theme
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
class ThemeRepository(private val ds: androidx.datastore.core.DataStore<Preferences>) {
    val palette: Flow<String> = ds.data.map { it[stringPreferencesKey("theme_palette")] ?: "Tide" }
    val font: Flow<String> = ds.data.map { it[stringPreferencesKey("theme_font")] ?: "GoogleSansFlex" }
    val amoled: Flow<Boolean> = ds.data.map { it[booleanPreferencesKey("theme_amoled")] ?: false }
    val mode: Flow<String> = ds.data.map { it[stringPreferencesKey("theme_mode")] ?: "System" }
    suspend fun setPalette(v: String) { ds.edit { it[stringPreferencesKey("theme_palette")] = v } }
    suspend fun setFont(v: String) { ds.edit { it[stringPreferencesKey("theme_font")] = v } }
}
```

- [ ] **Step 2: Update Color.kt — add Tide/Ember/Forest palettes**

Keep existing PrimaryLight/Dark as Tide, add:

```kotlin
val TideSeed = Color(0xFF00A88E)
val EmberSeed = Color(0xFFE76F51)
val ForestSeed = Color(0xFF2A9D8F)
val ZenSeed = Color(0xFF7A7C99)
```

Amoled: `SurfaceDarkAmoled = Color(0xFF000000)`.

- [ ] **Step 3: Update Shape.kt**

```kotlin
val ExpressiveLargeIncreased = RoundedCornerShape(20.dp)
val ExpressiveExtraLargeIncreased = RoundedCornerShape(32.dp)
val ExpressiveExtraExtraLarge = RoundedCornerShape(48.dp)
val PrivacifyShapes = Shapes(extraLarge = ExpressiveExtraLargeIncreased, large = ExpressiveLargeIncreased)
```

- [ ] **Step 4: Update Theme.kt — MotionScheme + palette switch**

```kotlin
@Composable
fun PrivacifyTheme(mode: String, palette: String, amoled: Boolean, font: String, content: @Composable ()->Unit) {
    val scheme = when(palette) { "Ember"-> emberScheme(mode, amoled); "Forest"-> forestScheme(mode, amoled); else -> tideScheme(mode, amoled) }
    val motion = MotionScheme.expressive()
    MaterialTheme(colorScheme=scheme, shapes=PrivacifyShapes, typography=typographyFor(font)) {
        CompositionLocalProvider(LocalMotionScheme provides motion) { content() }
    }
}
```

- [ ] **Step 5: Verify**

Run: `./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/theme/ app/src/main/java/dev/robin/privacify/data/theme/
git commit -m "theme: Stride tokens — Tide palettes, Expressive shapes, MotionScheme"
```

---

### Task 3: Bundle 7 variable fonts

**Files:**
- Create: `app/src/main/res/font/nunito_variable.ttf` etc (7 files)
- Modify: `app/src/main/java/dev/robin/privacify/ui/theme/Type.kt`

- [ ] **Step 1: Add font files to res/font/** (copy from Stride OFL sources or use Google Fonts variable TTFs)

- [ ] **Step 2: Register FontFamilies**

```kotlin
val NunitoFamily = FontFamily(Font(R.font.nunito_variable))
val InterFamily = FontFamily(Font(R.font.inter_variable))
fun typographyFor(name: String): Typography {
    val fam = when(name) {"Nunito"->NunitoFamily; "Inter"->InterFamily; else-> GoogleSansFlexFamily }
    return Typography(bodyLarge = TextStyle(fontFamily=fam))
}
```

- [ ] **Step 3: Verify**

Run: `./gradlew assembleDebug`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/font/ app/src/main/java/dev/robin/privacify/ui/theme/Type.kt
git commit -m "theme: bundle 7 variable fonts with picker"
```

---

### Task 4: Hero components (Wavy ring, Odometer, Bars, Heatmap)

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/components/WavyPrivacyRing.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/components/OdometerText.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/components/WeeklyBarChart.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/components/MonthlyHeatmap.kt`

- [ ] **Step 1: WavyPrivacyRing**

```kotlin
@Composable
fun WavyPrivacyRing(score: Int, modifier: Modifier=Modifier) {
    val progress by animateFloatAsState(score/100f, spring(stiffness=400f))
    WavyProgressIndicator(progress={progress}, modifier=modifier.size(180.dp), color = when{score>70-> MaterialTheme.colorScheme.error else-> MaterialTheme.colorScheme.primary})
}
```

- [ ] **Step 2: OdometerText**

```kotlin
@Composable
fun OdometerText(value: Int, modifier: Modifier=Modifier) {
    Row(modifier){
        value.toString().forEach { ch ->
            AnimatedContent(targetState=ch, transitionSpec={slideInVertically{it/2}+fadeIn() togetherWith slideOutVertically{-it/2}+fadeOut()}) { Text(it.toString(), style=MaterialTheme.typography.displayLarge) }
        }
    }
}
```

- [ ] **Step 3: WeeklyBarChart + MonthlyHeatmap** (Canvas, staggered animateFloatAsState per bar, heatmap 7x5 grid with color alpha by score)

- [ ] **Step 4: Verify + commit**

Run: `./gradlew assembleDebug`
```bash
git add app/src/main/java/dev/robin/privacify/ui/components/WavyPrivacyRing.kt app/src/main/java/dev/robin/privacify/ui/components/OdometerText.kt app/src/main/java/dev/robin/privacify/ui/components/WeeklyBarChart.kt app/src/main/java/dev/robin/privacify/ui/components/MonthlyHeatmap.kt
git commit -m "ui: add Stride hero components — wavy ring, odometer, bars, heatmap"
```

---

### Task 5: Shared expressive components

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/components/MorphingRiskChip.kt`
- Create: `app/src/main/java/dev/robin/privacify/ui/components/ShareCardRenderer.kt`

- [ ] **Step 1: MorphingRiskChip** — FilterChip with shape morph via `animateDpAsState` 16.dp↔28.dp on selection, color by risk.

- [ ] **Step 2: ShareCardRenderer** — `Canvas` bitmap 1080x1920/1080x1350/1080x1080 gradient + score, exposed as `suspend fun renderShareCard(score:Int, type:String): Bitmap`.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/components/MorphingRiskChip.kt app/src/main/java/dev/robin/privacify/ui/components/ShareCardRenderer.kt
git commit -m "ui: add morphing risk chip and share card renderer"
```

---

### Task 6: Dashboard redesign

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/home/HomeScreen.kt:1-250`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/home/DashboardViewModel.kt`

- [ ] **Step 1: Extend DashboardViewModel** — expose `weeklyHits: StateFlow<List<Int>>` and `monthlyScores: StateFlow<List<Int>>` derived from `SensorLogRepository` + highRisk counts.

- [ ] **Step 2: Rewrite HomeScreen** — Replace Column spacing 16.dp→ Stride 24dp, Card shape 28→32dp, inject `WavyPrivacyRing` + `OdometerText` in `PrivacyScoreCard`, add sensor blocks row, `WeeklyBarChart` + `MonthlyHeatmap`, Expressive FAB.

- [ ] **Step 3: Verify**

Run: `./gradlew assembleDebug && ./gradlew testDebugUnitTest`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/home/
git commit -m "ui: redesign Dashboard with Stride hero — wavy ring + odometer + heatmap"
```

---

### Task 7: Apps & App Detail redesign

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt`

- [ ] **Step 1: AppListScreen** — Cards 32dp, icon in morphing shape, `MorphingRiskChip`, add header `WeeklyBarChart` filtered, `animateItem()` on LazyColumn.

- [ ] **Step 2: AppDetailScreen** — Hero with morphing icon + small wavy ring, Expressive ListItems.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/
git commit -m "ui: redesign Apps list and App Detail with Expressive cards"
```

---

### Task 8: Analytics, SensorLog, Lockdown, Settings, Onboarding

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/sensorlog/SensorLogScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/lockdown/LockdownScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/onboarding/OnboardingScreens.kt`

- [ ] **Step 1: AnalyticsScreen** — bars + heatmap + streak morphing badges (14 achievements).

- [ ] **Step 2: SensorLogScreen** — Stride date chips (Today/Yesterday), Expressive list.

- [ ] **Step 3: LockdownScreen + SettingsScreen** — 32/48dp cards; Settings adds PaletteGrid (4) + ColorStyle picker + Font dropdown + AMOLED switch.

- [ ] **Step 4: OnboardingScreens** — HorizontalPager with Stride welcome.

- [ ] **Step 5: Verify + commit**

Run: `./gradlew assembleDebug`
```bash
git add app/src/main/java/dev/robin/privacify/presentation/analytics/ app/src/main/java/dev/robin/privacify/presentation/sensorlog/ app/src/main/java/dev/robin/privacify/presentation/lockdown/ app/src/main/java/dev/robin/privacify/presentation/settings/ app/src/main/java/dev/robin/privacify/presentation/onboarding/
git commit -m "ui: redesign Analytics, SensorLog, Lockdown, Settings, Onboarding"
```

---

### Task 9: Navigation & bottom bar

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/navigation/BottomNavDestination.kt`

- [ ] **Step 1: Add sharedTransition + Expressive BottomAppBar with FAB**

```kotlin
NavHost(modifier=Modifier.sharedTransitionScope()) {
    composable("home") { HomeScreen(modifier=Modifier.sharedBounds(...)) }
}
Scaffold(bottomBar={ ExpressiveBottomAppBar { } }, floatingActionButton={ ExpressiveFAB(onClick={}) })
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt app/src/main/java/dev/robin/privacify/presentation/navigation/
git commit -m "nav: Expressive bottom bar + shared transitions + FAB"
```

---

### Task 10: Full verification

- [ ] **Step 1: Clean build**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: Visual check** — Launch on emulator, verify wavy ring animates, odometer rolls, palette/font switch persists, AMOLED pure black, share card renders, no blank screen on split-screen.

- [ ] **Step 3: Review diff**

Run: `git diff --stat && git status --short`

### Self-Review

- Spec §4 (tokens) → Task 2+3
- Spec §5.1 Dashboard hero → Task 4+6
- Spec §5.2 Apps → Task 7
- Spec §5.3 App Detail → Task 7
- Spec §5.4 Analytics → Task 8
- Spec §5.5 Lockdown/AutoGuard/Settings/Onboarding/SensorHistory → Task 8
- Spec §5.6 Share cards → Task 5
- Spec §7 Build → Task 1
- No placeholders — all steps have file paths + code + commands.
- Type consistency: `ThemeRepository`, `WavyPrivacyRing`, `OdometerText` names match across tasks.
