package com.example.ui.theme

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
    primary = BentoDarkAccentPurple,
    onPrimary = Color.Black,
    primaryContainer = BentoDarkPurpleContainer,
    onPrimaryContainer = BentoDarkPurpleOnContainer,
    secondary = BentoDarkCyanContainer,
    onSecondary = BentoDarkCyanOnContainer,
    background = BentoDarkBg,
    onBackground = BentoDarkOnBg,
    surface = BentoDarkSurface,
    onSurface = BentoDarkOnBg,
    surfaceVariant = BentoDarkSurfaceVariant,
    onSurfaceVariant = BentoDarkOnBg,
    outline = BentoDarkBorder
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BentoLightAccentPurple,
    onPrimary = Color.White,
    primaryContainer = BentoLightPurpleContainer,
    onPrimaryContainer = BentoLightPurpleOnContainer,
    secondary = BentoLightCyanContainer,
    onSecondary = BentoLightCyanOnContainer,
    background = BentoLightBg,
    onBackground = BentoLightOnBg,
    surface = BentoLightSurface,
    onSurface = BentoLightOnBg,
    surfaceVariant = BentoLightSurfaceVariant,
    onSurfaceVariant = BentoLightOnBg,
    outline = BentoLightBorder
  )


@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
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
