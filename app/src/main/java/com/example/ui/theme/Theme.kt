package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val SiyadaDarkColorScheme = darkColorScheme(
    primary = SovereignGold,
    onPrimary = OnSovereignGold,
    primaryContainer = SovereignGoldContainer,
    onPrimaryContainer = SovereignGold,
    secondary = IntelCyan,
    onSecondary = Color(0xFF002538),
    secondaryContainer = IntelCyanContainer,
    onSecondaryContainer = IntelCyan,
    tertiary = ProsperityEmerald,
    onTertiary = Color(0xFF002B1C),
    tertiaryContainer = ProsperityContainer,
    onTertiaryContainer = ProsperityEmerald,
    error = CrisisCrimson,
    onError = Color(0xFFFFFFFF),
    errorContainer = CrisisContainer,
    onErrorContainer = Color(0xFFFFB3C0),
    background = MidnightBg,
    onBackground = DarkOnSurface,
    surface = MidnightSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF070B14),
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceVariant,
    surfaceContainerHigh = MidnightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF273654),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2B44),
)

private val SiyadaLightColorScheme = lightColorScheme(
    primary = AntiqueGold,
    onPrimary = Color.White,
    primaryContainer = AntiqueGoldContainer,
    onPrimaryContainer = Color(0xFF432F00),
    secondary = DiplomaticAzure,
    onSecondary = Color.White,
    secondaryContainer = DiplomaticAzureContainer,
    onSecondaryContainer = Color(0xFF003B5B),
    tertiary = LightEmerald,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = LightCrimson,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = IvoryBg,
    onBackground = LightOnSurface,
    surface = IvorySurface,
    onSurface = LightOnSurface,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = IvorySurfaceVariant,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = Color(0xFFD8CEBA),
    outline = LightOutline,
    outlineVariant = Color(0xFFE5DEC9),
)

val SiyadaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SiyadaTheme(
    darkTheme: Boolean = true,
    largeText: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SiyadaDarkColorScheme else SiyadaLightColorScheme
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = if (largeText) (currentDensity.fontScale * 1.18f).coerceAtMost(1.6f) else currentDensity.fontScale,
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SiyadaTypography,
            shapes = SiyadaShapes,
            content = content,
        )
    }
}
