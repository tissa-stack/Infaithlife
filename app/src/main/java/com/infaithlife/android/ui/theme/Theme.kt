package com.infaithlife.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = IconFill,
    onPrimary = Color.White,
    primaryContainer = DarkVerseHighlight,
    onPrimaryContainer = DarkDeepNavy,
    secondary = DarkDeepNavy,
    onSecondary = DarkDeepNavy,
    tertiary = DarkOutline,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkDeepNavy,
    surface = DarkCardBG,
    onSurface = DarkDeepNavy,
    surfaceVariant = DarkBackground,
    onSurfaceVariant = DarkSubHeading,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkAlertDestructive,
    surfaceContainer = DarkBackground,
)

private val LightColorScheme = lightColorScheme(
    primary = IconFill,
    onPrimary = Color.White,
    primaryContainer = VerseHighlight,
    onPrimaryContainer = DeepNavy,
    secondary = DeepNavy,
    onSecondary = DeepNavy,
    tertiary = Outline,
    onTertiary = DeepNavy,
    background = Background,
    onBackground = DeepNavy,
    surface = CardBG,
    onSurface = DeepNavy,
    surfaceVariant = Background,
    onSurfaceVariant = SubHeading,
    outline = Outline,
    outlineVariant = Outline,
    error = AlertDestructive,
    surfaceContainer = Background,
)

@Composable
fun InFaithTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !darkTheme
            insets.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
