package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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

private const val MAX_CAMERAS_ON_PAGE = 8
private const val MAX_FAILURES_PER_PAGE = 8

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

  var activePage by remember { mutableIntStateOf(0) } // 0 = Сеть и камеры, 1 = Обложки карусели
  var failureSubPage by remember { mutableIntStateOf(0) }
  var cameraSubPage by remember { mutableIntStateOf(0) }

  val runBtnFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(140L)
    runCatching { runBtnFocus.requestFocus() }
  }

  BackHandler(enabled = true) {
    if (activePage > 0) {
      activePage = 0
    } else {
      onDismiss()
    }
  }

  val cardColor =
    when {
      isMacOs -> Color(0x88161B2A)
      isPsStyle -> Color(0x660E2147)
      else -> Color.White.copy(alpha = 0.055f)
    }
  val borderColor =
    when {
      isMacOs || isPsStyle -> Color.White.copy(alpha = 0.16f)
      else -> Color.White.copy(alpha = 0.13f)
    }
  val accentColor =
    when {
      isMacOs -> Color(0xFF0A84FF)
      isPsStyle -> Color(0xFF60A5FA)
      else -> colors.glowAccent
    }
  val dialogBgGradient =
    remember {
      Brush.verticalGradient(
        listOf(
          Color(0xFF161D2E),
          Color(0xFF0F1420),
        )
      )
    }
  val headerGradient =
    remember(accentColor) {
      Brush.horizontalGradient(
        listOf(
          accentColor.copy(alpha = 0.22f),
          Color(0xFF1E293B).copy(alpha = 0.14f),
          Color.Transparent,
        )
      )
    }

  val coverStats by CoverLoadDiagnostics.snapshot.collectAsStateWithLifecycle()
  val onlineCameras =
    remember(diagnostics.cameraStatuses) {
      diagnostics.cameraStatuses.count {
        it.status == CameraCheckStatus.ONLINE || it.status == CameraCheckStatus.SLOW
      }
    }
  val coverIssuesCount = coverStats.failedCount + coverStats.missingUrlCount

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 900.dp)
          .fillMaxWidth(0.93f)
          .heightIn(max = 530.dp)
          .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              when (keyEvent.key) {
                Key.PageDown -> {
                  activePage = 1
                  true
                }
                Key.PageUp -> {
                  activePage = 0
                  true
                }
                else -> false
              }
            } else {
              false
            }
          }
          .testTag("network_diagnostics_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = Color(0xFF111623),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(dialogBgGradient)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Persistent Header with embedded "Проверить снова" button
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(headerGradient)
              .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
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
                  .background(accentColor.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.NetworkCheck,
                contentDescription = "Тест сети",
                tint = accentColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                text = "Тест сети и камер",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                when {
                  diagnostics.isRunning && diagnostics.phaseLabel.isNotBlank() ->
                    diagnostics.phaseLabel
                  diagnostics.lastUpdatedLabel.isNotBlank() ->
                    "Проверено в ${diagnostics.lastUpdatedLabel}"
                  else -> "Диагностика соединения, скорости, камер и обложек"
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

          DiagnosticsActionButton(
            icon = if (diagnostics.isRunning) Icons.Rounded.Speed else Icons.Rounded.Refresh,
            label = if (diagnostics.isRunning) "Проверка…" else "Проверить снова",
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

        if (diagnostics.isRunning) {
          LinearProgressIndicator(
            progress = { diagnostics.progressFraction.coerceIn(0.05f, 1f) },
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
          )
        }

        // Two-page segmented tab switcher
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val networkBadge =
            when {
              diagnostics.camerasDisabled -> "камеры выкл."
              diagnostics.cameraStatuses.isNotEmpty() -> "$onlineCameras/${diagnostics.cameraStatuses.size} онлайн"
              else -> null
            }
          DiagnosticsPageTab(
            icon = Icons.Rounded.Videocam,
            label = "Сеть и камеры",
            badge = networkBadge,
            badgeColor =
              if (!diagnostics.camerasDisabled && diagnostics.cameraStatuses.isNotEmpty() && onlineCameras == diagnostics.cameraStatuses.size) {
                Color(0xFF4ADE80)
              } else {
                Color(0xFFFBBF24)
              },
            selected = activePage == 0,
            accentColor = accentColor,
            onClick = { activePage = 0 },
            modifier = Modifier.weight(1f).testTag("diagnostics_tab_network"),
          )
          val coversBadge =
            when {
              coverStats.loadedCount == 0 && coverIssuesCount == 0 -> null
              coverIssuesCount == 0 -> "OK (${coverStats.loadedCount})"
              else -> "Проблем: $coverIssuesCount"
            }
          DiagnosticsPageTab(
            icon = Icons.Rounded.BrokenImage,
            label = "Обложки карусели",
            badge = coversBadge,
            badgeColor = if (coverIssuesCount > 0) Color(0xFFFBBF24) else Color(0xFF4ADE80),
            selected = activePage == 1,
            accentColor = accentColor,
            onClick = { activePage = 1 },
            modifier = Modifier.weight(1f).testTag("diagnostics_tab_covers"),
          )
        }

        // Page content
        if (activePage == 0) {
          NetworkAndCamerasPage(
            diagnostics = diagnostics,
            onlineCameras = onlineCameras,
            cardColor = cardColor,
            borderColor = borderColor,
            accentColor = accentColor,
            cameraSubPage = cameraSubPage,
            onCameraSubPageChange = { cameraSubPage = it },
          )
        } else {
          CarouselCoversPage(
            coverStats = coverStats,
            cardColor = cardColor,
            borderColor = borderColor,
            accentColor = accentColor,
            failureSubPage = failureSubPage,
            onFailureSubPageChange = { failureSubPage = it },
          )
        }

        // Bottom page indicator bar with clear outlined dots
        DiagnosticsPagerBar(
          currentPage = activePage,
          totalPages = 2,
          accentColor = accentColor,
          onSelectPage = { activePage = it },
        )
      }
    }
  }
}

@Composable
private fun NetworkAndCamerasPage(
  diagnostics: DiagnosticsState,
  onlineCameras: Int,
  cardColor: Color,
  borderColor: Color,
  accentColor: Color,
  cameraSubPage: Int,
  onCameraSubPageChange: (Int) -> Unit,
) {
  val colors = ViturTheme.colors
  val conn = diagnostics.connectionInfo
  val connIcon: ImageVector =
    when {
      !conn.isConnected -> Icons.Rounded.WifiOff
      conn.isEthernet -> Icons.Rounded.SettingsEthernet
      else -> Icons.Rounded.Wifi
    }
  val connAccent = if (conn.isConnected) Color(0xFF4ADE80) else Color(0xFFF87171)

  val displayedSpeed = diagnostics.liveSpeedMbps ?: diagnostics.downloadMbps
  val speedText = displayedSpeed?.let { String.format(Locale.US, "%.1f", it) } ?: "—"
  val pingText = diagnostics.pingMs?.let { "$it" } ?: "—"
  val verdictText =
    when {
      !conn.isConnected -> "Нет сети"
      diagnostics.isRunning && diagnostics.downloadMbps == null -> "Замер…"
      diagnostics.networkError != null && diagnostics.downloadMbps == null -> "Ошибка"
      (diagnostics.downloadMbps ?: 0.0) >= 25.0 -> "Отлично • 4K"
      (diagnostics.downloadMbps ?: 0.0) >= 10.0 -> "Full HD"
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

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Wide single-row summary: Connection + Ping + Speed + Video verdict
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.weight(1.7f).height(64.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(34.dp)
                .clip(CircleShape)
                .background(connAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = connIcon,
              contentDescription = conn.transportLabel,
              tint = connAccent,
              modifier = Modifier.size(19.dp),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val details =
              buildList {
                conn.frequencyLabel?.let { add(it) }
                if (conn.signalDbm != null) {
                  add("${conn.signalDbm} dBm")
                }
                conn.linkSpeedMbps?.let { add("$it Мбит/с") }
              }.joinToString(" • ")
            Text(
              text =
                details.ifBlank {
                  if (conn.isConnected) "Подключение активно" else "Проверьте Wi-Fi или кабель"
                },
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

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
        modifier = Modifier.weight(0.75f).height(64.dp),
      )
      MetricTile(
        label = "Загрузка",
        value = speedText,
        unit = if (displayedSpeed != null) "Мбит/с" else "",
        valueColor = colors.textPrimary,
        cardColor = cardColor,
        borderColor = borderColor,
        modifier = Modifier.weight(1.0f).height(64.dp),
      )
      MetricTile(
        label = "Видео",
        value = verdictText,
        unit = "",
        valueColor = verdictColor,
        compactValue = true,
        cardColor = cardColor,
        borderColor = borderColor,
        modifier = Modifier.weight(1.0f).height(64.dp),
      )
    }

    if (!diagnostics.networkError.isNullOrBlank()) {
      Text(
        text = diagnostics.networkError,
        color = Color(0xFFFCA5A5),
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    // Cameras section header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Статус камер",
        color = colors.textPrimary,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      if (diagnostics.cameraStatuses.isNotEmpty()) {
        Text(
          text = "Онлайн: $onlineCameras из ${diagnostics.cameraStatuses.size}",
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }

    when {
      diagnostics.camerasDisabled -> {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cardColor,
          border = BorderStroke(1.dp, borderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Камеры отключены в разделе «Настройки → Камера».",
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
      diagnostics.cameraStatuses.isEmpty() -> {
        Surface(
          shape = RoundedCornerShape(14.dp),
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
            modifier = Modifier.padding(16.dp),
          )
        }
      }
      else -> {
        val camPages =
          remember(diagnostics.cameraStatuses) {
            diagnostics.cameraStatuses.chunked(MAX_CAMERAS_ON_PAGE)
          }
        val safePage = cameraSubPage.coerceIn(0, (camPages.size - 1).coerceAtLeast(0))
        val pageCams = camPages.getOrElse(safePage) { emptyList() }
        val camRows = remember(pageCams) { pageCams.chunked(2) }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          camRows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { cam ->
                CameraStatusTile(
                  item = cam,
                  cardColor = cardColor,
                  borderColor = borderColor,
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowItems.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }

        if (camPages.size > 1) {
          SubPagerRow(
            label = "Камеры",
            currentPage = safePage,
            totalPages = camPages.size,
            accentColor = accentColor,
            onPrev = { onCameraSubPageChange((safePage - 1).coerceAtLeast(0)) },
            onNext = { onCameraSubPageChange((safePage + 1).coerceAtMost(camPages.lastIndex)) },
          )
        }
      }
    }
  }
}

@Composable
private fun CarouselCoversPage(
  coverStats: CoverDiagnosticsSnapshot,
  cardColor: Color,
  borderColor: Color,
  accentColor: Color,
  failureSubPage: Int,
  onFailureSubPageChange: (Int) -> Unit,
) {
  val colors = ViturTheme.colors

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // 3 summary metric cards
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MetricTile(
        label = "Загружено обложек",
        value = coverStats.loadedCount.toString(),
        unit = "",
        valueColor = Color(0xFF4ADE80),
        cardColor = cardColor,
        borderColor = borderColor,
        modifier = Modifier.weight(1f).height(62.dp),
      )
      MetricTile(
        label = "Ошибки загрузки",
        value = coverStats.failedCount.toString(),
        unit = "",
        valueColor = if (coverStats.failedCount > 0) Color(0xFFF87171) else colors.textPrimary,
        cardColor = cardColor,
        borderColor = borderColor,
        modifier = Modifier.weight(1f).height(62.dp),
      )
      MetricTile(
        label = "Без ссылки",
        value = coverStats.missingUrlCount.toString(),
        unit = "",
        valueColor = if (coverStats.missingUrlCount > 0) Color(0xFFFBBF24) else colors.textPrimary,
        cardColor = cardColor,
        borderColor = borderColor,
        modifier = Modifier.weight(1f).height(62.dp),
      )
    }

    when {
      coverStats.recentFailures.isEmpty() -> {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF10B981).copy(alpha = 0.12f),
          border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.36f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF4ADE80),
              modifier = Modifier.size(28.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text =
                  if (coverStats.loadedCount > 0) "Все загруженные обложки открылись без ошибок"
                  else "Пока нет статистики загрузки обложек",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Пролистайте карусель на главном экране или нажмите «Проверить снова».",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
      else -> {
        val failurePages =
          remember(coverStats.recentFailures) {
            coverStats.recentFailures.chunked(MAX_FAILURES_PER_PAGE)
          }
        val safePage = failureSubPage.coerceIn(0, (failurePages.size - 1).coerceAtLeast(0))
        val pageItems = failurePages.getOrElse(safePage) { emptyList() }
        val rows = remember(pageItems) { pageItems.chunked(2) }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
          rows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { fail ->
                val isMissingUrl = fail.reason.contains("ссылки", ignoreCase = true)
                val badgeBg =
                  if (isMissingUrl) Color(0xFFA855F7).copy(alpha = 0.20f)
                  else Color(0xFFF87171).copy(alpha = 0.18f)
                val badgeFg =
                  if (isMissingUrl) Color(0xFFE9D5FF)
                  else Color(0xFFFCA5A5)
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = cardColor,
                  border = BorderStroke(1.dp, borderColor.copy(alpha = 0.78f)),
                  modifier = Modifier.weight(1f).height(52.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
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
                      color = badgeBg,
                      modifier = Modifier.padding(start = 8.dp),
                    ) {
                      Text(
                        text = fail.reason,
                        color = badgeFg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
              }
              if (rowItems.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }

        if (failurePages.size > 1) {
          SubPagerRow(
            label = "Проблемы",
            currentPage = safePage,
            totalPages = failurePages.size,
            accentColor = accentColor,
            onPrev = { onFailureSubPageChange((safePage - 1).coerceAtLeast(0)) },
            onNext = { onFailureSubPageChange((safePage + 1).coerceAtMost(failurePages.lastIndex)) },
          )
        }
      }
    }
  }
}

@Composable
private fun DiagnosticsPageTab(
  icon: ImageVector,
  label: String,
  badge: String?,
  badgeColor: Color,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.02f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "diag_tab_scale",
    )

  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      when {
        selected && isFocused -> accentColor.copy(alpha = 0.30f)
        selected -> accentColor.copy(alpha = 0.20f)
        isFocused -> Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.05f)
      },
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            selected -> accentColor.copy(alpha = 0.65f)
            else -> Color.White.copy(alpha = 0.14f)
          },
      ),
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.72f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        color = if (selected || isFocused) Color.White else Color.White.copy(alpha = 0.78f),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!badge.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color = badgeColor.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.40f)),
        ) {
          Text(
            text = badge,
            color = badgeColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun DiagnosticsPagerBar(
  currentPage: Int,
  totalPages: Int,
  accentColor: Color,
  onSelectPage: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = { onSelectPage((currentPage - 1).coerceAtLeast(0)) },
      enabled = currentPage > 0,
      modifier = Modifier.testTag("diagnostics_page_prev"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = "Предыдущая страница",
        tint = if (currentPage > 0) Color.White else Color.White.copy(alpha = 0.30f),
        modifier = Modifier.size(24.dp),
      )
    }
    Spacer(modifier = Modifier.width(4.dp))
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      for (i in 0 until totalPages) {
        val selected = i == currentPage
        Box(
          modifier =
            Modifier.size(width = if (selected) 26.dp else 10.dp, height = 10.dp)
              .clip(CircleShape)
              .background(if (selected) accentColor else Color.White.copy(alpha = 0.22f))
              .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.45f),
                shape = CircleShape,
              )
        )
      }
    }
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = "${currentPage + 1} / $totalPages",
      color = Color.White.copy(alpha = 0.80f),
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
    )
    Spacer(modifier = Modifier.width(4.dp))
    IconButton(
      onClick = { onSelectPage((currentPage + 1).coerceAtMost(totalPages - 1)) },
      enabled = currentPage < totalPages - 1,
      modifier = Modifier.testTag("diagnostics_page_next"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "Следующая страница",
        tint = if (currentPage < totalPages - 1) Color.White else Color.White.copy(alpha = 0.30f),
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

@Composable
private fun SubPagerRow(
  label: String,
  currentPage: Int,
  totalPages: Int,
  accentColor: Color,
  onPrev: () -> Unit,
  onNext: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.End,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "$label: стр. ${currentPage + 1} из $totalPages",
      color = Color.White.copy(alpha = 0.65f),
      style = MaterialTheme.typography.labelSmall,
    )
    IconButton(onClick = onPrev, enabled = currentPage > 0) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = "Назад",
        tint = if (currentPage > 0) accentColor else Color.White.copy(alpha = 0.25f),
        modifier = Modifier.size(20.dp),
      )
    }
    IconButton(onClick = onNext, enabled = currentPage < totalPages - 1) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "Вперёд",
        tint = if (currentPage < totalPages - 1) accentColor else Color.White.copy(alpha = 0.25f),
        modifier = Modifier.size(20.dp),
      )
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
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.Center,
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
            if (compactValue) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.titleLarge,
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
private fun CameraStatusTile(
  item: CameraStatusItem,
  cardColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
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
    modifier = modifier.height(52.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(9.dp)
              .clip(CircleShape)
              .background(dotColor)
              .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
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
          shape = RoundedCornerShape(7.dp),
          color = dotColor.copy(alpha = 0.16f),
          modifier = Modifier.padding(start = 6.dp),
        ) {
          Text(
            text = "${item.latencyMs} мс",
            color = dotColor,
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

@Composable
private fun DiagnosticsActionButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  isMacOs: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = (isFocused || isHovered) && enabled
  val focusProgressState =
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
      else -> accentColor.copy(alpha = 0.84f)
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
        .defaultMinSize(minWidth = 148.dp, minHeight = 48.dp)
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.035f * focusProgressState.value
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
        color = if (active) Color.White else Color.White.copy(alpha = 0.24f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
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
