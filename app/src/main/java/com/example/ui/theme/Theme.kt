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

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

private val LifeVistaDarkColorScheme = darkColorScheme(
    primary = PremiumGold,
    onPrimary = MidnightNavy,
    primaryContainer = MutedGold.copy(alpha = 0.24f),
    onPrimaryContainer = SoftGold,
    secondary = SignatureTeal,
    onSecondary = MidnightNavy,
    secondaryContainer = DeepTeal.copy(alpha = 0.28f),
    onSecondaryContainer = SoftTeal,
    tertiary = SoftGold,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = SoftWhite,
    surface = DeepNavy,
    onSurface = SoftWhite,
    surfaceVariant = Graphite,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = Graphite,
    surfaceContainerHigh = ElevatedGraphite,
    outline = Color(0xFF334157),
    outlineVariant = Color(0xFF232F42),
    error = DangerRed,
    onError = PureWhite
)

private val LifeVistaHighContrastDarkScheme = LifeVistaDarkColorScheme.copy(
    background = Color(0xFF050911),
    surface = Color(0xFF0D1523),
    surfaceVariant = Color(0xFF192436),
    onBackground = PureWhite,
    onSurface = PureWhite,
    onSurfaceVariant = SoftWhite,
    outline = PremiumGold
)

private val LifeVistaLightColorScheme = lightColorScheme(
    primary = Color(0xFF96733B),
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFF1E5CE),
    onPrimaryContainer = Color(0xFF38270D),
    secondary = DeepTeal,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFD1F2EC),
    onSecondaryContainer = Color(0xFF0B3A33),
    tertiary = MidnightNavy,
    onTertiary = PureWhite,
    background = LightSurface,
    onBackground = MidnightNavy,
    surface = LightCard,
    onSurface = MidnightNavy,
    surfaceVariant = LightCardAlt,
    onSurfaceVariant = LightSecondaryText,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightCardAlt,
    surfaceContainerHigh = Color(0xFFE0DBD0),
    outline = LightOutline,
    outlineVariant = Color(0xFFE4E7ED),
    error = Color(0xFFB94242),
    onError = PureWhite
)

val LifeVistaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifeVistaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    highContrast: Boolean = false,
    textScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = when {
        useDark && highContrast -> LifeVistaHighContrastDarkScheme
        useDark -> LifeVistaDarkColorScheme
        else -> LifeVistaLightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildLifeVistaTypography(textScale),
        shapes = LifeVistaShapes,
        content = content
    )
}
