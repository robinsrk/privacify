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

/** Default (Tide) accent: vivid teal. */
val TideSeed = Color(0xFF00A392)
val TideOnPrimaryLight = Color(0xFFFFFFFF)
val TideContainerLight = Color(0xFFB8FFF0)
val TideOnContainerLight = Color(0xFF003730)
val TidePrimaryDark = Color(0xFF4FF5DD)
val TideOnPrimaryDark = Color(0xFF003730)
val TideContainerDark = Color(0xFF07584F)
val TideOnContainerDark = Color(0xFFC8FFF3)

/** Ember: warm terracotta. */
val EmberSeed = Color(0xFFF0623A)

/** Forest: vibrant green. */
val ForestSeed = Color(0xFF1F9D58)

/** Zen: richer indigo-blue. */
val ZenSeed = Color(0xFF5468B8)

// --- status / sensor accents -----------------------------------------------

val SuccessLight = Color(0xFF0E9F62)
val SuccessDark = Color(0xFF4FE39A)
val WarningLight = Color(0xFFD97706)
val WarningDark = Color(0xFFFFC24B)
val DangerLight = Color(0xFFE11D48)
val DangerDark = Color(0xFFFF7A90)
val InfoLight = Color(0xFF2563EB)
val InfoDark = Color(0xFF7CB3FF)

/** Category colours for sensor tiles; fixed so each sensor keeps its identity. */
val MicColor = Color(0xFF7C5CFF)
val CameraColor = Color(0xFFFF9F1C)
val LocationColor = Color(0xFF1E9BFF)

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
