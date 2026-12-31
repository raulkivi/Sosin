package io.github.raulkivi.sosin.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.raulkivi.sosin.R

/**
 * The colours of the "Signal" look: amber for signals and main actions, red only for SOS.
 * The dark set is made for use at night; the light set for daylight, where a dark screen is hard to read.
 */
object SignalColors {
    val Amber = Color(0xFFFFB020)
    val OnAmber = Color(0xFF1A1203)
    val Sos = Color(0xFFFF5A3C)
    val OnSos = Color(0xFF1A0803)

    // Dark
    val Night = Color(0xFF0B0F14)
    val Panel = Color(0xFF161D27)
    val PanelHigh = Color(0xFF1F2935)
    val Line = Color(0xFF2A3443)
    val LineStrong = Color(0xFF5B6B80)
    val Text = Color(0xFFF2F5F8)
    val Muted = Color(0xFF9AA7B8)
    val AmberDim = Color(0xFF2B2414)
    val Problem = Color(0xFFFF8A73)
    val Cool = Color(0xFFC9D6E8)

    // Light
    val Day = Color(0xFFF2F4F7)
    val Paper = Color(0xFFFFFFFF)
    val PaperLow = Color(0xFFE6EAF0)
    val DayLine = Color(0xFFD3DAE3)
    val DayLineStrong = Color(0xFF66758A)
    val Ink = Color(0xFF0B0F14)
    val DayMuted = Color(0xFF4A5868)

    /** Amber dark enough to be read as text and seen as an outline on a light background. */
    val AmberInk = Color(0xFF855600)
    val AmberWash = Color(0xFFFFE9BF)
    val DayProblem = Color(0xFFB3261E)
    val DayCool = Color(0xFF2F4A6B)
}

private val DarkScheme = darkColorScheme(
    primary = SignalColors.Amber,
    onPrimary = SignalColors.OnAmber,
    primaryContainer = SignalColors.AmberDim,
    onPrimaryContainer = SignalColors.Amber,
    inversePrimary = SignalColors.AmberInk,
    secondary = SignalColors.Amber,
    onSecondary = SignalColors.OnAmber,
    secondaryContainer = SignalColors.AmberDim,
    onSecondaryContainer = SignalColors.Amber,
    tertiary = SignalColors.Cool,
    onTertiary = SignalColors.Night,
    tertiaryContainer = SignalColors.PanelHigh,
    onTertiaryContainer = SignalColors.Text,
    background = SignalColors.Night,
    onBackground = SignalColors.Text,
    surface = SignalColors.Night,
    onSurface = SignalColors.Text,
    surfaceVariant = SignalColors.PanelHigh,
    onSurfaceVariant = SignalColors.Muted,
    surfaceTint = SignalColors.Amber,
    inverseSurface = SignalColors.Text,
    inverseOnSurface = SignalColors.Night,
    error = SignalColors.Problem,
    onError = SignalColors.OnSos,
    errorContainer = SignalColors.Sos,
    onErrorContainer = SignalColors.OnSos,
    outline = SignalColors.LineStrong,
    outlineVariant = SignalColors.Line,
    surfaceBright = SignalColors.PanelHigh,
    surfaceDim = SignalColors.Night,
    surfaceContainerLowest = SignalColors.Night,
    surfaceContainerLow = SignalColors.Panel,
    surfaceContainer = SignalColors.Panel,
    surfaceContainerHigh = SignalColors.Panel,
    surfaceContainerHighest = SignalColors.PanelHigh,
)

private val LightScheme = lightColorScheme(
    primary = SignalColors.AmberInk,
    onPrimary = SignalColors.Paper,
    primaryContainer = SignalColors.AmberWash,
    onPrimaryContainer = SignalColors.AmberInk,
    inversePrimary = SignalColors.Amber,
    secondary = SignalColors.AmberInk,
    onSecondary = SignalColors.Paper,
    secondaryContainer = SignalColors.AmberWash,
    onSecondaryContainer = SignalColors.AmberInk,
    tertiary = SignalColors.DayCool,
    onTertiary = SignalColors.Paper,
    tertiaryContainer = SignalColors.PaperLow,
    onTertiaryContainer = SignalColors.Ink,
    background = SignalColors.Day,
    onBackground = SignalColors.Ink,
    surface = SignalColors.Day,
    onSurface = SignalColors.Ink,
    surfaceVariant = SignalColors.PaperLow,
    onSurfaceVariant = SignalColors.DayMuted,
    surfaceTint = SignalColors.AmberInk,
    inverseSurface = SignalColors.Ink,
    inverseOnSurface = SignalColors.Day,
    error = SignalColors.DayProblem,
    onError = SignalColors.Paper,
    errorContainer = SignalColors.Sos,
    onErrorContainer = SignalColors.OnSos,
    outline = SignalColors.DayLineStrong,
    outlineVariant = SignalColors.DayLine,
    surfaceBright = SignalColors.Paper,
    surfaceDim = SignalColors.PaperLow,
    surfaceContainerLowest = SignalColors.Paper,
    surfaceContainerLow = SignalColors.Paper,
    surfaceContainer = SignalColors.Paper,
    surfaceContainerHigh = SignalColors.Paper,
    surfaceContainerHighest = SignalColors.PaperLow,
)

@OptIn(ExperimentalTextApi::class)
private fun grotesk(weight: FontWeight) =
    Font(R.font.space_grotesk, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

/** Space Grotesk for titles and for the message itself; everything else stays in the phone's own font. */
val HeadingFont = FontFamily(grotesk(FontWeight.Medium), grotesk(FontWeight.SemiBold), grotesk(FontWeight.Bold))

private fun TextStyle.heading(weight: FontWeight = FontWeight.Bold) = copy(fontFamily = HeadingFont, fontWeight = weight)

private val SignalTypography = Typography().run {
    copy(
        displayLarge = displayLarge.heading(),
        displayMedium = displayMedium.heading(),
        displaySmall = displaySmall.heading(),
        headlineLarge = headlineLarge.heading(),
        headlineMedium = headlineMedium.heading(),
        headlineSmall = headlineSmall.heading(FontWeight.SemiBold),
        titleLarge = titleLarge.heading(),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/**
 * The app has its own colours and does not take them from the wallpaper. It follows the phone's light or
 * dark mode: dark for the night, where a bright screen blinds, light for daylight.
 */
@Composable
fun SosinTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = SignalTypography, content = content)
}
