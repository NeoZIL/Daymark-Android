package dev.neozil.daymark.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

object DaymarkSpacing {
    val pageHorizontal = 18.dp
    val pageTop = 18.dp
    val section = 14.dp
    val sectionLarge = 22.dp
    val grid = 12.dp
    val card = 16.dp
    val control = 8.dp
}

enum class ThemeMode(val key: String, val title: String) {
    GRADIENT("gradient", "Gradient"),
    DUAL_TONE("dual_tone", "Dual-tone"),
    SOLID("solid", "Solid"),
    TONAL("tonal", "Tonal"),
    MONOCHROME("monochrome", "Monochrome"),
    AURORA("aurora", "Aurora");

    companion object {
        fun fromKey(key: String): ThemeMode = entries.firstOrNull { it.key == key } ?: GRADIENT
    }
}

data class PalettePreset(
    val id: String,
    val name: String,
    val primary: String,
    val secondary: String,
    val accent: String
)

data class ThemeAppearance(
    val presetId: String = "daymark",
    val mode: ThemeMode = ThemeMode.GRADIENT,
    val intensity: Float = 0.28f,
    val customName: String = "My palette",
    val customPrimary: String = "#5055C8",
    val customSecondary: String = "#B94F83",
    val customAccent: String = "#B66C20"
)

val DaymarkPalettes = listOf(
    PalettePreset("daymark", "Daymark", "#5055C8", "#B94F83", "#B66C20"),
    PalettePreset("midnight", "Midnight Violet", "#5146A8", "#8C83D9", "#D6A6E8"),
    PalettePreset("plum", "Plum Dusk", "#87305C", "#D17A91", "#E7B0C3"),
    PalettePreset("ocean", "Ocean Blue", "#17627A", "#39A5AE", "#8CD1CE"),
    PalettePreset("forest", "Forest", "#28634C", "#75A98A", "#C3B86C"),
    PalettePreset("sunset", "Warm Sunset", "#A64E3F", "#D88763", "#E6B47E"),
    PalettePreset("graphite", "Graphite", "#485265", "#7C8798", "#B9C1CB"),
    PalettePreset("royal", "Royal Indigo", "#303B91", "#8493E8", "#C6B8F2"),
    PalettePreset("berry", "Berry Blush", "#762D59", "#D98BAA", "#F0B4C9"),
    PalettePreset("emerald", "Emerald Mint", "#145B49", "#78C7A4", "#C2E6D2"),
    PalettePreset("lavender", "Lavender Sky", "#6251A5", "#B5A7E8", "#D8C9F4"),
    PalettePreset("arctic", "Arctic Blue", "#245A91", "#83C7E9", "#C3E7F4"),
    PalettePreset("olive", "Olive Gold", "#555B2D", "#C4AD63", "#E5DCA7"),
    PalettePreset("cherry", "Cherry Cocoa", "#772E42", "#B47A69", "#E0B7A5"),
    PalettePreset("teal", "Teal Graphite", "#246B70", "#596777", "#A5CBC5"),
    PalettePreset("peach", "Indigo Peach", "#41458C", "#E9A58C", "#F4C8AD"),
    PalettePreset("pine", "Pine Cream", "#315C48", "#D3C69D", "#E8E0C5")
)

private fun colorFromHex(value: String, fallback: Color): Color =
    runCatching { Color(AndroidColor.parseColor(if (value.startsWith("#")) value else "#$value")) }
        .getOrDefault(fallback)

private fun mix(first: Color, second: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = first.red + (second.red - first.red) * t,
        green = first.green + (second.green - first.green) * t,
        blue = first.blue + (second.blue - first.blue) * t,
        alpha = first.alpha + (second.alpha - first.alpha) * t
    )
}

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
    appearance: ThemeAppearance = ThemeAppearance(),
    content: @Composable () -> Unit
) {
    val preset = DaymarkPalettes.firstOrNull { it.id == appearance.presetId }
        ?: DaymarkPalettes.first()
    val isCustom = appearance.presetId == "custom"
    val base = if (darkTheme) DaymarkDarkColors else DaymarkLightColors
    val isDaymarkDefault = !isCustom && appearance.presetId == "daymark"
    val primary = if (isDaymarkDefault) base.primary
        else colorFromHex(if (isCustom) appearance.customPrimary else preset.primary, Forest)
    val secondary = if (isDaymarkDefault) base.secondary
        else colorFromHex(if (isCustom) appearance.customSecondary else preset.secondary, Color(0xFFB94F83))
    val accent = if (isDaymarkDefault) base.tertiary
        else colorFromHex(if (isCustom) appearance.customAccent else preset.accent, Color(0xFFB66C20))
    val intensity = appearance.intensity.coerceIn(0f, 1f)
    val effectivePrimary = if (appearance.mode == ThemeMode.MONOCHROME) {
        mix(primary, Color.Gray, 0.75f)
    } else primary
    val effectiveSecondary = when (appearance.mode) {
        ThemeMode.SOLID -> effectivePrimary
        ThemeMode.TONAL -> mix(effectivePrimary, secondary, 0.35f)
        ThemeMode.MONOCHROME -> mix(secondary, Color.Gray, 0.8f)
        else -> secondary
    }
    val primaryContainer = if (isDaymarkDefault) base.primaryContainer else if (darkTheme) {
        mix(base.primaryContainer, effectivePrimary, 0.28f + intensity * 0.18f)
    } else {
        mix(base.primaryContainer, effectivePrimary, 0.08f + intensity * 0.12f)
    }
    val secondaryContainer = if (isDaymarkDefault) base.secondaryContainer else if (darkTheme) {
        mix(base.secondaryContainer, effectiveSecondary, 0.24f + intensity * 0.16f)
    } else {
        mix(base.secondaryContainer, effectiveSecondary, 0.07f + intensity * 0.10f)
    }
    fun readableForeground(background: Color): Color =
        if (background.luminance() > 0.42f) Color(0xFF171629) else Color.White
    val colors = base.copy(
        primary = effectivePrimary,
        onPrimary = if (isDaymarkDefault) base.onPrimary else readableForeground(effectivePrimary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = if (isDaymarkDefault) base.onPrimaryContainer else readableForeground(primaryContainer),
        secondary = effectiveSecondary,
        onSecondary = if (isDaymarkDefault) base.onSecondary else readableForeground(effectiveSecondary),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = if (isDaymarkDefault) base.onSecondaryContainer else readableForeground(secondaryContainer),
        tertiary = accent,
        onTertiary = if (isDaymarkDefault) base.onTertiary else readableForeground(accent),
        onTertiaryContainer = if (isDaymarkDefault) base.onTertiaryContainer
            else readableForeground(mix(base.tertiaryContainer, accent, 0.25f))
    )
    val backgroundEnd = when (appearance.mode) {
        ThemeMode.GRADIENT -> mix(base.background, effectivePrimary, intensity * 0.12f)
        ThemeMode.DUAL_TONE -> mix(base.background, effectiveSecondary, 0.08f)
        ThemeMode.AURORA -> mix(base.background, accent, intensity * 0.10f)
        else -> base.background
    }
    val gradient = when (appearance.mode) {
        ThemeMode.GRADIENT -> Brush.linearGradient(listOf(base.background, backgroundEnd, base.background))
        ThemeMode.DUAL_TONE -> Brush.linearGradient(listOf(base.background, backgroundEnd))
        ThemeMode.AURORA -> Brush.linearGradient(listOf(
            base.background,
            mix(base.background, effectivePrimary, intensity * 0.10f),
            mix(base.background, accent, intensity * 0.08f)
        ))
        else -> Brush.linearGradient(listOf(base.background, base.background))
    }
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
        shapes = shapes
    ) {
        Box(Modifier.fillMaxSize().background(gradient)) {
            content()
        }
    }
}
