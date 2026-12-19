package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class VortexAccentTokens(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val isDark: Boolean,
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(listOf(gradientStart, gradientEnd))
}

val LocalVortexAccents = staticCompositionLocalOf {
    VortexAccentTokens(
        primary = VortexViolet,
        secondary = VortexCyan,
        tertiary = VortexIndigo,
        gradientStart = VortexViolet,
        gradientEnd = VortexCyan,
        isDark = true
    )
}

private val VortexShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun resolveAccents(preset: String, darkTheme: Boolean): VortexAccentTokens =
    when (preset) {
        "COBALT_MINT" -> VortexAccentTokens(
            primary = CobaltBlue,
            secondary = ElectricMint,
            tertiary = VortexIndigo,
            gradientStart = CobaltBlue,
            gradientEnd = ElectricMint,
            isDark = darkTheme
        )
        "AMETHYST_GOLD" -> VortexAccentTokens(
            primary = AmethystPurple,
            secondary = CyberGold,
            tertiary = VortexViolet,
            gradientStart = AmethystPurple,
            gradientEnd = CyberGold,
            isDark = darkTheme
        )
        else -> VortexAccentTokens(
            primary = VortexViolet,
            secondary = VortexCyan,
            tertiary = VortexIndigo,
            gradientStart = VortexViolet,
            gradientEnd = VortexCyan,
            isDark = darkTheme
        )
    }

@Composable
fun VortexStudioTheme(
    darkTheme: Boolean = true,
    accentPreset: String = "VIOLET_CYAN",
    content: @Composable () -> Unit
) {
    val accents = resolveAccents(accentPreset, darkTheme)
    val colorScheme: ColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accents.primary,
            onPrimary = Color.White,
            primaryContainer = accents.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFEDE9FE),
            secondary = accents.secondary,
            onSecondary = ObsidianBg,
            secondaryContainer = accents.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = Color(0xFFCFFAFE),
            tertiary = accents.tertiary,
            background = ObsidianBg,
            onBackground = DarkTextPrimary,
            surface = ObsidianSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = ObsidianCard,
            onSurfaceVariant = DarkTextSecondary,
            surfaceContainerLowest = ObsidianBg,
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianCard,
            surfaceContainerHigh = ObsidianElevated,
            surfaceContainerHighest = Color(0xFF232C42),
            outline = ObsidianBorder,
            outlineVariant = ObsidianBorder.copy(alpha = 0.55f),
            error = StatusRejected,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accents.primary,
            onPrimary = Color.White,
            primaryContainer = accents.primary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF2E1065),
            secondary = accents.secondary,
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = accents.secondary.copy(alpha = 0.16f),
            onSecondaryContainer = Color(0xFF083344),
            tertiary = accents.tertiary,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightElevated,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color(0xFFF9FAFD),
            surfaceContainer = LightSurface,
            surfaceContainerHigh = LightElevated,
            surfaceContainerHighest = Color(0xFFE2E8F5),
            outline = LightBorder,
            outlineVariant = LightBorder.copy(alpha = 0.65f),
            error = StatusRejected,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalVortexAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VortexTypography,
            shapes = VortexShapes,
            content = content
        )
    }
}
