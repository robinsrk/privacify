# Analytics and Apps UX Refresh

## Goal

Make Analytics and Apps easier to understand and use at a glance without changing
their navigation, data sources, or capabilities. The refresh is mostly UI/UX:
plain-language takeaways, clearer tap affordances, less endless scrolling, and
labelled actions.

## Approach

Chosen approach: **Guided clarity (A)**.

- Analytics gets a plain-language insight hero, a clearly tappable risk
  breakdown, explicit permission-row affordances, and a capped high-risk app
  list with a way to see all.
- Apps gets a labelled Install APK action, filter counts with a selected check,
  a recovery action in the empty state, clearer risk pills, consistent risk
  wording, and labelled batch actions.

The existing Material 3 Expressive components, routes, and palette stay as they
are. No new dependencies, colors, or data sources.

## Analytics Screen

### Header

- Keep title `Analytics`.
- Subtitle: `"N permissions across M apps"` (singular/plural aware); when no
  apps are scanned, `"No apps scanned yet"`.

### Insight hero

A new top `ExpressiveStatusHeroCard` gives the screen a plain-language
takeaway before the numbers. Its content is derived from the real counts:

| Condition | Title | Subtitle | Action |
| --- | --- | --- | --- |
| No apps scanned | `No apps scanned yet` | `Installed apps will appear here after the first scan.` | none |
| High risk > 0 | `N high-risk apps need a closer look` (singular: `1 high-risk app needs a closer look`) | `Review which sensitive permissions they can access.` | `Review high-risk apps` → `app_list/risk/high` |
| High = 0, Medium > 0 | `No high-risk apps found` | `N medium-risk apps worth reviewing.` | `Review medium-risk apps` → `app_list/risk/medium` |
| All low risk | `Every app is low risk` | `N apps checked. No high or medium risk apps found.` | none |

The accent dot uses the risk-high, risk-medium, or success color to match the
state. The insight decision is extracted into a small pure-Kotlin helper so
the copy and action are unit-tested.

### Risk breakdown

- Section title: `Risk breakdown`.
- Replace the three tappable stats columns with a single card of three
  full-width rows: `High risk`, `Medium risk`, `Low risk`.
- Each row shows a 10dp colored dot, label, `"N apps"`, and a trailing chevron.
  Minimum touch height 56dp. Divider between rows.
- Tapping a row opens the existing filtered list (`high`, `medium`, `low`).

### Permission grants

- Section title: `Permission grants`.
- Card helper line at the top: `Tap a permission to see which apps have it.`
- Keep the five real categories and wavy bars. Each row becomes an obvious
  action:
  - label on the left, `"N apps"` plus a trailing chevron on the right;
  - minimum 56dp touch target;
  - click semantics label `View apps`;
  - existing `onPermissionClick` routes unchanged.
- Rename `SMS and phone` to `SMS & phone` for compactness.

### High-risk apps

- Section title: `High risk apps`.
- Cap the inline list at **3 apps** (instead of all high-risk apps). Rows use
  the segmented `ExpressiveGroupRow` style with the real app icon, app name,
  permission summary, and a chevron; tapping opens the existing detail sheet.
- If there are more than 3 high-risk apps, show a full-width tonal button below
  them: `View all N high-risk apps` → `onRiskClick("high")`.
- Empty state card keeps the shield empty state with truthful copy:
  `No high-risk apps` / `No installed app is in the high-risk band.`
- This removes the long list that pushed sensor history off the screen.

### Sensor activity (Pro only)

- Keep the existing section and gating.
- Rename the card title to `Sensor history` to match its destination screen.
- Subtitle: `No sensor usage recorded yet` or `N sessions recorded · Tap to
  view all`.
- Show at most 2 recent sessions instead of 3, keeping the card compact.
- Entering the card opens the existing sensor history route.

## Apps Screen

### Header and search

- Keep title `Apps` and the existing search field/placeholder.
- Subtitle:
  - selection mode: `"N selected · Tap apps to toggle"`;
  - filtered or searching: `"X of Y apps"`;
  - default: `"Y apps · Hold to select"`.
- Replace the unlabeled header icon with a labelled tonal button:
  `Install APK` with the install icon. It uses the existing APK picker.
- In selection mode the header action remains the close icon
  (`Exit selection`).

### Filter chips

- Replace `All / High / Medium / Safe` with count-aware chips:
  `All N`, `High N`, `Medium N`, `Low N`.
- Counts come from the apps matching the current search query (before the
  risk filter), so the chips show how many results each filter would produce.
- The selected chip shows a leading check icon, so selection is not conveyed
  by color alone.
- Use `Low` consistently instead of `Safe`; the filtered list screen title
  becomes `Low risk apps` and its empty title `No low risk apps`.

### Empty state

- If no apps have been scanned: `No apps found` /
  `No installed apps were returned by the last scan.`
- If search or filters match nothing: `No matching apps` /
  `Try a different name, permission or filter.` with a tonal
  `Clear search and filters` action that clears the query and sets the filter
  to All.
- Extend the shared `EmptyAppsState` with an optional action slot.

### App rows

- Keep the real launcher icon, app name, permission summary, and row grouping.
- Replace the tiny dot + risk word with a soft tinted pill using the risk color
  at low alpha with `High risk` / `Medium risk` / `Low risk` text. Risk is
  readable without relying on color alone.
- Apply the same pill and wording in the app detail sheet for consistency.
- Keep frozen pill, selection checkmark, and long-press selection behavior.

### Batch selection bar

- Replace the four unlabeled icon buttons in the batch bar with labelled
  actions: icon above a short label for `Uninstall`, `Freeze` / `Unfreeze`,
  `Clear cache`, and `Force stop`.
- Four actions share the row equally, each with a minimum 48dp touch target.
  Labels may wrap to two lines; disabled actions keep readable labels and are
  dimmed.
- Selection progress, cancel, close, and all existing batch behavior are
  unchanged.

## Files Likely Touched

- `presentation/analytics/AnalyticsScreen.kt`
- `presentation/analytics/AnalyticsInsight.kt` (new pure helper)
- `presentation/apps/AppsScreen.kt`
- `presentation/apps/AppsViewModel.kt` (query-matched counts on `AppsUiState`)
- `presentation/apps/AppListScreen.kt` (Low risk wording)
- `presentation/apps/AppDetailScreen.kt` (shared risk label/pill)
- Unit tests for the insight copy and count/filter logic.

## Out of Scope

- No changes to scanning, risk scoring, permission classification, or data
  models.
- No changes to batch execution, install internals, or write privileges.
- No new navigation destinations, dependencies, theme colors, or localization.
- No broader redesign of App detail, Home, Settings, or onboarding.

## Verification

- Unit tests: existing suite plus new tests for insight selection across
  empty/high/medium/low states and for query-matched filter counts.
- Build free (`testDebugUnitTest assembleDebug`) and Pro (`assembleProDebug`)
  in separate Gradle invocations with JDK 17.
- Device test on the attached device via adb:
  - verify Analytics insight, risk/permission navigation, capped high-risk list
    and `View all` action, and Pro sensor-history card if tested with a Pro
    build;
  - verify Apps labelled Install APK button, count chips, selected check,
    search + empty-state clear action, risk pills, long-press selection bar
    labels, and navigation to filtered lists;
  - capture dark and light screenshots, check logcat for crashes, and confirm
    no destructive batch action is executed during testing.
