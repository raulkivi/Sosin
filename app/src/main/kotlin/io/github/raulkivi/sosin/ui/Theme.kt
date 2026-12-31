package io.github.raulkivi.sosin.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.raulkivi.sosin.R

/** The colours of the "Signal" look: dark and high in contrast for use at night, amber for signals, red only for SOS. */
object SignalColors {
    val Night = Color(0xFF0B0F14)
    val Panel = Color(0xFF161D27)
    val PanelHigh = Color(0xFF1F2935)
    val Line = Color(0xFF2A3443)
    val LineStrong = Color(0xFF5B6B80)
    val Text = Color(0xFFF2F5F8)
    val Muted = Color(0xFF9AA7B8)
    val Amber = Color(0xFFFFB020)
    val AmberDim = Color(0xFF2B2414)
    val OnAmber = Color(0xFF1A1203)
    val Sos = Color(0xFFFF5A3C)
    val OnSos = Color(0xFF1A0803)
    val Problem = Color(0xFFFF8A73)
    val Cool = Color(0xFFC9D6E8)
}

private val SignalScheme = darkColorScheme(
    primary = SignalColors.Amber,
    onPrimary = SignalColors.OnAmber,
    primaryContainer = SignalColors.AmberDim,
    onPrimaryContainer = SignalColors.Amber,
    inversePrimary = Color(0xFF7A5200),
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
 * The app always uses its own dark colours, whatever the phone's light or dark mode and wallpaper:
 * a signalling tool is used mostly at night, where a bright screen blinds and gives the user away.
 */
@Composable
fun SosinTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SignalScheme, typography = SignalTypography, content = content)
}
