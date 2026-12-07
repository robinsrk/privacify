package dev.robin.privacify.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** True when the scheme renders on a dark surface. */
val ColorScheme.isDarkScheme: Boolean get() = surface.luminance() < 0.35f

private fun ColorScheme.status(light: Color, dark: Color): Color =
    if (isDarkScheme) dark else light

/** Microphone accent (violet). */
val ColorScheme.micColor: Color get() = MicColor

/** Camera accent (amber). */
val ColorScheme.cameraColor: Color get() = CameraColor

/** Location accent (blue). */
val ColorScheme.locationColor: Color get() = LocationColor

/** High-risk / destructive accent. */
val ColorScheme.riskHighColor: Color get() = error

/** Medium-risk accent. */
val ColorScheme.riskMediumColor: Color get() = status(WarningLight, WarningDark)

/** Low-risk / protected accent. */
val ColorScheme.riskLowColor: Color get() = status(SuccessLight, SuccessDark)

/** Lockdown accent, reserved for irreversible actions. */
val ColorScheme.lockdownColor: Color get() = error

/** Positive status accent. */
val ColorScheme.successColor: Color get() = status(SuccessLight, SuccessDark)

/** Informational accent. */
val ColorScheme.infoColor: Color get() = status(InfoLight, InfoDark)

val ColorScheme.sensorGradient: List<Color> get() = listOf(micColor, cameraColor, locationColor)

/** A low-emphasis tint of [this] colour, suitable for icon tiles and badges. */
fun Color.tileContainer(): Color = copy(alpha = 0.16f)
