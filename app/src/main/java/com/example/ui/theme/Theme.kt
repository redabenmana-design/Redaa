package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RadarExtendedColors(
  val accept: Color,
  val acceptContainer: Color,
  val caution: Color,
  val cautionContainer: Color,
  val reject: Color,
  val rejectContainer: Color,
  val scan: Color,
  val scanContainer: Color,
  val cardBorder: Color,
  val subtleBorder: Color,
)

private val DarkExtendedColors =
  RadarExtendedColors(
    accept = SignalEmerald,
    acceptContainer = SignalEmeraldDim,
    caution = SignalAmber,
    cautionContainer = SignalAmberDim,
    reject = SignalCoral,
    rejectContainer = SignalCoralDim,
    scan = SignalCyan,
    scanContainer = SignalCyanDim,
    cardBorder = SlateOutline,
    subtleBorder = SlateOutlineSubtle,
  )

private val LightExtendedColors =
  RadarExtendedColors(
    accept = EmeraldLightPrimary,
    acceptContainer = EmeraldLightContainer,
    caution = AmberLight,
    cautionContainer = Color(0xFFFFEFC7),
    reject = CoralLight,
    rejectContainer = Color(0xFFFFDFE6),
    scan = CyanLightSecondary,
    scanContainer = CyanLightContainer,
    cardBorder = DaylightOutline,
    subtleBorder = Color(0xFFE2E8F0),
  )

val LocalRadarColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = SignalEmerald,
    onPrimary = Color(0xFF002114),
    primaryContainer = SignalEmeraldDim,
    onPrimaryContainer = SignalEmeraldBright,
    secondary = SignalCyan,
    onSecondary = Color(0xFF001E2E),
    secondaryContainer = SignalCyanDim,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = SignalAmber,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = SignalAmberDim,
    onTertiaryContainer = Color(0xFFFFDEA0),
    error = SignalCoral,
    onError = Color(0xFF33000E),
    errorContainer = SignalCoralDim,
    onErrorContainer = Color(0xFFFFCCD5),
    background = ObsidianBase,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SlateHigh,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = Color(0xFF002819),
    secondary = CyanLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = CyanLightContainer,
    onSecondaryContainer = Color(0xFF002438),
    tertiary = AmberLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEFC7),
    onTertiaryContainer = Color(0xFF2E1A00),
    error = CoralLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE6),
    onErrorContainer = Color(0xFF410011),
    background = DaylightBase,
    onBackground = TextPrimaryLight,
    surface = DaylightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = DaylightElevated,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightElevated,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = DaylightOutline,
    outlineVariant = Color(0xFFE6ECF4),
  )

val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun OrderRadarTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalRadarColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}

object RadarTheme {
  val colors: RadarExtendedColors
    @Composable get() = LocalRadarColors.current
}
