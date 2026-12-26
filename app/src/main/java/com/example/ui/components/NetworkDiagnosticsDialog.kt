package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CameraCheckStatus
import com.example.data.CameraStatusItem
import com.example.data.DiagnosticsState
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun NetworkDiagnosticsDialog(
  diagnostics: DiagnosticsState,
  onRunCheck: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val runBtnFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(160L)
    runCatching { runBtnFocus.requestFocus() }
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

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 650.dp)
          .fillMaxWidth(0.9f)
          .heightIn(max = 580.dp)
          .testTag("network_diagnostics_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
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
                imageVector = Icons.Rounded.NetworkCheck,
                contentDescription = "Проверка сети",
                tint = accentColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Сеть и статус камер",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                when {
                  diagnostics.isRunning && diagnostics.phaseLabel.isNotBlank() ->
                    diagnostics.phaseLabel
                  diagnostics.lastUpdatedLabel.isNotBlank() ->
                    "Проверено в ${diagnostics.lastUpdatedLabel}"
                  else -> "Диагностика соединения, скорости и камер"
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
        }

        // Connection info banner
        val conn = diagnostics.connectionInfo
        val connIcon: ImageVector =
          when {
            !conn.isConnected -> Icons.Rounded.WifiOff
            conn.isEthernet -> Icons.Rounded.SettingsEthernet
            else -> Icons.Rounded.Wifi
          }
        val connAccent = if (conn.isConnected) Color(0xFF4ADE80) else Color(0xFFF87171)

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cardColor,
          border = BorderStroke(1.dp, borderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier =
                  Modifier.size(36.dp)
                    .clip(CircleShape)
                    .background(connAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = connIcon,
                  contentDescription = conn.transportLabel,
                  tint = connAccent,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column {
                val mainTitle =
                  buildString {
                    append(conn.transportLabel)
                    if (!conn.ssidOrName.isNullOrBlank()) {
                      append(" • ")
                      append(conn.ssidOrName)
                    }
                  }
                Text(
                  text = mainTitle,
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val details =
                  buildList {
                    conn.frequencyLabel?.let { add(it) }
                    if (conn.signalDbm != null) {
                      val q = conn.signalQuality?.let { " ($it)" }.orEmpty()
                      add("${conn.signalDbm} dBm$q")
                    }
                    conn.linkSpeedMbps?.let { add("Линк $it Мбит/с") }
                  }.joinToString("  •  ")
                Text(
                  text = details.ifBlank { if (conn.isConnected) "Подключение активно" else "Проверьте Wi-Fi или кабель" },
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Speed metrics row
        val displayedSpeed = diagnostics.liveSpeedMbps ?: diagnostics.downloadMbps
        val speedText =
          displayedSpeed?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
        val pingText = diagnostics.pingMs?.let { "$it" } ?: "—"
        val verdictText =
          when {
            !conn.isConnected -> "Нет сети"
            diagnostics.isRunning && diagnostics.downloadMbps == null -> "Замер…"
            diagnostics.networkError != null && diagnostics.downloadMbps == null -> "Ошибка"
            (diagnostics.downloadMbps ?: 0.0) >= 25.0 -> "Отлично • 4K"
            (diagnostics.downloadMbps ?: 0.0) >= 10.0 -> "Хорошо • Full HD"
            (diagnostics.downloadMbps ?: 0.0) > 0.0 -> "Слабо для 4K"
            else -> "—"
          }
        val verdictColor =
          when {
            !conn.isConnected || diagnostics.networkError != null -> Color(0xFFF87171)
            (diagnostics.downloadMbps ?: 0.0) >= 25.0 -> Color(0xFF4ADE80)
            (diagnostics.downloadMbps ?: 0.0) >= 10.0 -> Color(0xFF60A5FA)
            (diagnostics.downloadMbps ?: 0.0) > 0.0 -> Color(0xFFFBBF24)
            else -> colors.textSecondary
          }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            label = "Пинг",
            value = pingText,
            unit = if (diagnostics.pingMs != null) "мс" else "",
            valueColor =
              when {
                diagnostics.pingMs == null -> colors.textPrimary
                diagnostics.pingMs < 40 -> Color(0xFF4ADE80)
                diagnostics.pingMs < 100 -> Color(0xFFFBBF24)
                else -> Color(0xFFF87171)
              },
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = if (diagnostics.isRunning && diagnostics.downloadMbps == null) "Скорость (текущая)" else "Загрузка",
            value = speedText,
            unit = if (displayedSpeed != null) "Мбит/с" else "",
            valueColor = colors.textPrimary,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1.25f),
          )
          MetricTile(
            label = "Оценка видео",
            value = verdictText,
            unit = "",
            valueColor = verdictColor,
            compactValue = true,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1.15f),
          )
        }

        if (diagnostics.isRunning) {
          LinearProgressIndicator(
            progress = { diagnostics.progressFraction.coerceIn(0.05f, 1f) },
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
          )
        }

        if (!diagnostics.networkError.isNullOrBlank()) {
          Text(
            text = diagnostics.networkError,
            color = Color(0xFFFCA5A5),
            style = MaterialTheme.typography.bodySmall,
          )
        }

        HorizontalDivider(color = borderColor.copy(alpha = 0.7f))

        // Camera statuses
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Статус камер",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (diagnostics.cameraStatuses.isNotEmpty()) {
            val onlineCount =
              diagnostics.cameraStatuses.count {
                it.status == CameraCheckStatus.ONLINE || it.status == CameraCheckStatus.SLOW
              }
            Text(
              text = "Онлайн: $onlineCount из ${diagnostics.cameraStatuses.size}",
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }

        when {
          diagnostics.camerasDisabled -> {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = cardColor,
              border = BorderStroke(1.dp, borderColor),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Камеры отключены в разделе «Настройки → Камера».",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
          diagnostics.cameraStatuses.isEmpty() -> {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = cardColor,
              border = BorderStroke(1.dp, borderColor),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  if (diagnostics.isRunning) "Загрузка списка камер для проверки…"
                  else "Камеры не найдены. Нажмите «Проверить снова» или проверьте настройки камер.",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
              )
            }
          }
          else -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              diagnostics.cameraStatuses.forEach { cam ->
                CameraStatusRow(
                  item = cam,
                  cardColor = cardColor,
                  borderColor = borderColor,
                )
              }
            }
          }
        }

        // Carousel covers diagnostics section
        val coverStats by CoverLoadDiagnostics.snapshot.collectAsStateWithLifecycle()
        if (coverStats.loadedCount > 0 || coverStats.failedCount > 0 || coverStats.missingUrlCount > 0) {
          HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.BrokenImage,
                contentDescription = "Обложки карусели",
                tint =
                  if (coverStats.failedCount > 0 || coverStats.missingUrlCount > 0) Color(0xFFFBBF24)
                  else Color(0xFF4ADE80),
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Обложки карусели",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
            Text(
              text =
                buildString {
                  append("Загружено: ${coverStats.loadedCount}")
                  append(" • Ошибок: ${coverStats.failedCount}")
                  if (coverStats.missingUrlCount > 0) {
                    append(" • Без ссылки: ${coverStats.missingUrlCount}")
                  }
                },
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelMedium,
              textAlign = TextAlign.End,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
          }
          if (coverStats.recentFailures.isEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = cardColor,
              border = BorderStroke(1.dp, borderColor),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Все загруженные обложки открылись без ошибок.",
                color = Color(0xFF4ADE80),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              coverStats.recentFailures.take(8).forEach { fail ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = cardColor,
                  border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = fail.title,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = fail.host,
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = Color(0xFFF87171).copy(alpha = 0.16f),
                      modifier = Modifier.padding(start = 8.dp),
                    ) {
                      Text(
                        text = fail.reason,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
        ) {
          DiagnosticsActionButton(
            icon = if (diagnostics.isRunning) Icons.Rounded.Speed else Icons.Rounded.Refresh,
            label = if (diagnostics.isRunning) "Идёт проверка…" else "Проверить снова",
            enabled = !diagnostics.isRunning,
            isMacOs = isMacOs,
            accentColor = accentColor,
            onClick = {
              ViturImageLoader.clearNegativeResolvedCache()
              onRunCheck()
            },
            modifier = Modifier.focusRequester(runBtnFocus).testTag("diagnostics_run_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  unit: String,
  valueColor: Color,
  cardColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
  compactValue: Boolean = false,
) {
  val colors = ViturTheme.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = cardColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = value,
          color = valueColor,
          style =
            if (compactValue) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (unit.isNotBlank()) {
          Text(
            text = unit,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(bottom = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CameraStatusRow(
  item: CameraStatusItem,
  cardColor: Color,
  borderColor: Color,
) {
  val colors = ViturTheme.colors
  val dotColor =
    when (item.status) {
      CameraCheckStatus.ONLINE -> Color(0xFF4ADE80)
      CameraCheckStatus.SLOW -> Color(0xFFFBBF24)
      CameraCheckStatus.OFFLINE -> Color(0xFFF87171)
      CameraCheckStatus.CHECKING -> Color(0xFF60A5FA)
      CameraCheckStatus.PENDING -> Color.White.copy(alpha = 0.35f)
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = cardColor,
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(10.dp)
              .clip(CircleShape)
              .background(dotColor)
              .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (item.detail.isNotBlank()) {
            Text(
              text = item.detail,
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      if (item.latencyMs != null) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = dotColor.copy(alpha = 0.16f),
          modifier = Modifier.padding(start = 8.dp),
        ) {
          Text(
            text = "${item.latencyMs} мс",
            color = dotColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DiagnosticsActionButton(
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
  var isHovered by remember { mutableStateOf(false) }
  val active = (isFocused || isHovered) && enabled
  val focusProgress by
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "diag_btn_focus",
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
        .defaultMinSize(minWidth = 136.dp, minHeight = 48.dp)
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.04f * focusProgress
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              when (event.type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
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
        color = if (active) Color.White else Color.White.copy(alpha = 0.22f),
      ),
  ) {
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 136.dp).fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      ) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Text(
          text = label,
          color = fg,
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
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
