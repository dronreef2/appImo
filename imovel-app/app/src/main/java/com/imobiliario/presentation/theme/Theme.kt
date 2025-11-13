package com.imobiliario.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = TextPrimaryDark,
    primaryContainer = PrimaryDark,
    onPrimaryContainer = TextPrimaryDark,
    secondary = Secondary,
    onSecondary = TextPrimaryDark,
    secondaryContainer = SecondaryDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = Accent,
    onTertiary = TextPrimaryDark,
    error = Error,
    onError = TextPrimaryDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = Gray800,
    onSurfaceVariant = TextSecondaryDark,
    outline = Gray600
)

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = TextPrimaryDark,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = TextPrimaryLight,
    secondary = Secondary,
    onSecondary = TextPrimaryDark,
    secondaryContainer = SecondaryLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = Accent,
    onTertiary = TextPrimaryDark,
    error = Error,
    onError = TextPrimaryDark,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Gray100,
    onSurfaceVariant = TextSecondaryLight,
    outline = Gray400
)

@Composable
fun ImovelAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
