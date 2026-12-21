package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ViturThemeInfo(
  val id: String,
  val name: String,
  val description: String,
  val backgroundDeep: Color,
  val backgroundMid: Color,
  val primaryGlow: Color,
  val accentColor: Color,
  val surfaceColor: Color,
  val activePill: Color,
)

@Immutable
data class ViturColors(
  val themeId: String,
  val backgroundDeep: Color,
  val backgroundMid: Color,
  val backgroundGlow: Color,
  val bottomGlow: Color,
  val glowAccent: Color,
  val secondaryAccent: Color,
  val activePill: Color,
  val activePillFocused: Color,
  val pillGradientStart: Color,
  val pillGradientEnd: Color,
  val surfaceGlass: Color,
  val surfaceGlassStrong: Color,
  val surfaceElevated: Color,
  val borderSubtle: Color,
  val borderFocus: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val heroGradientStart: Color,
  val heroGradientMid: Color,
  val heroGradientEnd: Color,
  val cardGradientStart: Color,
  val cardGradientEnd: Color,
  val cameraAccent: Color,
  val liveRed: Color,
  val emerald: Color,
)

val ViturThemes =
  listOf(
    ViturThemeInfo(
      id = "standard",
      name = "Стандартная",
      description = "Фирменный синий глянец Aero с циан-акцентами",
      backgroundDeep = Color(0xFF060C1C),
      backgroundMid = Color(0xFF0C1A3A),
      primaryGlow = Color(0xFF38BDF8),
      accentColor = Color(0xFF22D3EE),
      surfaceColor = Color(0xFF182748),
      activePill = Color(0xFF5488B5),
    ),
    ViturThemeInfo(
      id = "cyberpunk",
      name = "Неон Киберпанк",
      description = "Неоновый футуризм с фиолетовыми и розовыми искрами",
      backgroundDeep = Color(0xFF0F071C),
      backgroundMid = Color(0xFF24103F),
      primaryGlow = Color(0xFFEC4899),
      accentColor = Color(0xFFA855F7),
      surfaceColor = Color(0xFF2E1752),
      activePill = Color(0xFF8B5CF6),
    ),
    ViturThemeInfo(
      id = "emerald",
      name = "Изумрудный Лес",
      description = "Глубокие темно-зеленые и изумрудные тона",
      backgroundDeep = Color(0xFF04150E),
      backgroundMid = Color(0xFF092E20),
      primaryGlow = Color(0xFF10B981),
      accentColor = Color(0xFF34D399),
      surfaceColor = Color(0xFF0E3E2D),
      activePill = Color(0xFF059669),
    ),
  )

fun viturColorsForTheme(themeId: String): ViturColors {
  val info = ViturThemes.find { it.id == themeId } ?: ViturThemes[0]
  return when (info.id) {
    "cyberpunk" ->
      ViturColors(
        themeId = info.id,
        backgroundDeep = info.backgroundDeep,
        backgroundMid = info.backgroundMid,
        backgroundGlow = Color(0xFF4A1970),
        bottomGlow = Color(0x44DB2777),
        glowAccent = info.primaryGlow,
        secondaryAccent = info.accentColor,
        activePill = info.activePill,
        activePillFocused = Color(0xFFA855F7),
        pillGradientStart = Color(0xFFEC4899),
        pillGradientEnd = Color(0xFF7C3AED),
        surfaceGlass = Color(0x8824113D),
        surfaceGlassStrong = Color(0xBB351A59),
        surfaceElevated = Color(0xFF281346),
        borderSubtle = Color(0x48D946EF),
        borderFocus = Color(0xFFFDF2F8),
        textPrimary = Color(0xFFFAF5FF),
        textSecondary = Color(0xFFD8B4FE),
        textMuted = Color(0xFFA78BFA),
        heroGradientStart = Color(0xFF2E1065),
        heroGradientMid = Color(0xFF6B21A8),
        heroGradientEnd = Color(0xFFDB2777),
        cardGradientStart = Color(0xFF33185C),
        cardGradientEnd = Color(0xFF1E0B38),
        cameraAccent = Color(0xFFF472B6),
        liveRed = AeroLiveRed,
        emerald = AeroEmerald,
      )
    "emerald" ->
      ViturColors(
        themeId = info.id,
        backgroundDeep = info.backgroundDeep,
        backgroundMid = info.backgroundMid,
        backgroundGlow = Color(0xFF0E4D36),
        bottomGlow = Color(0x44059669),
        glowAccent = info.primaryGlow,
        secondaryAccent = info.accentColor,
        activePill = info.activePill,
        activePillFocused = Color(0xFF10B981),
        pillGradientStart = Color(0xFF10B981),
        pillGradientEnd = Color(0xFF047857),
        surfaceGlass = Color(0x880B2C1F),
        surfaceGlassStrong = Color(0xBB103F2D),
        surfaceElevated = Color(0xFF0D3526),
        borderSubtle = Color(0x4834D399),
        borderFocus = Color(0xFFECFDF5),
        textPrimary = Color(0xFFF0FDF4),
        textSecondary = Color(0xFFA7F3D0),
        textMuted = Color(0xFF6EE7B7),
        heroGradientStart = Color(0xFF064E3B),
        heroGradientMid = Color(0xFF047857),
        heroGradientEnd = Color(0xFF0D9488),
        cardGradientStart = Color(0xFF0F3D2C),
        cardGradientEnd = Color(0xFF072419),
        cameraAccent = Color(0xFF34D399),
        liveRed = AeroLiveRed,
        emerald = Color(0xFF10B981),
      )
    else ->
      ViturColors(
        themeId = "standard",
        backgroundDeep = AeroBackgroundDeep,
        backgroundMid = AeroBackgroundMid,
        backgroundGlow = AeroBackgroundGlow,
        bottomGlow = Color(0x442563EB),
        glowAccent = AeroGlowCyan,
        secondaryAccent = AeroCameraAccent,
        activePill = AeroActivePill,
        activePillFocused = AeroActivePillFocused,
        pillGradientStart = Color(0xFF0EA5E9),
        pillGradientEnd = Color(0xFF1D4ED8),
        surfaceGlass = AeroSurfaceGlass,
        surfaceGlassStrong = AeroSurfaceGlassStrong,
        surfaceElevated = AeroSurfaceElevated,
        borderSubtle = AeroBorderSubtle,
        borderFocus = AeroBorderFocus,
        textPrimary = AeroTextPrimary,
        textSecondary = AeroTextSecondary,
        textMuted = AeroTextMuted,
        heroGradientStart = Color(0xFF0F294A),
        heroGradientMid = Color(0xFF1E3A8A),
        heroGradientEnd = Color(0xFF0D9488),
        cardGradientStart = Color(0xFF1A3A6A),
        cardGradientEnd = Color(0xFF0E1B33),
        cameraAccent = AeroCameraAccent,
        liveRed = AeroLiveRed,
        emerald = AeroEmerald,
      )
  }
}

val LocalViturColors = staticCompositionLocalOf { viturColorsForTheme("standard") }

object ViturTheme {
  val colors: ViturColors
    @Composable
    @ReadOnlyComposable
    get() = LocalViturColors.current
}

@Composable
fun AeroTvTheme(themeId: String = "standard", content: @Composable () -> Unit) {
  val themeInfo = ViturThemes.find { it.id == themeId } ?: ViturThemes[0]
  val viturColors = viturColorsForTheme(themeInfo.id)
  val colorScheme =
    darkColorScheme(
      primary = viturColors.glowAccent,
      onPrimary = Color(0xFF041326),
      primaryContainer = viturColors.activePill,
      onPrimaryContainer = viturColors.textPrimary,
      secondary = viturColors.secondaryAccent,
      onSecondary = Color(0xFF041326),
      secondaryContainer = viturColors.surfaceElevated,
      onSecondaryContainer = viturColors.textPrimary,
      background = viturColors.backgroundDeep,
      onBackground = viturColors.textPrimary,
      surface = viturColors.surfaceElevated,
      onSurface = viturColors.textPrimary,
      surfaceVariant = viturColors.backgroundMid,
      onSurfaceVariant = viturColors.textSecondary,
      outline = viturColors.borderSubtle,
    )
  CompositionLocalProvider(LocalViturColors provides viturColors) {
    MaterialTheme(colorScheme = colorScheme, typography = AeroTypography, content = content)
  }
}
