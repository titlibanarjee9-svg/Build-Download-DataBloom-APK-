package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = ForestTealContainer,
    onPrimaryContainer = OnForestTealContainer,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = SolarAmber,
    onTertiary = Color.White,
    tertiaryContainer = SolarAmberContainer,
    onTertiaryContainer = OnSolarAmberContainer,
    background = SurfaceMist,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceCardAlt,
    onSurfaceVariant = InkSecondary,
    outline = InkMuted,
    outlineVariant = BorderSubtle,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF103F30),
    onSecondaryContainer = Color(0xFFAFEAD5),
    tertiary = Color(0xFFE9B95F),
    onTertiary = Color(0xFF3E2700),
    tertiaryContainer = Color(0xFF5B3B05),
    onTertiaryContainer = Color(0xFFFFE5B8),
    background = DarkBackground,
    onBackground = Color(0xFFE7F0EE),
    surface = DarkSurface,
    onSurface = Color(0xFFE7F0EE),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA9C0BC),
    outline = Color(0xFF5A7773),
    outlineVariant = DarkOutline,
    error = Color(0xFFFF8A85),
    onError = Color(0xFF561010),
    errorContainer = Color(0xFF7B1F1F),
    onErrorContainer = Color(0xFFFFDAD8)
)

val DataBloomShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DataBloomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DataBloomTypography,
        shapes = DataBloomShapes,
        content = content
    )
}
