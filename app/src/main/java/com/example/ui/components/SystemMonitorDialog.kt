package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.CleanerSort
import com.example.data.CleanerTab
import com.example.data.ManagedAppEntry
import com.example.data.SystemMonitorService
import com.example.data.SystemMonitorState
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val CleanerIconCache = LruCache<String, ImageBitmap>(48)

@Composable
fun SystemMonitorDialog(
  state: SystemMonitorState,
  onRefresh: () -> Unit,
  onFreeRam: () -> Unit,
  onClearCovers: () -> Unit,
  onKillApp: (String) -> Unit,
  onToggleFreezeApp: (String) -> Unit,
  onOpenAppDetails: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val latestOnRefresh by rememberUpdatedState(onRefresh)
  val freeRamFocus = remember { FocusRequester() }

  var activeTab by remember { mutableStateOf(CleanerTab.APPS) }
  var sortMode by remember { mutableStateOf(CleanerSort.MEMORY) }
  var showSortMenu by remember { mutableStateOf(false) }
  var showSystemItems by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedEntry by remember { mutableStateOf<ManagedAppEntry?>(null) }

  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { freeRamFocus.requestFocus() }
  }

  // Poll metrics gently ONLY while dialog is open and no sub-action menu is blocking.
  LaunchedEffect(selectedEntry) {
    if (selectedEntry != null) return@LaunchedEffect
    while (true) {
      delay(3_500L)
      latestOnRefresh()
    }
  }

  val surfaceColor =
    when {
      isMacOs -> Color(0xF50B0E14)
      isPsStyle -> Color(0xF507122B)
      else -> Color(0xF50D1117)
    }
  val cardColor =
    when {
      isMacOs -> Color(0xE6151922)
      isPsStyle -> Color(0xB80E2147)
      else -> Color(0xE6161B22)
    }
  val borderColor = Color.White.copy(alpha = 0.12f)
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
  val netShort =
    remember(net) {
      when {
        !net.isConnected -> "Нет сети"
        net.linkSpeedMbps != null && net.linkSpeedMbps > 0 -> "${net.transportLabel} • ${net.linkSpeedMbps} Мбит/с"
        else -> net.transportLabel
      }
    }

  val rawList =
    when (activeTab) {
      CleanerTab.APPS -> snap.apps
      CleanerTab.PROCESSES ->
        if (showSystemItems) snap.processes else snap.processes.filter { !it.isSystem || it.isSelf || it.isFrozen }
      CleanerTab.AUTOSTART ->
        if (showSystemItems) snap.autostartApps else snap.autostartApps.filter { !it.isSystem || it.isFrozen }
    }

  val filteredList =
    remember(rawList, searchQuery, sortMode) {
      val q = searchQuery.trim().lowercase(Locale.ROOT)
      val searched =
        if (q.isEmpty()) rawList
        else {
          rawList.filter { item ->
            item.label.lowercase(Locale.ROOT).contains(q) ||
              item.packageName.lowercase(Locale.ROOT).contains(q) ||
              item.processName.lowercase(Locale.ROOT).contains(q) ||
              item.pids.any { it.toString().contains(q) }
          }
        }
      when (sortMode) {
        CleanerSort.MEMORY ->
          searched.sortedWith(
            compareByDescending<ManagedAppEntry> { it.ramMb ?: -1 }
              .thenByDescending { it.isRunning }
              .thenByDescending { it.isFrozen }
              .thenBy { it.label.lowercase(Locale.ROOT) }
          )
        CleanerSort.NAME -> searched.sortedBy { it.label.lowercase(Locale.ROOT) }
        CleanerSort.STATE ->
          searched.sortedWith(
            compareByDescending<ManagedAppEntry> { it.isFrozen }
              .thenByDescending { it.isForeground }
              .thenByDescending { it.isRunning }
              .thenByDescending { it.hasBootReceiver }
              .thenBy { it.label.lowercase(Locale.ROOT) }
          )
      }
    }

  val busy = state.isCleaningRam || state.isClearingCovers || state.busyPackage != null

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 820.dp)
          .fillMaxWidth(0.95f)
          .heightIn(max = 650.dp)
          .testTag("system_monitor_dialog"),
      shape = RoundedCornerShape(22.dp),
      color = surfaceColor,
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Header row matching clean dark Task Manager layout
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Чистка ТВ",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
              buildString {
                if (state.lastUpdatedLabel.isNotBlank()) append("Обновлено в ${state.lastUpdatedLabel}")
                else append("Диспетчер задач и заморозка")
                if (snap.frozenCount > 0) append(" • заморожено: ${snap.frozenCount}")
              }
            Text(
              text = subtitle,
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CleanerHeaderButton(
              icon = Icons.Rounded.CleaningServices,
              label = if (state.isCleaningRam) "…" else "ОЗУ",
              contentDescription = "Освободить ОЗУ",
              enabled = !busy,
              accentColor = accentColor,
              isPrimary = true,
              onClick = onFreeRam,
              modifier = Modifier.focusRequester(freeRamFocus).testTag("monitor_free_ram_button"),
            )
            CleanerHeaderButton(
              icon = Icons.Rounded.DeleteSweep,
              label = if (state.isClearingCovers) "…" else "Обложки",
              contentDescription = "Очистить кэш обложек",
              enabled = !busy,
              accentColor = accentColor,
              onClick = onClearCovers,
              modifier = Modifier.testTag("monitor_clear_covers_button"),
            )
            CleanerHeaderButton(
              icon = Icons.Rounded.Refresh,
              label = null,
              contentDescription = "Обновить",
              enabled = !busy,
              accentColor = accentColor,
              onClick = onRefresh,
              modifier = Modifier.testTag("monitor_refresh_button"),
            )
            CleanerHeaderButton(
              icon = Icons.Rounded.Close,
              label = null,
              contentDescription = "Закрыть",
              enabled = true,
              accentColor = accentColor,
              onClick = onDismiss,
              modifier = Modifier.testTag("monitor_close_button"),
            )
          }
        }

        // Cleanup/action result banner
        if (!state.lastResultMessage.isNullOrBlank()) {
          val bannerColor = if (state.lastResultIsWarning) Color(0xFFFBBF24) else Color(0xFF4ADE80)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = bannerColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("monitor_result_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (state.lastResultIsWarning) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = bannerColor,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = state.lastResultMessage,
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // 2x2 Summary Metrics Cards (mirrors reference screenshots)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val cpuValue = snap.cpuPercent?.let { "$it%" } ?: "${snap.cpuCores} ядра"
          val cpuSub = if (snap.cpuPercent != null) "все ${snap.cpuCores} ядра" else "оценка ядра недоступна"
          SummaryMetricCard(
            icon = Icons.Rounded.Speed,
            iconTint = Color(0xFF22D3EE),
            title = "Процессор",
            value = cpuValue,
            subtitle = cpuSub,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            icon = Icons.Rounded.Memory,
            iconTint = Color(0xFF818CF8),
            title = "Память",
            value = SystemMonitorService.formatMbSmart(snap.usedRamMb),
            subtitle = "из ${SystemMonitorService.formatMbSmart(snap.totalRamMb)} • своб. ${snap.availRamMb} МБ",
            progress = (snap.usedPercent / 100f).coerceIn(0f, 1f),
            progressColor = ramBarColor,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            icon = Icons.Rounded.Apps,
            iconTint = Color(0xFFFB923C),
            title = "Приложения",
            value = "${snap.userAppsCount}",
            subtitle = "${snap.visibleProcessesCount} проц. • кэш ${SystemMonitorService.formatBytesAsMb(snap.coverCacheBytes)}",
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
          SummaryMetricCard(
            icon = Icons.Rounded.DeviceThermostat,
            iconTint = tempColor,
            title = "Темп. / Сеть",
            value = tempText,
            subtitle = netShort,
            cardColor = cardColor,
            borderColor = borderColor,
            modifier = Modifier.weight(1f),
          )
        }

        // Search pill + Segmented Tabs & Controls container
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text("Имя, пакет, PID", fontSize = 12.sp) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
              )
            },
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = borderColor,
                focusedContainerColor = cardColor,
                unfocusedContainerColor = cardColor,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedPlaceholderColor = colors.textSecondary,
                unfocusedPlaceholderColor = colors.textSecondary,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("cleaner_search_input"),
          )

          // Sort selector button with popup menu (mirrors IMG_2825)
          Box {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = cardColor,
              border = BorderStroke(1.dp, borderColor),
              modifier =
                Modifier.height(48.dp)
                  .clickable(onClick = { showSortMenu = true })
                  .testTag("cleaner_sort_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = sortMode.label,
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                )
                Icon(
                  imageVector = Icons.Rounded.UnfoldMore,
                  contentDescription = "Сортировка",
                  tint = colors.textSecondary,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            DropdownMenu(
              expanded = showSortMenu,
              onDismissRequest = { showSortMenu = false },
              modifier = Modifier.background(Color(0xFF1D222B)),
            ) {
              CleanerSort.entries.forEach { option ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = (if (option == sortMode) "✓  " else "     ") + option.label,
                      color = Color.White,
                      fontWeight = if (option == sortMode) FontWeight.Bold else FontWeight.Normal,
                    )
                  },
                  onClick = {
                    sortMode = option
                    showSortMenu = false
                  },
                )
              }
            }
          }
        }

        // Segmented Control Card (Apps | Processes | Autostart)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = cardColor,
          border = BorderStroke(1.dp, borderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.White.copy(alpha = 0.06f))
                  .padding(3.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              CleanerTab.entries.forEach { tab ->
                val selected = activeTab == tab
                var tabFocused by remember { mutableStateOf(false) }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color =
                    when {
                      selected -> Color.White.copy(alpha = 0.20f)
                      tabFocused -> Color.White.copy(alpha = 0.12f)
                      else -> Color.Transparent
                    },
                  border =
                    if (tabFocused) BorderStroke(1.5.dp, Color.White)
                    else null,
                  modifier =
                    Modifier.weight(1f)
                      .height(48.dp)
                      .onFocusChanged { tabFocused = it.isFocused }
                      .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { activeTab = tab },
                      )
                      .testTag("cleaner_tab_${tab.name.lowercase(Locale.ROOT)}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = tab.label,
                      color = if (selected) Color.White else colors.textSecondary,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            if (activeTab == CleanerTab.PROCESSES || activeTab == CleanerTab.AUTOSTART) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .clickable(onClick = { showSystemItems = !showSystemItems }),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (activeTab == CleanerTab.PROCESSES) "Системные процессы" else "Системные службы Android",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.labelLarge,
                )
                Switch(
                  checked = showSystemItems,
                  onCheckedChange = null,
                  colors =
                    SwitchDefaults.colors(
                      checkedThumbColor = Color.White,
                      checkedTrackColor = accentColor,
                      uncheckedThumbColor = colors.textSecondary,
                      uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                )
              }
            }

            if (activeTab == CleanerTab.AUTOSTART) {
              Text(
                text =
                  "В самом Android нет отдельной галочки «автозапуск»: приложения с событием загрузки запускаются сами. Заморозка Vitur TV автоматически выгружает выбранные пакеты из ОЗУ при старте ТВ и очистке. Для полного отключения откройте «Сведения» → «Отключить».",
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Count header
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${filteredList.size} из ${rawList.size}",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "OK или долгое удержание — сведения, закрыть, заморозить",
            color = colors.textSecondary,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // List of apps / processes / autostart packages
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 140.dp, max = 260.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 4.dp),
        ) {
          if (filteredList.isEmpty()) {
            item(key = "empty_row") {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text =
                    if (activeTab == CleanerTab.PROCESSES) {
                      "Система скрывает сторонние процессы — откройте вкладку «Приложения» или «Автозагрузка»"
                    } else {
                      "Ничего не найдено"
                    },
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          } else {
            items(
              items = filteredList,
              key = { "${activeTab.name}_${it.packageName}_${it.processName}_${it.pids.firstOrNull() ?: 0}" },
            ) { entry ->
              CleanerAppRow(
                entry = entry,
                showProcessName = activeTab == CleanerTab.PROCESSES,
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = accentColor,
                onAction = { selectedEntry = entry },
              )
            }
          }
        }
      }
    }
  }

  selectedEntry?.let { entry ->
    CleanerAppActionDialog(
      entry = entry,
      isBusy = state.busyPackage == entry.packageName,
      accentColor = accentColor,
      onOpenDetails = {
        onOpenAppDetails(entry.packageName)
        selectedEntry = null
      },
      onKill = {
        onKillApp(entry.packageName)
        selectedEntry = null
      },
      onToggleFreeze = {
        onToggleFreezeApp(entry.packageName)
        selectedEntry = null
      },
      onDismiss = { selectedEntry = null },
    )
  }
}

@Composable
private fun SummaryMetricCard(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  value: String,
  subtitle: String,
  cardColor: Color,
  borderColor: Color,
  modifier: Modifier = Modifier,
  progress: Float? = null,
  progressColor: Color = iconTint,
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
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = iconTint,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = title,
          color = colors.textSecondary,
          fontSize = 11.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (progress != null) {
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
          color = progressColor,
          trackColor = Color.White.copy(alpha = 0.12f),
          strokeCap = StrokeCap.Round,
        )
      }
      Text(
        text = subtitle,
        color = colors.textSecondary,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CleanerAppRow(
  entry: ManagedAppEntry,
  showProcessName: Boolean,
  cardColor: Color,
  borderColor: Color,
  accentColor: Color,
  onAction: () -> Unit,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isFocused) accentColor.copy(alpha = 0.18f) else cardColor,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) Color.White else if (entry.isFrozen) Color(0xFF38BDF8).copy(alpha = 0.45f) else borderColor,
      ),
    modifier =
      Modifier.fillMaxWidth()
        .onFocusChanged { isFocused = it.isFocused }
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onAction,
          onLongClick = onAction,
        )
        .testTag("cleaner_app_${entry.packageName}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppMiniIcon(packageName = entry.packageName, label = entry.label)

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = entry.label,
          color = Color.White,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (showProcessName) entry.processName else entry.packageName,
          color = colors.textSecondary,
          fontSize = 10.5.sp,
          fontFamily = FontFamily.Monospace,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          when {
            entry.isFrozen -> StatusPill(text = "заморожено", bg = Color(0xFF0284C7).copy(alpha = 0.28f), fg = Color(0xFF7DD3FC))
            entry.isForeground -> StatusPill(text = "работает", bg = Color(0xFF16A34A).copy(alpha = 0.28f), fg = Color(0xFF86EFAC))
            entry.isRunning -> StatusPill(text = "в фоне", bg = Color.White.copy(alpha = 0.12f), fg = Color(0xFFE2E8F0))
            else -> StatusPill(text = "установлено", bg = Color(0xFF2563EB).copy(alpha = 0.22f), fg = Color(0xFF93C5FD))
          }
          if (entry.hasBootReceiver) {
            StatusPill(text = "автостарт", bg = Color(0xFFD97706).copy(alpha = 0.24f), fg = Color(0xFFFCD34D))
          }
          if (entry.pids.isNotEmpty()) {
            Text(
              text = "PID ${entry.pids.take(2).joinToString(", ")}",
              color = colors.textSecondary,
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
            )
          }
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = entry.ramMb?.let { "$it МБ" } ?: "—",
          color = if (entry.ramMb != null && entry.ramMb >= 100) Color(0xFFFBBF24) else Color.White,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = if (entry.isSystem) "система" else "ОЗУ",
          color = colors.textSecondary,
          fontSize = 10.sp,
        )
      }
    }
  }
}

@Composable
private fun StatusPill(text: String, bg: Color, fg: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = bg,
  ) {
    Text(
      text = text,
      color = fg,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun AppMiniIcon(packageName: String, label: String) {
  val context = LocalContext.current
  val bitmap by
    produceState<ImageBitmap?>(initialValue = CleanerIconCache.get(packageName), packageName) {
      if (value != null) return@produceState
      value =
        withContext(Dispatchers.IO) {
          runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToSmallBitmap(drawable, 64).asImageBitmap().also {
              CleanerIconCache.put(packageName, it)
            }
          }.getOrNull()
        }
    }

  val icon = bitmap
  if (icon != null) {
    Image(
      bitmap = icon,
      contentDescription = label,
      modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
    )
  } else {
    Box(
      modifier =
        Modifier.size(38.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(Color.White.copy(alpha = 0.10f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label.take(1).uppercase(Locale.getDefault()).ifBlank { "?" },
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

private fun drawableToSmallBitmap(drawable: Drawable, sizePx: Int): Bitmap {
  if (drawable is BitmapDrawable && drawable.bitmap != null) {
    return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
  }
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bmp)
  drawable.setBounds(0, 0, canvas.width, canvas.height)
  drawable.draw(canvas)
  return bmp
}

@Composable
private fun CleanerHeaderButton(
  icon: ImageVector,
  label: String?,
  contentDescription: String,
  enabled: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isPrimary: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val active = isFocused && enabled
  Surface(
    modifier =
      modifier
        .height(48.dp)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(12.dp),
    color =
      when {
        !enabled -> Color.White.copy(alpha = 0.06f)
        active -> accentColor
        isPrimary -> accentColor.copy(alpha = 0.85f)
        else -> Color.White.copy(alpha = 0.10f)
      },
    border =
      BorderStroke(
        width = if (active) 2.dp else 1.dp,
        color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (label != null) 12.dp else 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp),
      )
      if (!label.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label,
          color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun CleanerAppActionDialog(
  entry: ManagedAppEntry,
  isBusy: Boolean,
  accentColor: Color,
  onOpenDetails: () -> Unit,
  onKill: () -> Unit,
  onToggleFreeze: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val isProtected = entry.isSelf || SystemMonitorService.isProtectedPackage(entry.packageName)
  val firstFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(80L)
    runCatching { firstFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.9f).testTag("cleaner_app_action_dialog"),
      shape = RoundedCornerShape(20.dp),
      color = Color(0xF512161F),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AppMiniIcon(packageName = entry.packageName, label = entry.label)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = entry.label,
              color = Color.White,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = entry.packageName,
              color = colors.textSecondary,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        ActionOptionRow(
          icon = Icons.Rounded.Settings,
          title = "Сведения (Настройки)",
          subtitle = "Открыть системное меню: Остановить, Отключить, Кэш",
          tint = accentColor,
          enabled = true,
          onClick = onOpenDetails,
          modifier = Modifier.focusRequester(firstFocus).testTag("cleaner_action_details"),
        )

        ActionOptionRow(
          icon = Icons.Rounded.PowerSettingsNew,
          title = "Закрыть (Убить процесс)",
          subtitle =
            if (isProtected) "Защищённый системный пакет"
            else "Выгрузить фоновые процессы приложения из ОЗУ",
          tint = Color(0xFFF87171),
          enabled = !isProtected && !isBusy,
          onClick = onKill,
          modifier = Modifier.testTag("cleaner_action_kill"),
        )

        ActionOptionRow(
          icon = Icons.Rounded.AcUnit,
          title = if (entry.isFrozen) "Разморозить приложение" else "Заморозить в авточистке",
          subtitle =
            if (isProtected) "Нельзя заморозить защищённый системный пакет"
            else "Автовыгрузка при старте ТВ, запуске Vitur и очистке ОЗУ",
          tint = Color(0xFF38BDF8),
          enabled = !isProtected && !isBusy,
          onClick = onToggleFreeze,
          modifier = Modifier.testTag("cleaner_action_freeze"),
        )

        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          CleanerHeaderButton(
            icon = Icons.Rounded.Close,
            label = "Отмена",
            contentDescription = "Отмена",
            enabled = true,
            accentColor = accentColor,
            onClick = onDismiss,
            modifier = Modifier.testTag("cleaner_action_cancel"),
          )
        }
      }
    }
  }
}

@Composable
private fun ActionOptionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  tint: Color,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      when {
        !enabled -> Color.White.copy(alpha = 0.04f)
        isFocused -> tint.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.08f)
      },
    border =
      BorderStroke(
        width = if (isFocused && enabled) 2.dp else 1.dp,
        color = if (isFocused && enabled) Color.White else Color.White.copy(alpha = 0.12f),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = if (enabled) 0.18f else 0.08f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = if (enabled) tint else colors.textSecondary,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = if (enabled) Color.White else colors.textSecondary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          color = colors.textSecondary,
          fontSize = 10.5.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
