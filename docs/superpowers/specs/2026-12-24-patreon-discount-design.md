# Limited-time Patreon discount — design

## Intent

Privacify Pro is 50% off on Patreon for a limited time (about 20 days). Free
users should be able to see the offer in Settings, and every free user — both
existing installs and new installs — should see a one-time popup announcing it
before it expires. The offer is the same Patreon post that already backs the
"Support on Patreon" button.

## Goals

- A prominent promo card at the top of Settings in the free build while the
  offer is active.
- A one-time in-app popup shown to every free user:
  - existing users on their first launch after updating;
  - new users right after they finish onboarding.
- Both the card and popup open the existing Patreon post URL.
- Both disappear automatically once the end date passes.
- Nothing is shown in the Pro build (paid users already have Pro).

## Non-goals

- No fetching the discount or its expiry from Patreon; the offer is a
  compile-time constant in the free module (the free module must never touch
  the Pro update checker).
- No changes to the Pro feature gating, update checker or Pro APK.
- No per-user countdown, coupon code entry or in-app purchase flow.
- No changelog or version bump as part of this change.

## Anti-goals

- Showing the popup repeatedly or to the same user after they dismissed it.
- Advertising the discount after it has expired.
- Adding a discount UI in the Pro build.
- A separate Activity for the popup (the existing `ExpressiveDialog` is
  enough).

## Constraints

- Offer ends at the end of **13 January 2027** (20 days from 24 December
  2026, local date, inclusive). If Patreon's actual end date differs, change
  the single constant.
- `minSdk` is 26, so `java.time.LocalDate` is available.
- Free vs Pro build is `ProFeature.isAutoGuardAvailable()`.
- Onboarding completion is the `completed` boolean in the `onboarding`
  DataStore (`DatastoreOnboardingRepository`).
- UI follows the Material 3 Expressive toolkit in
  `dev.robin.privacify.ui.expressive` (`ExpressiveStatusHeroCard`,
  `ExpressiveDialog`, `ExpressiveButton`, `ExpressiveOutlinedButton`).
- The promo survives only until expiry; the next release after the offer ends
  may delete it.

## Approaches

1. **Promo card at the top of Settings** (below the "Settings" header, above
   Protection): a primary-container hero card with the 50% offer and a "Get 50%
   off" button. Most visible, fits a limited-time promotion, disappears
   automatically after the end date.
2. **A row in the existing About section** (above "Check for updates"):
   low-key, consistent with Settings, easy to scroll past.
3. **A new "Privacify Pro" section lower in Settings**: more room for copy,
   still below the fold.

Chosen: **1**, plus the in-app dialog for the popup. The popup mechanism is
not a real choice: an in-app `ExpressiveDialog` over the app root avoids a
second activity/manifest entry and works in the free module, which is where the
audience lives.

## Design

### Discount source of truth

New pure-Kotlin object `dev.robin.privacify.core.discount.ProDiscount` in the
free module:

- `ID = "pro_50_2026_12"` — identifies this promotion for the one-time popup
  flag, so a future promotion can show its own popup.
- `PERCENT = 50`.
- `URL = "https://www.patreon.com/posts/privacify-159119797"` — shared with
  `DesignSystem.kt`'s existing `PRO_URL`.
- `ENDS_ON = LocalDate.of(2027, 1, 13)`.
- `fun isActive(today: LocalDate = LocalDate.now()): Boolean` — true while
  `today` is on or before `ENDS_ON`.
- `fun shouldShowPopup(isPro: Boolean, onboardingCompleted: Boolean,
  onOnboardingRoute: Boolean, seen: Boolean,
  today: LocalDate = LocalDate.now()): Boolean` — the single popup
  eligibility rule: `!isPro && onboardingCompleted && !onOnboardingRoute &&
  !seen && isActive(today)`.

Unit-tested in `ProDiscountTest` (active before/on the end date, inactive the
next day; every popup eligibility condition).

### Settings card

- New composables in `ui/components/ProDiscountUi.kt`:
  - `ProDiscountCard(onGetOffer)` — built on `ExpressiveStatusHeroCard` with
    title "50% off Privacify Pro", subtitle mentioning it is a limited-time
    offer that unlocks Auto Guard, sensor history and app control, and action
    "Get 50% off".
  - `ProDiscountDialog(onDismiss, onGetOffer)` — `ExpressiveDialog` with a
    shaped icon tile, headline, short copy and "Get 50% off" / "Maybe later"
    buttons.
- `SettingsScreen` renders `ProDiscountCard` directly below
  `ExpressiveHeader` when `!ProFeature.isAutoGuardAvailable() &&
  ProDiscount.isActive()`. Tapping the action opens `ProDiscount.URL` through
  `LocalUriHandler`.
- The "Support on Patreon" buttons in `PrivacifyProDialog` keep working and
  reuse the same URL constant (no copy change there).

### One-time popup

- `UserPreferencesManager` gains `isDiscountPopupSeen(promoId)` and
  `markDiscountPopupSeen(promoId)`, storing the seen promotion ID in
  `privacify_prefs` (a string key).
- `PrivacifyApp` observes onboarding completion (`isOnboardingCompleted`) and
  the current route. When `ProDiscount.shouldShowPopup(...)` is true, it shows
  `ProDiscountDialog`.
  - Existing users: onboarding is already complete, so it shows on first launch
    after updating.
  - New users: onboarding is incomplete until they finish it, then the popup
    shows over Home.
  - `onGetOffer` opens `ProDiscount.URL` and marks seen; `onDismiss` ("Maybe
    later") marks seen. Marking happens on either action, so a killed dialog
    can reappear but a dismissed one never does.
- No popup is shown in the Pro build.

### Expiry

Both entry points check `ProDiscount.isActive()` at composition/effect time, so
after 13 January 2027 neither the card nor the popup appears, with no extra
flag or migration needed.

## What is left to the builder

Nothing structural. The exact copy strings and test bodies are specified in
the plan.
