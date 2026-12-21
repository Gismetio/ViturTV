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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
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
  val firstTabFocus = remember { FocusRequester() }
  val listState = rememberLazyListState()

  var activeTab by remember { mutableStateOf(CleanerTab.APPS) }
  var showSystemAutostart by remember { mutableStateOf(false) }
  var selectedEntry by remember { mutableStateOf<ManagedAppEntry?>(null) }

  LaunchedEffect(Unit) {
    delay(100L)
    runCatching { freeRamFocus.requestFocus() }
  }

  // Gentle refresh while open and no action submenu is covering the list
  LaunchedEffect(selectedEntry, state.isCleaningRam, state.isClearingCovers, state.busyPackage) {
    if (selectedEntry != null || state.isCleaningRam || state.isClearingCovers || state.busyPackage != null) {
      return@LaunchedEffect
    }
    while (true) {
      delay(4_000L)
      latestOnRefresh()
    }
  }

  LaunchedEffect(activeTab, showSystemAutostart) {
    runCatching { listState.scrollToItem(0) }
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
    if (tempCelsius != null) String.format(Locale.US, "%.0f°C", tempCelsius) else "Н/Д"

  val visibleAutostart =
    remember(snap.autostartApps, showSystemAutostart) {
      if (showSystemAutostart) snap.autostartApps
      else snap.autostartApps.filter { !it.isSystem || it.isFrozen }
    }

  val displayedList =
    when (activeTab) {
      CleanerTab.APPS -> snap.apps
      CleanerTab.AUTOSTART -> visibleAutostart
    }

  val busy = state.isCleaningRam || state.isClearingCovers || state.busyPackage != null

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 880.dp)
          .fillMaxWidth(0.95f)
          .fillMaxHeight(0.92f)
          .heightIn(max = 660.dp)
          .testTag("system_monitor_dialog"),
      shape = RoundedCornerShape(22.dp),
      color = surfaceColor,
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(
        modifier =
          Modifier.fillMaxHeight()
            .background(
              Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.08f), Color.Transparent)
              )
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // 1. Compact Header Row (48dp)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(accentColor.copy(alpha = 0.28f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = "Чистка ТВ",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Чистка ТВ",
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                buildString {
                  if (snap.frozenCount > 0) append("Заморожено: ${snap.frozenCount}")
                  else append("Управление ОЗУ и автозагрузкой")
                  if (state.lastUpdatedLabel.isNotBlank()) append(" • ${state.lastUpdatedLabel}")
                }
              Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CleanerHeaderButton(
              icon = Icons.Rounded.CleaningServices,
              label = if (state.isCleaningRam) "Очистка…" else "Очистить ОЗУ",
              contentDescription = "Очистить ОЗУ",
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

        // 2. Slim single-line Stats Strip (~40dp total height so apps sit HIGH on screen)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = cardColor,
          border = BorderStroke(1.dp, borderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // RAM meter with progress bar
            Row(
              modifier = Modifier.weight(1.55f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = "ОЗУ",
                tint = Color(0xFF818CF8),
                modifier = Modifier.size(16.dp),
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "ОЗУ: ${SystemMonitorService.formatMbSmart(snap.usedRamMb)} / ${SystemMonitorService.formatMbSmart(snap.totalRamMb)}",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                  )
                  Text(
                    text = "своб. ${SystemMonitorService.formatMbSmart(snap.availRamMb)}",
                    color = ramBarColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                  )
                }
                LinearProgressIndicator(
                  progress = { (snap.usedPercent / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                  color = ramBarColor,
                  trackColor = Color.White.copy(alpha = 0.12f),
                  strokeCap = StrokeCap.Round,
                )
              }
            }

            InlineStatChip(
              icon = Icons.Rounded.Speed,
              tint = Color(0xFF22D3EE),
              text = snap.cpuPercent?.let { "ЦП $it%" } ?: "${snap.cpuCores} ядра",
            )
            InlineStatChip(
              icon = Icons.Rounded.DeviceThermostat,
              tint = tempColor,
              text = tempText,
            )
            InlineStatChip(
              icon = Icons.Rounded.DeleteSweep,
              tint = Color(0xFFFB923C),
              text = "Кэш ${SystemMonitorService.formatBytesAsMb(snap.coverCacheBytes)}",
            )
          }
        }

        // 3. Optional single-line result banner
        if (!state.lastResultMessage.isNullOrBlank()) {
          val bannerColor = if (state.lastResultIsWarning) Color(0xFFFBBF24) else Color(0xFF4ADE80)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = bannerColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth().testTag("monitor_result_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (state.lastResultIsWarning) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = bannerColor,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = state.lastResultMessage,
                color = colors.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // 4. Compact Tabs Row (NO search bar, NO sort dropdown, working System toggle only on Autostart when relevant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            CleanerTab.entries.forEachIndexed { idx, tab ->
              val selected = activeTab == tab
              var tabFocused by remember { mutableStateOf(false) }
              val tabCount =
                when (tab) {
                  CleanerTab.APPS -> snap.apps.size
                  CleanerTab.AUTOSTART -> visibleAutostart.size
                }
              Surface(
                shape = RoundedCornerShape(9.dp),
                color =
                  when {
                    selected -> accentColor.copy(alpha = 0.34f)
                    tabFocused -> Color.White.copy(alpha = 0.14f)
                    else -> Color.Transparent
                  },
                border =
                  when {
                    tabFocused -> BorderStroke(2.dp, Color.White)
                    selected -> BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                    else -> null
                  },
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .then(if (idx == 0) Modifier.focusRequester(firstTabFocus) else Modifier)
                    .onFocusChanged { tabFocused = it.isFocused }
                    .onPreviewKeyEvent { keyEvent ->
                      val k = keyEvent.key
                      val isSelect =
                        k == Key.DirectionCenter ||
                          k == Key.Enter ||
                          k == Key.NumPadEnter ||
                          keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                      if (isSelect) {
                        if (keyEvent.type == KeyEventType.KeyDown &&
                          keyEvent.nativeKeyEvent.repeatCount == 0
                        ) {
                          activeTab = tab
                        }
                        true
                      } else {
                        false
                      }
                    }
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                      onClick = { activeTab = tab },
                    )
                    .testTag("cleaner_tab_${tab.name.lowercase(Locale.ROOT)}"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                  Text(
                    text = tab.label,
                    color = if (selected || tabFocused) Color.White else colors.textSecondary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "$tabCount",
                    color = if (selected) Color.White.copy(alpha = 0.85f) else colors.textSecondary.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                  )
                }
              }
            }
          }

          if (activeTab == CleanerTab.AUTOSTART && snap.systemAutostartCount > 0) {
            var sysFocused by remember { mutableStateOf(false) }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                when {
                  showSystemAutostart && sysFocused -> accentColor.copy(alpha = 0.42f)
                  showSystemAutostart -> accentColor.copy(alpha = 0.24f)
                  sysFocused -> Color.White.copy(alpha = 0.16f)
                  else -> Color.White.copy(alpha = 0.06f)
                },
              border =
                BorderStroke(
                  width = if (sysFocused) 2.dp else 1.dp,
                  color =
                    when {
                      sysFocused -> Color.White
                      showSystemAutostart -> accentColor.copy(alpha = 0.65f)
                      else -> borderColor
                    },
                ),
              modifier =
                Modifier.height(48.dp)
                  .onFocusChanged { sysFocused = it.isFocused }
                  .onPreviewKeyEvent { keyEvent ->
                    val k = keyEvent.key
                    val isSelect =
                      k == Key.DirectionCenter ||
                        k == Key.Enter ||
                        k == Key.NumPadEnter ||
                        keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                    if (isSelect) {
                      if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.nativeKeyEvent.repeatCount == 0
                      ) {
                        showSystemAutostart = !showSystemAutostart
                      }
                      true
                    } else {
                      false
                    }
                  }
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { showSystemAutostart = !showSystemAutostart },
                  )
                  .testTag("cleaner_system_autostart_toggle"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text =
                    if (showSystemAutostart) "Системные: Вкл (+${snap.systemAutostartCount})"
                    else "Системные: Выкл (+${snap.systemAutostartCount})",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }
          }
        }

        // 5. High-placement full-height apps / autostart list (6–8 rows visible on TV!)
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxWidth().weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
        ) {
          if (displayedList.isEmpty()) {
            item(key = "empty_row") {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text =
                    if (activeTab == CleanerTab.AUTOSTART) {
                      "Сторонних приложений в автозагрузке не найдено"
                    } else {
                      "Список приложений пуст"
                    },
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          } else {
            items(
              items = displayedList,
              key = { "${activeTab.name}_${it.packageName}" },
            ) { entry ->
              CleanerAppRow(
                entry = entry,
                cardColor = cardColor,
                borderColor = borderColor,
                accentColor = accentColor,
                onAction = { selectedEntry = entry },
              )
            }
          }
        }

        // Subtle single-line footer hint
        Text(
          text =
            when {
              activeTab == CleanerTab.AUTOSTART ->
                "OK на приложении — сведения (отключить), закрыть или заморозить для выгрузки при старте ТВ"
              snap.osRestrictsAppRam ->
                "Android без root скрывает ОЗУ сторонних программ (доступно только системе) • OK — закрыть / заморозить"
              else ->
                "OK на приложении — сведения, закрыть или заморозить • показаны реальные данные ОЗУ процессов"
            },
          color = colors.textSecondary,
          fontSize = 10.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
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
private fun InlineStatChip(
  icon: ImageVector,
  tint: Color,
  text: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = text,
      tint = tint,
      modifier = Modifier.size(15.dp),
    )
    Text(
      text = text,
      color = Color.White,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CleanerAppRow(
  entry: ManagedAppEntry,
  cardColor: Color,
  borderColor: Color,
  accentColor: Color,
  onAction: () -> Unit,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }

  Surface(
    shape = RoundedCornerShape(13.dp),
    color =
      when {
        isFocused -> accentColor.copy(alpha = 0.22f)
        entry.isFrozen -> Color(0xFF0284C7).copy(alpha = 0.11f)
        else -> cardColor
      },
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            entry.isFrozen -> Color(0xFF38BDF8).copy(alpha = 0.45f)
            else -> borderColor
          },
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
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AppMiniIcon(packageName = entry.packageName, label = entry.label)

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = entry.label,
          color = Color.White,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          when {
            entry.isFrozen -> StatusPill(text = "заморожено", bg = Color(0xFF0284C7).copy(alpha = 0.30f), fg = Color(0xFF7DD3FC))
            entry.isForeground -> StatusPill(text = "работает", bg = Color(0xFF16A34A).copy(alpha = 0.30f), fg = Color(0xFF86EFAC))
            entry.isRunning -> StatusPill(text = "в фоне", bg = Color.White.copy(alpha = 0.14f), fg = Color(0xFFE2E8F0))
            entry.isSystem -> StatusPill(text = "система", bg = Color.White.copy(alpha = 0.10f), fg = Color(0xFFCBD5E1))
            else -> StatusPill(text = "установлено", bg = Color(0xFF2563EB).copy(alpha = 0.24f), fg = Color(0xFF93C5FD))
          }
          if (entry.hasBootReceiver) {
            StatusPill(text = "автостарт", bg = Color(0xFFD97706).copy(alpha = 0.26f), fg = Color(0xFFFCD34D))
          }
          Text(
            text = entry.packageName,
            color = colors.textSecondary,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        when {
          entry.ramMb != null -> {
            Text(
              text = "${entry.ramMb} МБ",
              color = if (entry.ramMb >= 100) Color(0xFFFBBF24) else Color.White,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "ОЗУ",
              color = colors.textSecondary,
              fontSize = 9.5.sp,
            )
          }
          entry.isFrozen -> {
            Text(
              text = "Заморожено",
              color = Color(0xFF7DD3FC),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "автовыгрузка",
              color = colors.textSecondary,
              fontSize = 9.5.sp,
            )
          }
          entry.isRunning -> {
            Text(
              text = "Активно",
              color = Color(0xFF86EFAC),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "в памяти",
              color = colors.textSecondary,
              fontSize = 9.5.sp,
            )
          }
          else -> {
            Text(
              text = "Скрыто ОС",
              color = colors.textSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "OK — меню",
              color = colors.textSecondary.copy(alpha = 0.7f),
              fontSize = 9.5.sp,
            )
          }
        }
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
      modifier = Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)),
    )
  } else {
    Box(
      modifier =
        Modifier.size(34.dp)
          .clip(RoundedCornerShape(9.dp))
          .background(Color.White.copy(alpha = 0.10f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label.take(1).uppercase(Locale.getDefault()).ifBlank { "?" },
        color = Color.White,
        style = MaterialTheme.typography.titleSmall,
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
  val latestEnabled by rememberUpdatedState(enabled)
  val latestOnClick by rememberUpdatedState(onClick)
  val active = isFocused && enabled
  Surface(
    modifier =
      modifier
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
          title = "Сведения (Остановить / Отключить)",
          subtitle = "Системный экран для полной остановки, отключения или очистки кэша",
          tint = accentColor,
          enabled = true,
          onClick = onOpenDetails,
          modifier = Modifier.focusRequester(firstFocus).testTag("cleaner_action_details"),
        )

        ActionOptionRow(
          icon = Icons.Rounded.PowerSettingsNew,
          title = "Закрыть (выгрузить из ОЗУ)",
          subtitle =
            if (isProtected) "Защищённый системный пакет"
            else "Двойная команда выгрузки фоновых процессов приложения",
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
  val latestEnabled by rememberUpdatedState(enabled)
  val latestOnClick by rememberUpdatedState(onClick)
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
