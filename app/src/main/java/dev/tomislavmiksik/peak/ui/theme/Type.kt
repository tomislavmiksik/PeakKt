package dev.tomislavmiksik.peak.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.tomislavmiksik.peak.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val robotoFlex = GoogleFont("Roboto Flex")

/**
 * Roboto Flex, downloaded through Google Play services. Until it arrives, or on a device without
 * Play services, text falls back to the system Roboto.
 */
val RobotoFlex = FontFamily(
    Font(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = robotoFlex, fontProvider = googleFontProvider, weight = FontWeight.Bold),
)

private fun peakStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    letterSpacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = RobotoFlex,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing,
)

private val baseline = Typography()

/**
 * The M3 scale with Peak's weights: 600 for headline and title so numbers and titles carry the
 * screen. Display large and medium aren't in the design system, so they keep the M3 values.
 */
val AppTypography = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = RobotoFlex),
    displayMedium = baseline.displayMedium.copy(fontFamily = RobotoFlex),
    displaySmall = peakStyle(36, 44, FontWeight.SemiBold, (-0.5).sp),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = RobotoFlex, fontWeight = FontWeight.SemiBold),
    headlineMedium = peakStyle(28, 36, FontWeight.SemiBold, (-0.3).sp),
    headlineSmall = peakStyle(24, 32, FontWeight.SemiBold),
    titleLarge = peakStyle(22, 28, FontWeight.SemiBold),
    titleMedium = peakStyle(16, 24, FontWeight.SemiBold),
    titleSmall = peakStyle(14, 20, FontWeight.SemiBold),
    bodyLarge = peakStyle(16, 24, FontWeight.Normal),
    bodyMedium = peakStyle(14, 20, FontWeight.Normal),
    bodySmall = peakStyle(12, 16, FontWeight.Normal),
    labelLarge = peakStyle(14, 20, FontWeight.SemiBold, 0.1.sp),
    labelMedium = peakStyle(12, 16, FontWeight.SemiBold, 0.2.sp),
    labelSmall = peakStyle(11, 16, FontWeight.Medium, 0.3.sp),
)

/** Text styles outside the M3 scale. */
object PeakTypography {
    /** Block counts ("4 / 7"): 24/28, bold, tabular figures so digits don't shift. */
    val numericCounter = peakStyle(24, 28, FontWeight.Bold).copy(fontFeatureSettings = "tnum")
}
