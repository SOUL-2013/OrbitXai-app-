package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class OrbitxExtendedColors(
    val isDark: Boolean = true,
    val glassSurface: Color = MidnightGlass,
    val glassBorder: Color = MidnightBorder,
    val accentGlow: Color = CyanGlow,
    val success: Color = EmeraldAccent,
    val warning: Color = AmberWarning,
    val codeBackground: Color = Color(0xFF070C1B),
    val orbitalHalo: Color = ElectricBlue.copy(alpha = 0.25f)
)

val LocalOrbitxColors = staticCompositionLocalOf { OrbitxExtendedColors() }

private val OrbitxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OrbitxTheme(
    themeMode: String = "dark",
    accentPreset: String = "electric_blue",
    fontSizeScale: String = "normal",
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "light" -> false
        "system" -> systemDark
        else -> true
    }

    val primaryAccent = when (accentPreset) {
        "cyan_pulse" -> Color(0xFF0EA5E9)
        "indigo_nova" -> IndigoAccent
        "emerald_orbit" -> EmeraldAccent
        else -> ElectricBlue
    }

    val secondaryAccent = when (accentPreset) {
        "cyan_pulse" -> CyanGlow
        "indigo_nova" -> VioletAccent
        "emerald_orbit" -> Color(0xFF34D399)
        else -> CyanGlow
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = primaryAccent,
            onPrimary = IceWhite,
            primaryContainer = primaryAccent.copy(alpha = 0.22f),
            onPrimaryContainer = if (highContrast) HighContrastCyan else secondaryAccent,
            secondary = secondaryAccent,
            onSecondary = VoidBlack,
            secondaryContainer = MidnightElevated,
            onSecondaryContainer = IceWhite,
            tertiary = IndigoAccent,
            onTertiary = IceWhite,
            background = if (highContrast) PureBlack else VoidBlack,
            onBackground = IceWhite,
            surface = if (highContrast) HighContrastSurface else MidnightCanvas,
            onSurface = IceWhite,
            surfaceVariant = MidnightCard,
            onSurfaceVariant = if (highContrast) IceWhite else SlateMuted,
            outline = if (highContrast) HighContrastCyan else MidnightBorder,
            outlineVariant = MidnightBorder.copy(alpha = 0.6f),
            error = RoseError,
            onError = IceWhite
        )
    } else {
        lightColorScheme(
            primary = primaryAccent,
            onPrimary = Color.White,
            primaryContainer = primaryAccent.copy(alpha = 0.14f),
            onPrimaryContainer = primaryAccent,
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = CloudContainer,
            onSecondaryContainer = DeepInk,
            tertiary = IndigoAccent,
            onTertiary = Color.White,
            background = CloudCanvas,
            onBackground = DeepInk,
            surface = CloudSurface,
            onSurface = DeepInk,
            surfaceVariant = CloudContainer,
            onSurfaceVariant = DeepSlate,
            outline = CloudBorder,
            outlineVariant = CloudBorder.copy(alpha = 0.6f),
            error = RoseError,
            onError = Color.White
        )
    }

    val extended = if (useDark) {
        OrbitxExtendedColors(
            isDark = true,
            glassSurface = if (highContrast) HighContrastSurface else MidnightGlass,
            glassBorder = if (highContrast) HighContrastCyan.copy(alpha = 0.65f) else MidnightBorder,
            accentGlow = secondaryAccent,
            success = EmeraldAccent,
            warning = AmberWarning,
            codeBackground = Color(0xFF040712),
            orbitalHalo = primaryAccent.copy(alpha = 0.26f)
        )
    } else {
        OrbitxExtendedColors(
            isDark = false,
            glassSurface = CloudSurface.copy(alpha = 0.92f),
            glassBorder = CloudBorder,
            accentGlow = primaryAccent,
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            codeBackground = Color(0xFF0F172A),
            orbitalHalo = primaryAccent.copy(alpha = 0.14f)
        )
    }

    CompositionLocalProvider(LocalOrbitxColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = orbitxTypography(fontSizeScale),
            shapes = OrbitxShapes,
            content = content
        )
    }
}
