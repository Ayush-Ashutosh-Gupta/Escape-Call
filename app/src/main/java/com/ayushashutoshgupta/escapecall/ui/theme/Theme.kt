package com.ayushashutoshgupta.escapecall.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = IndigoLight,
    onPrimary = IndigoDark,
    primaryContainer = IndigoDark,
    onPrimaryContainer = IndigoContainer,
    secondary = SlateSecondaryContainer,
    onSecondary = OnSlateSecondaryContainer,
    secondaryContainer = SlateSecondary,
    onSecondaryContainer = Color.White,
    tertiary = AccentRed,
    onTertiary = Color.White,
    tertiaryContainer = AccentRedContainer,
    onTertiaryContainer = OnAccentRedContainer,
    background = CleanDarkBackground,
    onBackground = CleanDarkOnSurface,
    surface = CleanDarkSurface,
    onSurface = CleanDarkOnSurface,
    surfaceVariant = CleanDarkSurfaceVariant,
    onSurfaceVariant = CleanDarkOnSurfaceVariant,
    outline = CleanDarkOutline,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = OnIndigoContainer,
    secondary = SlateSecondary,
    onSecondary = Color.White,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = OnSlateSecondaryContainer,
    tertiary = AccentRed,
    onTertiary = Color.White,
    tertiaryContainer = AccentRedContainer,
    onTertiaryContainer = OnAccentRedContainer,
    background = CleanLightBackground,
    onBackground = CleanLightOnSurface,
    surface = CleanLightSurface,
    onSurface = CleanLightOnSurface,
    surfaceVariant = CleanLightSurfaceVariant,
    onSurfaceVariant = CleanLightOnSurfaceVariant,
    outline = CleanLightOutline,
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

