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

enum class SynthThemeMode(val displayName: String) {
    CRIMSON_STAGE("Red Stage"),
    OBSIDIAN_PRO("Black Studio"),
    SILVER_WORKSTATION("Silver Work"),
    VINTAGE_AMBER("Vintage Amber"),
    LIGHT_STUDIO("Light Studio")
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
    val panelBorder: Color,
    val screenTitleColor: Color = SilkScreenWhite,
    val screenSubTextColor: Color = SilkScreenDim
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

private val SilverChassis = SynthChassisColors(
    chassisTop = Color(0xFF6B727A),
    chassisMid = Color(0xFF4B525A),
    chassisBottom = Color(0xFF2E3339),
    chassisBevel = Color(0xFFB0B8C2),
    lcdBg = Color(0xFF0A1A26),
    lcdText = Color(0xFF7BE7FF),
    lcdTextDim = Color(0xFF3A7B8F),
    accentLed = Color(0xFFFF4D5E),
    secondaryLed = Color(0xFF3CE89E),
    panelSurface = Color(0xFF23282E),
    panelBorder = Color(0xFF5C6570)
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

private val LightStudioChassis = SynthChassisColors(
    chassisTop = Color(0xFFD6DCE2),
    chassisMid = Color(0xFFC2C9D2),
    chassisBottom = Color(0xFF9EA7B3),
    chassisBevel = Color(0xFFF3F6F9),
    lcdBg = Color(0xFF0D212D),
    lcdText = Color(0xFF7BE7FF),
    lcdTextDim = Color(0xFF4CA5C0),
    accentLed = CrimsonBright,
    secondaryLed = Color(0xFF00A878),
    panelSurface = PanelMatte,
    panelBorder = Color(0xFF7E8894),
    screenTitleColor = Color(0xFF16191D),
    screenSubTextColor = Color(0xFF4B545F)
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

private val SilverColorScheme = CrimsonColorScheme.copy(
    primary = Color(0xFF4BA3E3),
    primaryContainer = Color(0xFF1E3A52),
    secondary = Color(0xFF3CE89E),
    background = Color(0xFF12161A),
    surface = Color(0xFF1B2026),
    surfaceVariant = Color(0xFF23282E),
    outline = Color(0xFF6B727A)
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

private val LightStudioColorScheme = lightColorScheme(
    primary = CrimsonBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDADF),
    onPrimaryContainer = Color(0xFF41000B),
    secondary = Color(0xFF006782),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBCE9FF),
    onSecondaryContainer = Color(0xFF001F29),
    tertiary = Color(0xFF8C5A00),
    onTertiary = Color.White,
    background = Color(0xFFEAECEE),
    onBackground = Color(0xFF16191D),
    surface = Color(0xFFF6F7F9),
    onSurface = Color(0xFF16191D),
    surfaceVariant = Color(0xFFDCE1E7),
    onSurfaceVariant = Color(0xFF4B545F),
    outline = Color(0xFF757E8A),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val HighContrastColorScheme = darkColorScheme(
    primary = Color(0xFFFFD400),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3D3400),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF00F0FF),
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0B0B0B),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF181818),
    onSurfaceVariant = Color(0xFFEEEEEE),
    outline = Color.White,
    error = Color(0xFFFF4040),
    onError = Color.Black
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
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (highContrast) {
        HighContrastColorScheme
    } else {
        when (themeMode) {
            SynthThemeMode.CRIMSON_STAGE -> CrimsonColorScheme
            SynthThemeMode.OBSIDIAN_PRO -> ObsidianColorScheme
            SynthThemeMode.SILVER_WORKSTATION -> SilverColorScheme
            SynthThemeMode.VINTAGE_AMBER -> VintageColorScheme
            SynthThemeMode.LIGHT_STUDIO -> LightStudioColorScheme
        }
    }
    val chassis = when {
        highContrast -> ObsidianChassis.copy(
            lcdBg = Color.Black,
            lcdText = Color(0xFFFFFF00),
            lcdTextDim = Color(0xFF00F0FF),
            accentLed = Color(0xFFFFFF00),
            secondaryLed = Color(0xFF00F0FF),
            panelBorder = Color.White,
            screenTitleColor = Color.White,
            screenSubTextColor = Color(0xFFEEEEEE)
        )
        themeMode == SynthThemeMode.CRIMSON_STAGE -> CrimsonChassis
        themeMode == SynthThemeMode.OBSIDIAN_PRO -> ObsidianChassis
        themeMode == SynthThemeMode.SILVER_WORKSTATION -> SilverChassis
        themeMode == SynthThemeMode.LIGHT_STUDIO -> LightStudioChassis
        else -> VintageChassisColors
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
