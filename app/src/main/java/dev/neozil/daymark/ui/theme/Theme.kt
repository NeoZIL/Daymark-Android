package dev.neozil.daymark.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DaymarkLightColors = lightColorScheme(
    primary = Forest,
    onPrimary = PaperBright,
    primaryContainer = Mint,
    onPrimaryContainer = ForestDeep,
    secondary = Sage,
    onSecondary = PaperBright,
    secondaryContainer = ColorTokens.SageWash,
    onSecondaryContainer = ForestDeep,
    tertiary = ColorTokens.Clay,
    onTertiary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = PaperBright,
    onSurface = Ink,
    surfaceVariant = ColorTokens.SurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = ColorTokens.Outline,
    outlineVariant = ColorTokens.OutlineSoft
)

private val DaymarkDarkColors = darkColorScheme(
    primary = DarkMint,
    onPrimary = ForestDeep,
    primaryContainer = Forest,
    onPrimaryContainer = Mint,
    secondary = Color(0xFFB7CCB9),
    onSecondary = ForestDeep,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = Mint,
    tertiary = Color(0xFFEBC4A5),
    onTertiary = DarkCanvas,
    background = DarkCanvas,
    onBackground = Color(0xFFE6EDE6),
    surface = DarkSurface,
    onSurface = Color(0xFFE6EDE6),
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB4C1B7),
    outline = Color(0xFF87958B),
    outlineVariant = Color(0xFF39483E)
)

private object ColorTokens {
    val SageWash = Color(0xFFE8EFE7)
    val Clay = Color(0xFFE8CDBA)
    val SurfaceVariant = Color(0xFFEBEFE8)
    val Outline = Color(0xFF89978D)
    val OutlineSoft = Color(0xFFDCE4DA)
}

@Composable
fun DaymarkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> DaymarkDarkColors
        else -> DaymarkLightColors
    }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(9.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )

    MaterialTheme(
        colorScheme = colors,
        typography = DaymarkTypography,
        shapes = shapes,
        content = content
    )
}
