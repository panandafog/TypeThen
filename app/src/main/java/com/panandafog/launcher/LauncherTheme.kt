package com.panandafog.launcher

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val ResultCornerRadius = 16.dp
internal val LocalLauncherDarkTheme = compositionLocalOf { false }

private val launcherShapes = Shapes(large = RoundedCornerShape(ResultCornerRadius))

private val lightColors = expressiveLightColorScheme().copy(
    primary = Color(0xFF4D2BB0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCBB8FF),
    onPrimaryContainer = Color(0xFF261648),
    secondaryContainer = Color(0xFFFFB998),
    onSecondaryContainer = Color(0xFF412013),
    tertiaryContainer = Color(0xFFD2EC8F),
    onTertiaryContainer = Color(0xFF263500),
    surface = Color(0xFFFAF6FF),
    onSurface = Color(0xFF24192F),
    onSurfaceVariant = Color(0xFF544761),
    surfaceContainer = Color(0xFFF2E8FE),
    surfaceContainerHigh = Color(0xFFECE0FC),
    surfaceContainerHighest = Color(0xFFE6D8F7),
)

private val darkColors = darkColorScheme(
    primary = Color(0xFFD9C7FF),
    onPrimary = Color(0xFF311967),
    primaryContainer = Color(0xFF5D42AE),
    onPrimaryContainer = Color(0xFFFFF7FF),
    secondaryContainer = Color(0xFFE38E6C),
    onSecondaryContainer = Color(0xFF3F1B10),
    tertiaryContainer = Color(0xFFADC86D),
    onTertiaryContainer = Color(0xFF202E00),
    surface = Color(0xFF181321),
    onSurface = Color(0xFFF1E8FC),
    onSurfaceVariant = Color(0xFFD2C3E0),
    surfaceContainer = Color(0xFF231B30),
    surfaceContainerHigh = Color(0xFF2F233E),
    surfaceContainerHighest = Color(0xFF3B2C4D),
)

private val monochromeLightColors = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8D8D8),
    onPrimaryContainer = Color(0xFF161616),
    secondaryContainer = Color(0xFFE7E7E7),
    onSecondaryContainer = Color(0xFF252525),
    tertiaryContainer = Color(0xFFAAAAAA),
    onTertiaryContainer = Color(0xFF171717),
    surface = Color.White,
    onSurface = Color.Black,
    onSurfaceVariant = Color(0xFF4C4C4C),
    outline = Color(0xFF747474),
    outlineVariant = Color(0xFFC6C6C6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F4F4),
    surfaceContainer = Color(0xFFEEEEEE),
    surfaceContainerHigh = Color(0xFFE7E7E7),
    surfaceContainerHighest = Color(0xFFDDDDDD),
)

private val monochromeDarkColors = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3E3E3E),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondaryContainer = Color(0xFF4C4C4C),
    onSecondaryContainer = Color(0xFFF0F0F0),
    tertiaryContainer = Color(0xFF727272),
    onTertiaryContainer = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFC5C5C5),
    outline = Color(0xFF959595),
    outlineVariant = Color(0xFF494949),
    surfaceContainerLowest = Color(0xFF111111),
    surfaceContainerLow = Color(0xFF1D1D1D),
    surfaceContainer = Color(0xFF222222),
    surfaceContainerHigh = Color(0xFF2B2B2B),
    surfaceContainerHighest = Color(0xFF363636),
)

internal fun LauncherPalette.colorScheme(dark: Boolean): ColorScheme =
    when (this) {
        LauncherPalette.Colorful -> if (dark) darkColors else lightColors
        LauncherPalette.Ocean -> if (dark) oceanDarkColors else oceanLightColors
        LauncherPalette.Forest -> if (dark) forestDarkColors else forestLightColors
        LauncherPalette.Sunset -> if (dark) sunsetDarkColors else sunsetLightColors
        LauncherPalette.Monochrome -> if (dark) monochromeDarkColors else monochromeLightColors
    }

@Composable
internal fun LauncherTheme(palette: LauncherPalette, dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLauncherDarkTheme provides dark) {
        MaterialExpressiveTheme(
            colorScheme = palette.colorScheme(dark),
            shapes = launcherShapes,
            content = content,
        )
    }
}
