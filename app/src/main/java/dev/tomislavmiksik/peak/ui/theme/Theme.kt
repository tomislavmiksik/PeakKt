package dev.tomislavmiksik.peak.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val lightScheme = lightColorScheme(
    primary = primaryLight,
    onPrimary = onPrimaryLight,
    primaryContainer = primaryContainerLight,
    onPrimaryContainer = onPrimaryContainerLight,
    secondary = secondaryLight,
    onSecondary = onSecondaryLight,
    secondaryContainer = secondaryContainerLight,
    onSecondaryContainer = onSecondaryContainerLight,
    tertiary = tertiaryLight,
    onTertiary = onTertiaryLight,
    tertiaryContainer = tertiaryContainerLight,
    onTertiaryContainer = onTertiaryContainerLight,
    error = errorLight,
    onError = onErrorLight,
    errorContainer = errorContainerLight,
    onErrorContainer = onErrorContainerLight,
    background = backgroundLight,
    onBackground = onBackgroundLight,
    surface = surfaceLight,
    onSurface = onSurfaceLight,
    surfaceVariant = surfaceVariantLight,
    onSurfaceVariant = onSurfaceVariantLight,
    outline = outlineLight,
    outlineVariant = outlineVariantLight,
    scrim = scrimLight,
    inverseSurface = inverseSurfaceLight,
    inverseOnSurface = inverseOnSurfaceLight,
    inversePrimary = inversePrimaryLight,
    surfaceDim = surfaceDimLight,
    surfaceBright = surfaceBrightLight,
    surfaceContainerLowest = surfaceContainerLowestLight,
    surfaceContainerLow = surfaceContainerLowLight,
    surfaceContainer = surfaceContainerLight,
    surfaceContainerHigh = surfaceContainerHighLight,
    surfaceContainerHighest = surfaceContainerHighestLight,
)

private val darkScheme = darkColorScheme(
    primary = primaryDark,
    onPrimary = onPrimaryDark,
    primaryContainer = primaryContainerDark,
    onPrimaryContainer = onPrimaryContainerDark,
    secondary = secondaryDark,
    onSecondary = onSecondaryDark,
    secondaryContainer = secondaryContainerDark,
    onSecondaryContainer = onSecondaryContainerDark,
    tertiary = tertiaryDark,
    onTertiary = onTertiaryDark,
    tertiaryContainer = tertiaryContainerDark,
    onTertiaryContainer = onTertiaryContainerDark,
    error = errorDark,
    onError = onErrorDark,
    errorContainer = errorContainerDark,
    onErrorContainer = onErrorContainerDark,
    background = backgroundDark,
    onBackground = onBackgroundDark,
    surface = surfaceDark,
    onSurface = onSurfaceDark,
    surfaceVariant = surfaceVariantDark,
    onSurfaceVariant = onSurfaceVariantDark,
    outline = outlineDark,
    outlineVariant = outlineVariantDark,
    scrim = scrimDark,
    inverseSurface = inverseSurfaceDark,
    inverseOnSurface = inverseOnSurfaceDark,
    inversePrimary = inversePrimaryDark,
    surfaceDim = surfaceDimDark,
    surfaceBright = surfaceBrightDark,
    surfaceContainerLowest = surfaceContainerLowestDark,
    surfaceContainerLow = surfaceContainerLowDark,
    surfaceContainer = surfaceContainerDark,
    surfaceContainerHigh = surfaceContainerHighDark,
    surfaceContainerHighest = surfaceContainerHighestDark,
)

// Material Theme Builder output; contrast levels aren't wired up yet (TOM-108)
@Suppress("UnusedPrivateProperty")
private val mediumContrastLightColorScheme = lightColorScheme(
    primary = primaryLightMediumContrast,
    onPrimary = onPrimaryLightMediumContrast,
    primaryContainer = primaryContainerLightMediumContrast,
    onPrimaryContainer = onPrimaryContainerLightMediumContrast,
    secondary = secondaryLightMediumContrast,
    onSecondary = onSecondaryLightMediumContrast,
    secondaryContainer = secondaryContainerLightMediumContrast,
    onSecondaryContainer = onSecondaryContainerLightMediumContrast,
    tertiary = tertiaryLightMediumContrast,
    onTertiary = onTertiaryLightMediumContrast,
    tertiaryContainer = tertiaryContainerLightMediumContrast,
    onTertiaryContainer = onTertiaryContainerLightMediumContrast,
    error = errorLightMediumContrast,
    onError = onErrorLightMediumContrast,
    errorContainer = errorContainerLightMediumContrast,
    onErrorContainer = onErrorContainerLightMediumContrast,
    background = backgroundLightMediumContrast,
    onBackground = onBackgroundLightMediumContrast,
    surface = surfaceLightMediumContrast,
    onSurface = onSurfaceLightMediumContrast,
    surfaceVariant = surfaceVariantLightMediumContrast,
    onSurfaceVariant = onSurfaceVariantLightMediumContrast,
    outline = outlineLightMediumContrast,
    outlineVariant = outlineVariantLightMediumContrast,
    scrim = scrimLightMediumContrast,
    inverseSurface = inverseSurfaceLightMediumContrast,
    inverseOnSurface = inverseOnSurfaceLightMediumContrast,
    inversePrimary = inversePrimaryLightMediumContrast,
    surfaceDim = surfaceDimLightMediumContrast,
    surfaceBright = surfaceBrightLightMediumContrast,
    surfaceContainerLowest = surfaceContainerLowestLightMediumContrast,
    surfaceContainerLow = surfaceContainerLowLightMediumContrast,
    surfaceContainer = surfaceContainerLightMediumContrast,
    surfaceContainerHigh = surfaceContainerHighLightMediumContrast,
    surfaceContainerHighest = surfaceContainerHighestLightMediumContrast,
)

// Material Theme Builder output; contrast levels aren't wired up yet (TOM-108)
@Suppress("UnusedPrivateProperty")
private val highContrastLightColorScheme = lightColorScheme(
    primary = primaryLightHighContrast,
    onPrimary = onPrimaryLightHighContrast,
    primaryContainer = primaryContainerLightHighContrast,
    onPrimaryContainer = onPrimaryContainerLightHighContrast,
    secondary = secondaryLightHighContrast,
    onSecondary = onSecondaryLightHighContrast,
    secondaryContainer = secondaryContainerLightHighContrast,
    onSecondaryContainer = onSecondaryContainerLightHighContrast,
    tertiary = tertiaryLightHighContrast,
    onTertiary = onTertiaryLightHighContrast,
    tertiaryContainer = tertiaryContainerLightHighContrast,
    onTertiaryContainer = onTertiaryContainerLightHighContrast,
    error = errorLightHighContrast,
    onError = onErrorLightHighContrast,
    errorContainer = errorContainerLightHighContrast,
    onErrorContainer = onErrorContainerLightHighContrast,
    background = backgroundLightHighContrast,
    onBackground = onBackgroundLightHighContrast,
    surface = surfaceLightHighContrast,
    onSurface = onSurfaceLightHighContrast,
    surfaceVariant = surfaceVariantLightHighContrast,
    onSurfaceVariant = onSurfaceVariantLightHighContrast,
    outline = outlineLightHighContrast,
    outlineVariant = outlineVariantLightHighContrast,
    scrim = scrimLightHighContrast,
    inverseSurface = inverseSurfaceLightHighContrast,
    inverseOnSurface = inverseOnSurfaceLightHighContrast,
    inversePrimary = inversePrimaryLightHighContrast,
    surfaceDim = surfaceDimLightHighContrast,
    surfaceBright = surfaceBrightLightHighContrast,
    surfaceContainerLowest = surfaceContainerLowestLightHighContrast,
    surfaceContainerLow = surfaceContainerLowLightHighContrast,
    surfaceContainer = surfaceContainerLightHighContrast,
    surfaceContainerHigh = surfaceContainerHighLightHighContrast,
    surfaceContainerHighest = surfaceContainerHighestLightHighContrast,
)

// Material Theme Builder output; contrast levels aren't wired up yet (TOM-108)
@Suppress("UnusedPrivateProperty")
private val mediumContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkMediumContrast,
    onPrimary = onPrimaryDarkMediumContrast,
    primaryContainer = primaryContainerDarkMediumContrast,
    onPrimaryContainer = onPrimaryContainerDarkMediumContrast,
    secondary = secondaryDarkMediumContrast,
    onSecondary = onSecondaryDarkMediumContrast,
    secondaryContainer = secondaryContainerDarkMediumContrast,
    onSecondaryContainer = onSecondaryContainerDarkMediumContrast,
    tertiary = tertiaryDarkMediumContrast,
    onTertiary = onTertiaryDarkMediumContrast,
    tertiaryContainer = tertiaryContainerDarkMediumContrast,
    onTertiaryContainer = onTertiaryContainerDarkMediumContrast,
    error = errorDarkMediumContrast,
    onError = onErrorDarkMediumContrast,
    errorContainer = errorContainerDarkMediumContrast,
    onErrorContainer = onErrorContainerDarkMediumContrast,
    background = backgroundDarkMediumContrast,
    onBackground = onBackgroundDarkMediumContrast,
    surface = surfaceDarkMediumContrast,
    onSurface = onSurfaceDarkMediumContrast,
    surfaceVariant = surfaceVariantDarkMediumContrast,
    onSurfaceVariant = onSurfaceVariantDarkMediumContrast,
    outline = outlineDarkMediumContrast,
    outlineVariant = outlineVariantDarkMediumContrast,
    scrim = scrimDarkMediumContrast,
    inverseSurface = inverseSurfaceDarkMediumContrast,
    inverseOnSurface = inverseOnSurfaceDarkMediumContrast,
    inversePrimary = inversePrimaryDarkMediumContrast,
    surfaceDim = surfaceDimDarkMediumContrast,
    surfaceBright = surfaceBrightDarkMediumContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkMediumContrast,
    surfaceContainerLow = surfaceContainerLowDarkMediumContrast,
    surfaceContainer = surfaceContainerDarkMediumContrast,
    surfaceContainerHigh = surfaceContainerHighDarkMediumContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkMediumContrast,
)

// Material Theme Builder output; contrast levels aren't wired up yet (TOM-108)
@Suppress("UnusedPrivateProperty")
private val highContrastDarkColorScheme = darkColorScheme(
    primary = primaryDarkHighContrast,
    onPrimary = onPrimaryDarkHighContrast,
    primaryContainer = primaryContainerDarkHighContrast,
    onPrimaryContainer = onPrimaryContainerDarkHighContrast,
    secondary = secondaryDarkHighContrast,
    onSecondary = onSecondaryDarkHighContrast,
    secondaryContainer = secondaryContainerDarkHighContrast,
    onSecondaryContainer = onSecondaryContainerDarkHighContrast,
    tertiary = tertiaryDarkHighContrast,
    onTertiary = onTertiaryDarkHighContrast,
    tertiaryContainer = tertiaryContainerDarkHighContrast,
    onTertiaryContainer = onTertiaryContainerDarkHighContrast,
    error = errorDarkHighContrast,
    onError = onErrorDarkHighContrast,
    errorContainer = errorContainerDarkHighContrast,
    onErrorContainer = onErrorContainerDarkHighContrast,
    background = backgroundDarkHighContrast,
    onBackground = onBackgroundDarkHighContrast,
    surface = surfaceDarkHighContrast,
    onSurface = onSurfaceDarkHighContrast,
    surfaceVariant = surfaceVariantDarkHighContrast,
    onSurfaceVariant = onSurfaceVariantDarkHighContrast,
    outline = outlineDarkHighContrast,
    outlineVariant = outlineVariantDarkHighContrast,
    scrim = scrimDarkHighContrast,
    inverseSurface = inverseSurfaceDarkHighContrast,
    inverseOnSurface = inverseOnSurfaceDarkHighContrast,
    inversePrimary = inversePrimaryDarkHighContrast,
    surfaceDim = surfaceDimDarkHighContrast,
    surfaceBright = surfaceBrightDarkHighContrast,
    surfaceContainerLowest = surfaceContainerLowestDarkHighContrast,
    surfaceContainerLow = surfaceContainerLowDarkHighContrast,
    surfaceContainer = surfaceContainerDarkHighContrast,
    surfaceContainerHigh = surfaceContainerHighDarkHighContrast,
    surfaceContainerHighest = surfaceContainerHighestDarkHighContrast,
)

/**
 * One macro's colours: [color] for a full block and the +1 button, [container] for its tag and the
 * +½ button, [track] for an empty block. [soft] with [onSoft] on it fills a data tile or a selected
 * chip: the same as [container] in light theme, a faint tint in dark so tiles don't read as solid
 * blocks (TOM-104).
 */
@Immutable
data class ColorFamily(
    val color: Color,
    val onColor: Color,
    val container: Color,
    val onContainer: Color,
    val track: Color,
    val soft: Color = container,
    val onSoft: Color = onContainer,
    /** Fill of a detail chart's bars, where [color] is too bright for a large area. */
    val bar: Color = color,
)

/**
 * Colours outside the M3 scheme. They stay fixed even if dynamic colour is ever turned on, so the
 * macros always read the same.
 */
@Immutable
data class ExtendedColorScheme(
    val macroProtein: ColorFamily,
    val macroCarb: ColorFamily,
    val macroFat: ColorFamily,
    /** Error icon on an `inverseSurface` (snackbars): the error colour of the opposite theme. */
    val inverseError: Color,
    /**
     * Fill of an error box, with [onErrorSoft] text: the error container in light theme, a faint
     * warm tint with the error colour as text in dark (TOM-148). Kept apart from [data].
     */
    val errorSoft: Color,
    val onErrorSoft: Color,
    /**
     * Fill of a good-news notice, with [onPositiveSoft] text: the secondary container in light
     * theme, the primary's faint tint in dark, as for data tiles (TOM-102).
     */
    val positiveSoft: Color,
    val onPositiveSoft: Color,
    /** Soft tints for data: charts, tiles and markers (TOM-104, change 0023). */
    val data: DataColors,
)

/**
 * Soft tinted colour families for data, muted like the Health Connect step's (AGENTS.md,
 * 2026-12-20). [ColorFamily.color] draws lines and points, [ColorFamily.container] fills a tile
 * or marker with [ColorFamily.onContainer] text on it, [ColorFamily.track] is the faintest wash.
 * Never for errors: those keep the scheme's `error` colours.
 */
@Immutable
data class DataColors(
    val weight: ColorFamily,
    val bodyFat: ColorFamily,
    val measurements: ColorFamily,
    val goal: ColorFamily,
    val activity: ColorFamily,
    val sleep: ColorFamily,
    val heart: ColorFamily,
    val protein: ColorFamily,
    val carbs: ColorFamily,
    val fat: ColorFamily,
)

private val primaryFamilyLight = ColorFamily(
    primaryLight, onPrimaryLight, primaryContainerLight, onPrimaryContainerLight, primaryTrackLight,
)
private val primaryFamilyDark = ColorFamily(
    primaryDark, onPrimaryDark, primaryContainerDark, onPrimaryContainerDark, primaryTrackDark,
    soft = primarySoftDark, onSoft = primaryDark,
)
private val tertiaryFamilyLight = ColorFamily(
    tertiaryLight, onTertiaryLight, tertiaryContainerLight, onTertiaryContainerLight, tertiaryTrackLight,
)
private val tertiaryFamilyDark = ColorFamily(
    tertiaryDark, onTertiaryDark, tertiaryContainerDark, onTertiaryContainerDark, tertiaryTrackDark,
    soft = tertiarySoftDark, onSoft = tertiaryDark,
)
private val roseFamilyLight = ColorFamily(
    dataRoseLight, onDataRoseLight, dataRoseContainerLight, onDataRoseContainerLight, dataRoseTrackLight,
)
private val roseFamilyDark = ColorFamily(
    dataRoseDark, onDataRoseDark, dataRoseContainerDark, onDataRoseContainerDark, dataRoseTrackDark,
    soft = dataRoseSoftDark, onSoft = dataRoseDark, bar = dataRoseBarDark,
)
private val lavenderFamilyLight = ColorFamily(
    dataLavenderLight, onDataLavenderLight, dataLavenderContainerLight, onDataLavenderContainerLight,
    dataLavenderTrackLight,
)
private val lavenderFamilyDark = ColorFamily(
    dataLavenderDark, onDataLavenderDark, dataLavenderContainerDark, onDataLavenderContainerDark,
    dataLavenderTrackDark, soft = dataLavenderSoftDark, onSoft = dataLavenderDark,
)

private val macroProteinFamilyLight = ColorFamily(
    color = primaryLight,
    onColor = onPrimaryLight,
    container = primaryContainerLight,
    onContainer = onPrimaryContainerLight,
    track = macroProteinTrackLight,
)

private val macroCarbFamilyLight = ColorFamily(
    color = macroCarbLight,
    onColor = onMacroCarbLight,
    container = macroCarbContainerLight,
    onContainer = onMacroCarbContainerLight,
    track = macroCarbTrackLight,
)

private val macroFatFamilyLight = ColorFamily(
    color = macroFatLight,
    onColor = onMacroFatLight,
    container = macroFatContainerLight,
    onContainer = onMacroFatContainerLight,
    track = macroFatTrackLight,
)

private val macroProteinFamilyDark = ColorFamily(
    color = primaryDark,
    onColor = onPrimaryDark,
    container = primaryContainerDark,
    onContainer = onPrimaryContainerDark,
    track = macroProteinTrackDark,
    soft = primarySoftDark,
    onSoft = primaryDark,
)

private val macroCarbFamilyDark = ColorFamily(
    color = macroCarbDark,
    onColor = onMacroCarbDark,
    container = macroCarbContainerDark,
    onContainer = onMacroCarbContainerDark,
    track = macroCarbTrackDark,
    soft = macroCarbSoftDark,
    onSoft = macroCarbDark,
)

private val macroFatFamilyDark = ColorFamily(
    color = macroFatDark,
    onColor = onMacroFatDark,
    container = macroFatContainerDark,
    onContainer = onMacroFatContainerDark,
    track = macroFatTrackDark,
    soft = macroFatSoftDark,
    onSoft = macroFatDark,
)

val extendedLight = ExtendedColorScheme(
    macroProtein = macroProteinFamilyLight,
    macroCarb = macroCarbFamilyLight,
    macroFat = macroFatFamilyLight,
    inverseError = errorDark,
    errorSoft = errorContainerLight,
    onErrorSoft = onErrorContainerLight,
    positiveSoft = secondaryContainerLight,
    onPositiveSoft = onSecondaryContainerLight,
    data = DataColors(
        weight = primaryFamilyLight,
        bodyFat = roseFamilyLight,
        measurements = tertiaryFamilyLight,
        goal = lavenderFamilyLight,
        activity = primaryFamilyLight,
        sleep = tertiaryFamilyLight,
        heart = roseFamilyLight,
        protein = macroProteinFamilyLight,
        carbs = macroCarbFamilyLight,
        fat = macroFatFamilyLight,
    ),
)

val extendedDark = ExtendedColorScheme(
    macroProtein = macroProteinFamilyDark,
    macroCarb = macroCarbFamilyDark,
    macroFat = macroFatFamilyDark,
    inverseError = errorLight,
    errorSoft = errorSoftDark,
    onErrorSoft = errorDark,
    positiveSoft = primarySoftDark,
    onPositiveSoft = primaryDark,
    data = DataColors(
        weight = primaryFamilyDark,
        bodyFat = roseFamilyDark,
        measurements = tertiaryFamilyDark,
        goal = lavenderFamilyDark,
        activity = primaryFamilyDark,
        sleep = tertiaryFamilyDark,
        heart = roseFamilyDark,
        protein = macroProteinFamilyDark,
        carbs = macroCarbFamilyDark,
        fat = macroFatFamilyDark,
    ),
)

val LocalExtendedColors = staticCompositionLocalOf { extendedLight }

@Composable
fun PeakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Off on purpose: the macro colours have to stay stable next to the scheme.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> darkScheme
        else -> lightScheme
    }

    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) extendedDark else extendedLight,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/**
 * Peak's additions to [MaterialTheme]. Colours and type of the M3 scheme still come from
 * [MaterialTheme]; spacing comes from [PeakSpacing].
 */
object PeakTheme {
    /** Macro colours for protein, carbs and fat. */
    val extendedColors: ExtendedColorScheme
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}
