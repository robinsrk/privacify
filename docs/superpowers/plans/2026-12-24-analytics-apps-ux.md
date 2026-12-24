# Analytics and Apps UX Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the Analytics and Apps screens easier to understand and use at a glance through plain-language insight, clearer tap affordances, capped lists, filter counts, labelled actions, and consistent risk wording.

**Architecture:** A pure `AnalyticsInsight` helper decides the Analytics hero copy/action from real counts, and `AppsUiState` gains query-matched filter counts. The two screens consume those helpers and existing Material 3 Expressive components; no navigation routes, data models, scanning logic, or commands change.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3 Expressive toolkit in `ui.expressive`), JUnit 4, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-24-analytics-apps-ux-design.md`

## Global Constraints

- Build with JDK 17 only (`JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home`); JDK 26+ breaks Kotlin compiler extension 1.5.10.
- Run free tasks (`testDebugUnitTest assembleDebug`) and Pro task (`assembleProDebug`) in separate Gradle invocations because `isProBuild` keys off the task name.
- Use existing Material 3 Expressive components, routes, palette, and data sources. No new dependencies, colors, navigation destinations, or localization.
- Do not change scanning, risk scoring, permission classification, batch execution, install internals, or privileges.
- Exact Analytics copy: `No apps scanned yet`, `Installed apps will appear here after the first scan.`, `1 high-risk app needs a closer look`, `N high-risk apps need a closer look`, `Review which sensitive permissions they can access.`, `Review high-risk apps`, `No high-risk apps found`, `1 medium-risk app worth reviewing.`, `N medium-risk apps worth reviewing.`, `Review medium-risk apps`, `Every app is low risk`, `N apps checked. No high or medium risk apps found.`, `No high-risk apps`, `No installed app is in the high-risk band.`, `Sensor history`, `No sensor usage recorded yet`, `N sessions recorded · Tap to view all`.
- Exact Apps copy: `Install APK`, `N selected · Tap apps to toggle`, `X of Y apps`, `Y apps · Hold to select`, `All N`, `High N`, `Medium N`, `Low N`, `No apps found`, `No installed apps were returned by the last scan.`, `No matching apps`, `Try a different name, permission or filter.`, `Clear search and filters`, `High risk`, `Medium risk`, `Low risk`, `Uninstall`, `Freeze`, `Unfreeze`, `Clear cache`, `Force stop`.
- Attached test device: adb serial `192.168.1.69:41225`. Never execute a destructive batch action (Uninstall, Freeze, Clear cache, Force stop) during QA; only inspect the selection bar and exit selection.

## Review Focus

1. **Search + filter counts and recovery:** with a query typed and a non-All chip selected, chip counts must reflect the query independent of the active filter, and the empty-state clear action must reset both query and filter.
2. **Capped high-risk list:** with fewer than, exactly, and more than 3 high-risk apps, only 3 rows show and `View all N high-risk apps` appears only above 3 and opens the existing high-risk list.
3. **Risk pill readability and wording:** long app names/detail sheets with a frozen pill must not overlap, risk pills stay legible in dark and light modes, and every screen says `Low risk` rather than `Safe`.
4. **Batch bar labels:** all four batch actions stay readable and tappable at phone width (labels may wrap), disabled actions stay readable, and selection mode guidance appears in the header.
5. **Install APK action:** the labelled header button does not collide with the title on phone width, launches the picker, and is replaced by the exit-selection close action in selection mode.

---

### Task 1: Analytics insight policy

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsInsight.kt`
- Create: `app/src/test/java/dev/robin/privacify/presentation/analytics/AnalyticsInsightTest.kt`

**Interfaces:**
- Produces:
  - `enum class AnalyticsInsightAction { HIGH_RISK, MEDIUM_RISK }`
  - `data class AnalyticsInsight(val title: String, val subtitle: String, val actionLabel: String?, val action: AnalyticsInsightAction?)`
  - `fun analyticsInsight(totalApps: Int, highRiskCount: Int, mediumRiskCount: Int, lowRiskCount: Int): AnalyticsInsight`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/dev/robin/privacify/presentation/analytics/AnalyticsInsightTest.kt`:

```kotlin
package dev.robin.privacify.presentation.analytics

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsInsightTest {

    @Test
    fun `no apps scanned`() {
        assertEquals(
            AnalyticsInsight(
                title = "No apps scanned yet",
                subtitle = "Installed apps will appear here after the first scan.",
                actionLabel = null,
                action = null,
            ),
            analyticsInsight(totalApps = 0, highRiskCount = 0, mediumRiskCount = 0, lowRiskCount = 0),
        )
    }

    @Test
    fun `one high risk app uses singular copy`() {
        assertEquals(
            AnalyticsInsight(
                title = "1 high-risk app needs a closer look",
                subtitle = "Review which sensitive permissions they can access.",
                actionLabel = "Review high-risk apps",
                action = AnalyticsInsightAction.HIGH_RISK,
            ),
            analyticsInsight(totalApps = 10, highRiskCount = 1, mediumRiskCount = 4, lowRiskCount = 5),
        )
    }

    @Test
    fun `multiple high risk apps use plural copy and win over medium risk`() {
        assertEquals(
            AnalyticsInsight(
                title = "6 high-risk apps need a closer look",
                subtitle = "Review which sensitive permissions they can access.",
                actionLabel = "Review high-risk apps",
                action = AnalyticsInsightAction.HIGH_RISK,
            ),
            analyticsInsight(totalApps = 117, highRiskCount = 6, mediumRiskCount = 5, lowRiskCount = 106),
        )
    }

    @Test
    fun `medium risk is reviewed when no high risk apps exist`() {
        assertEquals(
            AnalyticsInsight(
                title = "No high-risk apps found",
                subtitle = "5 medium-risk apps worth reviewing.",
                actionLabel = "Review medium-risk apps",
                action = AnalyticsInsightAction.MEDIUM_RISK,
            ),
            analyticsInsight(totalApps = 117, highRiskCount = 0, mediumRiskCount = 5, lowRiskCount = 112),
        )
    }

    @Test
    fun `one medium risk app uses singular copy`() {
        assertEquals(
            "1 medium-risk app worth reviewing.",
            analyticsInsight(totalApps = 3, highRiskCount = 0, mediumRiskCount = 1, lowRiskCount = 2).subtitle,
        )
    }

    @Test
    fun `all low risk needs no action`() {
        assertEquals(
            AnalyticsInsight(
                title = "Every app is low risk",
                subtitle = "106 apps checked. No high or medium risk apps found.",
                actionLabel = null,
                action = null,
            ),
            analyticsInsight(totalApps = 106, highRiskCount = 0, mediumRiskCount = 0, lowRiskCount = 106),
        )
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests 'dev.robin.privacify.presentation.analytics.AnalyticsInsightTest'
```
Expected: FAIL to compile with `Unresolved reference` for `AnalyticsInsight` / `analyticsInsight`.

- [ ] **Step 3: Implement `AnalyticsInsight.kt`**

Create `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsInsight.kt` with the three declarations from Interfaces and the exact copy from Global Constraints. Priority order: `totalApps == 0`, then `highRiskCount > 0`, then `mediumRiskCount > 0`, else all-low. Use `actionLabel = null, action = null` for the no-action states.

- [ ] **Step 4: Run the test to verify it passes**

Run the same test command as Step 2.
Expected: `BUILD SUCCESSFUL`; the XML report shows 6 tests, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsInsight.kt app/src/test/java/dev/robin/privacify/presentation/analytics/AnalyticsInsightTest.kt
git commit -m "feat(analytics): add plain-language insight helper"
```

---

### Task 2: Apps query-matched filter counts

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt:31-53`
- Create: `app/src/test/java/dev/robin/privacify/presentation/apps/AppsUiStateTest.kt`

**Interfaces:**
- Produces:
  - `AppsUiState.queryMatchedApps: List<AppPrivacyInfo>`
  - `AppsUiState.filteredApps: List<AppPrivacyInfo>` (existing property, now `queryMatchedApps` filtered by risk)
  - `AppsUiState.countFor(filter: RiskFilter): Int`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/dev/robin/privacify/presentation/apps/AppsUiStateTest.kt`:

```kotlin
package dev.robin.privacify.presentation.apps

import dev.robin.privacify.domain.apps.AppPrivacyInfo
import dev.robin.privacify.domain.apps.AppRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsUiStateTest {

    private val bank = AppPrivacyInfo(
        packageName = "com.bank",
        appName = "Bank",
        riskLevel = AppRiskLevel.High,
        permissionsSummary = "Camera",
        permissionIcons = listOf("photo_camera"),
    )
    private val messenger = AppPrivacyInfo(
        packageName = "com.messenger",
        appName = "Messenger",
        riskLevel = AppRiskLevel.High,
        permissionsSummary = "Mic",
        permissionIcons = listOf("mic"),
    )
    private val notes = AppPrivacyInfo(
        packageName = "com.notes",
        appName = "Notes",
        riskLevel = AppRiskLevel.Low,
        permissionsSummary = "No sensitive permissions granted",
        permissionIcons = emptyList(),
    )
    private val apps = listOf(bank, messenger, notes)

    @Test
    fun `counts cover all apps when query is blank`() {
        val state = AppsUiState(apps = apps)
        assertEquals(3, state.countFor(RiskFilter.All))
        assertEquals(2, state.countFor(RiskFilter.High))
        assertEquals(0, state.countFor(RiskFilter.Medium))
        assertEquals(1, state.countFor(RiskFilter.Low))
    }

    @Test
    fun `counts follow the query before applying the active filter`() {
        val state = AppsUiState(apps = apps, query = "messenger", filter = RiskFilter.Medium)
        assertEquals(1, state.countFor(RiskFilter.All))
        assertEquals(1, state.countFor(RiskFilter.High))
        assertEquals(0, state.countFor(RiskFilter.Medium))
        assertEquals(0, state.countFor(RiskFilter.Low))
        assertTrue(state.filteredApps.isEmpty())
    }

    @Test
    fun `search also matches permission summary`() {
        val state = AppsUiState(apps = apps, query = "camera")
        assertEquals(listOf(bank), state.queryMatchedApps)
        assertEquals(1, state.countFor(RiskFilter.High))
        assertEquals(1, state.countFor(RiskFilter.All))
    }

    @Test
    fun `filtered apps apply risk filter after query matching`() {
        assertEquals(
            listOf(bank, messenger),
            AppsUiState(apps = apps, filter = RiskFilter.High).filteredApps,
        )
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests 'dev.robin.privacify.presentation.apps.AppsUiStateTest'
```
Expected: FAIL to compile with `Unresolved reference` for `queryMatchedApps` / `countFor`.

- [ ] **Step 3: Implement query-matched properties and counts in `AppsUiState`**

In `app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt`, add:

```kotlin
val queryMatchedApps: List<AppPrivacyInfo>
    get() {
        if (query.isBlank()) return apps
        val q = query.lowercase()
        return apps.filter { app ->
            app.appName.lowercase().contains(q) ||
                app.permissionsSummary.lowercase().contains(q)
        }
    }

val filteredApps: List<AppPrivacyInfo>
    get() = when (filter) {
        RiskFilter.All -> queryMatchedApps
        RiskFilter.High -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.High }
        RiskFilter.Medium -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.Medium }
        RiskFilter.Low -> queryMatchedApps.filter { it.riskLevel == AppRiskLevel.Low }
    }

fun countFor(filter: RiskFilter): Int = when (filter) {
    RiskFilter.All -> queryMatchedApps.size
    RiskFilter.High -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.High }
    RiskFilter.Medium -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.Medium }
    RiskFilter.Low -> queryMatchedApps.count { it.riskLevel == AppRiskLevel.Low }
}
```

- [ ] **Step 4: Run the test to verify it passes**

Run the same test command as Step 2.
Expected: `BUILD SUCCESSFUL`; 4 tests, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/AppsViewModel.kt app/src/test/java/dev/robin/privacify/presentation/apps/AppsUiStateTest.kt
git commit -m "feat(apps): add query-matched risk filter counts"
```

---

### Task 3: Analytics screen UI refresh

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt`

**Interfaces:**
- Consumes: `analyticsInsight(...)` and `AnalyticsInsightAction` from Task 1; existing `ExpressiveStatusHeroCard`, `ExpressiveRowGroup`, `ExpressiveGroupRow`, `ExpressiveTonalButton`, `ExpressiveSection`, `onRiskClick`, `onPermissionClick`.

- [ ] **Step 1: Update header and add insight hero**

Replace the header subtitle with plural-aware copy:
- `state.totalApps == 0` → `No apps scanned yet`
- otherwise → `"${permissionCount} across ${appCount}"` where each is `"$n permission(s)"` / `"$n app(s)"` (`1 permission`, `23 permissions`, `1 app`, `117 apps`).

Immediately after `ExpressiveHeader`, render `InsightHeroCard` using `ExpressiveStatusHeroCard` backed by `analyticsInsight(state.totalApps, state.highRiskCount, state.mediumRiskCount, state.lowRiskCount)`:
- accent: `primary` when no apps, `riskHighColor` when high > 0, `riskMediumColor` when medium > 0, otherwise `successColor`;
- action callback: `HIGH_RISK` → `onRiskClick("high")`, `MEDIUM_RISK` → `onRiskClick("medium")`, no action → `onAction = null`.

- [ ] **Step 2: Replace risk stats columns with tappable breakdown rows**

Replace `RiskSummaryCard`, `RiskStat`, and `VerticalRule` with a `Risk breakdown` section containing a card with three full-width rows:
- `High risk` → count + `onRiskClick("high")` + `riskHighColor`
- `Medium risk` → count + `onRiskClick("medium")` + `riskMediumColor`
- `Low risk` → count + `onRiskClick("low")` + `riskLowColor`

Each row: 10dp colored dot, label (`bodyLarge`, `onSurface`, weight 1f), `"$count app(s)"` (`labelMedium`, `onSurfaceVariant`), 20dp trailing chevron; minimum height 56dp, horizontal padding 16dp, clickable with `onClickLabel = "View apps"`; add hairline dividers with start padding 38dp between rows.

- [ ] **Step 3: Update permission grants and high-risk sections**

Permission card:
- Add helper text at the top: `Tap a permission to see which apps have it.` (`bodySmall`, `onSurfaceVariant`, 16dp side padding, 14dp top).
- Rename `SMS and phone` to `SMS & phone`.
- Each `PermissionBar` header: label left; `"$count app(s)"` + 18dp chevron on the right; clickable with `onClickLabel = "View apps"`; keep existing wavy indicator and colors.

High-risk apps:
- Cap rows at `private const val MAX_HIGH_RISK_ROWS = 3`.
- Render rows with `ExpressiveGroupRow(leading = { real app icon 42dp or warning tile }, title = app.appName, subtitle = app.permissionsSummary, trailing = { 20dp chevron }, onClick = { onAppClick(app) })` inside `ExpressiveRowGroup`.
- If `highRiskApps.size > 3`, show a full-width `ExpressiveTonalButton` below the group: text `"View all ${size} high-risk apps"`, trailing chevron, `onClick = { onRiskClick("high") }`.
- Empty card copy: `No high-risk apps` / `No installed app is in the high-risk band.` (vertical padding 16dp instead of 24dp).

- [ ] **Step 4: Tighten the sensor history card**

In `SensorHistoryCard`:
- Compute `val sessions = remember(events) { pairMiniSessions(events) }`.
- Card title becomes `Sensor history`.
- Subtitle becomes `No sensor usage recorded yet` when empty, else `"${sessions.size} session(s) recorded · Tap to view all"`.
- Show `sessions.take(2)` instead of 3; add `onClickLabel = "View sensor history"` to the card clickable.
- Keep Pro gating, route, icons, and event pairing unchanged.

- [ ] **Step 5: Run unit tests and build the free app**

Run:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug
```
Expected: `BUILD SUCCESSFUL`, all tests pass, debug APK built.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/analytics/AnalyticsScreen.kt
git commit -m "feat(analytics): clarify insights, risk taps and high-risk list"
```

---

### Task 4: Apps screen UX refresh, consistency, and device QA

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt`

**Interfaces:**
- Consumes: `AppsUiState.countFor(...)`, `AppsUiState.queryMatchedApps` from Task 2; existing `ExpressiveTonalButton`, `ExpressiveChip(leadingIcon = ...)`, `ExpressiveEmptyState(action = ...)`.

- [ ] **Step 1: Update Apps header, install action, and subtitle**

- Header subtitle:
  - selection mode → `"${state.selected.size} selected · Tap apps to toggle"`
  - query non-blank or filter != All → `"${state.filteredApps.size} of ${state.apps.size} apps"`
  - otherwise → `"${state.apps.size} apps · Hold to select"`
- Header action when not selecting: replace the icon button with
  `ExpressiveTonalButton(text = "Install APK", leadingIcon = Icons.Outlined.InstallMobile, onClick = { pickApk.launch(APK_MIME_TYPES) })`.
- Selection mode keeps the close icon with content description `Exit selection`.

- [ ] **Step 2: Add count-aware filter chips with selected check**

Replace the four chips with:
`All ${state.countFor(RiskFilter.All)}`, `High ${state.countFor(RiskFilter.High)}`, `Medium ${state.countFor(RiskFilter.Medium)}`, `Low ${state.countFor(RiskFilter.Low)}`.

Each selected chip passes `leadingIcon = Icons.Filled.Check`; unselected passes null. Replace the `Safe` chip with `Low`.

- [ ] **Step 3: Add empty-state recovery**

Extend `internal fun EmptyAppsState` with optional `actionLabel: String? = null, onAction: (() -> Unit)? = null`; when both are present, pass a `ExpressiveEmptyState` `action` rendering `ExpressiveTonalButton(text = actionLabel, onClick = onAction)`.

In `AppsScreen` when `groups.isEmpty()`:
- if `state.apps.isEmpty()`: title `No apps found`, body `No installed apps were returned by the last scan.`, no action.
- otherwise: title `No matching apps`, body `Try a different name, permission or filter.`; if query non-blank or filter != All, action label `Clear search and filters` that sets `query = ""`, calls `viewModel.onQueryChanged("")`, and calls `viewModel.onFilterChanged(RiskFilter.All)`.

Keep `AppListScreen` call compatible via the default parameters.

- [ ] **Step 4: Make risk pills visible and wording consistent**

- Change `appRiskLabel` to return `High risk`, `Medium risk`, `Low risk`.
- Change `RiskBadge` to a soft pill: rounded 50% shape, background `color.copy(alpha = 0.14f)`, horizontal padding 10dp, vertical 5dp, `labelMedium` text in `color`, maxLines 1.
- In `AppRow`, render `RiskBadge(label = appRiskLabel(app.riskLevel), color = riskColor)`.
- In `AppDetailScreen.kt`, replace the local `when` risk label beside `RiskBadge` with `appRiskLabel(app.riskLevel)`.
- In `AppListScreen.kt`, change `Safe apps` to `Low risk apps` and `No safe apps` to `No low risk apps`.

- [ ] **Step 5: Label the batch action bar**

- `BatchActionButton` takes `modifier: Modifier = Modifier` and renders a centered column: 22dp icon above `labelSmall` label (`maxLines = 2`, centered). Use `Modifier.clip(RoundedCornerShape(PrivateShapeValues.iconTile)).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp)`; disabled text/icon use `onSurface.copy(alpha = 0.38f)`, enabled use `onSurface`.
- Each of the four buttons in `BatchActionBar` passes `modifier = Modifier.weight(1f)`; keep existing labels, icons, enabled rules, progress, cancel, and close behavior.

- [ ] **Step 6: Run tests and build free + Pro separately**

Run free:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug
```
Expected: `BUILD SUCCESSFUL`, all tests pass.

Run Pro in a separate invocation:
```bash
JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.21.1/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug
```
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Device QA on the attached device**

Install and launch the free debug build on `192.168.1.69:41225`:
```bash
adb -s 192.168.1.69:41225 install -r app/build/outputs/apk/debug/app-debug.apk
```
If the install fails due to a signature mismatch, stop and ask the user before uninstalling their app.

Verify on the device and capture screenshots in dark and light modes:
- **Analytics:** insight card matches the real high/medium/low counts and its action opens the right list; each risk breakdown row opens `app_list/risk/{level}`; each permission row opens `app_list/perm/{icon}`; high-risk section shows at most 3 rows and `View all N high-risk apps` when applicable; back navigation returns cleanly.
- **Apps:** `Install APK` is visible and launches the system picker (press Back without choosing a file); filter chips show counts and the selected chip has a check; selecting `High` shows `6 of 117 apps` (or the device's real count); searching `zzz` shows the empty state and `Clear search and filters` restores the full list with `All` selected; risk pills render clearly; long-pressing an app shows the batch bar with all four labels readable, then exit selection without triggering any action.
- Check `adb -s 192.168.1.69:41225 logcat -d -s AndroidRuntime:E` has no crash entries.
- Verify light mode with `adb shell cmd uimode night no` (relaunch if needed), then restore the device's previous mode.

If the labelled header button crowd on phone width, adjust only the button label/size or spacing while keeping the visible words `Install APK`; if batch labels wrap awkwardly, adjust the label typography/padding while keeping all four words visible.

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/apps/AppsScreen.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppListScreen.kt app/src/main/java/dev/robin/privacify/presentation/apps/AppDetailScreen.kt
git commit -m "feat(apps): clarify actions, filters and risk labels"
```
