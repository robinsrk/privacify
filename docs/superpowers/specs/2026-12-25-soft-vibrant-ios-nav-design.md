# Soft Vibrant, Bottom Sheets, and iOS Navbar Design

**Date:** 2026-12-25
**Branch:** `feat/analytics-apps-ux`

## Goals

1. Modernize the app-wide geometry with rounder cards, rows, sheets and chips.
2. Brighten the palette and tinted surfaces so the UI feels more vibrant while
   preserving contrast, Monet and the existing palette/color-style controls.
3. Present every dialog as a modal bottom sheet.
4. Add a user-selectable navigation bar style: **Standard** (existing M3 bar)
   and **iOS** (floating, glassy, animated).

## 1. Soft Vibrant Geometry

`PrivateShapeValues` becomes the source of truth:

- `listItem`: 4dp → **20dp** (rows are rounded capsules instead of slabs)
- `listItemActive`: 16dp → **28dp**
- `card`: 12dp → **24dp**
- `sheet` / `dialog`: 28dp → **32dp**
- `iconTile`: 12dp → **16dp**
- `buttonPressed`: 8dp → **12dp**

`PrivateShapes` scale shifts upward: extraSmall 6, small 12, medium 16,
large 20, extraLarge 32. Search stays pill-shaped; chips become full pills.

## 2. Vibrant Color

- Push the Tide, Ember, Forest and Zen seeds and their dark counterparts toward
  higher chroma.
- Brighten sensor accents (violet mic, amber camera, azure location), status
  colours (success, warning, danger, info), and increase `tileContainer()`
  alpha from 0.16 to 0.22.
- Increase the accent tint mixed into surfaces (`withNeutralSurfaces`) and the
  container saturation in `accentScheme` and `applyColorStyle`.
- Keep AMOLED pure black for `background`/`surface`/`surfaceContainerLowest`.

## 3. Dialogs as Bottom Sheets

`ExpressiveDialog` is reimplemented as a modal bottom sheet (delegating to
`ExpressiveBottomSheet` with `skipPartiallyExpanded = true`) so every existing
dialog call site automatically gets sheet presentation, scrim, drag handle and
rounded top corners. `BasicAlertDialog` and the dialog-only shape are removed.

## 4. iOS Navbar Style

- Add `NavBarStyle { STANDARD, IOS }` plus `parseNavBarStyle(value)` in the
  expressive package (pure Kotlin, unit tested).
- Persist `ui_nav_bar_style` (`"standard"` default, `"ios"`) in
  `UserPreferencesManager` and provide `LocalNavBarStyle` from `PrivacifyTheme`.
- `ExpressiveFloatingNavBar` branches on the style:
  - **Standard:** unchanged M3 `NavigationBar`.
  - **iOS:** a floating glass capsule inset from the screen edges with a
    translucent gradient surface, hairline highlight border and soft shadow.
    Tabs have a spring-animated sliding selection pill, animated icon tint and
    spring icon scale; labels follow the existing Navigation labels setting.
    Detail routes use a matching floating glass back/title capsule.
  - Reduce motion snaps every transition.
- Settings → Appearance gains a **Navigation bar** chip row: Standard / iOS.

## Review Focus

- Ensure light, dark and AMOLED themes remain readable after strong tinting.
- Dialog content with long text or scrolling lists must remain reachable in a
  bottom sheet with the keyboard.
- iOS nav bar must respect reduced motion and existing navigation labels/sounds
  and haptic toggles.
