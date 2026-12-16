package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalKifafColors = staticCompositionLocalOf { LightKifafColors }

private val KifafLightColorScheme = lightColorScheme(
    primary = NavyObsidian,
    onPrimary = GoldLight,
    primaryContainer = IvoryPaper,
    onPrimaryContainer = NavyObsidian,
    secondary = BurnishedGold,
    onSecondary = PureWhite,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = GoldDark,
    tertiary = AtelierBlue,
    onTertiary = PureWhite,
    tertiaryContainer = AtelierBlueSoft,
    onTertiaryContainer = AtelierBlue,
    background = AlabasterBg,
    onBackground = NavyObsidian,
    surface = PureWhite,
    onSurface = NavyObsidian,
    surfaceVariant = IvoryPaper,
    onSurfaceVariant = MutedSlate,
    outline = SlateBorder,
    outlineVariant = SandBorder,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonError
)

private val KifafDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = NavyObsidian,
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = GoldLight,
    secondary = GoldLight,
    onSecondary = NavyObsidian,
    secondaryContainer = GoldDark,
    onSecondaryContainer = PureWhite,
    tertiary = Color(0xFF60A5FA),
    onTertiary = NavyObsidian,
    tertiaryContainer = Color(0xFF132645),
    onTertiaryContainer = Color(0xFFBFDBFE),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF162032),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF2D3B52),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF34141A),
    onErrorContainer = Color(0xFFFECACA)
)

val KifafShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun KifafCoutureTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KifafDarkColorScheme else KifafLightColorScheme
    val kifafColors = if (darkTheme) DarkKifafColors else LightKifafColors
    CompositionLocalProvider(LocalKifafColors provides kifafColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KifafTypography,
            shapes = KifafShapes,
            content = content
        )
    }
}
