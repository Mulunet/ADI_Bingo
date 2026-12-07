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
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = SoftLavender,
    onPrimaryContainer = DeepRoyalViolet,
    secondary = BingoAmber,
    onSecondary = Color.White,
    secondaryContainer = WarmWheat,
    onSecondaryContainer = Color(0xFF3E1E00),
    tertiary = ColBColor,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = DeepRoyalViolet,
    surface = LightSurface,
    onSurface = DeepRoyalViolet,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF493E66),
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFCA9EFF),
    onPrimary = DeepRoyalViolet,
    primaryContainer = RoyalPurple,
    onPrimaryContainer = CreamText,
    secondary = Color(0xFFFFB74D),
    onSecondary = Color(0xFF3E1E00),
    secondaryContainer = Color(0xFF5C3000),
    onSecondaryContainer = WarmWheat,
    tertiary = Color(0xFF56C2FF),
    onTertiary = Color(0xFF002D47),
    background = DarkBackground,
    onBackground = CreamText,
    surface = DarkSurface,
    onSurface = CreamText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD5C8EE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val BingoShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BingoBigulTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BingoTypography,
        shapes = BingoShapes,
        content = content
    )
}
