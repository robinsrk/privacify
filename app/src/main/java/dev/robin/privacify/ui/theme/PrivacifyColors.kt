package dev.robin.privacify.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

val ColorScheme.micColor: Color get() = error
val ColorScheme.cameraColor: Color get() = tertiary
val ColorScheme.locationColor: Color get() = secondary
val ColorScheme.riskHighColor: Color get() = error
val ColorScheme.riskMediumColor: Color get() = tertiary
val ColorScheme.riskLowColor: Color get() = primary
val ColorScheme.lockdownColor: Color get() = error
val ColorScheme.successColor: Color get() = primary
val ColorScheme.sensorGradient: List<Color> get() = listOf(primary, tertiary)
