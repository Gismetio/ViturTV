package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class LayoutThemeId(val id: String) {
  STANDARD("standard"),
  CINEMA("cinema"),
  PRISM("prism"),
  HORIZON("horizon"),
}

@Immutable
data class ViturLayoutTheme(
  val id: String,
  val displayName: String,
  val description: String,
  val badgeLabel: String,
  val layoutId: LayoutThemeId,
  val tileCornerRadius: Dp,
  val dockCornerRadius: Dp,
  val pillCornerRadius: Dp,
  val previewCornerRadius: Dp,
  val cardCornerRadius: Dp,
  val topTabCornerRadius: Dp,
  val dockTileHeight: Dp,
  val dockTileHeightCompact: Dp,
  val pillHeight: Dp,
  val dockShowContainer: Boolean,
  val dockContainerAlpha: Float,
  val focusBorderWidth: Dp,
  val useCompactHeader: Boolean,
  val asymmetricShapes: Boolean = false,
  val isPlayStationStyle: Boolean = false,
  val isMacOsStyle: Boolean = false,
  val tileShape: Shape,
  val dockShape: Shape,
  val pillShape: Shape,
  val previewShape: Shape,
  val cardShape: Shape,
  val topBarContainerShape: Shape,
  val topTabShape: Shape,
  val buttonShape: Shape,
)

private fun leafShape(large: Dp, small: Dp): Shape =
  RoundedCornerShape(
    topStart = large,
    topEnd = small,
    bottomEnd = large,
    bottomStart = small,
  )

val ViturLayoutThemes: List<ViturLayoutTheme> =
  listOf(
    ViturLayoutTheme(
      id = LayoutThemeId.STANDARD.id,
      displayName = "Стандартная",
      description = "Классический порядок: превью, док приложений, HDMI и громкость",
      badgeLabel = "По умолчанию",
      layoutId = LayoutThemeId.STANDARD,
      tileCornerRadius = 13.dp,
      dockCornerRadius = 20.dp,
      pillCornerRadius = 13.dp,
      previewCornerRadius = 14.dp,
      cardCornerRadius = 14.dp,
      topTabCornerRadius = 24.dp,
      dockTileHeight = 86.dp,
      dockTileHeightCompact = 78.dp,
      pillHeight = 48.dp,
      dockShowContainer = true,
      dockContainerAlpha = 0.42f,
      focusBorderWidth = 2.5.dp,
      useCompactHeader = false,
      tileShape = RoundedCornerShape(13.dp),
      dockShape = RoundedCornerShape(20.dp),
      pillShape = RoundedCornerShape(13.dp),
      previewShape = RoundedCornerShape(14.dp),
      cardShape = RoundedCornerShape(14.dp),
      topBarContainerShape = RoundedCornerShape(50),
      topTabShape = RoundedCornerShape(50),
      buttonShape = RoundedCornerShape(12.dp),
    ),
    ViturLayoutTheme(
      id = LayoutThemeId.CINEMA.id,
      displayName = "MacOS",
      description = "Крупные часы, полосы фона, инверсия карточек и плавающий док",
      badgeLabel = "Dock-стиль",
      layoutId = LayoutThemeId.CINEMA,
      tileCornerRadius = 14.dp,
      dockCornerRadius = 24.dp,
      pillCornerRadius = 12.dp,
      previewCornerRadius = 16.dp,
      cardCornerRadius = 16.dp,
      topTabCornerRadius = 24.dp,
      dockTileHeight = 58.dp,
      dockTileHeightCompact = 48.dp,
      pillHeight = 40.dp,
      dockShowContainer = true,
      dockContainerAlpha = 0.84f,
      focusBorderWidth = 2.5.dp,
      useCompactHeader = true,
      isMacOsStyle = true,
      tileShape = RoundedCornerShape(14.dp),
      dockShape = RoundedCornerShape(24.dp),
      pillShape = RoundedCornerShape(12.dp),
      previewShape = RoundedCornerShape(16.dp),
      cardShape = RoundedCornerShape(16.dp),
      topBarContainerShape = RoundedCornerShape(50),
      topTabShape = RoundedCornerShape(50),
      buttonShape = RoundedCornerShape(50),
    ),
    ViturLayoutTheme(
      id = LayoutThemeId.PRISM.id,
      displayName = "PlayStation",
      description = "Фон-постер, иконки слева сверху, описание сцены и полка снизу",
      badgeLabel = "PS-стиль",
      layoutId = LayoutThemeId.PRISM,
      tileCornerRadius = 16.dp,
      dockCornerRadius = 20.dp,
      pillCornerRadius = 24.dp,
      previewCornerRadius = 16.dp,
      cardCornerRadius = 16.dp,
      topTabCornerRadius = 24.dp,
      dockTileHeight = 76.dp,
      dockTileHeightCompact = 66.dp,
      pillHeight = 48.dp,
      dockShowContainer = false,
      dockContainerAlpha = 0f,
      focusBorderWidth = 2.5.dp,
      useCompactHeader = true,
      isPlayStationStyle = true,
      tileShape = RoundedCornerShape(16.dp),
      dockShape = RoundedCornerShape(20.dp),
      pillShape = RoundedCornerShape(24.dp),
      previewShape = RoundedCornerShape(16.dp),
      cardShape = RoundedCornerShape(16.dp),
      topBarContainerShape = RoundedCornerShape(50),
      topTabShape = RoundedCornerShape(50),
      buttonShape = RoundedCornerShape(24.dp),
    ),
  )

fun layoutThemeForId(id: String?): ViturLayoutTheme =
  ViturLayoutThemes.firstOrNull { it.id == id } ?: ViturLayoutThemes.first()

val LocalViturLayoutTheme = compositionLocalOf { ViturLayoutThemes.first() }

val LocalIsRandomWallpaperActive = compositionLocalOf { false }
