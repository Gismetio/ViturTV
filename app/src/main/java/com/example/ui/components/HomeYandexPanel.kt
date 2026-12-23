package com.example.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CoffeeMaker
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
internal fun HeroPageIndicatorDots(
  activePage: Int,
  pageCount: Int = 2,
  containerShape: Shape = RoundedCornerShape(999.dp),
  containerColor: Color = Color.White.copy(alpha = 0.08f),
  containerBorderColor: Color = Color.White.copy(alpha = 0.14f),
  modifier: Modifier = Modifier,
) {
  val compactDots = pageCount > 6
  Row(
    modifier =
      modifier
        .clip(containerShape)
        .background(containerColor)
        .border(1.dp, containerBorderColor, containerShape)
        .padding(horizontal = if (compactDots) 8.dp else 10.dp, vertical = 6.dp)
        .testTag("hero_page_indicator"),
    horizontalArrangement = Arrangement.spacedBy(if (compactDots) 5.dp else 7.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val baseDotSize = if (compactDots) 8.dp else 10.dp
    val inactiveScale = if (compactDots) 0.75f else 0.8f
    repeat(pageCount) { index ->
      val isActive = index == activePage
      val dotColor by
        animateColorAsState(
          targetValue =
            if (isActive) Color(0xFF22C55E) else Color(0xFF9CA3AF).copy(alpha = 0.45f),
          animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
          label = "hero_dot_color_$index",
        )
      val dotScaleState =
        animateFloatAsState(
          targetValue = if (isActive) 1f else inactiveScale,
          animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
          label = "hero_dot_scale_$index",
        )
      Box(
        modifier =
          Modifier.size(baseDotSize)
            .graphicsLayer {
              val s = dotScaleState.value
              scaleX = s
              scaleY = s
            }
            .clip(CircleShape)
            .background(dotColor)
            .then(
              if (isActive) {
                Modifier.border(1.dp, Color(0xFF86EFAC).copy(alpha = 0.78f), CircleShape)
              } else {
                Modifier
              }
            )
            .testTag("hero_page_dot_$index"),
      )
    }
  }
}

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
  showPageIndicator: Boolean = false,
  activePageIndex: Int = 0,
  suppressOuterBorder: Boolean = false,
  lockNavigationInside: Boolean = false,
  isVisible: Boolean = true,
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
      isMacOs -> Color(0x881A2236)
      isPsStyle -> Color(0x7010244E)
      else -> colors.surfaceElevated.copy(alpha = 0.72f)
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

  val visibleDevices =
    remember(state.devices) {
      state.devices.filterNot { it.isPassiveYandexStation() }
    }

  val refreshBtnFocusRequester = remember { FocusRequester() }
  val openBtnFocusRequester = remember { FocusRequester() }
  val deviceFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
  var focusedDeviceId by remember { mutableStateOf<String?>(null) }
  var panelHasFocus by remember { mutableStateOf(false) }
  var lastEnterTick by remember { mutableIntStateOf(enterTick) }
  var lastRestoreTick by remember { mutableIntStateOf(restoreTick) }
  val latestPanelHasFocus by rememberUpdatedState(panelHasFocus)

  BackHandler(enabled = isVisible && panelHasFocus, onBack = onHomeBack)

  val requestRememberedFocus: () -> Unit = {
    val targetId = focusedDeviceId?.takeIf { id -> visibleDevices.any { it.id == id } }
    val req =
      targetId?.let { deviceFocusRequesters[it] }
        ?: visibleDevices.firstOrNull()?.let { deviceFocusRequesters[it.id] }
        ?: if (state.hasToken) refreshBtnFocusRequester else openBtnFocusRequester
    runCatching { req.requestFocus() }
  }

  LaunchedEffect(enterTick) {
    if (enterTick > lastEnterTick) {
      lastEnterTick = enterTick
      repeat(4) { attempt ->
        withFrameNanos {}
        if (attempt == 0) withFrameNanos {}
        requestRememberedFocus()
        if (latestPanelHasFocus) return@LaunchedEffect
        delay(45L)
      }
    }
  }

  LaunchedEffect(restoreTick) {
    if (restoreTick > lastRestoreTick) {
      lastRestoreTick = restoreTick
      repeat(4) { attempt ->
        withFrameNanos {}
        requestRememberedFocus()
        if (latestPanelHasFocus) return@LaunchedEffect
        delay(50L)
      }
    }
  }

  LaunchedEffect(visibleDevices) {
    val id = focusedDeviceId
    if (panelHasFocus && id != null && visibleDevices.any { it.id == id }) {
      delay(30L)
      deviceFocusRequesters[id]?.let { runCatching { it.requestFocus() } }
    }
  }

  val deviceCount = visibleDevices.size
  val useVerticalTiles = !isSplitMode && deviceCount <= 4
  val columnCount =
    when {
      isSplitMode && deviceCount == 1 -> 1
      isSplitMode && deviceCount in 5..6 -> 3
      isSplitMode -> 2
      deviceCount <= 2 -> deviceCount.coerceAtLeast(1)
      deviceCount <= 4 -> deviceCount
      deviceCount <= 8 -> 4
      else -> 3
    }
  val rows = remember(visibleDevices, columnCount) { visibleDevices.chunked(columnCount) }
  val activeCount = remember(visibleDevices) { visibleDevices.count { it.isOn } }

  Surface(
    modifier =
      modifier
        .fillMaxHeight()
        .focusGroup()
        .onFocusChanged {
          panelHasFocus = it.hasFocus
          onPanelFocusChanged(it.hasFocus)
        }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isBackKey =
            k == Key.Back ||
              k == Key.Escape ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BACK
          if (isBackKey) {
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              onHomeBack()
            }
            true
          } else {
            false
          }
        }
        .testTag("home_yandex_panel"),
    shape = RoundedCornerShape(16.dp),
    color = if (suppressOuterBorder) Color.Transparent else surfaceColor,
    border =
      if (suppressOuterBorder) null
      else
        BorderStroke(
          width = if (panelHasFocus) 2.dp else 1.dp,
          color = if (panelHasFocus) colors.borderFocus else borderColor,
        ),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(
              start = if (isSplitMode) 10.dp else 14.dp,
              end = if (isSplitMode) 10.dp else 14.dp,
              top = 4.dp,
              bottom = if (isSplitMode) 10.dp else 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (isSplitMode) 4.dp else 8.dp),
      ) {
      // Compact single-line header: icon + title + status chip on left, Refresh & Expand on right
      Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f).padding(start = 2.dp),
        ) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accentColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = "Умный дом Яндекс",
              tint = accentColor,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = "Умный дом",
            color = colors.textPrimary,
            fontSize = if (isSplitMode) 14.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (state.hasToken) {
            val statusText =
              when {
                state.isLoading && visibleDevices.isEmpty() -> "Загрузка…"
                state.isLoading && visibleDevices.isNotEmpty() -> "Обновление…"
                state.statusIsError && !state.statusMessage.isNullOrBlank() ->
                  if (visibleDevices.isNotEmpty()) "Нет связи" else "Ошибка"
                activeCount > 0 -> "Вкл: $activeCount/${visibleDevices.size}"
                else -> "${visibleDevices.size} устр."
              }
            val statusTint =
              when {
                state.statusIsError -> Color(0xFFF87171)
                activeCount > 0 -> Color(0xFF4ADE80)
                else -> colors.textSecondary
              }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = statusTint.copy(alpha = 0.14f),
              border = BorderStroke(1.dp, statusTint.copy(alpha = 0.30f)),
            ) {
              Text(
                text = statusText,
                color = statusTint,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (showPageIndicator) {
            HeroPageIndicatorDots(
              activePage = activePageIndex,
              pageCount = 2,
            )
          } else {
            if (state.hasToken) {
              HomeYandexHeaderIconButton(
                icon = Icons.Rounded.Refresh,
                label = if (isSplitMode) null else "Обновить",
                contentDescription = "Обновить устройства",
                enabled = !state.isLoading,
                accentColor = accentColor,
                isLoading = state.isLoading,
                onClick = onRefresh,
                modifier =
                  Modifier.focusRequester(refreshBtnFocusRequester)
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                      when (keyEvent.key) {
                        Key.DirectionUp -> {
                          onNavigateUp()
                          true
                        }
                        Key.DirectionLeft -> {
                          onNavigateLeft?.invoke()
                          true
                        }
                        Key.DirectionRight -> {
                          runCatching { openBtnFocusRequester.requestFocus() }
                          true
                        }
                        Key.DirectionDown -> {
                          val firstRow = rows.firstOrNull()
                          val targetId = firstRow?.firstOrNull()?.id
                          if (targetId != null) {
                            deviceFocusRequesters[targetId]?.let { runCatching { it.requestFocus() } }
                          } else {
                            onNavigateDown()
                          }
                          true
                        }
                        else -> false
                      }
                    }
                    .testTag("home_yandex_refresh_button"),
              )
            }
            HomeYandexHeaderIconButton(
              icon = if (state.hasToken) Icons.Rounded.OpenInFull else Icons.Rounded.Key,
              label = if (!state.hasToken) "Подключить" else if (isSplitMode) null else "Открыть",
              contentDescription = if (state.hasToken) "Открыть панель Яндекса" else "Подключить Яндекс",
              enabled = true,
              accentColor = accentColor,
              isPrimary = !state.hasToken,
              onClick = onOpenDialog,
              modifier =
                Modifier.focusRequester(openBtnFocusRequester)
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                      Key.DirectionUp -> {
                        onNavigateUp()
                        true
                      }
                      Key.DirectionLeft -> {
                        if (state.hasToken) {
                          runCatching { refreshBtnFocusRequester.requestFocus() }
                        } else {
                          onNavigateLeft?.invoke()
                        }
                        true
                      }
                      Key.DirectionRight -> true
                      Key.DirectionDown -> {
                        val firstRow = rows.firstOrNull()
                        if (state.hasToken && !firstRow.isNullOrEmpty()) {
                          val targetDev = firstRow.getOrElse(1) { firstRow.first() }
                          deviceFocusRequesters[targetDev.id]?.let { runCatching { it.requestFocus() } }
                        } else {
                          onNavigateDown()
                        }
                        true
                      }
                      else -> false
                    }
                  }
                  .testTag("home_yandex_open_dialog_button"),
            )
          }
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
              modifier = Modifier.padding(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(28.dp),
              )
              Text(
                text = "Подключите Яндекс Умный дом",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
              )
              if (showPageIndicator) {
                HomeYandexHeaderIconButton(
                  icon = Icons.Rounded.Key,
                  label = "Подключить",
                  contentDescription = "Подключить Яндекс",
                  enabled = true,
                  accentColor = accentColor,
                  isPrimary = true,
                  onClick = onOpenDialog,
                  modifier =
                    Modifier.focusRequester(openBtnFocusRequester)
                      .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                          Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                            lockNavigationInside
                          }
                          else -> false
                        }
                      }
                      .testTag("home_yandex_open_dialog_button"),
                )
              } else {
                Text(
                  text = "Нажмите «Подключить», чтобы управлять устройствами здесь",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.labelSmall,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
        state.isLoading && visibleDevices.isEmpty() -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              color = accentColor,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(28.dp),
            )
          }
        }
        visibleDevices.isEmpty() && state.statusIsError -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFF87171),
                modifier = Modifier.size(26.dp),
              )
              Text(
                text = state.statusMessage ?: "Не удалось загрузить устройства",
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (showPageIndicator) {
                HomeYandexHeaderIconButton(
                  icon = Icons.Rounded.Refresh,
                  label = "Обновить",
                  contentDescription = "Обновить устройства",
                  enabled = !state.isLoading,
                  accentColor = accentColor,
                  isLoading = state.isLoading,
                  onClick = onRefresh,
                  modifier =
                    Modifier.focusRequester(refreshBtnFocusRequester)
                      .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                          Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                            lockNavigationInside
                          }
                          else -> false
                        }
                      }
                      .testTag("home_yandex_refresh_button"),
                )
              }
            }
          }
        }
        visibleDevices.isEmpty() -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Нет подключённых устройств",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
              )
              if (showPageIndicator) {
                HomeYandexHeaderIconButton(
                  icon = Icons.Rounded.Refresh,
                  label = "Обновить",
                  contentDescription = "Обновить устройства",
                  enabled = !state.isLoading,
                  accentColor = accentColor,
                  isLoading = state.isLoading,
                  onClick = onRefresh,
                  modifier =
                    Modifier.focusRequester(refreshBtnFocusRequester)
                      .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (keyEvent.key) {
                          Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                            lockNavigationInside
                          }
                          else -> false
                        }
                      }
                      .testTag("home_yandex_refresh_button"),
                )
              }
            }
          }
        }
        else -> {
          val shouldFillHeight = rows.size <= 2
          val gap = if (isSplitMode) 8.dp else 10.dp

          Column(
            modifier =
              Modifier.weight(1f)
                .fillMaxWidth()
                .then(
                  if (shouldFillHeight) Modifier
                  else Modifier.verticalScroll(rememberScrollState())
                ),
            verticalArrangement = Arrangement.spacedBy(gap),
          ) {
            rows.forEachIndexed { rowIdx, rowItems ->
              val isLastRow = rowIdx == rows.lastIndex
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .then(
                      if (shouldFillHeight) Modifier.weight(1f)
                      else Modifier.height(if (isSplitMode) 74.dp else 88.dp)
                    ),
                horizontalArrangement = Arrangement.spacedBy(gap),
              ) {
                rowItems.forEachIndexed { colIdx, device ->
                  val devReq = remember(device.id) { deviceFocusRequesters.getOrPut(device.id) { FocusRequester() } }
                  HomeYandexDeviceTile(
                    device = device,
                    isBusy = state.busyDeviceIds.contains(device.id),
                    isVerticalTile = useVerticalTiles,
                    isDense = isSplitMode && columnCount >= 3,
                    accentColor = accentColor,
                    cardColor = cardColor,
                    borderColor = borderColor,
                    onActivate = {
                      if (device.supportsOnOff) onToggleDevice(device) else onOpenDialog()
                    },
                    modifier =
                      Modifier.weight(1f)
                        .fillMaxHeight()
                        .focusRequester(devReq)
                        .onFocusChanged { if (it.isFocused) focusedDeviceId = device.id }
                        .onPreviewKeyEvent { keyEvent ->
                          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                          when (keyEvent.key) {
                            Key.DirectionUp -> {
                              if (rowIdx > 0) {
                                val prevRow = rows[rowIdx - 1]
                                val target = prevRow[colIdx.coerceAtMost(prevRow.lastIndex)]
                                deviceFocusRequesters[target.id]?.let { runCatching { it.requestFocus() } }
                              } else if (!showPageIndicator && !lockNavigationInside) {
                                val targetHeader =
                                  if (state.hasToken && colIdx == 0 && rowItems.size > 1) {
                                    refreshBtnFocusRequester
                                  } else {
                                    openBtnFocusRequester
                                  }
                                runCatching { targetHeader.requestFocus() }
                              }
                              true
                            }
                            Key.DirectionDown -> {
                              if (!isLastRow) {
                                val nextRow = rows[rowIdx + 1]
                                val target = nextRow[colIdx.coerceAtMost(nextRow.lastIndex)]
                                deviceFocusRequesters[target.id]?.let { runCatching { it.requestFocus() } }
                              } else if (!lockNavigationInside) {
                                onNavigateDown()
                              }
                              true
                            }
                            Key.DirectionLeft -> {
                              if (colIdx > 0) {
                                val target = rowItems[colIdx - 1]
                                deviceFocusRequesters[target.id]?.let { runCatching { it.requestFocus() } }
                              } else if (!lockNavigationInside) {
                                onNavigateLeft?.invoke()
                              }
                              true
                            }
                            Key.DirectionRight -> {
                              if (colIdx < rowItems.lastIndex) {
                                val target = rowItems[colIdx + 1]
                                deviceFocusRequesters[target.id]?.let { runCatching { it.requestFocus() } }
                              }
                              true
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
    NewYearSnowCap(
      cornerRadius = 16.dp,
      seed = 901,
      modifier = Modifier.fillMaxWidth().height(12.dp).align(Alignment.TopCenter),
    )
    }
  }
}

@Composable
private fun HomeYandexHeaderIconButton(
  icon: ImageVector,
  label: String?,
  contentDescription: String,
  enabled: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isPrimary: Boolean = false,
  isLoading: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val latestOnClick by rememberUpdatedState(onClick)
  val latestEnabled by rememberUpdatedState(enabled)
  val active = isFocused && enabled
  val scaleState =
    animateFloatAsState(
      targetValue = if (active) 1.05f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "hy_hdr_scale",
    )
  val bg =
    when {
      !enabled -> Color.White.copy(alpha = 0.05f)
      active -> accentColor
      isPrimary -> accentColor.copy(alpha = 0.85f)
      else -> Color.White.copy(alpha = 0.10f)
    }

  // Reserve a full 48.dp touch target while keeping the visual pill sleek (34.dp high).
  Box(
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
          enabled = true,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { if (latestEnabled) latestOnClick() },
        )
        .padding(horizontal = 3.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = bg,
      border =
        BorderStroke(
          width = if (active) 2.dp else 1.dp,
          color = if (active) Color.White else Color.White.copy(alpha = 0.16f),
        ),
      modifier =
        Modifier.height(34.dp)
          .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
          },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = if (label != null) 11.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            color = Color.White,
            strokeWidth = 2.dp,
            modifier = Modifier.size(15.dp),
          )
        } else {
          Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp),
          )
        }
        if (!label.isNullOrBlank()) {
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = label,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun HomeYandexDeviceTile(
  device: YandexSmartDevice,
  isBusy: Boolean,
  isVerticalTile: Boolean,
  isDense: Boolean,
  accentColor: Color,
  cardColor: Color,
  borderColor: Color,
  onActivate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val latestOnActivate by rememberUpdatedState(onActivate)
  val latestIsBusy by rememberUpdatedState(isBusy)

  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.03f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "hy_tile_scale",
    )

  val deviceAccent = remember(device.type, accentColor) { accentColorForYandexDevice(device.type, accentColor) }
  val icon = remember(device.type) { iconForYandexDeviceType(device.type) }
  val isOn = device.isOn

  val bgBrush =
    remember(isOn, deviceAccent, cardColor) {
      if (isOn) {
        Brush.linearGradient(
          colors = listOf(deviceAccent.copy(alpha = 0.34f), deviceAccent.copy(alpha = 0.14f))
        )
      } else {
        Brush.linearGradient(colors = listOf(cardColor, cardColor.copy(alpha = 0.85f)))
      }
    }

  val iconWellBg = if (isOn) deviceAccent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f)
  val iconTint = if (isOn) deviceAccent else colors.textSecondary
  val statusColor = if (isOn) deviceAccent else colors.textSecondary

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            isOn -> deviceAccent.copy(alpha = 0.65f)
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
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (isSelect) {
            if (!latestIsBusy && keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              latestOnActivate()
            }
            true
          } else {
            false
          }
        }
        // Keep every tile focusable so non-toggleable devices never create holes in D-pad grid navigation
        .clickable(
          enabled = true,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { if (!latestIsBusy) latestOnActivate() },
        ),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(bgBrush),
      contentAlignment = Alignment.Center,
    ) {
      NewYearSnowCap(
        cornerRadius = 14.dp,
        seed = 920 + device.id.hashCode(),
        modifier = Modifier.fillMaxWidth().height(8.dp).align(Alignment.TopCenter),
      )
      if (isVerticalTile) {
        // Full-width mode: square-ish showcase card with centered icon well & clean labels
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(44.dp)
                  .clip(RoundedCornerShape(13.dp))
                  .background(iconWellBg),
              contentAlignment = Alignment.Center,
            ) {
              if (isBusy) {
                CircularProgressIndicator(
                  color = deviceAccent,
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(20.dp),
                )
              } else {
                Icon(
                  imageVector = icon,
                  contentDescription = device.name,
                  tint = iconTint,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            if (device.supportsOnOff) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color =
                  if (isOn) deviceAccent.copy(alpha = 0.25f)
                  else Color.White.copy(alpha = 0.08f),
              ) {
                Text(
                  text = if (isOn) "ВКЛ" else "ВЫКЛ",
                  color = if (isOn) Color.White else colors.textSecondary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
          Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = device.name,
              color = colors.textPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = device.roomName,
              color = colors.textSecondary,
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else if (isDense) {
        // Split mode with 5-6 devices (3x2 grid): crisp centered icon + short title + state dot
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconWellBg),
            contentAlignment = Alignment.Center,
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                color = deviceAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(15.dp),
              )
            } else {
              Icon(
                imageVector = icon,
                contentDescription = device.name,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = device.name,
            color = colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
          )
          if (device.supportsOnOff) {
            Text(
              text = if (isOn) "ВКЛ" else "ВЫКЛ",
              color = statusColor,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      } else {
        // Split mode 2x2 grid (ideal for 4 devices): wide glass tile with icon well, name/room, status pill
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconWellBg),
            contentAlignment = Alignment.Center,
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                color = deviceAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = icon,
                contentDescription = device.name,
                tint = iconTint,
                modifier = Modifier.size(21.dp),
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
          ) {
            Text(
              text = device.name,
              color = colors.textPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              if (device.supportsOnOff) {
                Box(
                  modifier =
                    Modifier.size(6.dp)
                      .clip(CircleShape)
                      .background(if (isOn) deviceAccent else Color.White.copy(alpha = 0.28f)),
                )
              }
              Text(
                text =
                  if (device.supportsOnOff) {
                    if (isOn) "Вкл" else "Выкл"
                  } else {
                    device.roomName
                  },
                color = if (isOn) Color.White.copy(alpha = 0.90f) else colors.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

internal fun YandexSmartDevice.isPassiveYandexStation(): Boolean {
  val t = type.lowercase()
  val n = name.lowercase()
  return !supportsOnOff &&
    !supportsBrightness &&
    (t.contains("smart_speaker") ||
      t.contains("station") ||
      n.contains("яндекс станция") ||
      n.contains("яндекс.станция") ||
      n.contains("станция"))
}

private fun accentColorForYandexDevice(type: String, fallback: Color): Color {
  val t = type.lowercase()
  return when {
    t.contains("humidifier") || t.contains("purifier") -> Color(0xFF38BDF8)
    t.contains("kettle") -> Color(0xFFFBBF24)
    t.contains("vacuum") -> Color(0xFFA78BFA)
    t.contains("light") -> Color(0xFFFDE047)
    t.contains("socket") || t.contains("switch") -> Color(0xFF4ADE80)
    t.contains("thermostat") || t.contains("ac") -> Color(0xFF22D3EE)
    else -> fallback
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
