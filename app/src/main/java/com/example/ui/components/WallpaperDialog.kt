package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.model.MacOsLiveWallpaper
import com.example.model.MacOsStaticWallpaper
import com.example.model.MacOsWallpaperMode
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun WallpaperDialog(
  currentModeId: String,
  currentStaticId: String,
  currentLiveId: String = "aurora",
  onSelectMode: (String) -> Unit,
  onSelectStaticPreset: (String) -> Unit,
  onSelectLivePreset: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val activeMode = remember(currentModeId) { MacOsWallpaperMode.fromId(currentModeId) }
  val activeStatic = remember(currentStaticId) { MacOsStaticWallpaper.fromId(currentStaticId) }
  val activeLive = remember(currentLiveId) { MacOsLiveWallpaper.fromId(currentLiveId) }
  val initialFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(80L)
    runCatching { initialFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 660.dp)
          .fillMaxWidth(0.9f)
          .heightIn(max = 600.dp)
          .testTag("wallpaper_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.glowAccent.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Wallpaper,
                contentDescription = "Обои",
                tint = colors.glowAccent,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Обои экрана",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Фоновый режим экрана (по умолчанию — статические для 60 FPS)",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          IconPillButton(
            icon = Icons.Rounded.Close,
            label = "Закрыть",
            onClick = onDismiss,
            modifier = Modifier.testTag("wallpaper_close_button"),
          )
        }

        HorizontalDivider(color = colors.borderSubtle)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          MacOsWallpaperMode.entries.forEachIndexed { idx, mode ->
            val icon =
              when (mode) {
                MacOsWallpaperMode.STATIC -> Icons.Rounded.Wallpaper
                MacOsWallpaperMode.AMBIENT -> Icons.Rounded.Gradient
                MacOsWallpaperMode.LIVE -> Icons.Rounded.AutoAwesome
              }
            WallpaperModeRow(
              icon = icon,
              title = mode.label,
              description = mode.description,
              selected = mode == activeMode,
              onClick = { onSelectMode(mode.id) },
              modifier =
                Modifier.testTag("wallpaper_mode_${mode.id}")
                  .then(if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier),
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Стиль живых обоев",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MacOsLiveWallpaper.entries.forEach { preset ->
              LiveWallpaperPresetCard(
                preset = preset,
                selected = activeMode == MacOsWallpaperMode.LIVE && preset == activeLive,
                onClick = { onSelectLivePreset(preset.id) },
                modifier = Modifier.weight(1f).testTag("wallpaper_live_preset_${preset.id}"),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Цвет статических обоев",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MacOsStaticWallpaper.entries.forEach { preset ->
              StaticWallpaperPresetCard(
                preset = preset,
                selected = activeMode == MacOsWallpaperMode.STATIC && preset == activeStatic,
                onClick = { onSelectStaticPreset(preset.id) },
                modifier = Modifier.weight(1f).testTag("wallpaper_preset_${preset.id}"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WallpaperModeRow(
  icon: ImageVector,
  title: String,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val bgColor =
    when {
      active -> Color(0xFFEEF2F7)
      selected -> colors.glowAccent.copy(alpha = 0.16f)
      else -> Color(0xFF1A2130)
    }
  val borderColor =
    when {
      active -> Color.White
      selected -> colors.glowAccent
      else -> Color.White.copy(alpha = 0.10f)
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 58.dp)
        .background(bgColor, shape)
        .border(if (active || selected) 1.5.dp else 1.dp, borderColor, shape)
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(title) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (active) Color(0xFF0F172A) else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.85f),
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = if (active) Color(0xFF0F172A) else colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = description,
          color = if (active) Color(0xFF475569) else colors.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (selected) {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(CircleShape)
              .background(if (active) Color(0xFF0F172A) else colors.glowAccent),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Выбрано",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun StaticWallpaperPresetCard(
  preset: MacOsStaticWallpaper,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val previewBrush =
    remember(preset) {
      Brush.verticalGradient(
        listOf(Color(preset.topHex), Color(preset.midHex), Color(preset.glowHex), Color(preset.bottomHex))
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .background(if (active) Color(0xFFEEF2F7) else Color(0xFF1A2130), shape)
        .border(
          width = if (active || selected) 2.dp else 1.dp,
          color = if (active) Color.White else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(preset.id) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(previewBrush),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = preset.label,
      color = if (active) Color(0xFF0F172A) else Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LiveWallpaperPresetCard(
  preset: MacOsLiveWallpaper,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val previewBrush =
    remember(preset) {
      Brush.linearGradient(
        listOf(
          Color(preset.baseHex),
          Color(preset.wave1Hex),
          Color(preset.ribbonHex),
          Color(preset.wave2Hex),
        )
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .background(if (active) Color(0xFFEEF2F7) else Color(0xFF1A2130), shape)
        .border(
          width = if (active || selected) 2.dp else 1.dp,
          color = if (active) Color.White else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(preset.id) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(previewBrush),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = preset.label,
      color = if (active) Color(0xFF0F172A) else Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
