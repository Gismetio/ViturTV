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
    ViturThemeInfo(
      id = "sunset",
      name = "Закатный Пурпур",
      description = "Теплые сумеречные оттенки бордового и золотого",
      backgroundDeep = Color(0xFF180612),
      backgroundMid = Color(0xFF360C2A),
      primaryGlow = Color(0xFFF97316),
      accentColor = Color(0xFFF43F5E),
      surfaceColor = Color(0xFF4A123A),
      activePill = Color(0xFFE11D48),
    ),
    ViturThemeInfo(
      id = "gold",
      name = "Золотой Обсидиан",
      description = "Строгий угольно-черный графит с премиум-золотом",
      backgroundDeep = Color(0xFF0D0D0D),
      backgroundMid = Color(0xFF1C1810),
      primaryGlow = Color(0xFFFACC15),
      accentColor = Color(0xFFEAB308),
      surfaceColor = Color(0xFF28241C),
      activePill = Color(0xFFCA8A04),
    ),
    ViturThemeInfo(
      id = "arctic",
      name = "Арктический Циан",
      description = "Морозные серебристо-голубые льдистые оттенки",
      backgroundDeep = Color(0xFF041018),
      backgroundMid = Color(0xFF0A2438),
      primaryGlow = Color(0xFF7DD3FC),
      accentColor = Color(0xFFBAE6FD),
      surfaceColor = Color(0xFF10344D),
      activePill = Color(0xFF0284C7),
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
    "sunset" ->
      ViturColors(
        themeId = info.id,
        backgroundDeep = info.backgroundDeep,
        backgroundMid = info.backgroundMid,
        backgroundGlow = Color(0xFF6B183B),
        bottomGlow = Color(0x44EA580C),
        glowAccent = info.primaryGlow,
        secondaryAccent = info.accentColor,
        activePill = info.activePill,
        activePillFocused = Color(0xFFFB7185),
        pillGradientStart = Color(0xFFF97316),
        pillGradientEnd = Color(0xFFBE123C),
        surfaceGlass = Color(0x88330D24),
        surfaceGlassStrong = Color(0xBB4B1334),
        surfaceElevated = Color(0xFF3C0E28),
        borderSubtle = Color(0x48FB923C),
        borderFocus = Color(0xFFFFF7ED),
        textPrimary = Color(0xFFFFFBEB),
        textSecondary = Color(0xFFFED7AA),
        textMuted = Color(0xFFFDA4AF),
        heroGradientStart = Color(0xFF4C0519),
        heroGradientMid = Color(0xFF9F1239),
        heroGradientEnd = Color(0xFFEA580C),
        cardGradientStart = Color(0xFF4A1230),
        cardGradientEnd = Color(0xFF280819),
        cameraAccent = Color(0xFFFB923C),
        liveRed = Color(0xFFF43F5E),
        emerald = AeroEmerald,
      )
    "gold" ->
      ViturColors(
        themeId = info.id,
        backgroundDeep = info.backgroundDeep,
        backgroundMid = info.backgroundMid,
        backgroundGlow = Color(0xFF42320B),
        bottomGlow = Color(0x44CA8A04),
        glowAccent = info.primaryGlow,
        secondaryAccent = info.accentColor,
        activePill = info.activePill,
        activePillFocused = Color(0xFFEAB308),
        pillGradientStart = Color(0xFFFACC15),
        pillGradientEnd = Color(0xFFB45309),
        surfaceGlass = Color(0x881F1C14),
        surfaceGlassStrong = Color(0xBB302B1E),
        surfaceElevated = Color(0xFF221F17),
        borderSubtle = Color(0x48FACC15),
        borderFocus = Color(0xFFFEFCE8),
        textPrimary = Color(0xFFFEFCE8),
        textSecondary = Color(0xFFFDE68A),
        textMuted = Color(0xFFD4B254),
        heroGradientStart = Color(0xFF1C1917),
        heroGradientMid = Color(0xFF451A03),
        heroGradientEnd = Color(0xFFB45309),
        cardGradientStart = Color(0xFF2E2718),
        cardGradientEnd = Color(0xFF17140D),
        cameraAccent = Color(0xFFFDE047),
        liveRed = AeroLiveRed,
        emerald = AeroEmerald,
      )
    "arctic" ->
      ViturColors(
        themeId = info.id,
        backgroundDeep = info.backgroundDeep,
        backgroundMid = info.backgroundMid,
        backgroundGlow = Color(0xFF164E63),
        bottomGlow = Color(0x4438BDF8),
        glowAccent = info.primaryGlow,
        secondaryAccent = info.accentColor,
        activePill = info.activePill,
        activePillFocused = Color(0xFF38BDF8),
        pillGradientStart = Color(0xFF7DD3FC),
        pillGradientEnd = Color(0xFF0284C7),
        surfaceGlass = Color(0x880B2638),
        surfaceGlassStrong = Color(0xBB123A54),
        surfaceElevated = Color(0xFF0E2C42),
        borderSubtle = Color(0x48BAE6FD),
        borderFocus = Color(0xFFF0F9FF),
        textPrimary = Color(0xFFF0F9FF),
        textSecondary = Color(0xFFBAE6FD),
        textMuted = Color(0xFF7DD3FC),
        heroGradientStart = Color(0xFF082F49),
        heroGradientMid = Color(0xFF0369A1),
        heroGradientEnd = Color(0xFF0891B2),
        cardGradientStart = Color(0xFF103752),
        cardGradientEnd = Color(0xFF071E2E),
        cameraAccent = Color(0xFFBAE6FD),
        liveRed = AeroLiveRed,
        emerald = AeroEmerald,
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
