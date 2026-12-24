package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ZyvoraDarkColorScheme = darkColorScheme(
    primary = ZyvoraViolet,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF2E1A5E),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = ZyvoraBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF172C59),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = ZyvoraCyan,
    onTertiary = Color(0xFF062530),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCardHigh,
    surfaceContainerHighest = Color(0xFF2E3D56),
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle,
    error = ZyvoraRose,
    onError = Color.White,
    errorContainer = Color(0xFF451219),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val ZyvoraLightColorScheme = lightColorScheme(
    primary = ZyvoraViolet,
    onPrimary = LightOnPrimary,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = ZyvoraBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = ZyvoraCyan,
    onTertiary = Color(0xFF062530),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightCardHigh,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardHigh,
    surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
    error = ZyvoraRose,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val ZyvoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val ZyvoraBrandGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(ZyvoraViolet, ZyvoraBlue)
    )

val ZyvoraAccentGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(ZyvoraVioletLight, ZyvoraBlueLight, ZyvoraCyan)
    )

@Composable
fun ZyvoraTheme(
    darkTheme: Boolean = true,
    forceDarkStatusBarIcons: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ZyvoraDarkColorScheme else ZyvoraLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            val useDarkBars = darkTheme || forceDarkStatusBarIcons
            insetsController.isAppearanceLightStatusBars = !useDarkBars
            insetsController.isAppearanceLightNavigationBars = !useDarkBars
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZyvoraTypography,
        shapes = ZyvoraShapes,
        content = content
    )
}
