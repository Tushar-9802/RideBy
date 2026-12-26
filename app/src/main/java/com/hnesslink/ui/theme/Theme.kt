package com.hnesslink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.hnesslink.FontSizeSetting
import com.hnesslink.R

/**
 * RideBy dark palette.
 *
 * Black ground, off-white text and one caramel-white accent.
 * Red, green and amber are used only for status and danger actions.
 */
object HnessColors {
    val Accent = Color(0xFFEBD3AE)
    val AccentDark = Color(0xFF241C12)
    val OnAccent = Color(0xFF120D07)

    val Action = Accent
    val OnAction = OnAccent

    val Background = Color(0xFF000000)
    val BackgroundDeep = Color(0xFF000000)
    val Surface = Color(0xFF0D0D0C)
    val SurfaceVariant = Color(0xFF1B1A18)
    val SelectedSurface = Color(0xFF241C12)
    val Outline = Color(0xFF33302C)

    val TextPrimary = Color(0xFFF5F1EA)
    val TextSecondary = Color(0xFFADA69C)

    val Red = Color(0xFFFF7A70)
    val RedDark = Color(0xFFB3261E)
    val Green = Color(0xFF7FD19B)
    val Warning = Color(0xFFE8B96A)
    val Connected = Green
    val Disconnected = Red

    // Names kept as aliases so older code keeps the same single accent.
    val Mint = Accent
    val Yellow = Warning
    val Purple = Accent
    val Blue = Accent
    val Orange = Accent
}

private val HnessLinkColors = darkColorScheme(
    primary = HnessColors.Accent,
    onPrimary = HnessColors.OnAccent,
    primaryContainer = HnessColors.AccentDark,
    onPrimaryContainer = Color(0xFFF5E6CC),
    secondary = HnessColors.TextSecondary,
    onSecondary = HnessColors.Background,
    secondaryContainer = HnessColors.SurfaceVariant,
    onSecondaryContainer = HnessColors.TextPrimary,
    tertiary = HnessColors.Warning,
    onTertiary = Color(0xFF231A00),
    tertiaryContainer = Color(0xFF3A2E0B),
    onTertiaryContainer = Color(0xFFFFE7B0),
    background = HnessColors.Background,
    onBackground = HnessColors.TextPrimary,
    surface = HnessColors.Surface,
    onSurface = HnessColors.TextPrimary,
    surfaceVariant = HnessColors.SurfaceVariant,
    onSurfaceVariant = HnessColors.TextSecondary,
    outline = HnessColors.Outline,
    outlineVariant = Color(0xFF262421),
    error = HnessColors.Red,
    onError = Color(0xFF1B0505),
    errorContainer = Color(0xFF4A1515),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainer = HnessColors.Surface,
    surfaceContainerHigh = HnessColors.SurfaceVariant,
    surfaceContainerHighest = Color(0xFF262421),
)

/** Bundled, so the phone's own font style does not replace it. */
private val VictorMono = FontFamily(
    Font(R.font.victor_mono_regular, FontWeight.Normal),
    Font(R.font.victor_mono_medium, FontWeight.Medium),
    Font(R.font.victor_mono_medium, FontWeight.SemiBold),
    Font(R.font.victor_mono_medium, FontWeight.Bold),
)

private fun typography(): Typography {
    fun style(size: Int, weight: FontWeight = FontWeight.Normal, lineHeight: Int = size + 6) = TextStyle(
        fontFamily = VictorMono,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight,
        letterSpacing = 0.sp,
    )
    return Typography(
        displayLarge = style(56, FontWeight.Bold, 62),
        displayMedium = style(46, FontWeight.Bold, 52),
        displaySmall = style(38, FontWeight.Bold, 44),
        headlineLarge = style(32, FontWeight.Bold, 38),
        headlineMedium = style(28, FontWeight.Bold, 34),
        headlineSmall = style(24, FontWeight.SemiBold, 30),
        titleLarge = style(22, FontWeight.SemiBold, 28),
        titleMedium = style(19, FontWeight.SemiBold, 25),
        titleSmall = style(17, FontWeight.SemiBold, 22),
        bodyLarge = style(18, FontWeight.Normal, 24),
        bodyMedium = style(16, FontWeight.Normal, 22),
        bodySmall = style(14, FontWeight.Normal, 19),
        labelLarge = style(16, FontWeight.SemiBold, 21),
        labelMedium = style(14, FontWeight.Medium, 18),
        labelSmall = style(12, FontWeight.Medium, 16),
    )
}

/**
 * App theme. The font size setting scales every text on every screen by
 * changing the density font scale, so hardcoded sp sizes scale too.
 */
@Composable
fun HnessLinkTheme(
    fontSize: FontSizeSetting = FontSizeSetting.NORMAL,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale * fontSize.scale,
        ),
    ) {
        MaterialTheme(
            colorScheme = HnessLinkColors,
            typography = typography(),
            content = content,
        )
    }
}
