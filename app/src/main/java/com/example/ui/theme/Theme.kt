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

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlue400,
    onPrimary = Color.White,
    primaryContainer = Navy700,
    onPrimaryContainer = RoyalBlue100,
    secondary = SkyCyan400,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF0C3B5E),
    onSecondaryContainer = SkyCyan100,
    tertiary = Emerald500,
    onTertiary = Color.White,
    background = Navy950,
    onBackground = TextPrimaryDark,
    surface = Navy900,
    onSurface = TextPrimaryDark,
    surfaceVariant = Navy800,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = Color(0xFF1C2F57),
    error = Rose500,
    onError = Color.White,
    errorContainer = Color(0xFF4C1111),
    onErrorContainer = Rose100,
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue600,
    onPrimary = Color.White,
    primaryContainer = RoyalBlue100,
    onPrimaryContainer = Navy900,
    secondary = SkyCyan500,
    onSecondary = Color.White,
    secondaryContainer = SkyCyan100,
    onSecondaryContainer = Color(0xFF075985),
    tertiary = Emerald500,
    onTertiary = Color.White,
    background = IceBackground,
    onBackground = TextPrimaryLight,
    surface = SurfaceWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = Color(0xFFE7EDF6),
    error = Rose500,
    onError = Color.White,
    errorContainer = Rose100,
    onErrorContainer = Color(0xFF991B1B),
)

val ImStudyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ImStudyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ImStudyTypography,
        shapes = ImStudyShapes,
        content = content,
    )
}
