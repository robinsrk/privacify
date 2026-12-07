package dev.robin.privacify.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Colour system.
 *
 * Surfaces are deliberately near-neutral: cards sit on graphite or off-white and
 * the accent (Monet or one of the palette seeds) is reserved for controls, icon
 * tiles and status. Only a very small amount of the accent is mixed into surface
 * tones so the UI stays calm and readable at a glance.
 */

// --- neutral surface ramp (dark) -------------------------------------------

val SurfaceDark = Color(0xFF0F0F13)
val SurfaceContainerLowestDark = Color(0xFF0A0A0D)
val SurfaceContainerLowDark = Color(0xFF15151A)
val SurfaceContainerDark = Color(0xFF1A1A20)
val SurfaceContainerHighDark = Color(0xFF22222A)
val SurfaceContainerHighestDark = Color(0xFF2A2A33)
val SurfaceDimDark = Color(0xFF0F0F13)
val SurfaceBrightDark = Color(0xFF33333D)

val OnSurfaceDark = Color(0xFFECECF2)
val OnSurfaceVariantDark = Color(0xFFA3A3B0)
val OutlineDark = Color(0xFF6C6C7A)
val OutlineVariantDark = Color(0xFF2E2E38)
val InverseSurfaceDark = Color(0xFFECECF2)
val InverseOnSurfaceDark = Color(0xFF1A1A20)

// --- neutral surface ramp (light) ------------------------------------------

val SurfaceLight = Color(0xFFFAFAFC)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF6F6F9)
val SurfaceContainerLight = Color(0xFFF1F1F5)
val SurfaceContainerHighLight = Color(0xFFE9E9EF)
val SurfaceContainerHighestLight = Color(0xFFE1E1E9)
val SurfaceDimLight = Color(0xFFDDDDE4)
val SurfaceBrightLight = Color(0xFFFFFFFF)

val OnSurfaceLight = Color(0xFF17171C)
val OnSurfaceVariantLight = Color(0xFF5C5C6A)
val OutlineLight = Color(0xFF8A8A98)
val OutlineVariantLight = Color(0xFFDCDCE4)
val InverseSurfaceLight = Color(0xFF26262F)
val InverseOnSurfaceLight = Color(0xFFF4F4F8)

// --- palette accents --------------------------------------------------------

/** Default (Tide) accent: deep teal. */
val TideSeed = Color(0xFF0E8C7E)
val TideOnPrimaryLight = Color(0xFFFFFFFF)
val TideContainerLight = Color(0xFFC6F2EA)
val TideOnContainerLight = Color(0xFF00332D)
val TidePrimaryDark = Color(0xFF4FD8C6)
val TideOnPrimaryDark = Color(0xFF00332D)
val TideContainerDark = Color(0xFF0A4A43)
val TideOnContainerDark = Color(0xFFC6F2EA)

/** Ember: warm terracotta. */
val EmberSeed = Color(0xFFD2603F)

/** Forest: deep green. */
val ForestSeed = Color(0xFF2F7D4F)

/** Zen: dusty blue-grey. */
val ZenSeed = Color(0xFF55617A)

// --- status / sensor accents -----------------------------------------------

val SuccessLight = Color(0xFF1B7F4B)
val SuccessDark = Color(0xFF5FD08F)
val WarningLight = Color(0xFFA96900)
val WarningDark = Color(0xFFFFC15E)
val DangerLight = Color(0xFFC42B3F)
val DangerDark = Color(0xFFFF9AA6)
val InfoLight = Color(0xFF2F6FEB)
val InfoDark = Color(0xFF8AB4FF)

/** Category colours for sensor tiles; fixed so each sensor keeps its identity. */
val MicColor = Color(0xFF8B7CFF)
val CameraColor = Color(0xFFF0A03C)
val LocationColor = Color(0xFF3BA7F0)

// --- error role -------------------------------------------------------------

val ErrorLight = DangerLight
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD9)
val OnErrorContainerLight = Color(0xFF410004)

val ErrorDark = DangerDark
val OnErrorDark = Color(0xFF4A0912)
val ErrorContainerDark = Color(0xFF5E101C)
val OnErrorContainerDark = Color(0xFFFFDAD9)

val SurfaceDarkAmoled = Color(0xFF000000)
