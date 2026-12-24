# Limited-Time Patreon Discount Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the 50% Patreon Pro discount in Settings and a one-time in-app popup to every free user while the offer is active.

**Architecture:** A pure-Kotlin `ProDiscount` object in the free module owns the promo ID, URL, end date and both eligibility rules (`isActive`, `shouldShowPopup`). Two composables in `ui/components/ProDiscountUi.kt` render the Settings hero card and the dialog; `SettingsScreen` shows the card and `PrivacifyApp` shows the dialog once per promo using a flag in `UserPreferencesManager`.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3 Expressive toolkit in `ui.expressive`), DataStore (existing onboarding flow), SharedPreferences (`privacify_prefs`), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-24-patreon-discount-design.md`

## Global Constraints

- Offer ends at the end of **13 January 2027** (local date, inclusive): `ENDS_ON = LocalDate.of(2027, 1, 13)`.
- Promo ID is `pro_50_2026_12`; discount is `50`.
- Patreon URL is `https://www.patreon.com/posts/privacify-159119797`.
- Show nothing in the Pro build: check `ProFeature.isAutoGuardAvailable()` (card) or pass `isPro = true` (popup).
- Free module only; do not reference the Pro update checker (`dev.robin.privacify.pro.update.*`).
- `minSdk` is 26, so `java.time.LocalDate` is available.
- JDK 17 is required for Gradle: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home`.
- `isProBuild` is true if ANY task name in a Gradle invocation contains "Pro" (case-insensitive), so run free tasks and `assembleProDebug` in separate invocations.
- Commit messages must be professional and descriptive.
- The repo is `privacify_free/`; `privacify_pro/` is not touched.

## Review Focus

- Onboarding completion timing: a new user must never get the popup while onboarding is still on screen, and an existing user (onboarding already complete) must get it on the first launch after updating — pinned by `shouldShowPopup` tests for `onboardingCompleted = false` and `onOnboardingRoute = true`, and by `PrivacifyApp` passing the live route.
- Pro builds must never see the card or popup — pinned by the `isPro = true` eligibility test and the `!ProFeature.isAutoGuardAvailable()` card guard.
- Dismissing or tapping the popup must never show it again for the same promo — pinned by the `seen = true` eligibility test and the persisted promo ID in `UserPreferencesManager`.
- Expiry boundary is inclusive on 13 Jan 2027 and inactive on 14 Jan 2027, so neither the card nor the popup lingers after the offer — pinned by the two date tests.
- Recreating the app or completing onboarding after a fresh install must not trigger a second popup once it was answered — pinned by `shouldShowPopup` with `seen = true` plus leaving the popup flag set on both dialog actions.

---

### Task 1: `ProDiscount` policy and unit tests

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/core/discount/ProDiscount.kt`
- Test: `app/src/test/java/dev/robin/privacify/core/discount/ProDiscountTest.kt`

**Interfaces:**
- Consumes: nothing.
- Produces:
  - `dev.robin.privacify.core.discount.ProDiscount.ID: String` = `"pro_50_2026_12"`
  - `ProDiscount.PERCENT: Int` = `50`
  - `ProDiscount.URL: String` = `"https://www.patreon.com/posts/privacify-159119797"`
  - `ProDiscount.ENDS_ON: LocalDate` = `LocalDate.of(2027, 1, 13)`
  - `ProDiscount.isActive(today: LocalDate = LocalDate.now()): Boolean`
  - `ProDiscount.shouldShowPopup(isPro: Boolean, onboardingCompleted: Boolean, onOnboardingRoute: Boolean, seen: Boolean, today: LocalDate = LocalDate.now()): Boolean`

- [ ] **Step 1: Write the failing test**

Create `app/src/test/java/dev/robin/privacify/core/discount/ProDiscountTest.kt`:

```kotlin
package dev.robin.privacify.core.discount

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProDiscountTest {

    private val offerDay = LocalDate.of(2026, 12, 24)
    private val lastDay = LocalDate.of(2027, 1, 13)
    private val dayAfter = LocalDate.of(2027, 1, 14)

    @Test
    fun `offer is active from today through the end date`() {
        assertTrue(ProDiscount.isActive(offerDay))
        assertTrue(ProDiscount.isActive(lastDay))
    }

    @Test
    fun `offer is inactive the day after the end date`() {
        assertFalse(ProDiscount.isActive(dayAfter))
    }

    @Test
    fun `offer constants identify the promotion and link`() {
        assertEquals("pro_50_2026_12", ProDiscount.ID)
        assertEquals(50, ProDiscount.PERCENT)
        assertEquals("https://www.patreon.com/posts/privacify-159119797", ProDiscount.URL)
        assertEquals(LocalDate.of(2027, 1, 13), ProDiscount.ENDS_ON)
    }

    @Test
    fun `popup shows to a free user with completed onboarding`() {
        assertTrue(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup is hidden in pro builds`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = true,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup waits for onboarding to finish and leave the onboarding route`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = false,
                onOnboardingRoute = false,
                seen = false,
                today = offerDay,
            ),
        )
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = true,
                seen = false,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup is never repeated once seen`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = true,
                today = offerDay,
            ),
        )
    }

    @Test
    fun `popup disappears after the offer expires`() {
        assertFalse(
            ProDiscount.shouldShowPopup(
                isPro = false,
                onboardingCompleted = true,
                onOnboardingRoute = false,
                seen = false,
                today = dayAfter,
            ),
        )
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests 'dev.robin.privacify.core.discount.ProDiscountTest'`
Expected: FAIL to compile — `ProDiscount` is unresolved.

- [ ] **Step 3: Implement `ProDiscount`**

Create `app/src/main/java/dev/robin/privacify/core/discount/ProDiscount.kt`:

```kotlin
package dev.robin.privacify.core.discount

import java.time.LocalDate

object ProDiscount {
    const val ID = "pro_50_2026_12"
    const val PERCENT = 50
    const val URL = "https://www.patreon.com/posts/privacify-159119797"
    val ENDS_ON: LocalDate = LocalDate.of(2027, 1, 13)

    fun isActive(today: LocalDate = LocalDate.now()): Boolean = !today.isAfter(ENDS_ON)

    fun shouldShowPopup(
        isPro: Boolean,
        onboardingCompleted: Boolean,
        onOnboardingRoute: Boolean,
        seen: Boolean,
        today: LocalDate = LocalDate.now(),
    ): Boolean = !isPro && onboardingCompleted && !onOnboardingRoute && !seen && isActive(today)
}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest --tests 'dev.robin.privacify.core.discount.ProDiscountTest'`
Expected: PASS — 8 tests, 0 failures.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/core/discount/ProDiscount.kt app/src/test/java/dev/robin/privacify/core/discount/ProDiscountTest.kt
git commit -m "feat(pro): add limited-time discount policy and popup eligibility"
```

---

### Task 2: Discount card and dialog composables

**Files:**
- Create: `app/src/main/java/dev/robin/privacify/ui/components/ProDiscountUi.kt`
- Modify: `app/src/main/java/dev/robin/privacify/ui/components/DesignSystem.kt:119`

**Interfaces:**
- Consumes: `ProDiscount.URL` from Task 1; existing `ExpressiveStatusHeroCard`, `ExpressiveDialog`, `ExpressiveButton`, `ExpressiveOutlinedButton`, `ExpressiveBadgeShape`.
- Produces:
  - `@Composable fun ProDiscountCard(onGetOffer: () -> Unit)` in package `dev.robin.privacify.ui.components`
  - `@Composable fun ProDiscountDialog(onDismiss: () -> Unit, onGetOffer: () -> Unit)` in package `dev.robin.privacify.ui.components`

- [ ] **Step 1: Create `ProDiscountUi.kt`**

Create `app/src/main/java/dev/robin/privacify/ui/components/ProDiscountUi.kt` with:
- `ProDiscountCard(onGetOffer)` rendering `ExpressiveStatusHeroCard` with `title = "50% off Privacify Pro"`, `subtitle = "Limited-time offer — unlock Auto Guard, sensor history and app control."`, `accent = MaterialTheme.colorScheme.primary`, `actionLabel = "Get 50% off"`, `onAction = onGetOffer`, `decorativeShape = ExpressiveBadgeShape.BURST`.
- `ProDiscountDialog(onDismiss, onGetOffer)` rendering `ExpressiveDialog(onDismiss = onDismiss)` with, in order:
  1. a `Row(verticalAlignment = Alignment.CenterVertically)` containing a 40dp `Box` clipped to `RoundedCornerShape(PrivateShapeValues.iconTile)` with `MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)` background and a 20dp `Icon(Icons.Outlined.LocalOffer, tint = primary)`, a 12dp `Spacer`, and a `Text` heading `"50% off Privacify Pro"` using `MaterialTheme.typography.emphasizedTitleLarge`;
  2. body `Text` with exact copy `"For a limited time, get Privacify Pro for half price on Patreon. Unlock Auto Guard, sensor history, app control and more."` using `bodyMedium` / `onSurfaceVariant`;
  3. `ExpressiveButton(text = "Get 50% off", onClick = onGetOffer, modifier = Modifier.fillMaxWidth())`;
  4. `ExpressiveOutlinedButton(text = "Maybe later", onClick = onDismiss, modifier = Modifier.fillMaxWidth())`.

- [ ] **Step 2: Reuse the shared URL in `DesignSystem.kt`**

In `app/src/main/java/dev/robin/privacify/ui/components/DesignSystem.kt`, import `dev.robin.privacify.core.discount.ProDiscount` and replace `private val PRO_URL = "https://www.patreon.com/posts/privacify-159119797"` with `private val PRO_URL = ProDiscount.URL`.

- [ ] **Step 3: Compile the free build**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/ui/components/ProDiscountUi.kt app/src/main/java/dev/robin/privacify/ui/components/DesignSystem.kt
git commit -m "feat(pro): add discount card and dialog components"
```

---

### Task 3: Show the discount card at the top of Settings

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt`

**Interfaces:**
- Consumes: `ProDiscountCard(onGetOffer: () -> Unit)` (Task 2), `ProDiscount.isActive(today)` and `ProDiscount.URL` (Task 1), existing `ProFeature.isAutoGuardAvailable()`.
- Produces: nothing new for later tasks.

- [ ] **Step 1: Wire the card into `SettingsScreen`**

In `SettingsScreen`:
- Add imports for `dev.robin.privacify.core.discount.ProDiscount` and `dev.robin.privacify.ui.components.ProDiscountCard`.
- Add `val uriHandler = LocalUriHandler.current` at the top of `SettingsScreen` (the import already exists).
- Inside the `Column`, immediately after `ExpressiveHeader(title = "Settings", subtitle = null)` and before `ProtectionSection(...)`, add:

```kotlin
if (!ProFeature.isAutoGuardAvailable() && ProDiscount.isActive()) {
    ProDiscountCard(
        onGetOffer = {
            try {
                uriHandler.openUri(ProDiscount.URL)
            } catch (_: Exception) {
            }
        },
    )
}
```

- [ ] **Step 2: Compile and run the unit tests**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL; all unit tests pass.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/presentation/settings/SettingsScreen.kt
git commit -m "feat(settings): show limited-time Pro discount card"
```

---

### Task 4: One-time discount popup for free users

**Files:**
- Modify: `app/src/main/java/dev/robin/privacify/core/settings/UserPreferencesManager.kt`
- Modify: `app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt`

**Interfaces:**
- Consumes: `ProDiscount.shouldShowPopup(...)`, `ProDiscount.ID`, `ProDiscount.URL` (Task 1), `ProDiscountDialog(onDismiss, onGetOffer)` (Task 2), `DatastoreOnboardingRepository.isOnboardingCompleted`.
- Produces:
  - `UserPreferencesManager.isDiscountPopupSeen(promoId: String): Boolean`
  - `UserPreferencesManager.markDiscountPopupSeen(promoId: String)`

- [ ] **Step 1: Add seen-tracking to `UserPreferencesManager`**

Add these methods to `UserPreferencesManager` (using the existing `prefs` field):

```kotlin
fun isDiscountPopupSeen(promoId: String): Boolean =
    prefs.getString("pro_discount_popup_seen", null) == promoId

fun markDiscountPopupSeen(promoId: String) {
    prefs.edit().putString("pro_discount_popup_seen", promoId).apply()
}
```

- [ ] **Step 2: Wire the popup into `PrivacifyApp`**

In `PrivacifyApp`:
- Add imports for `androidx.compose.runtime.mutableStateOf`, `androidx.compose.runtime.remember`, `androidx.compose.runtime.setValue`, `androidx.compose.ui.platform.LocalUriHandler`, `dev.robin.privacify.core.discount.ProDiscount`, `dev.robin.privacify.core.provider.ProFeature`, `dev.robin.privacify.core.settings.UserPreferencesManager`, `dev.robin.privacify.ui.components.ProDiscountDialog`.
- Add state near the top of the composable:

```kotlin
val uriHandler = LocalUriHandler.current
val userPreferences = remember(context) { UserPreferencesManager.getInstance(context) }
val isProBuild = remember { ProFeature.isAutoGuardAvailable() }
var onboardingCompleted by remember { mutableStateOf(false) }
var onboardingChecked by remember { mutableStateOf(false) }
var showDiscountPopup by remember { mutableStateOf(false) }
var discountPopupSeen by remember {
    mutableStateOf(userPreferences.isDiscountPopupSeen(ProDiscount.ID))
}
```

- Replace the existing onboarding `LaunchedEffect(Unit)` with:

```kotlin
LaunchedEffect(Unit) {
    val repo = DatastoreOnboardingRepository(context.applicationContext)
    onboardingCompleted = repo.isOnboardingCompleted.first()
    onboardingChecked = true
    if (!onboardingCompleted) {
        navController.navigate("onboarding")
    }
    repo.isOnboardingCompleted.collect { completed ->
        onboardingCompleted = completed
    }
}
```

- After `currentRoute` is read, add:

```kotlin
LaunchedEffect(onboardingChecked, onboardingCompleted, currentRoute, discountPopupSeen) {
    if (ProDiscount.shouldShowPopup(
            isPro = isProBuild,
            onboardingCompleted = onboardingCompleted,
            onOnboardingRoute = currentRoute == "onboarding",
            seen = discountPopupSeen,
        )
    ) {
        showDiscountPopup = true
    }
}

fun dismissDiscountPopup() {
    userPreferences.markDiscountPopupSeen(ProDiscount.ID)
    discountPopupSeen = true
    showDiscountPopup = false
}
```

- At the end of the composable (after the `SharedTransitionLayout { ... }` block), render:

```kotlin
if (showDiscountPopup) {
    ProDiscountDialog(
        onDismiss = { dismissDiscountPopup() },
        onGetOffer = {
            try {
                uriHandler.openUri(ProDiscount.URL)
            } catch (_: Exception) {
            }
            dismissDiscountPopup()
        },
    )
}
```

- [ ] **Step 3: Run the full unit test suite and build the free variant**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL; 0 test failures (the 8 new `ProDiscountTest` cases plus the existing suite).

- [ ] **Step 4: Build the Pro variant in a separate invocation**

Run: `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home ./gradlew assembleProDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/dev/robin/privacify/core/settings/UserPreferencesManager.kt app/src/main/java/dev/robin/privacify/presentation/PrivacifyApp.kt
git commit -m "feat(pro): show one-time Patreon discount popup to free users"
```
