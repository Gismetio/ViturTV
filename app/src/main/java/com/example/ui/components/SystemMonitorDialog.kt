package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
  onOpenUsageAccess: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val latestOnRefresh by rememberUpdatedState(onRefresh)
  val freeRamFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(90L)
    runCatching { freeRamFocus.requestFocus() }
  }

  LaunchedEffect(state.isCleaningRam, state.isClearingCovers) {
    if (state.isCleaningRam || state.isClearingCovers) return@LaunchedEffect
    while (true) {
      delay(3_500L)
      latestOnRefresh()
    }
  }

  val surfaceColor =
    when {
      isMacOs -> Color(0xF60A0E16)
      isPsStyle -> Color(0xF6061129)
      else -> Color(0xF60C1018)
    }
  val cardColor =
    when {
      isMacOs -> Color(0xE6141925)
      isPsStyle -> Color(0xC00E2147)
      else -> Color(0xE6151B26)
    }
  val borderColor = Color.White.copy(alpha = 0.13f)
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
  val ramStatusText =
    when {
      snap.isLowMemory -> "Мало ОЗУ"
      snap.usedPercent >= 82 -> "Высокая нагрузка"
      snap.usedPercent >= 65 -> "Умеренно"
      else -> "Оптимально"
    }

  val tempCelsius = snap.cpuTempCelsius
  val tempColor =
    when {
      tempCelsius == null -> colors.textSecondary
      tempCelsius >= 75f -> Color(0xFFF87171)
      tempCelsius >= 60f -> Color(0xFFFBBF24)
      else -> Color(0xFF4ADE80)
    }
  val tempBadge =
    when {
      tempCelsius == null -> "Нет датчика"
      tempCelsius >= 75f -> "Горячий"
      tempCelsius >= 60f -> "Тёплый"
      else -> "Норма"
    }
  val tempText =
    if (tempCelsius != null) String.format(Locale.US, "%.0f°C", tempCelsius) else "Н/Д"

  val storageColor =
    when {
      snap.storageUsedPercent >= 88 -> Color(0xFFF87171)
      snap.storageUsedPercent >= 75 -> Color(0xFFFBBF24)
      else -> Color(0xFF38BDF8)
    }

  val net = snap.network
  val netColor = if (net.isConnected) Color(0xFF4ADE80) else Color(0xFFF87171)
  val netIcon =
    when {
      !net.isConnected -> Icons.Rounded.WifiOff
      net.isEthernet -> Icons.Rounded.SettingsEthernet
      else -> Icons.Rounded.Wifi
    }
  val netHeadline =
    when {
      !net.isConnected -> "Нет подключения к сети"
      !net.ssidOrName.isNullOrBlank() -> "${net.transportLabel} • ${net.ssidOrName}"
      else -> net.transportLabel
    }

  val busy = state.isCleaningRam || state.isClearingCovers

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 920.dp)
          .fillMaxWidth(0.96f)
          .fillMaxHeight(0.96f)
          .heightIn(max = 680.dp)
          .testTag("system_monitor_dialog"),
      shape = RoundedCornerShape(22.dp),
      color = surfaceColor,
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.08f), Color.Transparent)
              )
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // 1. Clean Header Row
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
                Modifier.size(38.dp)
                  .clip(RoundedCornerShape(11.dp))
                  .background(accentColor.copy(alpha = 0.24f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = "Чистка ТВ",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Чистка ТВ",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                if (state.lastUpdatedLabel.isNotBlank()) {
                  "Состояние памяти, накопителя и охлаждения • обновлено ${state.lastUpdatedLabel}"
                } else {
                  "Состояние памяти, накопителя и охлаждения Android TV"
                }
              Text(
                text = subtitle,
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          StatusBadgeChip(
            text = ramStatusText,
            tint = ramBarColor,
          )
        }

        // 2. Fixed-height status strip (never shifts cards down when cleanup result appears)
        val hasResult = !state.lastResultMessage.isNullOrBlank()
        val bannerColor =
          when {
            hasResult && state.lastResultIsWarning -> Color(0xFFFBBF24)
            hasResult -> Color(0xFF4ADE80)
            busy -> accentColor
            else -> Color.White.copy(alpha = 0.45f)
          }
        val statusText =
          when {
            hasResult -> state.lastResultMessage.orEmpty()
            state.isCleaningRam -> "Выгружаем фоновые приложения и освобождаем ОЗУ…"
            state.isClearingCovers -> "Очищаем кэш обложек и видеопревью…"
            else -> "Мониторинг в реальном времени • обновление каждые 3.5 сек"
          }
        Surface(
          shape = RoundedCornerShape(11.dp),
          color =
            if (hasResult || busy) bannerColor.copy(alpha = 0.14f)
            else Color.White.copy(alpha = 0.05f),
          border =
            BorderStroke(
              1.dp,
              if (hasResult || busy) bannerColor.copy(alpha = 0.42f)
              else Color.White.copy(alpha = 0.10f),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .height(34.dp)
              .testTag("monitor_result_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                when {
                  hasResult && !state.lastResultIsWarning -> Icons.Rounded.CheckCircle
                  else -> Icons.Rounded.Info
                },
              contentDescription = null,
              tint = bannerColor,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = statusText,
              color = if (hasResult || busy) colors.textPrimary else colors.textSecondary,
              style =
                MaterialTheme.typography.bodySmall.copy(
                  lineHeight = 16.sp,
                  platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
              fontWeight = if (hasResult) FontWeight.SemiBold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // 3. Full-space 2x2 Bento System Health Grid
        Column(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Card 1: RAM
            CleanerCardShell(
              cardColor = cardColor,
              borderColor = borderColor,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = "ОЗУ",
                    tint = Color(0xFF818CF8),
                    modifier = Modifier.size(19.dp),
                  )
                  Text(
                    text = "Оперативная память (ОЗУ)",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                StatusBadgeChip(text = "${snap.usedPercent}%", tint = ramBarColor)
              }

              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text =
                    "${SystemMonitorService.formatMbSmart(snap.usedRamMb)} / ${SystemMonitorService.formatMbSmart(snap.totalRamMb)}",
                  color = Color.White,
                  fontSize = 22.sp,
                  lineHeight = 25.sp,
                  style = MaterialTheme.typography.titleLarge.copy(
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                  ),
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Свободно: ${SystemMonitorService.formatMbSmart(snap.availRamMb)}",
                  color = ramBarColor,
                  style =
                    MaterialTheme.typography.bodyMedium.copy(
                      lineHeight = 17.sp,
                      platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }

              LinearProgressIndicator(
                progress = { (snap.usedPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = ramBarColor,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
              )

              val ramHelperText =
                when {
                  snap.hasUsageStatsAccess && snap.activeBgAppsCount > 0 ->
                    "Умный поиск фоновых: активно ${snap.activeBgAppsCount} прил."
                  snap.hasUsageStatsAccess ->
                    "Умный поиск фоновых приложений включён"
                  snap.isLowMemory ->
                    "Нехватка памяти — рекомендуется очистить ОЗУ"
                  else ->
                    "Выгружает фоновые приложения и временные файлы"
                }
              Text(
                text = ramHelperText,
                color = if (snap.hasUsageStatsAccess) Color(0xFF4ADE80) else colors.textSecondary,
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                  ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }

            // Card 2: CPU & Temperature
            CleanerCardShell(
              cardColor = cardColor,
              borderColor = borderColor,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeviceThermostat,
                    contentDescription = "Процессор и нагрев",
                    tint = tempColor,
                    modifier = Modifier.size(19.dp),
                  )
                  Text(
                    text = "Процессор и нагрев",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                StatusBadgeChip(text = tempBadge, tint = tempColor)
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = tempText,
                    color = tempColor,
                    fontSize = 23.sp,
                    lineHeight = 26.sp,
                    style = MaterialTheme.typography.titleLarge.copy(
                      platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                  )
                  Text(
                    text = "Датчик: ${snap.tempSourceLabel}",
                    color = colors.textSecondary,
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        lineHeight = 15.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = snap.cpuPercent?.let { "$it%" } ?: "—",
                    color = Color(0xFF22D3EE),
                    fontSize = 23.sp,
                    lineHeight = 26.sp,
                    style = MaterialTheme.typography.titleLarge.copy(
                      platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                  )
                  val abiSuffix = snap.cpuAbi.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                  Text(
                    text = "${snap.cpuCores} ядра$abiSuffix",
                    color = colors.textSecondary,
                    style =
                      MaterialTheme.typography.labelMedium.copy(
                        lineHeight = 15.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                      ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              LinearProgressIndicator(
                progress = { ((snap.cpuPercent ?: 0) / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF22D3EE),
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
              )

              val modelLabel = snap.deviceModel.ifBlank { "Android TV" }
              Text(
                text = "Устройство: $modelLabel",
                color = colors.textSecondary,
                style =
                  MaterialTheme.typography.labelMedium.copy(
                    lineHeight = 15.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                  ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Card 3: Internal Storage & Caches
            CleanerCardShell(
              cardColor = cardColor,
              borderColor = borderColor,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = "Накопитель и кэш",
                    tint = storageColor,
                    modifier = Modifier.size(19.dp),
                  )
                  Text(
                    text = "Накопитель и кэш",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                StatusBadgeChip(text = "${snap.storageUsedPercent}%", tint = storageColor)
              }

              Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Bottom,
                ) {
                  Text(
                    text =
                      "${SystemMonitorService.formatBytesGb(snap.storageUsedBytes)} / ${SystemMonitorService.formatBytesGb(snap.storageTotalBytes)}",
                    color = Color.White,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    style = MaterialTheme.typography.titleMedium.copy(
                      platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                  )
                  Text(
                    text = "Своб. ${SystemMonitorService.formatBytesGb(snap.storageFreeBytes)}",
                    color = storageColor,
                    style =
                      MaterialTheme.typography.labelLarge.copy(
                        lineHeight = 16.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                      ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                  )
                }
                LinearProgressIndicator(
                  progress = { (snap.storageUsedPercent / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                  color = storageColor,
                  trackColor = Color.White.copy(alpha = 0.12f),
                  strokeCap = StrokeCap.Round,
                )
              }

              HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KeyValueStatLine(
                  label = "Кэш обложек и превью",
                  value = SystemMonitorService.formatBytesAsMb(snap.coverCacheBytes),
                  valueColor = Color(0xFFFB923C),
                )
                KeyValueStatLine(
                  label = "Кэш иконок (сохраняется)",
                  value = SystemMonitorService.formatBytesAsMb(snap.iconsCacheBytes),
                  valueColor = colors.textSecondary,
                )
              }
            }

            // Card 4: Network & System Summary
            CleanerCardShell(
              cardColor = cardColor,
              borderColor = borderColor,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                  Icon(
                    imageVector = netIcon,
                    contentDescription = "Сеть и система",
                    tint = netColor,
                    modifier = Modifier.size(19.dp),
                  )
                  Text(
                    text = "Сеть и система",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                StatusBadgeChip(
                  text = if (net.isConnected) "Онлайн" else "Офлайн",
                  tint = netColor,
                )
              }

              Text(
                text = netHeadline,
                color = Color.White,
                fontSize = 16.sp,
                lineHeight = 19.sp,
                style = MaterialTheme.typography.titleMedium.copy(
                  platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val linkDetails =
                  listOfNotNull(
                    net.frequencyLabel,
                    net.linkSpeedMbps?.let { "$it Мбит/с" },
                    net.signalQuality,
                  ).joinToString(" • ").ifBlank {
                    net.ssidOrName?.takeIf { it.isNotBlank() } ?: net.transportLabel
                  }
                KeyValueStatLine(
                  label = "Подключение",
                  value = linkDetails,
                  valueColor = Color.White,
                )
                KeyValueStatLine(
                  label = "Версия Android",
                  value = snap.androidVersion.ifBlank { "TV" },
                  valueColor = colors.textPrimary,
                )
                KeyValueStatLine(
                  label = "Время работы ТВ",
                  value = SystemMonitorService.formatUptime(snap.uptimeMillis),
                  valueColor = colors.textSecondary,
                )
              }
            }
          }
        }

        // 4. Centered Equal-Height Bottom Action Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CleanerActionButton(
            icon = Icons.Rounded.CleaningServices,
            label = if (state.isCleaningRam) "Очистка…" else "Очистить ОЗУ",
            enabled = !busy,
            accentColor = accentColor,
            isPrimary = true,
            onClick = onFreeRam,
            modifier =
              Modifier.weight(1.3f)
                .focusRequester(freeRamFocus)
                .testTag("monitor_free_ram_button"),
          )
          CleanerActionButton(
            icon = Icons.Rounded.DeleteSweep,
            label = if (state.isClearingCovers) "Очистка…" else "Очистить обложки",
            enabled = !busy,
            accentColor = accentColor,
            onClick = onClearCovers,
            modifier = Modifier.weight(1.25f).testTag("monitor_clear_covers_button"),
          )
          if (!snap.hasUsageStatsAccess) {
            CleanerActionButton(
              icon = Icons.Rounded.Security,
              label = "Доступ",
              enabled = true,
              accentColor = Color(0xFFF59E0B),
              onClick = onOpenUsageAccess,
              modifier = Modifier.weight(0.9f).testTag("monitor_usage_access_button"),
            )
          }
          CleanerActionButton(
            icon = Icons.Rounded.Refresh,
            label = "Обновить",
            enabled = !busy,
            accentColor = accentColor,
            onClick = onRefresh,
            modifier = Modifier.weight(0.9f).testTag("monitor_refresh_button"),
          )
          CleanerActionButton(
            icon = Icons.Rounded.Close,
            label = "Закрыть",
            enabled = true,
            accentColor = accentColor,
            onClick = onDismiss,
            modifier = Modifier.weight(0.9f).testTag("monitor_close_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun CleanerCardShell(
  cardColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = cardColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      content = content,
    )
  }
}

@Composable
private fun StatusBadgeChip(
  text: String,
  tint: Color,
) {
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = tint.copy(alpha = 0.16f),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.42f)),
  ) {
    Text(
      text = text,
      color = tint,
      style =
        MaterialTheme.typography.labelMedium.copy(
          lineHeight = 14.sp,
          platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun KeyValueStatLine(
  label: String,
  value: String,
  valueColor: Color,
) {
  val colors = ViturTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      color = colors.textSecondary,
      style =
        MaterialTheme.typography.labelMedium.copy(
          lineHeight = 15.sp,
          platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    )
    Text(
      text = value,
      color = valueColor,
      style =
        MaterialTheme.typography.labelLarge.copy(
          lineHeight = 15.sp,
          platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun CleanerActionButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isPrimary: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val latestEnabled by rememberUpdatedState(enabled)
  val latestOnClick by rememberUpdatedState(onClick)
  val active = isFocused && enabled
  Surface(
    modifier =
      modifier
        .defaultMinSize(minWidth = 112.dp, minHeight = 48.dp)
        .height(48.dp)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (latestEnabled && isSelect) {
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              latestOnClick()
            }
            true
          } else {
            false
          }
        }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { latestOnClick() },
        ),
    shape = RoundedCornerShape(14.dp),
    color =
      when {
        !enabled -> Color.White.copy(alpha = 0.06f)
        active -> accentColor
        isPrimary -> accentColor.copy(alpha = 0.86f)
        else -> Color.White.copy(alpha = 0.11f)
      },
    border =
      BorderStroke(
        width = if (active) 2.dp else 1.2.dp,
        color = if (active) Color.White else Color.White.copy(alpha = 0.22f),
      ),
  ) {
    Box(
      modifier = Modifier.fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
