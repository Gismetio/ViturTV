package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.SystemMonitorService
import com.example.data.SystemMonitorState
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun SystemMonitorDialog(
  state: SystemMonitorState,
  onRefresh: () -> Unit,
  onFreeRam: () -> Unit,
  onClearCovers: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val latestOnRefresh by rememberUpdatedState(onRefresh)
  val freeRamFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(140L)
    runCatching { freeRamFocus.requestFocus() }
  }

  // Poll ONLY while the monitor dialog is open — zero background overhead on 1 GB TV.
  LaunchedEffect(Unit) {
    while (true) {
      delay(2_000L)
      latestOnRefresh()
    }
  }

  val surfaceColor =
    when {
      isMacOs -> Color(0xEE111520)
      isPsStyle -> Color(0xF007122B)
      else -> colors.surfaceElevated
    }
  val cardColor =
    when {
      isMacOs -> Color(0x88161B2A)
      isPsStyle -> Color(0x660E2147)
      else -> colors.surfaceGlass
    }
  val borderColor =
    when {
      isMacOs || isPsStyle -> Color.White.copy(alpha = 0.16f)
      else -> colors.borderSubtle
    }
  val accentColor =
    when {
      isMacOs -> Color(0xFF0A84FF)
      isPsStyle -> Color(0xFF60A5FA)
      else -> colors.glowAccent
    }

  val snap = state.snapshot
  val ramBarColor =
    when {
      snap.isLowMemory || snap.usedPercent >= 82 -> Color(0xFFF87171)
      snap.usedPercent >= 65 -> Color(0xFFFBBF24)
      else -> Color(0xFF4ADE80)
    }

  val tempCelsius = snap.cpuTempCelsius
  val tempColor =
    when {
      tempCelsius == null -> colors.textSecondary
      tempCelsius >= 75f -> Color(0xFFF87171)
      tempCelsius >= 60f -> Color(0xFFFBBF24)
      else -> Color(0xFF4ADE80)
    }
  val tempText =
    if (tempCelsius != null) String.format(Locale.US, "%.1f °C", tempCelsius) else "Н/Д"

  val net = snap.network
  val netIcon =
    when {
      !net.isConnected -> Icons.Rounded.WifiOff
      net.isEthernet -> Icons.Rounded.SettingsEthernet
      else -> Icons.Rounded.Wifi
    }
  val netColor = if (net.isConnected) Color(0xFF4ADE80) else Color(0xFFF87171)
  val netDetail =
    remember(net) {
      buildList {
        net.ssidOrName?.takeIf { it.isNotBlank() }?.let { add(it) }
        net.linkSpeedMbps?.takeIf { it > 0 }?.let { add("$it Мбит/с") }
        net.signalDbm?.let { add("$it дБм") }
      }.joinToString(" • ").ifBlank { if (net.isConnected) "Подключено" else "Нет подключения" }
    }

  val busy = state.isCleaningRam || state.isClearingCovers

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 660.dp)
          .fillMaxWidth(0.92f)
          .heightIn(max = 590.dp)
          .testTag("system_monitor_dialog"),
      shape = RoundedCornerShape(if (isMacOs) 20.dp else 24.dp),
      color = surfaceColor,
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(
        modifier = Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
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
                  .clip(CircleShape)
                  .background(accentColor.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = "Память и система",
                tint = accentColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Память и система",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                if (state.lastUpdatedLabel.isNotBlank()) {
                  "Обновлено в ${state.lastUpdatedLabel} • опрос только здесь"
                } else {
                  "Сбор данных только пока открыто окно"
                }
              Text(
                text = subtitle,
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // RAM card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cardColor,
          border = BorderStroke(1.dp, borderColor.copy(alpha = 0.85f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Оперативная память (ОЗУ)",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (snap.isLowMemory) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF87171).copy(alpha = 0.2f),
                  ) {
                    Text(
                      text = "Мало памяти",
                      color = Color(0xFFF87171),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
                Text(
                  text = "${snap.usedPercent}%",
                  color = ramBarColor,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            LinearProgressIndicator(
              progress = { (snap.usedPercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
              color = ramBarColor,
              trackColor = Color.White.copy(alpha = 0.12f),
              strokeCap = StrokeCap.Round,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Занято: ${snap.usedRamMb} из ${snap.totalRamMb} МБ",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = "Свободно: ${snap.availRamMb} МБ",
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // Temperature & Network metrics
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MonitorMetricTile(
            icon = Icons.Rounded.DeviceThermostat,
            iconTint = tempColor,
            label = "Температура",
            value = tempText,
            detail = snap.tempSourceLabel,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          MonitorMetricTile(
            icon = netIcon,
            iconTint = netColor,
            label = "Сеть",
            value = net.transportLabel,
            detail = netDetail,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
        }

        // Cache breakdown (covers vs preserved icons)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MonitorMetricTile(
            icon = Icons.Rounded.DeleteSweep,
            iconTint = accentColor,
            label = "Кэш обложек",
            value = SystemMonitorService.formatBytesAsMb(snap.coverCacheBytes),
            detail = "Постеры и списки карусели",
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          MonitorMetricTile(
            icon = Icons.Rounded.CheckCircle,
            iconTint = Color(0xFF4ADE80),
            label = "Кэш иконок",
            value = SystemMonitorService.formatBytesAsMb(snap.iconsCacheBytes),
            detail = "Сохраняется для быстрого старта",
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
        }

        // Cleanup result banner
        if (!state.lastResultMessage.isNullOrBlank()) {
          val bannerColor =
            if (state.lastResultIsWarning) Color(0xFFFBBF24) else Color(0xFF4ADE80)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = bannerColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("monitor_result_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = if (state.lastResultIsWarning) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = bannerColor,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = state.lastResultMessage,
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        // Action buttons
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MonitorActionButton(
            icon = Icons.Rounded.CleaningServices,
            label = if (state.isCleaningRam) "Очистка…" else "Освободить ОЗУ",
            enabled = !busy,
            isMacOs = isMacOs,
            accentColor = accentColor,
            onClick = onFreeRam,
            modifier = Modifier.focusRequester(freeRamFocus).testTag("monitor_free_ram_button"),
          )
          MonitorActionButton(
            icon = Icons.Rounded.DeleteSweep,
            label = if (state.isClearingCovers) "Очистка…" else "Очистить обложки",
            enabled = !busy,
            isMacOs = isMacOs,
            accentColor = accentColor,
            isSecondary = true,
            onClick = onClearCovers,
            modifier = Modifier.testTag("monitor_clear_covers_button"),
          )
          MonitorActionButton(
            icon = Icons.Rounded.Close,
            label = "Закрыть",
            enabled = true,
            isMacOs = isMacOs,
            accentColor = accentColor,
            isSecondary = true,
            onClick = onDismiss,
            modifier = Modifier.testTag("monitor_close_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun MonitorMetricTile(
  icon: ImageVector,
  iconTint: Color,
  label: String,
  value: String,
  detail: String,
  cardColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = cardColor,
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(iconTint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = iconTint,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = value,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = detail,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun MonitorActionButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  isMacOs: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isSecondary: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val active = isFocused && enabled
  val focusProgress by
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "monitor_btn_focus",
    )

  val bg =
    when {
      !enabled -> Color.White.copy(alpha = 0.08f)
      active && isMacOs -> Color(0xF2EEF2F7)
      active -> accentColor
      isSecondary -> Color.White.copy(alpha = 0.10f)
      else -> accentColor.copy(alpha = 0.85f)
    }
  val fg =
    when {
      !enabled -> Color.White.copy(alpha = 0.45f)
      active && isMacOs -> Color(0xFF0F172A)
      else -> Color.White
    }

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.04f * focusProgress
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border =
      BorderStroke(
        width = if (active) 2.dp else 1.dp,
        color = if (active) Color.White else Color.White.copy(alpha = 0.18f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        color = fg,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
