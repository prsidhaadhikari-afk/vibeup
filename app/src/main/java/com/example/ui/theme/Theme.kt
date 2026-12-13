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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VibeUpExtraColors(
  val primaryGradient: Brush,
  val softBannerGradient: Brush,
  val cardBorder: Color,
  val cardElevated: Color,
  val pillHighlight: Color,
  val isDark: Boolean,
)

val LocalVibeUpColors =
  staticCompositionLocalOf {
    VibeUpExtraColors(
      primaryGradient = Brush.linearGradient(listOf(VibePurple, VibePink, VibeBlue)),
      softBannerGradient =
        Brush.linearGradient(
          listOf(VibePurple.copy(alpha = 0.12f), VibePink.copy(alpha = 0.12f), VibeBlue.copy(alpha = 0.10f))
        ),
      cardBorder = LightOutline,
      cardElevated = LightSurface,
      pillHighlight = LightSurfaceVariant,
      isDark = false,
    )
  }

private val VibeLightColorScheme =
  lightColorScheme(
    primary = VibePurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = VibePink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF831843),
    tertiary = VibeBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurface,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = VibeErrorLight,
    onError = Color.White,
  )

private val VibeDarkColorScheme =
  darkColorScheme(
    primary = VibePurpleLight,
    onPrimary = Color(0xFF1E0845),
    primaryContainer = Color(0xFF3B1F7A),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = VibePinkSoft,
    onSecondary = Color(0xFF4A0724),
    secondaryContainer = Color(0xFF5D183D),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0A2458),
    tertiaryContainer = Color(0xFF1E3A6D),
    onTertiaryContainer = Color(0xFFDBEAFE),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = VibeErrorDark,
    onError = Color(0xFF450A0A),
  )

val VibeUpShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun VibeUpTheme(
  darkTheme: Boolean,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) VibeDarkColorScheme else VibeLightColorScheme
  val extraColors =
    if (darkTheme) {
      VibeUpExtraColors(
        primaryGradient = Brush.linearGradient(listOf(VibePurpleLight, VibePinkSoft, Color(0xFF60A5FA))),
        softBannerGradient =
          Brush.linearGradient(
            listOf(
              VibePurple.copy(alpha = 0.28f),
              VibePink.copy(alpha = 0.22f),
              VibeBlue.copy(alpha = 0.20f),
            )
          ),
        cardBorder = DarkOutline,
        cardElevated = DarkSurface,
        pillHighlight = DarkSurfaceVariant,
        isDark = true,
      )
    } else {
      VibeUpExtraColors(
        primaryGradient = Brush.linearGradient(listOf(VibePurple, VibePink, VibeBlue)),
        softBannerGradient =
          Brush.linearGradient(
            listOf(
              VibePurple.copy(alpha = 0.12f),
              VibePink.copy(alpha = 0.12f),
              VibeBlue.copy(alpha = 0.10f),
            )
          ),
        cardBorder = LightOutline,
        cardElevated = LightSurface,
        pillHighlight = LightSurfaceVariant,
        isDark = false,
      )
    }

  CompositionLocalProvider(LocalVibeUpColors provides extraColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VibeUpTypography,
      shapes = VibeUpShapes,
      content = content,
    )
  }
}
