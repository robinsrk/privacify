package dev.robin.privacify.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.robin.privacify.R

/*
 * M3 type scale — baseline roles plus the 15 emphasized roles.
 *
 * Sizes, line heights and tracking are the published M3 values (see the
 * m3-expressive reference `tokens.md`). Only weight and tracking change between
 * a baseline role and its emphasized counterpart; the size and line height stay
 * identical so swapping the style never reflows a layout.
 */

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
    displayLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = (-0.2).sp),
    displayMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = 0.sp),
    displaySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = 0.sp),
    headlineLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp),
    headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
    titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    // List titles and supporting copy are deliberately one step above the M3
    // baseline: a privacy dashboard is scanned at arm's length, so the row's
    // name and its state have to be readable at a glance.
    titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 26.sp, letterSpacing = 0.15.sp),
    titleSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.3.sp),
    bodyMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.3.sp),
    labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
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

/*
 * Emphasized roles.
 *
 * Material components use baseline styles by default; emphasized styles are an
 * opt-in per element. Use them for headlines, selected states, primary actions
 * and the numbers that carry a screen's takeaway — not for body copy.
 */

val Typography.emphasizedDisplayLarge: TextStyle
    get() = displayLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedDisplayMedium: TextStyle
    get() = displayMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedDisplaySmall: TextStyle
    get() = displaySmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedHeadlineLarge: TextStyle
    get() = headlineLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedHeadlineMedium: TextStyle
    get() = headlineMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedHeadlineSmall: TextStyle
    get() = headlineSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedTitleLarge: TextStyle
    get() = titleLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)

val Typography.emphasizedTitleMedium: TextStyle
    get() = titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.15.sp)

val Typography.emphasizedTitleSmall: TextStyle
    get() = titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp)

val Typography.emphasizedBodyLarge: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp)

val Typography.emphasizedBodyMedium: TextStyle
    get() = bodyMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp)

val Typography.emphasizedBodySmall: TextStyle
    get() = bodySmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)

val Typography.emphasizedLabelLarge: TextStyle
    get() = labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.1.sp)

val Typography.emphasizedLabelMedium: TextStyle
    get() = labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

val Typography.emphasizedLabelSmall: TextStyle
    get() = labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

/** Tabular figures keep live counts and clocks from shifting as they update. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
