package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CoffeeMaker
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.data.YandexSmartHomeState
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun HomeYandexSmartHomePanel(
  state: YandexSmartHomeState,
  isSplitMode: Boolean,
  isCompact: Boolean,
  enterTick: Int,
  restoreTick: Int,
  onOpenDialog: () -> Unit,
  onRefresh: () -> Unit,
  onSelectRoom: (String?) -> Unit,
  onToggleDevice: (YandexSmartDevice) -> Unit,
  onChangeBrightness: (YandexSmartDevice, Int) -> Unit,
  onRunScenario: (YandexScenario) -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  onNavigateLeft: (() -> Unit)? = null,
  onHomeBack: () -> Unit = onNavigateDown,
  onPanelFocusChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val surfaceColor =
    when {
      isMacOs -> Color(0xC8111520)
      isPsStyle -> Color(0xB8081430)
      else -> colors.surfaceGlass
    }
  val cardColor =
    when {
      isMacOs -> Color(0x781A2236)
      isPsStyle -> Color(0x6610244E)
      else -> colors.surfaceElevated.copy(alpha = 0.65f)
    }
  val borderColor =
    when {
      isMacOs || isPsStyle -> Color.White.copy(alpha = 0.16f)
      else -> colors.borderSubtle
    }
  val accentColor =
    when {
      isMacOs -> Color(0xFF8B5CF6)
      isPsStyle -> Color(0xFF60A5FA)
      else -> colors.glowAccent
    }

  val primaryFocusRequester = remember { FocusRequester() }
  var panelHasFocus by remember { mutableStateOf(false) }
  var lastEnterTick by remember { mutableIntStateOf(enterTick) }
  var lastRestoreTick by remember { mutableIntStateOf(restoreTick) }

  BackHandler(enabled = panelHasFocus, onBack = onHomeBack)

  LaunchedEffect(enterTick) {
    if (enterTick > lastEnterTick) {
      lastEnterTick = enterTick
      runCatching { primaryFocusRequester.requestFocus() }
    }
  }

  LaunchedEffect(restoreTick) {
    if (restoreTick > lastRestoreTick) {
      lastRestoreTick = restoreTick
      runCatching { primaryFocusRequester.requestFocus() }
      delay(60L)
      if (!panelHasFocus) {
        runCatching { primaryFocusRequester.requestFocus() }
      }
    }
  }

  val filteredDevices =
    remember(state.devices, state.selectedRoomId) {
      if (state.selectedRoomId == null) state.devices
      else state.devices.filter { it.roomId == state.selectedRoomId }
    }
  val columnCount = if (isSplitMode || isCompact) 2 else 3
  val deviceRows =
    remember(filteredDevices, columnCount) { filteredDevices.chunked(columnCount) }

  val hasScenarios = state.hasToken && state.scenarios.isNotEmpty()
  val hasRoomFilters = state.hasToken && state.rooms.size > 1

  Surface(
    modifier =
      modifier
        .fillMaxHeight()
        .focusGroup()
        .onFocusChanged {
          panelHasFocus = it.hasFocus
          onPanelFocusChanged(it.hasFocus)
        }
        .testTag("home_yandex_panel"),
    shape = RoundedCornerShape(16.dp),
    color = surfaceColor,
    border =
      BorderStroke(
        width = if (panelHasFocus) 2.dp else 1.dp,
        color = if (panelHasFocus) colors.borderFocus else borderColor,
      ),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = if (isSplitMode) 12.dp else 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Header bar with Refresh and Open/Settings buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = "Умный дом Яндекс",
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Умный дом",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
              when {
                !state.hasToken -> "Нужно подключить аккаунт"
                state.isLoading && state.devices.isEmpty() -> "Загрузка устройств…"
                state.statusIsError && !state.statusMessage.isNullOrBlank() -> "Ошибка обновления"
                state.lastUpdatedLabel.isNotBlank() ->
                  "Устройств: ${state.devices.size} • ${state.lastUpdatedLabel}"
                else -> "Устройств: ${state.devices.size}"
              }
            Text(
              text = subtitle,
              color =
                if (state.statusIsError && state.hasToken) Color(0xFFF87171)
                else colors.textSecondary,
              fontSize = 10.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (state.hasToken) {
            HomeYandexActionPill(
              icon = Icons.Rounded.Refresh,
              label = if (isSplitMode) null else "Обновить",
              contentDescription = "Обновить устройства",
              enabled = !state.isLoading,
              accentColor = accentColor,
              onClick = onRefresh,
              modifier =
                Modifier.focusRequester(primaryFocusRequester)
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                      Key.DirectionUp -> {
                        onNavigateUp()
                        true
                      }
                      Key.DirectionLeft -> {
                        if (onNavigateLeft != null) {
                          onNavigateLeft()
                          true
                        } else {
                          false
                        }
                      }
                      Key.DirectionDown -> {
                        if (!hasScenarios && !hasRoomFilters && deviceRows.isEmpty()) {
                          onNavigateDown()
                          true
                        } else {
                          false
                        }
                      }
                      else -> false
                    }
                  }
                  .testTag("home_yandex_refresh_button"),
            )
          }
          HomeYandexActionPill(
            icon = if (state.hasToken) Icons.Rounded.OpenInFull else Icons.Rounded.Key,
            label = if (!state.hasToken) "Подключить" else if (isSplitMode) null else "Открыть",
            contentDescription = if (state.hasToken) "Открыть панель Яндекса" else "Подключить Яндекс",
            enabled = true,
            accentColor = accentColor,
            isPrimary = !state.hasToken,
            onClick = onOpenDialog,
            modifier =
              (if (!state.hasToken) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                .onPreviewKeyEvent { keyEvent ->
                  if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                  when (keyEvent.key) {
                    Key.DirectionUp -> {
                      onNavigateUp()
                      true
                    }
                    Key.DirectionLeft -> {
                      if (!state.hasToken && onNavigateLeft != null) {
                        onNavigateLeft()
                        true
                      } else {
                        false
                      }
                    }
                    Key.DirectionDown -> {
                      if (!state.hasToken || (!hasScenarios && !hasRoomFilters && deviceRows.isEmpty())) {
                        onNavigateDown()
                        true
                      } else {
                        false
                      }
                    }
                    else -> false
                  }
                }
                .testTag("home_yandex_open_dialog_button"),
          )
        }
      }

      when {
        !state.hasToken -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(30.dp),
              )
              Text(
                text = "Войдите в Яндекс Умный дом",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Нажмите «Подключить», чтобы вывести устройства и сценарии прямо сюда",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }
        state.isLoading && state.devices.isEmpty() -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              color = accentColor,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        state.devices.isEmpty() && state.statusIsError -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFF87171),
                modifier = Modifier.size(28.dp),
              )
              Text(
                text = state.statusMessage ?: "Не удалось загрузить устройства",
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        else -> {
          if (hasScenarios) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              contentPadding = PaddingValues(vertical = 1.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              itemsIndexed(state.scenarios, key = { _, s -> s.id }) { idx, scenario ->
                val running = state.runningScenarioId == scenario.id
                HomeYandexScenarioChip(
                  label = if (running) "Запуск…" else scenario.name,
                  enabled = state.runningScenarioId == null,
                  accentColor = accentColor,
                  onClick = { onRunScenario(scenario) },
                  modifier =
                    Modifier.onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                          Key.DirectionLeft -> {
                            if (idx == 0 && onNavigateLeft != null) {
                              onNavigateLeft()
                              true
                            } else {
                              false
                            }
                          }
                          Key.DirectionDown -> {
                            if (!hasRoomFilters && deviceRows.isEmpty()) {
                              onNavigateDown()
                              true
                            } else {
                              false
                            }
                          }
                          else -> false
                        }
                      }
                      .testTag("home_yandex_scenario_${scenario.id}"),
                )
              }
            }
          }

          if (hasRoomFilters) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              contentPadding = PaddingValues(vertical = 1.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              item(key = "room_all") {
                HomeYandexRoomChip(
                  label = "Все (${state.devices.size})",
                  selected = state.selectedRoomId == null,
                  accentColor = accentColor,
                  onClick = { onSelectRoom(null) },
                  modifier =
                    Modifier.onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown &&
                          keyEvent.key == Key.DirectionLeft &&
                          onNavigateLeft != null
                        ) {
                          onNavigateLeft()
                          true
                        } else {
                          false
                        }
                      }
                      .testTag("home_yandex_room_all"),
                )
              }
              itemsIndexed(state.rooms, key = { _, r -> r.id }) { _, room ->
                HomeYandexRoomChip(
                  label = room.name,
                  selected = state.selectedRoomId == room.id,
                  accentColor = accentColor,
                  onClick = { onSelectRoom(room.id) },
                  modifier = Modifier.testTag("home_yandex_room_${room.id}"),
                )
              }
            }
          }

          if (deviceRows.isEmpty()) {
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "В выбранной комнате нет устройств",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          } else {
            Column(
              modifier =
                Modifier.weight(1f)
                  .fillMaxWidth()
                  .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              deviceRows.forEachIndexed { rowIdx, rowItems ->
                val isLastRow = rowIdx == deviceRows.lastIndex
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowItems.forEachIndexed { colIdx, device ->
                    HomeYandexDeviceCard(
                      device = device,
                      isBusy = state.busyDeviceIds.contains(device.id),
                      isSplitMode = isSplitMode,
                      accentColor = accentColor,
                      cardColor = cardColor,
                      borderColor = borderColor,
                      onToggle = { onToggleDevice(device) },
                      onChangeBrightness = { next -> onChangeBrightness(device, next) },
                      modifier =
                        Modifier.weight(1f)
                          .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (keyEvent.key) {
                              Key.DirectionLeft -> {
                                if (colIdx == 0 && onNavigateLeft != null) {
                                  onNavigateLeft()
                                  true
                                } else {
                                  false
                                }
                              }
                              Key.DirectionDown -> {
                                if (isLastRow) {
                                  onNavigateDown()
                                  true
                                } else {
                                  false
                                }
                              }
                              else -> false
                            }
                          }
                          .testTag("home_yandex_device_${device.id}"),
                    )
                  }
                  repeat(columnCount - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeYandexActionPill(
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
  val scaleState =
    animateFloatAsState(
      targetValue = if (active) 1.04f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "hy_pill_scale",
    )
  val bg =
    when {
      !enabled -> Color.White.copy(alpha = 0.06f)
      active -> accentColor
      isPrimary -> accentColor.copy(alpha = 0.85f)
      else -> Color.White.copy(alpha = 0.10f)
    }

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (enabled && isSelect && keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
            onClick()
            true
          } else {
            false
          }
        }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(12.dp),
    color = bg,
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
        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
        modifier = Modifier.size(18.dp),
      )
      if (!label.isNullOrBlank()) {
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = label,
          color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun HomeYandexScenarioChip(
  label: String,
  enabled: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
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
        else -> accentColor.copy(alpha = 0.30f)
      },
    border =
      BorderStroke(
        width = if (active) 2.dp else 1.dp,
        color = if (active) Color.White else accentColor.copy(alpha = 0.55f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HomeYandexRoomChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  Surface(
    modifier =
      modifier
        .height(48.dp)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(12.dp),
    color =
      when {
        selected -> accentColor.copy(alpha = 0.78f)
        isFocused -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.08f)
      },
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
      ),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 12.dp),
    ) {
      Text(
        text = label,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HomeYandexDeviceCard(
  device: YandexSmartDevice,
  isBusy: Boolean,
  isSplitMode: Boolean,
  accentColor: Color,
  cardColor: Color,
  borderColor: Color,
  onToggle: () -> Unit,
  onChangeBrightness: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.02f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "hy_dev_scale",
    )
  val stateColor = if (device.isOn) Color(0xFF4ADE80) else colors.textSecondary
  val icon = remember(device.type) { iconForYandexDeviceType(device.type) }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (device.isOn) accentColor.copy(alpha = 0.18f) else cardColor,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            device.isOn -> stateColor.copy(alpha = 0.50f)
            else -> borderColor
          },
      ),
    modifier =
      modifier
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          enabled = device.supportsOnOff && !isBusy,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onToggle,
        ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = if (isSplitMode) 10.dp else 12.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(
                if (device.isOn) stateColor.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.08f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              color = accentColor,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
          } else {
            Icon(
              imageVector = icon,
              contentDescription = device.name,
              tint = if (device.isOn) stateColor else colors.textSecondary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = device.name,
            color = colors.textPrimary,
            fontSize = if (isSplitMode) 12.sp else 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = device.roomName,
            color = colors.textSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (device.supportsOnOff) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color =
              if (device.isOn) Color(0xFF4ADE80).copy(alpha = 0.22f)
              else Color.White.copy(alpha = 0.08f),
          ) {
            Text(
              text = if (device.isOn) "ВКЛ" else "ВЫКЛ",
              color = if (device.isOn) Color(0xFF4ADE80) else colors.textSecondary,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            )
          }
        }
      }

      if (device.supportsBrightness && device.brightnessPercent != null && !isSplitMode) {
        val current = device.brightnessPercent
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Яркость: $current%",
            color = colors.textSecondary,
            fontSize = 10.5.sp,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable(
                    enabled = !isBusy && current > device.brightnessMin,
                    onClick = { onChangeBrightness((current - 15).coerceAtLeast(device.brightnessMin)) },
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Уменьшить яркость",
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable(
                    enabled = !isBusy && current < device.brightnessMax,
                    onClick = { onChangeBrightness((current + 15).coerceAtMost(device.brightnessMax)) },
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Увеличить яркость",
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}

internal fun iconForYandexDeviceType(type: String): ImageVector =
  when {
    type.contains("light") -> Icons.Rounded.Lightbulb
    type.contains("kettle") -> Icons.Rounded.CoffeeMaker
    type.contains("vacuum") -> Icons.Rounded.CleaningServices
    type.contains("smart_speaker") || type.contains("station") -> Icons.Rounded.Speaker
    type.contains("socket") || type.contains("switch") -> Icons.Rounded.Power
    type.contains("media_device") || type.contains("tv") -> Icons.Rounded.Tv
    type.contains("thermostat") || type.contains("ac") -> Icons.Rounded.AcUnit
    type.contains("humidifier") || type.contains("purifier") -> Icons.Rounded.WaterDrop
    else -> Icons.Rounded.DevicesOther
  }
