package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun ScreensaverSettingsDialog(
  enabled: Boolean,
  timeoutMinutes: Int,
  slideIntervalSeconds: Int,
  showClockWeather: Boolean,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectTimeoutMinutes: (Int) -> Unit,
  onSelectSlideIntervalSeconds: (Int) -> Unit,
  onToggleShowClockWeather: (Boolean) -> Unit,
  onStartNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val colors = ViturTheme.colors
  val firstFocus = remember { FocusRequester() }
  val timeoutOptions = remember { listOf(1, 3, 5, 10, 15) }
  val slideOptions = remember { listOf(15, 30, 60) }

  LaunchedEffect(Unit) {
    delay(80L)
    runCatching { firstFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 680.dp)
          .fillMaxWidth(0.92f)
          .longPressKeyReleaseShield()
          .testTag("screensaver_settings_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.glowAccent.copy(alpha = 0.20f))
                .border(1.dp, colors.glowAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Slideshow,
              contentDescription = null,
              tint = colors.glowAccent,
              modifier = Modifier.size(22.dp),
            )
          }
          Column {
            Text(
              text = "Скринсейвер",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Слайд-шоу из ваших обоев с часами и погодой",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        // Auto-start toggle
        ScreensaverToggleRow(
          icon = Icons.Rounded.Wallpaper,
          title = "Автозапуск скринсейвера",
          subtitle = if (enabled) "Запускается при простое на главном экране" else "Выключен",
          checked = enabled,
          onClick = { onToggleEnabled(!enabled) },
          modifier = Modifier.focusRequester(firstFocus).testTag("screensaver_toggle_enabled"),
        )

        // Idle timeout chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = null,
              tint = colors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Запуск при простое",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth().focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            timeoutOptions.forEach { mins ->
              ScreensaverChoiceChip(
                label = "$mins мин",
                selected = timeoutMinutes == mins,
                onClick = { onSelectTimeoutMinutes(mins) },
                modifier = Modifier.weight(1f).testTag("screensaver_timeout_$mins"),
              )
            }
          }
        }

        // Slide interval chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = colors.textSecondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Интервал смены фото",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth().focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            slideOptions.forEach { secs ->
              ScreensaverChoiceChip(
                label = "$secs сек",
                selected = slideIntervalSeconds == secs,
                onClick = { onSelectSlideIntervalSeconds(secs) },
                modifier = Modifier.weight(1f).testTag("screensaver_slide_$secs"),
              )
            }
          }
        }

        // Clock & weather toggle
        ScreensaverToggleRow(
          icon = Icons.Rounded.WbSunny,
          title = "Часы и погода",
          subtitle = "Показывать время, дату и погоду справа внизу",
          checked = showClockWeather,
          onClick = { onToggleShowClockWeather(!showClockWeather) },
          modifier = Modifier.testTag("screensaver_toggle_clock_weather"),
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Preview / Launch now button
        ScreensaverPreviewButton(
          onClick = onStartNow,
          modifier = Modifier.fillMaxWidth().testTag("screensaver_start_now_button"),
        )
      }
    }
  }
}

@Composable
private fun ScreensaverToggleRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.015f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "ss_toggle_scale",
    )

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(
          if (active) Color(0xFF1F293B) else Color.White.copy(alpha = 0.05f),
          shape,
        )
        .border(
          width = if (active) 2.dp else 1.dp,
          color = if (active) Color.White else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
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
        )
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (checked || active) colors.glowAccent else colors.textSecondary,
        modifier = Modifier.size(20.dp),
      )
      Column {
        Text(
          text = title,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = null,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = colors.glowAccent,
          uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
          uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
          uncheckedBorderColor = Color.White.copy(alpha = 0.24f),
        ),
    )
  }
}

@Composable
private fun ScreensaverChoiceChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(12.dp) }
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.04f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "ss_chip_scale",
    )

  val bgColor =
    when {
      active -> Color(0xFFF1F5F9)
      selected -> colors.glowAccent.copy(alpha = 0.24f)
      else -> Color.White.copy(alpha = 0.06f)
    }
  val borderColor =
    when {
      active -> Color.White
      selected -> colors.glowAccent.copy(alpha = 0.85f)
      else -> Color.White.copy(alpha = 0.14f)
    }
  val fgColor =
    when {
      active -> Color(0xFF0F172A)
      selected -> Color.White
      else -> colors.textSecondary
    }

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(bgColor, shape)
        .border(if (active || selected) 1.5.dp else 1.dp, borderColor, shape)
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label) {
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
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = fgColor,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
private fun ScreensaverPreviewButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.02f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "ss_preview_btn_scale",
    )

  Row(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(
          if (active) Color(0xFFF8FAFC) else colors.glowAccent.copy(alpha = 0.24f),
          shape,
        )
        .border(
          width = if (active) 2.dp else 1.dp,
          color = if (active) Color.White else colors.glowAccent.copy(alpha = 0.72f),
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput("start_now") {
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
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    val fg = if (active) Color(0xFF0F172A) else Color.White
    Icon(
      imageVector = Icons.Rounded.PlayArrow,
      contentDescription = null,
      tint = fg,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = "Запустить сейчас",
      color = fg,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
  }
}
