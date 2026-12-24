package dev.robin.privacify.ui.expressive

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/**
 * Composition locals for the runtime appearance toggles.
 *
 * Defaults match [dev.robin.privacify.core.settings.UserPreferencesManager] so
 * composables read outside a themed tree still see the shipped behaviour.
 * [PrivacifyTheme][dev.robin.privacify.ui.theme.PrivacifyTheme] provides the
 * live values from the user's saved preferences.
 */

/** Whether the nav bar shows text labels under icons. Default `true`. */
val LocalNavLabelsEnabled: ProvidableCompositionLocal<Boolean> =
    compositionLocalOf { DefaultNavLabelsEnabled }

/** Whether motion should collapse to instant snaps. Default `false`. */
val LocalReduceMotion: ProvidableCompositionLocal<Boolean> =
    compositionLocalOf { DefaultReduceMotion }

/** Whether haptic feedback is enabled. Default `true`. */
val LocalHapticsEnabled: ProvidableCompositionLocal<Boolean> =
    compositionLocalOf { DefaultHapticsEnabled }

/** Whether navigation sounds are enabled. Default `false`. */
val LocalNavSoundsEnabled: ProvidableCompositionLocal<Boolean> =
    compositionLocalOf { DefaultNavSoundsEnabled }

/** Selected bottom navigation bar style. Defaults to the standard M3 bar. */
val LocalNavBarStyle: ProvidableCompositionLocal<NavBarStyle> =
    compositionLocalOf { DefaultNavBarStyle }

const val DefaultNavLabelsEnabled: Boolean = true
const val DefaultReduceMotion: Boolean = false
const val DefaultHapticsEnabled: Boolean = true
const val DefaultNavSoundsEnabled: Boolean = false
val DefaultNavBarStyle: NavBarStyle = NavBarStyle.STANDARD
