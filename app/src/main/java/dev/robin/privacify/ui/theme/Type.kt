package dev.robin.privacify.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.robin.privacify.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold),
)

val GoogleSansFlexFamily = FontFamily(
    Font(R.font.google_sans_flex_variable, FontWeight.Normal),
    Font(R.font.google_sans_flex_variable, FontWeight.Medium),
    Font(R.font.google_sans_flex_variable, FontWeight.SemiBold),
    Font(R.font.google_sans_flex_variable, FontWeight.Bold),
)

val NunitoFamily = FontFamily(Font(R.font.nunito_variable))
val InterFamily = FontFamily(Font(R.font.inter_variable))
val OutfitFamily = FontFamily(Font(R.font.outfit_variable))
val LexendFamily = FontFamily(Font(R.font.lexend_variable))
val ManropeFamily = FontFamily(Font(R.font.manrope_variable))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk_variable))

private fun typographyWithFamily(family: FontFamily): Typography = Typography(
    displayLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 50.sp, letterSpacing = (-0.4).sp),
    displayMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-0.2).sp),
    displaySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = 0.sp),
    headlineLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = (-0.2).sp),
    headlineMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.1).sp),
    headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    titleSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp)
)

val Typography: Typography = typographyWithFamily(PlusJakartaSans)

fun typographyFor(name: String): Typography {
    val fam = when (name) {
        "Nunito" -> NunitoFamily
        "Inter" -> InterFamily
        "Outfit" -> OutfitFamily
        "Lexend" -> LexendFamily
        "Manrope" -> ManropeFamily
        "SpaceGrotesk", "Space Grotesk", "SpaceGroteskVariable", "space_grotesk_variable" -> SpaceGroteskFamily
        "GoogleSansFlex", "Google Sans Flex", "google_sans_flex_variable" -> GoogleSansFlexFamily
        "PlusJakartaSans", "Plus Jakarta Sans" -> PlusJakartaSans
        else -> GoogleSansFlexFamily
    }
    return typographyWithFamily(fam)
}
