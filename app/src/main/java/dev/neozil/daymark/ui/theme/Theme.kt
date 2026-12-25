package dev.neozil.daymark.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DaymarkLightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = ForestDeep,
    secondary = Color(0xFFB94F83),
    onSecondary = Color.White,
    secondaryContainer = Rose,
    onSecondaryContainer = Color(0xFF58213B),
    tertiary = Color(0xFFB66C20),
    onTertiary = Color.White,
    tertiaryContainer = Butter,
    onTertiaryContainer = Color(0xFF4B2B08),
    background = Paper,
    onBackground = Ink,
    surface = PaperBright,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECEBF5),
    onSurfaceVariant = MutedInk,
    outline = Color(0xFF8586A0),
    outlineVariant = Color(0xFFDAD9E8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F2FA),
    surfaceContainer = Color(0xFFEDECF6),
    surfaceContainerHigh = Color(0xFFE5E4F0),
    surfaceContainerHighest = Color(0xFFDEDEEB)
)

private val DaymarkDarkColors = darkColorScheme(
    primary = DarkMint,
    onPrimary = Color(0xFF25266D),
    primaryContainer = Color(0xFF373A91),
    onPrimaryContainer = Color(0xFFE4E4FF),
    secondary = Color(0xFFFFB4D0),
    onSecondary = Color(0xFF641B3A),
    secondaryContainer = Color(0xFF812F54),
    onSecondaryContainer = Color(0xFFFFD9E6),
    tertiary = Color(0xFFFFC28B),
    onTertiary = Color(0xFF512B00),
    tertiaryContainer = Color(0xFF74420D),
    onTertiaryContainer = Color(0xFFFFDDBB),
    background = DarkCanvas,
    onBackground = Color(0xFFF0EEFF),
    surface = DarkSurface,
    onSurface = Color(0xFFF0EEFF),
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFC4C1DF),
    outline = Color(0xFF9290B3),
    outlineVariant = Color(0xFF484765),
    surfaceContainerLowest = Color(0xFF101020),
    surfaceContainerLow = Color(0xFF1D1D34),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF3A3A5C)
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DaymarkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // A deliberate cobalt-first palette, distinct from the previous green theme.
    val colors = if (darkTheme) DaymarkDarkColors else DaymarkLightColors
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        typography = DaymarkTypography,
        shapes = shapes,
        content = content
    )
}
