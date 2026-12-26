package com.hnesslink.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

private class Palette(
    val accent: Color,
    val accentDark: Color,
    val onAccent: Color,
    val action: Color,
    val onAction: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val red: Color,
    val redOnAction: Color,
    val green: Color,
    val warning: Color,
)

private val DarkPalette = Palette(
    accent = Color(0xFFEBD3AE),
    accentDark = Color(0xFF241C12),
    onAccent = Color(0xFF120D07),
    action = Color(0xFFEBD3AE),
    onAction = Color(0xFF120D07),
    background = Color(0xFF000000),
    surface = Color(0xFF0D0D0C),
    surfaceVariant = Color(0xFF1B1A18),
    outline = Color(0xFF33302C),
    textPrimary = Color(0xFFF5F1EA),
    textSecondary = Color(0xFFADA69C),
    red = Color(0xFFFF7A70),
    redOnAction = Color(0xFFB3261E),
    green = Color(0xFF7FD19B),
    warning = Color(0xFFE8B96A),
)

private val LightPalette = Palette(
    accent = Color(0xFF85561B),
    accentDark = Color(0xFFE8D7BC),
    onAccent = Color(0xFFF8F4EC),
    action = Color(0xFF17120C),
    onAction = Color(0xFFF3DDB8),
    background = Color(0xFFF5F1EA),
    surface = Color(0xFFECE6DB),
    surfaceVariant = Color(0xFFE0D8CA),
    outline = Color(0xFFC9C0B1),
    textPrimary = Color(0xFF120D07),
    textSecondary = Color(0xFF5C5448),
    red = Color(0xFFB3261E),
    redOnAction = Color(0xFFFF7A70),
    green = Color(0xFF2B7549),
    warning = Color(0xFF855300),
)

/**
 * RideBy colours: black ground with one caramel accent, or the inverse when [light] is on.
 *
 * Red, green and amber are used only for status and danger actions.
 */
object HnessColors {
    var light by mutableStateOf(false)
    private val palette get() = if (light) LightPalette else DarkPalette

    val Accent get() = palette.accent
    val AccentDark get() = palette.accentDark
    val OnAccent get() = palette.onAccent
    val Action get() = palette.action
    val OnAction get() = palette.onAction
    val Background get() = palette.background
    val Surface get() = palette.surface
    val SurfaceVariant get() = palette.surfaceVariant
    val Outline get() = palette.outline
    val TextPrimary get() = palette.textPrimary
    val TextSecondary get() = palette.textSecondary
    val Red get() = palette.red
    val RedOnAction get() = palette.redOnAction
    val Green get() = palette.green
    val Warning get() = palette.warning
    val Connected get() = Green
    val Disconnected get() = Red

    /** Solid red behind white text, the same in both modes. */
    val RedDark = Color(0xFFB3261E)
}

private fun colorScheme() = (if (HnessColors.light) lightColorScheme() else darkColorScheme()).copy(
    primary = HnessColors.Accent,
    onPrimary = HnessColors.OnAccent,
    primaryContainer = HnessColors.AccentDark,
    onPrimaryContainer = HnessColors.TextPrimary,
    secondary = HnessColors.TextSecondary,
    onSecondary = HnessColors.Background,
    secondaryContainer = HnessColors.SurfaceVariant,
    onSecondaryContainer = HnessColors.TextPrimary,
    tertiary = HnessColors.Warning,
    onTertiary = HnessColors.Background,
    tertiaryContainer = HnessColors.AccentDark,
    onTertiaryContainer = HnessColors.TextPrimary,
    background = HnessColors.Background,
    onBackground = HnessColors.TextPrimary,
    surface = HnessColors.Surface,
    onSurface = HnessColors.TextPrimary,
    surfaceVariant = HnessColors.SurfaceVariant,
    onSurfaceVariant = HnessColors.TextSecondary,
    outline = HnessColors.Outline,
    outlineVariant = HnessColors.Outline,
    error = HnessColors.Red,
    onError = HnessColors.Background,
    errorContainer = HnessColors.RedDark,
    onErrorContainer = Color.White,
    surfaceContainer = HnessColors.Surface,
    surfaceContainerHigh = HnessColors.SurfaceVariant,
    surfaceContainerHighest = HnessColors.SurfaceVariant,
)

/** Bundled, so the phone's own font style does not replace it. */
private val VictorMono = FontFamily(
    Font(R.font.victor_mono_regular, FontWeight.Normal),
    Font(R.font.victor_mono_medium, FontWeight.Medium),
    Font(R.font.victor_mono_medium, FontWeight.SemiBold),
    Font(R.font.victor_mono_bold, FontWeight.Bold),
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
            colorScheme = colorScheme(),
            typography = typography(),
            content = content,
        )
    }
}
