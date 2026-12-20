package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class SynthThemeMode(val displayName: String) {
    CRIMSON_STAGE("Crimson Stage"),
    OBSIDIAN_PRO("Obsidian Pro"),
    VINTAGE_AMBER("Vintage Amber")
}

data class SynthChassisColors(
    val chassisTop: Color,
    val chassisMid: Color,
    val chassisBottom: Color,
    val chassisBevel: Color,
    val lcdBg: Color,
    val lcdText: Color,
    val lcdTextDim: Color,
    val accentLed: Color,
    val secondaryLed: Color,
    val panelSurface: Color,
    val panelBorder: Color
)

private val CrimsonChassis = SynthChassisColors(
    chassisTop = Color(0xFFB61A28),
    chassisMid = Color(0xFF8C101C),
    chassisBottom = Color(0xFF5A070F),
    chassisBevel = Color(0xFFE04856),
    lcdBg = LcdScreenDark,
    lcdText = LcdTextCyan,
    lcdTextDim = LcdTextCyanDim,
    accentLed = LedRedOn,
    secondaryLed = LedCyanOn,
    panelSurface = PanelMatte,
    panelBorder = MetalBezel
)

private val ObsidianChassis = SynthChassisColors(
    chassisTop = Color(0xFF2B2729),
    chassisMid = Color(0xFF1D1A1C),
    chassisBottom = Color(0xFF110F10),
    chassisBevel = Color(0xFF4F484B),
    lcdBg = LcdScreenDark,
    lcdText = LcdTextCyan,
    lcdTextDim = LcdTextCyanDim,
    accentLed = ObsidianAccent,
    secondaryLed = LedGreenOn,
    panelSurface = ChassisCharcoal,
    panelBorder = MetalBezel
)

private val VintageChassisColors = SynthChassisColors(
    chassisTop = Color(0xFF3E291A),
    chassisMid = Color(0xFF281A10),
    chassisBottom = Color(0xFF170F09),
    chassisBevel = Color(0xFF704C2E),
    lcdBg = LcdScreenAmber,
    lcdText = LcdTextAmber,
    lcdTextDim = LcdTextAmberDim,
    accentLed = LedAmberOn,
    secondaryLed = LedGreenOn,
    panelSurface = VintageAmberChassis,
    panelBorder = Color(0xFF593D26)
)

val LocalSynthChassis = staticCompositionLocalOf { CrimsonChassis }

private val CrimsonColorScheme = darkColorScheme(
    primary = CrimsonBright,
    onPrimary = Color.White,
    primaryContainer = CrimsonDeep,
    onPrimaryContainer = SilkScreenWhite,
    secondary = LcdTextCyan,
    onSecondary = StageObsidian,
    secondaryContainer = Color(0xFF12333D),
    onSecondaryContainer = LcdTextCyan,
    tertiary = LedAmberOn,
    onTertiary = StageObsidian,
    background = StageObsidian,
    onBackground = SilkScreenWhite,
    surface = ChassisCharcoal,
    onSurface = SilkScreenWhite,
    surfaceVariant = PanelMatte,
    onSurfaceVariant = SilkScreenDim,
    surfaceContainerLowest = Color(0xFF0A0708),
    surfaceContainerLow = ChassisCharcoal,
    surfaceContainer = PanelMatte,
    surfaceContainerHigh = PanelRaised,
    surfaceContainerHighest = MetalBezel,
    outline = MetalRim,
    outlineVariant = MetalBezel,
    error = LedRedOn,
    onError = Color.White
)

private val ObsidianColorScheme = CrimsonColorScheme.copy(
    primary = ObsidianAccent,
    primaryContainer = Color(0xFF3D191E),
    secondary = LedGreenOn,
    secondaryContainer = Color(0xFF123022)
)

private val VintageColorScheme = CrimsonColorScheme.copy(
    primary = VintageAmberPrimary,
    primaryContainer = Color(0xFF472C0E),
    secondary = LcdTextAmber,
    secondaryContainer = Color(0xFF382711),
    background = VintageAmberDeep,
    surface = Color(0xFF1F1610),
    surfaceVariant = VintageAmberChassis
)

private val SynthShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun RedStageXTheme(
    themeMode: SynthThemeMode = SynthThemeMode.CRIMSON_STAGE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        SynthThemeMode.CRIMSON_STAGE -> CrimsonColorScheme
        SynthThemeMode.OBSIDIAN_PRO -> ObsidianColorScheme
        SynthThemeMode.VINTAGE_AMBER -> VintageColorScheme
    }
    val chassis = when (themeMode) {
        SynthThemeMode.CRIMSON_STAGE -> CrimsonChassis
        SynthThemeMode.OBSIDIAN_PRO -> ObsidianChassis
        SynthThemeMode.VINTAGE_AMBER -> VintageChassisColors
    }

    CompositionLocalProvider(LocalSynthChassis provides chassis) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SynthShapes,
            content = content
        )
    }
}
