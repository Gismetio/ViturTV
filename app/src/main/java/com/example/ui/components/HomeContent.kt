package com.example.ui.components

import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DiagnosticsState
import com.example.data.SystemMonitorState
import com.example.data.YandexSmartHomeState
import com.example.model.AppItem
import com.example.model.AppUpdatePhase
import com.example.model.HdmiInputItem
import com.example.model.InputIconType
import com.example.model.LauncherTab
import com.example.model.PreviewItem
import com.example.model.PreviewSourceOption
import com.example.model.QuickActionKind
import com.example.model.StreamResolution
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.model.WeatherInfo
import com.example.ui.LauncherUiState
import com.example.ui.theme.LayoutThemeId
import com.example.ui.theme.LocalIsRandomWallpaperActive
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val DockTileShape = RoundedCornerShape(13.dp)

@Composable
fun AeroTopBar(
  activeTab: LauncherTab,
  showWeatherTab: Boolean,
  homeResetTick: Int = 0,
  isSettingsMenuOpen: Boolean = false,
  blockFocus: Boolean = false,
  homeTabFocusRequester: FocusRequester,
  appsTabFocusRequester: FocusRequester,
  settingsButtonFocusRequester: FocusRequester = remember { FocusRequester() },
  onSelectTab: (LauncherTab) -> Unit,
  onMoveDownToCarousel: () -> Unit,
  onToggleSettingsMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .focusGroup()
        .onPreviewKeyEvent { keyEvent ->
          if (
            !isSettingsMenuOpen &&
              activeTab == LauncherTab.HOME &&
              keyEvent.type == KeyEventType.KeyDown &&
              keyEvent.key == Key.DirectionDown
          ) {
            onMoveDownToCarousel()
            true
          } else {
            false
          }
        },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    val isPsStyle = layoutTheme.isPlayStationStyle
    val isMacOsStyle = layoutTheme.isMacOsStyle
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Vitur TV",
        color = if (isMacOsStyle || isPsStyle) Color.White else colors.textPrimary,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
      )
      Spacer(modifier = Modifier.width(6.dp))
      Box(
        modifier =
          Modifier.size(7.dp)
            .clip(CircleShape)
            .background(if (isPsStyle) Color(0xFF93C5FD) else colors.glowAccent)
      )
    }

    val topBarShape = layoutTheme.topBarContainerShape
    val topBarBg =
      when {
        isMacOsStyle -> Color(0x80121622)
        isPsStyle -> Color(0x660B1733)
        else -> colors.surfaceGlass
      }
    val topBarBorder =
      if (isMacOsStyle || isPsStyle) Color.White.copy(alpha = 0.14f) else colors.borderSubtle
    Row(
      modifier =
        Modifier.background(topBarBg, topBarShape)
          .border(1.dp, topBarBorder, topBarShape)
          .padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TopPillTab(
        label = "Главная",
        selected = activeTab == LauncherTab.HOME,
        onClick = { onSelectTab(LauncherTab.HOME) },
        modifier =
          Modifier.focusProperties { canFocus = !blockFocus }
            .focusRequester(homeTabFocusRequester)
            .testTag("tab_home"),
      )
      TopPillTab(
        label = "Приложения",
        selected = activeTab == LauncherTab.APPS,
        onClick = { onSelectTab(LauncherTab.APPS) },
        modifier =
          Modifier.focusProperties { canFocus = !blockFocus }
            .focusRequester(appsTabFocusRequester)
            .testTag("tab_apps"),
      )
      if (showWeatherTab) {
        TopPillTab(
          label = "Погода",
          selected = activeTab == LauncherTab.WEATHER,
          onClick = { onSelectTab(LauncherTab.WEATHER) },
          modifier =
            Modifier.focusProperties { canFocus = !blockFocus }
              .testTag("tab_weather"),
        )
      }
    }

    Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
      TopActionTextButton(
        label = "Настройки",
        onClick = onToggleSettingsMenu,
        modifier =
          Modifier.focusProperties { canFocus = !blockFocus }
            .focusRequester(settingsButtonFocusRequester)
            .testTag("settings_button"),
      )
    }
  }
}

private data class SettingsMenuEntry(
  val testTag: String,
  val icon: ImageVector,
  val label: String,
  val dividerBefore: Boolean = false,
  val hasSubmenu: Boolean = false,
  val onClick: () -> Unit,
)

enum class SettingsSubmenu {
  ROOT,
  FUNCTIONS,
  APPEARANCE,
}

/**
 * Zero-PopupWindow, zero-shadow, single-index Settings menu overlay matching CarouselSourceMenuOverlay.
 * Avoids MediaTek/Amlogic 4K TV SurfaceFlinger PopupWindow shadow stalls (30 FPS → locked 60 FPS).
 */
@Composable
fun SettingsMenuOverlay(
  onOpenSettings: () -> Unit,
  onOpenCameraSettings: () -> Unit,
  onOpenWeatherSettings: () -> Unit,
  onOpenScreensaverSettings: () -> Unit = {},
  onOpenCarouselSettings: () -> Unit,
  onOpenRemoteButtonsSettings: () -> Unit = {},
  onOpenThemes: () -> Unit,
  onOpenWallpaper: () -> Unit,
  onOpenNetworkDiagnostics: () -> Unit,
  onOpenYandexSmartHome: () -> Unit,
  onOpenAppearance: () -> Unit,
  onOpenSystemSettings: () -> Unit,
  onOpenAbout: () -> Unit,
  initialSubmenu: SettingsSubmenu = SettingsSubmenu.ROOT,
  initialSelectedIndex: Int = 0,
  initialLastRootIndex: Int = 1,
  onStateChanged: (submenu: SettingsSubmenu, selectedIndex: Int, lastRootIndex: Int) -> Unit = { _, _, _ -> },
  onDismiss: (restoreFocus: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestOnDismiss by rememberUpdatedState(onDismiss)
  val latestOnStateChanged by rememberUpdatedState(onStateChanged)
  var currentSubmenu by remember { mutableStateOf(initialSubmenu) }
  var selectedIndex by remember { mutableIntStateOf(initialSelectedIndex) }
  var lastRootIndex by remember { mutableIntStateOf(initialLastRootIndex) }
  var pendingEnterTarget by remember { mutableStateOf<SettingsMenuEntry?>(null) }

  LaunchedEffect(currentSubmenu, selectedIndex, lastRootIndex) {
    latestOnStateChanged(currentSubmenu, selectedIndex, lastRootIndex)
  }

  val openSubmenu: (SettingsSubmenu, Int) -> Unit = { target, parentIdx ->
    lastRootIndex = parentIdx
    currentSubmenu = target
    selectedIndex = 0
  }
  val backToRoot: () -> Unit = {
    currentSubmenu = SettingsSubmenu.ROOT
    selectedIndex = lastRootIndex
  }

  BackHandler(enabled = true) {
    if (currentSubmenu != SettingsSubmenu.ROOT) backToRoot()
    else latestOnDismiss(true)
  }

  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle
  val entries =
    remember(
      currentSubmenu,
      onOpenSettings,
      onOpenCameraSettings,
      onOpenWeatherSettings,
      onOpenScreensaverSettings,
      onOpenCarouselSettings,
      onOpenRemoteButtonsSettings,
      onOpenThemes,
      onOpenWallpaper,
      onOpenYandexSmartHome,
      onOpenAppearance,
      onOpenSystemSettings,
      onOpenAbout,
    ) {
      when (currentSubmenu) {
        SettingsSubmenu.ROOT ->
          listOf(
            SettingsMenuEntry(
              testTag = "menu_app_settings",
              icon = Icons.Rounded.Settings,
              label = "Настройка Vitur",
              onClick = onOpenSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_functions",
              icon = Icons.Rounded.Apps,
              label = "Функции",
              hasSubmenu = true,
              onClick = { openSubmenu(SettingsSubmenu.FUNCTIONS, 1) },
            ),
            SettingsMenuEntry(
              testTag = "menu_appearance_group",
              icon = Icons.Rounded.Palette,
              label = "Оформление",
              hasSubmenu = true,
              onClick = { openSubmenu(SettingsSubmenu.APPEARANCE, 2) },
            ),
            SettingsMenuEntry(
              testTag = "menu_android_settings",
              icon = Icons.Rounded.Tv,
              label = "Настройки Андроид",
              onClick = onOpenSystemSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_about_app",
              icon = Icons.Rounded.Info,
              label = "О приложении",
              dividerBefore = true,
              onClick = onOpenAbout,
            ),
          )
        SettingsSubmenu.FUNCTIONS ->
          listOf(
            SettingsMenuEntry(
              testTag = "menu_camera_settings",
              icon = Icons.Rounded.Videocam,
              label = "Камера",
              onClick = onOpenCameraSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_weather_settings",
              icon = Icons.Rounded.WbSunny,
              label = "Погода",
              onClick = onOpenWeatherSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_screensaver_settings",
              icon = Icons.Rounded.Wallpaper,
              label = "Скринсейвер",
              onClick = onOpenScreensaverSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_carousel_settings",
              icon = Icons.Rounded.ViewCarousel,
              label = "Карусель",
              onClick = onOpenCarouselSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_remote_buttons_settings",
              icon = Icons.Rounded.SettingsRemote,
              label = "Кнопки пульта",
              onClick = onOpenRemoteButtonsSettings,
            ),
            SettingsMenuEntry(
              testTag = "menu_yandex_smart_home",
              icon = Icons.Rounded.Home,
              label = "Умный дом Яндекс",
              onClick = onOpenYandexSmartHome,
            ),
          )
        SettingsSubmenu.APPEARANCE ->
          listOf(
            SettingsMenuEntry(
              testTag = "menu_themes",
              icon = Icons.Rounded.DashboardCustomize,
              label = "Темы",
              onClick = onOpenThemes,
            ),
            SettingsMenuEntry(
              testTag = "menu_wallpaper",
              icon = Icons.Rounded.Wallpaper,
              label = "Обои",
              onClick = onOpenWallpaper,
            ),
            SettingsMenuEntry(
              testTag = "menu_appearance",
              icon = Icons.Rounded.Palette,
              label = "Цвета",
              onClick = onOpenAppearance,
            ),
          )
      }
    }

  if (selectedIndex >= entries.size) selectedIndex = 0
  var panelHasFocus by remember { mutableStateOf(false) }
  val panelFocusRequester = remember { FocusRequester() }
  val lastNavStepMsRef = remember { longArrayOf(0L) }
  val panelShape = remember { RoundedCornerShape(16.dp) }
  val panelBg =
    when {
      isMacOs -> Color(0xF0141926)
      isPsStyle -> Color(0xF20D1730)
      else -> colors.surfaceElevated.copy(alpha = 0.96f)
    }
  val panelBorder = if (isMacOs || isPsStyle) Color.White.copy(alpha = 0.20f) else colors.borderSubtle
  val highlightBg =
    when {
      isMacOs -> Color(0xFFEEF2F7)
      isPsStyle -> Color.White.copy(alpha = 0.20f)
      else -> colors.glowAccent.copy(alpha = 0.28f)
    }
  val activeText = if (isMacOs) Color(0xFF0F172A) else Color.White
  val idleText = if (isMacOs || isPsStyle) Color(0xFFEBEFF5) else colors.textPrimary
  val accentTint = if (isMacOs) Color(0xFF0284C7) else colors.glowAccent
  val focusStrokeColor = if (isMacOs || isPsStyle) Color.White else colors.borderFocus

  LaunchedEffect(Unit) {
    repeat(3) { attempt ->
      withFrameNanos {}
      val ok = runCatching { panelFocusRequester.requestFocus() }.isSuccess
      if (ok && panelHasFocus) return@LaunchedEffect
      if (attempt < 2) delay(45L)
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Transparent outside-click catcher: zero 4K full-screen alpha scrim overdraw during scrolling
    Box(
      modifier =
        Modifier.fillMaxSize()
          .focusProperties { canFocus = false }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { latestOnDismiss(true) },
          )
    )

    Column(
      modifier =
        Modifier.align(Alignment.TopEnd)
          .padding(top = 56.dp, end = 28.dp)
          .width(if (isMacOs) 256.dp else 276.dp)
          .background(panelBg, panelShape)
          .border(1.dp, panelBorder, panelShape)
          .padding(6.dp)
          .focusRequester(panelFocusRequester)
          .onFocusChanged { panelHasFocus = it.isFocused }
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val nativeCode = keyEvent.nativeKeyEvent.keyCode
            if (keyEvent.type != KeyEventType.KeyDown) {
              val isEnterKey =
                k == Key.DirectionCenter || k == Key.Enter || k == Key.NumPadEnter
              if (isEnterKey && keyEvent.type == KeyEventType.KeyUp) {
                val target = pendingEnterTarget
                pendingEnterTarget = null
                if (target != null) {
                  if (target.hasSubmenu) {
                    target.onClick()
                  } else {
                    latestOnStateChanged(currentSubmenu, selectedIndex, lastRootIndex)
                    target.onClick()
                    latestOnDismiss(false)
                  }
                }
                return@onPreviewKeyEvent true
              }
              return@onPreviewKeyEvent k == Key.Back ||
                k == Key.Escape ||
                nativeCode == AndroidKeyEvent.KEYCODE_BACK
            }
            val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
            when {
              k == Key.DirectionDown -> {
                val now = SystemClock.uptimeMillis()
                if (!isRepeat || now - lastNavStepMsRef[0] >= 90L) {
                  lastNavStepMsRef[0] = now
                  selectedIndex = (selectedIndex + 1) % entries.size
                }
                true
              }
              k == Key.DirectionUp -> {
                val now = SystemClock.uptimeMillis()
                if (!isRepeat || now - lastNavStepMsRef[0] >= 90L) {
                  lastNavStepMsRef[0] = now
                  selectedIndex = (selectedIndex - 1 + entries.size) % entries.size
                }
                true
              }
              k == Key.DirectionRight -> {
                val target = entries.getOrNull(selectedIndex)
                if (target != null && target.hasSubmenu) {
                  target.onClick()
                  true
                } else {
                  false
                }
              }
              k == Key.DirectionCenter || k == Key.Enter || k == Key.NumPadEnter -> {
                if (!isRepeat) {
                  pendingEnterTarget = entries.getOrNull(selectedIndex)
                }
                true
              }
              k == Key.Back ||
                k == Key.Escape ||
                k == Key.DirectionLeft ||
                nativeCode == AndroidKeyEvent.KEYCODE_BACK ||
                nativeCode == AndroidKeyEvent.KEYCODE_MENU -> {
                if (currentSubmenu != SettingsSubmenu.ROOT) {
                  backToRoot()
                } else {
                  latestOnDismiss(true)
                }
                true
              }
              else -> false
            }
          }
          .testTag("settings_menu_overlay"),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (currentSubmenu != SettingsSubmenu.ROOT) {
        val headerLabel = if (currentSubmenu == SettingsSubmenu.FUNCTIONS) "Функции" else "Оформление"
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .defaultMinSize(minHeight = 48.dp)
              .focusProperties { canFocus = false }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = backToRoot,
              )
              .padding(horizontal = 10.dp, vertical = 10.dp)
              .testTag("settings_submenu_back"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = "Назад",
            tint = accentTint,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = headerLabel,
            color = idleText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Text(
          text = "Настройки",
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
      }
      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        color = Color.White.copy(alpha = 0.10f),
      )

      val onSelectRow =
        remember(entries) {
          { idx: Int, entry: SettingsMenuEntry ->
            selectedIndex = idx
            if (entry.hasSubmenu) {
              entry.onClick()
            } else {
              latestOnStateChanged(currentSubmenu, idx, lastRootIndex)
              latestOnDismiss(false)
              entry.onClick()
            }
          }
        }
      key(currentSubmenu) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          entries.forEachIndexed { idx, entry ->
            if (entry.dividerBefore) {
              HorizontalDivider(
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            SettingsMenuRow(
              index = idx,
              entry = entry,
              selectedIndexProvider = { selectedIndex },
              highlightBg = highlightBg,
              focusStrokeColor = focusStrokeColor,
              activeText = activeText,
              idleText = idleText,
              accentTint = accentTint,
              secondaryText = colors.textSecondary,
              isMacOs = isMacOs,
              onSelectRow = onSelectRow,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsMenuRow(
  index: Int,
  entry: SettingsMenuEntry,
  selectedIndexProvider: () -> Int,
  highlightBg: Color,
  focusStrokeColor: Color,
  activeText: Color,
  idleText: Color,
  accentTint: Color,
  secondaryText: Color,
  isMacOs: Boolean,
  onSelectRow: (Int, SettingsMenuEntry) -> Unit,
) {
  val active by remember(index, selectedIndexProvider) {
    derivedStateOf { selectedIndexProvider() == index }
  }
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .drawBehind {
          if (active) {
            val r = 10.dp.toPx()
            drawRoundRect(
              color = highlightBg,
              cornerRadius = CornerRadius(r, r),
            )
            drawRoundRect(
              color = focusStrokeColor,
              cornerRadius = CornerRadius(r, r),
              style = Stroke(width = 1.5.dp.toPx()),
            )
          }
        }
        .focusProperties { canFocus = false }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { onSelectRow(index, entry) },
        )
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag(entry.testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = entry.icon,
      contentDescription = entry.label,
      tint =
        when {
          active && isMacOs -> Color(0xFF0284C7)
          active -> Color.White
          else -> accentTint
        },
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = entry.label,
      color = if (active) activeText else idleText,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (entry.hasSubmenu) {
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = if (active) activeText else secondaryText,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun CarouselSourceMenuOverlay(
  appTitle: String,
  sources: List<PreviewSourceOption>,
  activeSourceId: String,
  onSelectSource: (PreviewSourceOption) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (sources.isEmpty()) return
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle
  val initialIdx = remember(sources, activeSourceId) {
    sources.indexOfFirst { it.id == activeSourceId }.coerceAtLeast(0)
  }
  var selectedIndex by remember(sources) { mutableIntStateOf(initialIdx) }
  if (selectedIndex >= sources.size) selectedIndex = 0
  val latestOnDismiss by rememberUpdatedState(onDismiss)
  val latestOnSelectSource by rememberUpdatedState(onSelectSource)

  BackHandler {
    latestOnDismiss()
  }

  var panelHasFocus by remember { mutableStateOf(false) }
  val panelFocusRequester = remember { FocusRequester() }
  val panelShape = remember { RoundedCornerShape(16.dp) }
  val rowShape = remember { RoundedCornerShape(10.dp) }
  val panelBg =
    when {
      isMacOs -> Color(0xF0141926)
      isPsStyle -> Color(0xF20D1730)
      else -> colors.surfaceElevated.copy(alpha = 0.96f)
    }
  val panelBorder = if (isMacOs || isPsStyle) Color.White.copy(alpha = 0.20f) else colors.borderSubtle
  val highlightBg =
    when {
      isMacOs -> Color(0xFFEEF2F7)
      isPsStyle -> Color.White.copy(alpha = 0.20f)
      else -> colors.glowAccent.copy(alpha = 0.28f)
    }
  val activeText = if (isMacOs) Color(0xFF0F172A) else Color.White
  val idleText = if (isMacOs || isPsStyle) Color(0xFFEBEFF5) else colors.textPrimary
  val accentTint = if (isMacOs) Color(0xFF0284C7) else colors.glowAccent

  LaunchedEffect(Unit) {
    repeat(3) { attempt ->
      withFrameNanos {}
      val ok = runCatching { panelFocusRequester.requestFocus() }.isSuccess
      if (ok && panelHasFocus) return@LaunchedEffect
      if (attempt < 2) delay(45L)
    }
  }

  var pendingEnterSource by remember { mutableStateOf<PreviewSourceOption?>(null) }
  var pendingDismiss by remember { mutableStateOf(false) }

  Box(modifier = modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.26f))
          .focusProperties { canFocus = false }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { latestOnDismiss() },
          )
    )

    Column(
      modifier =
        Modifier.align(Alignment.CenterStart)
          .padding(start = 28.dp)
          .widthIn(min = 240.dp, max = 310.dp)
          .background(panelBg, panelShape)
          .border(1.dp, panelBorder, panelShape)
          .padding(6.dp)
          .focusRequester(panelFocusRequester)
          .onFocusChanged { panelHasFocus = it.isFocused }
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val nativeCode = keyEvent.nativeKeyEvent.keyCode
            val isEnterKey =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            val isDismissKey =
              k == Key.DirectionRight ||
                k == Key.Back ||
                k == Key.Escape ||
                nativeCode == AndroidKeyEvent.KEYCODE_BACK
            if (keyEvent.type != KeyEventType.KeyDown) {
              if (keyEvent.type == KeyEventType.KeyUp) {
                if (isEnterKey) {
                  val chosen = pendingEnterSource
                  pendingEnterSource = null
                  if (chosen != null) {
                    latestOnSelectSource(chosen)
                    latestOnDismiss()
                  }
                  return@onPreviewKeyEvent true
                }
                if (isDismissKey) {
                  val shouldDismiss = pendingDismiss
                  pendingDismiss = false
                  if (shouldDismiss) {
                    latestOnDismiss()
                  }
                  return@onPreviewKeyEvent true
                }
              }
              return@onPreviewKeyEvent isEnterKey ||
                isDismissKey ||
                k == Key.DirectionLeft ||
                k == Key.DirectionUp ||
                k == Key.DirectionDown
            }
            when {
              k == Key.DirectionDown -> {
                selectedIndex = (selectedIndex + 1) % sources.size
                true
              }
              k == Key.DirectionUp -> {
                selectedIndex = (selectedIndex - 1 + sources.size) % sources.size
                true
              }
              isEnterKey -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  pendingEnterSource = sources.getOrNull(selectedIndex)
                }
                true
              }
              isDismissKey -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  pendingDismiss = true
                }
                true
              }
              k == Key.DirectionLeft -> true
              else -> false
            }
          }
          .testTag("carousel_source_menu"),
    ) {
      Text(
        text = "Источник • $appTitle",
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        color = Color.White.copy(alpha = 0.10f),
      )
      sources.forEachIndexed { idx, source ->
        CarouselSourceMenuRow(
          index = idx,
          source = source,
          isCurrentSource = source.id == activeSourceId,
          selectedIndexProvider = { selectedIndex },
          rowShape = rowShape,
          highlightBg = highlightBg,
          focusBorderColor = if (isMacOs) Color.White else colors.borderFocus,
          activeText = activeText,
          idleText = idleText,
          accentTint = accentTint,
          isMacOs = isMacOs,
          onSelect = {
            selectedIndex = idx
            latestOnSelectSource(source)
            latestOnDismiss()
          },
        )
      }
    }
  }
}

@Composable
private fun CarouselSourceMenuRow(
  index: Int,
  source: PreviewSourceOption,
  isCurrentSource: Boolean,
  selectedIndexProvider: () -> Int,
  rowShape: RoundedCornerShape,
  highlightBg: Color,
  focusBorderColor: Color,
  activeText: Color,
  idleText: Color,
  accentTint: Color,
  isMacOs: Boolean,
  onSelect: () -> Unit,
) {
  val isCursor by remember(index, selectedIndexProvider) {
    derivedStateOf { selectedIndexProvider() == index }
  }
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clip(rowShape)
        .background(if (isCursor) highlightBg else Color.Transparent, rowShape)
        .border(
          width = if (isCursor) 1.5.dp else 0.dp,
          color = if (isCursor) focusBorderColor else Color.Transparent,
          shape = rowShape,
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onSelect,
        )
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("carousel_source_item_${source.id}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = source.label,
      color = if (isCursor) activeText else idleText,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (isCursor || isCurrentSource) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (isCurrentSource) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = "Выбранный источник",
        tint = if (isCursor && isMacOs) Color(0xFF0284C7) else accentTint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun TopPillTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val isPsStyle = layoutTheme.isPlayStationStyle
  val isMacOsStyle = layoutTheme.isMacOsStyle
  val idleBg =
    when {
      selected && isMacOsStyle -> Color(0xF2EEF2F7)
      selected && isPsStyle -> Color.White.copy(alpha = 0.18f)
      selected -> colors.activePill
      else -> Color.Transparent
    }
  val textColor =
    when {
      selected && isMacOsStyle && !active -> Color(0xFF0F172A)
      selected && isMacOsStyle && active -> Color(0xFF0F172A)
      selected || active -> Color.White
      isMacOsStyle || isPsStyle -> Color.White.copy(alpha = 0.72f)
      else -> colors.textSecondary
    }
  val pillShape = layoutTheme.topTabShape
  val cornerLarge = layoutTheme.topTabCornerRadius
  val cornerSmall = if (layoutTheme.asymmetricShapes) 5.dp else cornerLarge

  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (active) 1.04f else 1f
          scaleX = s
          scaleY = s
        }
        .background(idleBg, pillShape)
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
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    FocusHighlightOverlay(
      isFocused = active,
      cornerRadius = cornerLarge,
      smallCornerRadius = cornerSmall,
      accentColor = if (isPsStyle) Color(0xFFDBEAFE) else colors.glowAccent,
      borderColor = if (isPsStyle) Color.White else colors.borderFocus,
      borderWidth = 2.dp,
      focusFillColor =
        if (isPsStyle) Color.White.copy(alpha = 0.18f) else colors.glowAccent.copy(alpha = 0.34f),
      outerHaloColor = if (isPsStyle) Color(0x6693C5FD) else null,
      modifier = Modifier.matchParentSize(),
    )
    Text(
      text = label,
      color = textColor,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
    )
  }
}

@Composable
private fun TopActionTextButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val btnShape = layoutTheme.topTabShape
  val cornerLarge = layoutTheme.topTabCornerRadius
  val cornerSmall = if (layoutTheme.asymmetricShapes) 5.dp else cornerLarge

  val isMacOsStyle = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle
  val containerColor =
    when {
      isMacOsStyle -> Color(0x80121622)
      isPsStyle -> Color(0x660B1733)
      else -> colors.surfaceGlass
    }
  val containerBorder =
    if (isMacOsStyle || isPsStyle) Color.White.copy(alpha = 0.14f) else colors.borderSubtle

  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (active) 1.04f else 1f
          scaleX = s
          scaleY = s
        }
        .background(containerColor, btnShape)
        .border(1.dp, containerBorder, btnShape)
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
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    FocusHighlightOverlay(
      isFocused = active,
      cornerRadius = cornerLarge,
      smallCornerRadius = cornerSmall,
      accentColor = if (isPsStyle) Color(0xFFDBEAFE) else colors.glowAccent,
      borderColor = if (isPsStyle) Color.White else colors.borderFocus,
      borderWidth = if (isPsStyle) 2.dp else 2.5.dp,
      focusFillColor =
        if (isPsStyle) Color.White.copy(alpha = 0.16f) else colors.glowAccent.copy(alpha = 0.30f),
      outerHaloColor = if (isPsStyle) Color(0x6693C5FD) else null,
      modifier = Modifier.matchParentSize(),
    )
    Text(
      text = label,
      color = if (active) Color.White else colors.textSecondary,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
    )
  }
}

private enum class HomeFocusZone {
  DOCK,
  CAROUSEL,
  TOP_BAR,
}

internal enum class HeroGroupState {
  CAMERA_FOCUSED,
  INNER_CONTROL,
  RIGHT_CARD_OUTLINE,
  RIGHT_CARD_INNER,
  APP_PREVIEW,
}

private class DockFocusRef(
  var appId: String? = null,
  var zone: HomeFocusZone = HomeFocusZone.DOCK,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomeDashboardContent(
  state: LauncherUiState,
  appsTabFocusRequester: FocusRequester,
  returnFromTopBarTick: Int,
  isExternalOverlayOpen: Boolean = false,
  onAppFocused: (AppItem) -> Unit,
  onAppActivated: (AppItem) -> Unit,
  onOpenTileConfig: (AppItem) -> Unit,
  onOpenAddTile: () -> Unit,
  onCarouselEntered: () -> Unit = {},
  onPreviewFocused: (String?) -> Unit,
  onPreviewActivated: (PreviewItem) -> Unit,
  onOpenCameraFullscreen: () -> Unit,
  onRetryCamera: () -> Unit,
  onPrevCamera: () -> Unit = {},
  onNextCamera: () -> Unit = {},
  onHdmiClick: (HdmiInputItem) -> Unit,
  onOpenHdmiConfig: (HdmiInputItem) -> Unit,
  onOpenWifiSettings: () -> Unit,
  onAdjustVolume: (Int, Boolean) -> Unit = { _, _ -> },
  onStopVolumeAdjust: () -> Unit = {},
  onAmbientArtworkChanged: (url: String?, fallbackApp: AppItem?, hasPreviews: Boolean) -> Unit = { _, _, _ -> },
  onHomeBack: () -> Unit = {},
  onOpenYandexSmartHome: () -> Unit = {},
  onRefreshYandex: () -> Unit = {},
  onSelectYandexRoom: (String?) -> Unit = {},
  onToggleYandexDevice: (YandexSmartDevice) -> Unit = {},
  onChangeYandexBrightness: (YandexSmartDevice, Int) -> Unit = { _, _ -> },
  onRunYandexScenario: (YandexScenario) -> Unit = {},
  onRefreshSystemStats: () -> Unit = {},
  onBoostTv: () -> Unit = {},
  onOpenSourceMenu: () -> Unit = {},
  carouselBridgeFocusRequester: FocusRequester = remember { FocusRequester() },
  systemVolumeFlow: StateFlow<Int> = remember(state.systemVolumePercent) { MutableStateFlow(state.systemVolumePercent) },
  yandexSmartHomeFlow: StateFlow<YandexSmartHomeState> = remember(state.yandexSmartHome) { MutableStateFlow(state.yandexSmartHome) },
  systemMonitorFlow: StateFlow<SystemMonitorState> = remember(state.systemMonitor) { MutableStateFlow(state.systemMonitor) },
  diagnosticsFlow: StateFlow<DiagnosticsState> = remember(state.diagnostics) { MutableStateFlow(state.diagnostics) },
  cameraResolutionFlow: StateFlow<StreamResolution> = remember(state.cameraResolution) { MutableStateFlow(state.cameraResolution) },
  modifier: Modifier = Modifier,
) {
  val pageSize = 6
  var currentPage by remember { mutableIntStateOf(0) }
  var pendingDockFocusIndex by remember { mutableIntStateOf(-1) }
  var dockTransitionTick by remember { mutableIntStateOf(0) }
  var initialFocusRequested by remember { mutableStateOf(false) }
  var enterCarouselTick by remember { mutableIntStateOf(0) }
  var restoreCarouselTick by remember { mutableIntStateOf(0) }
  var enterYandexTick by remember { mutableIntStateOf(0) }
  var restoreYandexTick by remember { mutableIntStateOf(0) }
  var enterStatsTick by remember { mutableIntStateOf(0) }
  var restoreStatsTick by remember { mutableIntStateOf(0) }
  var lastHandledTopBarReturnTick by remember { mutableIntStateOf(returnFromTopBarTick) }
  var lastHandledResumeTick by remember { mutableIntStateOf(state.resumeFocusTick) }
  var lastHandledHomeResetTick by remember { mutableIntStateOf(state.homeResetTick) }
  var allowCarouselBridgeFocus by remember { mutableStateOf(false) }
  var carouselBridgeHasFocus by remember { mutableStateOf(false) }
  var pendingCarouselFocusAfterLoad by remember { mutableStateOf(false) }
  var pendingSourceMenuFocus by remember { mutableStateOf(false) }
  val sourceMenuClosedAtMs = remember { longArrayOf(0L) }
  val rightCardFocusRequester = remember { FocusRequester() }
  val cameraHeroFocusRequester = remember { FocusRequester() }
  var rightCardFocused by remember { mutableStateOf(false) }
  var heroGroupState by remember { mutableStateOf(HeroGroupState.CAMERA_FOCUSED) }
  var rightHeroPage by remember { mutableIntStateOf(0) }
  var rightCardFocusTick by remember { mutableIntStateOf(0) }
  var enterRightInnerTick by remember { mutableIntStateOf(0) }
  var holdingGroupBridgeFocus by remember { mutableStateOf(false) }
  val dockFocusRef =
    remember {
      DockFocusRef(
        appId = state.settledApp?.id ?: state.favoriteApps.firstOrNull()?.id,
        zone = HomeFocusZone.DOCK,
      )
    }
  val isDockZoneActiveState = remember { mutableStateOf(true) }
  val localBrowsingAppState = remember { mutableStateOf<AppItem?>(state.settledApp ?: state.favoriteApps.firstOrNull()) }

  val isDiagnosticsOverlayOpen by
    remember(diagnosticsFlow) { diagnosticsFlow.map { it.isOpen }.distinctUntilChanged() }
      .collectAsStateWithLifecycle(initialValue = false)
  val isYandexOverlayOpen by
    remember(yandexSmartHomeFlow) { yandexSmartHomeFlow.map { it.isOpen }.distinctUntilChanged() }
      .collectAsStateWithLifecycle(initialValue = false)

  val isOverlayOpen =
    isExternalOverlayOpen ||
      state.isCameraFullscreen ||
      state.fullscreenPreview != null ||
      state.configuringTileApp != null ||
      state.contextMenuApp != null ||
      state.configuringHdmiInput != null ||
      state.isSettingsOpen ||
      state.isWeatherSettingsOpen ||
      state.isCarouselSettingsOpen ||
      state.isRemoteButtonsSettingsOpen ||
      state.isCameraSettingsOpen ||
      state.isCameraSelectionOpen ||
      state.isCameraReorderOpen ||
      state.isAppearanceOpen ||
      state.isThemesOpen ||
      state.isWallpaperOpen ||
      state.isAboutOpen ||
      isDiagnosticsOverlayOpen ||
      isYandexOverlayOpen ||
      state.isAddTileDialogOpen ||
      state.appUpdatePhase !is AppUpdatePhase.Idle
  var wasOverlayOpen by remember { mutableStateOf(isOverlayOpen) }

  val favoritePages =
    remember(state.favoriteApps) {
      val chunks = state.favoriteApps.chunked(pageSize)
      if (chunks.isEmpty()) listOf(emptyList()) else chunks
    }
  val totalPages = favoritePages.size.coerceAtLeast(1)
  if (currentPage >= totalPages) {
    currentPage = (totalPages - 1).coerceAtLeast(0)
  }

  val pageItems = favoritePages.getOrElse(currentPage) { emptyList() }
  val dockFocusRequesters = remember { List(pageSize) { FocusRequester() } }
  val dockBridgeFocusRequester = remember { FocusRequester() }
  var allowDockBridgeFocus by remember { mutableStateOf(false) }

  val visibleHdmiInputs = remember(state.hdmiInputs) { state.hdmiInputs.take(3) }
  val quickInputCount = visibleHdmiInputs.size + 2
  val quickInputFocusRequesters = remember { List(5) { FocusRequester() } }
  var lastFocusedDockSlot by remember { mutableIntStateOf(0) }

  val currentPageItems by rememberUpdatedState(pageItems)
  val currentFavoritePages by rememberUpdatedState(favoritePages)
  val currentTotalPages by rememberUpdatedState(totalPages)
  val currentPageState by rememberUpdatedState(currentPage)
  val currentQuickInputCount by rememberUpdatedState(quickInputCount)
  val currentOnAppFocused by rememberUpdatedState(onAppFocused)
  val currentOnCarouselEntered by rememberUpdatedState(onCarouselEntered)
  val currentSettledAppId by rememberUpdatedState(state.settledApp?.id)
  val currentIsCarouselLoading by rememberUpdatedState(state.isCarouselLoading)
  val layoutTheme = LocalViturLayoutTheme.current
  val currentLayoutId by rememberUpdatedState(layoutTheme.layoutId)
  val currentOnHomeBack by rememberUpdatedState(onHomeBack)

  val hasPinnedCameraHero = !state.settings.disableCamera && state.settings.cameraInsteadOfCarousel
  val hasPinnedYandexHero = state.settings.yandexInsteadOfCarousel
  val hasPinnedSpecialHeroInit = hasPinnedCameraHero || hasPinnedYandexHero
  val latestHasPinnedCameraHero by rememberUpdatedState(hasPinnedCameraHero)
  val latestHasPinnedYandexHero by rememberUpdatedState(hasPinnedYandexHero)
  val latestHasPinnedSpecialHero by rememberUpdatedState(hasPinnedSpecialHeroInit)
  val latestHeroGroupState by rememberUpdatedState(heroGroupState)
  val latestRightHeroPage by rememberUpdatedState(rightHeroPage)
  val latestCanEnterPreviewCarousel by rememberUpdatedState(
    state.activePreviews.isNotEmpty() ||
      state.isCarouselLoading ||
      (!state.settings.disableCamera && state.settledApp?.isCamera == true)
  )

  val latestHoldingGroupBridge by rememberUpdatedState(holdingGroupBridgeFocus)
  val latestAllowCarouselBridge by rememberUpdatedState(allowCarouselBridgeFocus)
  val latestRightCardFocused by rememberUpdatedState(rightCardFocused)

  suspend fun requestRightCardOutlineFocus() {
    repeat(5) { attempt ->
      withFrameNanos {}
      if (attempt == 0) withFrameNanos {}
      if (!latestHasPinnedSpecialHero ||
        currentLayoutId != LayoutThemeId.STANDARD ||
        latestHeroGroupState != HeroGroupState.RIGHT_CARD_OUTLINE
      ) {
        holdingGroupBridgeFocus = false
        return
      }
      val requested = runCatching { rightCardFocusRequester.requestFocus() }.isSuccess
      if (requested && latestRightCardFocused) {
        withFrameNanos {}
        holdingGroupBridgeFocus = false
        return
      }
      delay(40L)
    }
    holdingGroupBridgeFocus = false
  }

  val exitRightInnerToOutline = remember {
    {
      holdingGroupBridgeFocus = true
      heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
      dockFocusRef.zone = HomeFocusZone.CAROUSEL
      isDockZoneActiveState.value = false
      rightCardFocusTick++
    }
  }

  val focusInitialPinnedHero = remember {
    {
      val inSourceMenuGuard =
        pendingSourceMenuFocus ||
          (sourceMenuClosedAtMs[0] > 0L &&
            android.os.SystemClock.uptimeMillis() - sourceMenuClosedAtMs[0] < 650L)
      if (!inSourceMenuGuard) {
        holdingGroupBridgeFocus = false
        currentPage = 0
        rightHeroPage = if (latestHasPinnedYandexHero) 0 else 1
        dockFocusRef.zone = HomeFocusZone.CAROUSEL
        isDockZoneActiveState.value = false
        allowCarouselBridgeFocus = false
        pendingCarouselFocusAfterLoad = false
        if (latestHasPinnedCameraHero) {
          runCatching { cameraHeroFocusRequester.requestFocus() }
          heroGroupState = HeroGroupState.CAMERA_FOCUSED
          enterCarouselTick++
        } else {
          heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
          rightCardFocusTick++
        }
      }
      Unit
    }
  }

  val triggerHomeBackReset: () -> Unit = remember {
    {
      val inSourceMenuGuard =
        pendingSourceMenuFocus ||
          (sourceMenuClosedAtMs[0] > 0L &&
            android.os.SystemClock.uptimeMillis() - sourceMenuClosedAtMs[0] < 650L)
      if (!inSourceMenuGuard) {
        if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
          when (latestHeroGroupState) {
            HeroGroupState.INNER_CONTROL -> {
              runCatching { cameraHeroFocusRequester.requestFocus() }
              heroGroupState = HeroGroupState.CAMERA_FOCUSED
              enterCarouselTick++
            }
            HeroGroupState.RIGHT_CARD_INNER -> {
              exitRightInnerToOutline()
            }
            HeroGroupState.RIGHT_CARD_OUTLINE -> {
              if (latestHasPinnedYandexHero && latestRightHeroPage == 1) {
                rightHeroPage = 0
              } else if (latestHasPinnedCameraHero) {
                runCatching { cameraHeroFocusRequester.requestFocus() }
                heroGroupState = HeroGroupState.CAMERA_FOCUSED
                enterCarouselTick++
              } else {
                focusInitialPinnedHero()
                currentOnHomeBack()
              }
            }
            HeroGroupState.CAMERA_FOCUSED -> {
              currentOnHomeBack()
            }
            HeroGroupState.APP_PREVIEW -> {
              focusInitialPinnedHero()
              currentOnHomeBack()
            }
          }
        } else {
          dockFocusRef.zone = HomeFocusZone.DOCK
          isDockZoneActiveState.value = true
          allowDockBridgeFocus = true
          runCatching { dockBridgeFocusRequester.requestFocus() }
          pendingDockFocusIndex = 0
          dockTransitionTick++
          currentPage = 0
          currentOnHomeBack()
        }
      }
      Unit
    }
  }

  // Pressing Back anywhere on the Home screen never exits/restarts the launcher; it restores the active hero outline or Page 1 Tile 1
  BackHandler(enabled = !isOverlayOpen && layoutTheme.layoutId != LayoutThemeId.CINEMA) {
    triggerHomeBackReset()
  }

  LaunchedEffect(rightCardFocusTick) {
    if (rightCardFocusTick > 0) {
      requestRightCardOutlineFocus()
    }
  }

  LaunchedEffect(enterRightInnerTick) {
    if (enterRightInnerTick > 0) {
      withFrameNanos {}
      withFrameNanos {}
      if (latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER) {
        if (latestHasPinnedYandexHero && latestRightHeroPage == 0) {
          enterYandexTick++
        } else {
          enterStatsTick++
        }
      }
      delay(160L)
      holdingGroupBridgeFocus = false
    }
  }

  LaunchedEffect(state.homeResetTick) {
    if (state.homeResetTick > lastHandledHomeResetTick) {
      lastHandledHomeResetTick = state.homeResetTick
      if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
        val alreadyOnInitialHero =
          dockFocusRef.zone == HomeFocusZone.CAROUSEL &&
            ((latestHasPinnedCameraHero && latestHeroGroupState == HeroGroupState.CAMERA_FOCUSED) ||
              (!latestHasPinnedCameraHero && latestHeroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE))
        if (!alreadyOnInitialHero) {
          focusInitialPinnedHero()
        }
      } else {
        dockFocusRef.zone = HomeFocusZone.DOCK
        isDockZoneActiveState.value = true
        localBrowsingAppState.value = state.favoriteApps.firstOrNull() ?: state.settledApp
        dockFocusRef.appId = state.favoriteApps.firstOrNull()?.id
        allowDockBridgeFocus = true
        runCatching { dockBridgeFocusRequester.requestFocus() }
        pendingDockFocusIndex = 0
        dockTransitionTick++
        currentPage = 0
      }
    }
  }

  LaunchedEffect(hasPinnedSpecialHeroInit, hasPinnedCameraHero, hasPinnedYandexHero) {
    if (hasPinnedSpecialHeroInit && currentLayoutId == LayoutThemeId.STANDARD) {
      focusInitialPinnedHero()
    }
  }

  LaunchedEffect(state.favoriteApps) {
    val trackedId = dockFocusRef.appId ?: state.settledApp?.id
    val idx = state.favoriteApps.indexOfFirst { it.id == trackedId }
    if (idx >= 0) {
      val targetPage = idx / pageSize
      if (targetPage != currentPage) {
        currentPage = targetPage
      }
    } else {
      dockFocusRef.appId = state.settledApp?.id ?: state.favoriteApps.firstOrNull()?.id
    }
  }

  LaunchedEffect(state.settledApp?.id) {
    if (dockFocusRef.appId == null) {
      dockFocusRef.appId = state.settledApp?.id
    }
  }

  LaunchedEffect(pageItems.size, hasPinnedSpecialHeroInit) {
    if (!initialFocusRequested && (pageItems.isNotEmpty() || (hasPinnedSpecialHeroInit && currentLayoutId == LayoutThemeId.STANDARD))) {
      initialFocusRequested = true
      if (hasPinnedSpecialHeroInit && currentLayoutId == LayoutThemeId.STANDARD) {
        focusInitialPinnedHero()
      } else {
        withFrameNanos {}
        runCatching { dockFocusRequesters[0].requestFocus() }
      }
    }
  }

  // Immediate next-frame focus transfer after page transitions keyed by monotonic tick so recomposition cannot cancel it
  LaunchedEffect(dockTransitionTick) {
    if (dockTransitionTick > 0 && pendingDockFocusIndex >= 0) {
      withFrameNanos {}
      val list = currentPageItems
      if (list.isNotEmpty()) {
        val clamped = pendingDockFocusIndex.coerceIn(0, list.lastIndex)
        runCatching { dockFocusRequesters[clamped].requestFocus() }
      }
      pendingDockFocusIndex = -1
      allowDockBridgeFocus = false
    } else if (allowDockBridgeFocus) {
      allowDockBridgeFocus = false
    }
  }

  val returnToSelectedDockTile = remember {
    {
      allowCarouselBridgeFocus = false
      pendingCarouselFocusAfterLoad = false
      val list = currentPageItems
      if (list.isNotEmpty()) {
        val idx = list.indexOfFirst { it.id == dockFocusRef.appId }.takeIf { it >= 0 } ?: 0
        runCatching { dockFocusRequesters[idx.coerceIn(0, list.lastIndex)].requestFocus() }
      }
      Unit
    }
  }

  val navigateUpToAppsTab = remember {
    {
      allowCarouselBridgeFocus = false
      pendingCarouselFocusAfterLoad = false
      dockFocusRef.zone = HomeFocusZone.TOP_BAR
      isDockZoneActiveState.value = false
      runCatching { appsTabFocusRequester.requestFocus() }
      Unit
    }
  }

  val onReturnToDockFromCarousel = remember {
    {
      dockFocusRef.zone = HomeFocusZone.DOCK
      isDockZoneActiveState.value = true
      returnToSelectedDockTile()
    }
  }

  val onCarouselFocusChanged = remember {
    { hasFocus: Boolean ->
      if (hasFocus) {
        dockFocusRef.zone = HomeFocusZone.CAROUSEL
        isDockZoneActiveState.value = false
      }
    }
  }

  val onDockPageChange = remember {
    { newPage: Int, focusIndex: Int ->
      dockFocusRef.zone = HomeFocusZone.DOCK
      isDockZoneActiveState.value = true
      val target = newPage.coerceIn(0, currentTotalPages - 1)
      // Temporarily enable bridge node only during cross-page transition so focus never escapes
      allowDockBridgeFocus = true
      runCatching { dockBridgeFocusRequester.requestFocus() }
      pendingDockFocusIndex = focusIndex
      dockTransitionTick++
      currentPage = target
      val targetList = currentFavoritePages[target]
      val safeIdx = focusIndex.coerceIn(0, (targetList.size - 1).coerceAtLeast(0))
      targetList.getOrNull(safeIdx)?.let {
        dockFocusRef.appId = it.id
        currentOnAppFocused(it)
      }
      Unit
    }
  }

  val onFocusCarouselFromDock = remember {
    {
      val willSwitchApp = dockFocusRef.appId != null && dockFocusRef.appId != currentSettledAppId
      dockFocusRef.zone = HomeFocusZone.CAROUSEL
      isDockZoneActiveState.value = false
      if (willSwitchApp || currentIsCarouselLoading) {
        allowCarouselBridgeFocus = true
        pendingCarouselFocusAfterLoad = true
      }
      currentOnCarouselEntered()
      enterCarouselTick++
      Unit
    }
  }

  val onFocusQuickInputsFromDock = remember {
    { dockSlot: Int ->
      dockFocusRef.zone = HomeFocusZone.DOCK
      isDockZoneActiveState.value = true
      lastFocusedDockSlot = dockSlot.coerceIn(0, pageSize - 1)
      val targetQuickIdx = mapDockSlotToQuickIndex(lastFocusedDockSlot, currentQuickInputCount)
      runCatching { quickInputFocusRequesters[targetQuickIdx].requestFocus() }
      Unit
    }
  }

  val onFocusFirstQuickInput = remember {
    {
      dockFocusRef.zone = HomeFocusZone.DOCK
      isDockZoneActiveState.value = true
      val targetQuickIdx = mapDockSlotToQuickIndex(lastFocusedDockSlot, currentQuickInputCount)
      runCatching { quickInputFocusRequesters[targetQuickIdx].requestFocus() }
      Unit
    }
  }

  val onDockAppFocused = remember {
    { app: AppItem ->
      dockFocusRef.appId = app.id
      localBrowsingAppState.value = app
      if (!latestHoldingGroupBridge && !latestAllowCarouselBridge) {
        dockFocusRef.zone = HomeFocusZone.DOCK
        isDockZoneActiveState.value = true
        if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
          heroGroupState = HeroGroupState.APP_PREVIEW
        }
      }
      currentOnAppFocused(app)
    }
  }

  val onNextFooterPage = remember {
    {
      val next = (currentPageState + 1) % currentTotalPages
      allowDockBridgeFocus = true
      runCatching { dockBridgeFocusRequester.requestFocus() }
      pendingDockFocusIndex = 0
      dockTransitionTick++
      currentPage = next
      currentFavoritePages[next].firstOrNull()?.let {
        dockFocusRef.appId = it.id
        localBrowsingAppState.value = it
        currentOnAppFocused(it)
      }
      Unit
    }
  }

  // Use settledApp for header/carousel so dock Left/Right movement never recomposes other screen sections
  val previewApp = state.settledApp ?: state.favoriteApps.firstOrNull()
  val forceCameraHero = !state.settings.disableCamera && state.settings.cameraInsteadOfCarousel
  val forceYandexHero = state.settings.yandexInsteadOfCarousel
  val isCameraMode = !state.settings.disableCamera && (forceCameraHero || previewApp?.isCamera == true)
  val isYandexSplitMode = forceYandexHero && isCameraMode
  val canEnterCarousel = forceYandexHero || isCameraMode || state.activePreviews.isNotEmpty() || state.isCarouselLoading

  val onCarouselUpAction = remember(canEnterCarousel) {
    {
      when (currentLayoutId) {
        LayoutThemeId.STANDARD -> {
          if (latestHasPinnedSpecialHero &&
            (latestHeroGroupState == HeroGroupState.INNER_CONTROL ||
              latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER)
          ) {
            // Stay inside the active hero card until Back is pressed
            Unit
          } else {
            navigateUpToAppsTab()
          }
        }
        LayoutThemeId.CINEMA, LayoutThemeId.PRISM -> {
          dockFocusRef.zone = HomeFocusZone.DOCK
          isDockZoneActiveState.value = true
          returnToSelectedDockTile()
        }
        LayoutThemeId.HORIZON -> onFocusFirstQuickInput()
      }
    }
  }

  val onCarouselDownAction = remember {
    {
      when (currentLayoutId) {
        LayoutThemeId.STANDARD -> {
          if (latestHasPinnedSpecialHero &&
            (latestHeroGroupState == HeroGroupState.INNER_CONTROL ||
              latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER)
          ) {
            // Stay inside the active hero card until Back is pressed
            Unit
          } else {
            if (latestHasPinnedSpecialHero) {
              heroGroupState = HeroGroupState.APP_PREVIEW
              currentOnCarouselEntered()
            }
            onReturnToDockFromCarousel()
          }
        }
        LayoutThemeId.CINEMA, LayoutThemeId.PRISM -> onFocusFirstQuickInput()
        LayoutThemeId.HORIZON -> Unit
      }
    }
  }

  val onDockUpAction = remember(canEnterCarousel) {
    {
      when (currentLayoutId) {
        LayoutThemeId.STANDARD -> {
          when {
            latestHasPinnedSpecialHero &&
              latestHeroGroupState == HeroGroupState.APP_PREVIEW &&
              latestCanEnterPreviewCarousel -> {
              onFocusCarouselFromDock()
            }
            latestHasPinnedSpecialHero -> {
              focusInitialPinnedHero()
            }
            canEnterCarousel -> onFocusCarouselFromDock()
            else -> navigateUpToAppsTab()
          }
        }
        LayoutThemeId.CINEMA, LayoutThemeId.HORIZON, LayoutThemeId.PRISM -> navigateUpToAppsTab()
      }
      Unit
    }
  }

  val onDockDownAction = remember(canEnterCarousel) {
    { slot: Int ->
      when (currentLayoutId) {
        LayoutThemeId.STANDARD, LayoutThemeId.HORIZON -> onFocusQuickInputsFromDock(slot)
        LayoutThemeId.CINEMA, LayoutThemeId.PRISM -> {
          if (canEnterCarousel) onFocusCarouselFromDock() else onFocusQuickInputsFromDock(slot)
        }
      }
    }
  }

  val onQuickUpAction = remember(canEnterCarousel) {
    {
      when (currentLayoutId) {
        LayoutThemeId.STANDARD, LayoutThemeId.HORIZON -> returnToSelectedDockTile()
        LayoutThemeId.CINEMA, LayoutThemeId.PRISM -> {
          if (canEnterCarousel) onFocusCarouselFromDock() else returnToSelectedDockTile()
        }
      }
    }
  }

  val onQuickDownAction: (() -> Unit)? =
    when (layoutTheme.layoutId) {
      LayoutThemeId.STANDARD, LayoutThemeId.CINEMA, LayoutThemeId.PRISM -> null
      LayoutThemeId.HORIZON -> {
        if (canEnterCarousel) ({ onFocusCarouselFromDock() }) else null
      }
    }

  LaunchedEffect(returnFromTopBarTick) {
    if (returnFromTopBarTick > lastHandledTopBarReturnTick) {
      lastHandledTopBarReturnTick = returnFromTopBarTick
      when (currentLayoutId) {
        LayoutThemeId.STANDARD -> {
          if (latestHasPinnedSpecialHero && latestHeroGroupState == HeroGroupState.APP_PREVIEW) {
            if (latestCanEnterPreviewCarousel) {
              dockFocusRef.zone = HomeFocusZone.CAROUSEL
              isDockZoneActiveState.value = false
              restoreCarouselTick++
            } else {
              dockFocusRef.zone = HomeFocusZone.DOCK
              isDockZoneActiveState.value = true
              returnToSelectedDockTile()
            }
          } else if (latestHasPinnedSpecialHero) {
            if (latestHeroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE) {
              dockFocusRef.zone = HomeFocusZone.CAROUSEL
              isDockZoneActiveState.value = false
              requestRightCardOutlineFocus()
            } else if (latestHasPinnedCameraHero) {
              heroGroupState = HeroGroupState.CAMERA_FOCUSED
              dockFocusRef.zone = HomeFocusZone.CAROUSEL
              isDockZoneActiveState.value = false
              restoreCarouselTick++
            } else {
              heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
              dockFocusRef.zone = HomeFocusZone.CAROUSEL
              isDockZoneActiveState.value = false
              requestRightCardOutlineFocus()
            }
          } else if (forceYandexHero || isCameraMode || state.activePreviews.isNotEmpty()) {
            dockFocusRef.zone = HomeFocusZone.CAROUSEL
            isDockZoneActiveState.value = false
            if (forceYandexHero && !isCameraMode) restoreYandexTick++
            else restoreCarouselTick++
          } else {
            dockFocusRef.zone = HomeFocusZone.DOCK
            isDockZoneActiveState.value = true
            returnToSelectedDockTile()
          }
        }
        LayoutThemeId.CINEMA, LayoutThemeId.HORIZON, LayoutThemeId.PRISM -> {
          dockFocusRef.zone = HomeFocusZone.DOCK
          isDockZoneActiveState.value = true
          returnToSelectedDockTile()
        }
      }
    }
  }

  LaunchedEffect(isOverlayOpen) {
    val closed = wasOverlayOpen && !isOverlayOpen
    wasOverlayOpen = isOverlayOpen
    if (closed && state.activeTab == LauncherTab.HOME && currentLayoutId != LayoutThemeId.CINEMA) {
      if (pendingSourceMenuFocus) {
        sourceMenuClosedAtMs[0] = android.os.SystemClock.uptimeMillis()
        if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
          heroGroupState = HeroGroupState.APP_PREVIEW
        }
      }
      val inAppPreviewMode =
        !latestHasPinnedSpecialHero ||
          currentLayoutId != LayoutThemeId.STANDARD ||
          latestHeroGroupState == HeroGroupState.APP_PREVIEW ||
          pendingSourceMenuFocus
      if (dockFocusRef.zone == HomeFocusZone.CAROUSEL &&
        inAppPreviewMode &&
        currentIsCarouselLoading
      ) {
        allowCarouselBridgeFocus = true
        pendingCarouselFocusAfterLoad = true
        runCatching { carouselBridgeFocusRequester.requestFocus() }
        return@LaunchedEffect
      }
      // Restore immediately when closing the carousel source menu without dropping the bridge first,
      // so FocusManager never kicks focus onto the top "Главная" tab.
      if (pendingSourceMenuFocus && dockFocusRef.zone == HomeFocusZone.CAROUSEL && !currentIsCarouselLoading) {
        if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
          heroGroupState = HeroGroupState.APP_PREVIEW
        }
        pendingSourceMenuFocus = false
        pendingCarouselFocusAfterLoad = false
        enterCarouselTick++
        var waited = 0
        repeat(2) { withFrameNanos {} }
        while (carouselBridgeHasFocus && waited < 8) {
          withFrameNanos {}
          waited++
        }
        allowCarouselBridgeFocus = false
        return@LaunchedEffect
      }
      delay(60L)
      when (dockFocusRef.zone) {
        HomeFocusZone.CAROUSEL ->
          if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
            when (latestHeroGroupState) {
              HeroGroupState.RIGHT_CARD_OUTLINE -> requestRightCardOutlineFocus()
              HeroGroupState.RIGHT_CARD_INNER ->
                if (latestHasPinnedYandexHero && latestRightHeroPage == 0) restoreYandexTick++
                else restoreStatsTick++
              HeroGroupState.APP_PREVIEW -> {
                if (currentIsCarouselLoading) {
                  allowCarouselBridgeFocus = true
                  pendingCarouselFocusAfterLoad = true
                  runCatching { carouselBridgeFocusRequester.requestFocus() }
                } else if (pendingSourceMenuFocus) {
                  pendingSourceMenuFocus = false
                  pendingCarouselFocusAfterLoad = false
                  enterCarouselTick++
                  var waited = 0
                  repeat(2) { withFrameNanos {} }
                  while (carouselBridgeHasFocus && waited < 8) {
                    withFrameNanos {}
                    waited++
                  }
                  allowCarouselBridgeFocus = false
                } else {
                  restoreCarouselTick++
                  allowCarouselBridgeFocus = false
                }
              }
              else ->
                if (pendingSourceMenuFocus) {
                  heroGroupState = HeroGroupState.APP_PREVIEW
                  pendingSourceMenuFocus = false
                  pendingCarouselFocusAfterLoad = false
                  enterCarouselTick++
                  var waited = 0
                  repeat(2) { withFrameNanos {} }
                  while (carouselBridgeHasFocus && waited < 8) {
                    withFrameNanos {}
                    waited++
                  }
                  allowCarouselBridgeFocus = false
                } else {
                  restoreCarouselTick++
                }
            }
          } else {
            val showingPinnedYandexNow =
              forceYandexHero &&
                !isCameraMode &&
                (!latestHasPinnedSpecialHero || currentLayoutId != LayoutThemeId.STANDARD)
            if (showingPinnedYandexNow) {
              pendingSourceMenuFocus = false
              pendingCarouselFocusAfterLoad = false
              restoreYandexTick++
            } else if (isCameraMode || state.activePreviews.isNotEmpty()) {
              if (pendingSourceMenuFocus) {
                pendingSourceMenuFocus = false
                pendingCarouselFocusAfterLoad = false
                enterCarouselTick++
                var waited = 0
                repeat(2) { withFrameNanos {} }
                while (carouselBridgeHasFocus && waited < 8) {
                  withFrameNanos {}
                  waited++
                }
                allowCarouselBridgeFocus = false
              } else {
                restoreCarouselTick++
                allowCarouselBridgeFocus = false
              }
            } else if (!currentIsCarouselLoading) {
              pendingSourceMenuFocus = false
              pendingCarouselFocusAfterLoad = false
              allowCarouselBridgeFocus = false
              returnToSelectedDockTile()
            }
          }
        HomeFocusZone.DOCK -> returnToSelectedDockTile()
        HomeFocusZone.TOP_BAR -> Unit
      }
    }
  }

  LaunchedEffect(state.resumeFocusTick) {
    if (state.resumeFocusTick > lastHandledResumeTick) {
      lastHandledResumeTick = state.resumeFocusTick
      if (state.activeTab == LauncherTab.HOME && !isOverlayOpen && currentLayoutId != LayoutThemeId.CINEMA) {
        delay(80L)
        when (dockFocusRef.zone) {
          HomeFocusZone.CAROUSEL ->
            if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
              when (latestHeroGroupState) {
                HeroGroupState.RIGHT_CARD_OUTLINE -> requestRightCardOutlineFocus()
                HeroGroupState.RIGHT_CARD_INNER ->
                  if (latestHasPinnedYandexHero && latestRightHeroPage == 0) restoreYandexTick++
                  else restoreStatsTick++
                else -> restoreCarouselTick++
              }
            } else if (forceYandexHero || isCameraMode || state.activePreviews.isNotEmpty()) {
              if (forceYandexHero && !isCameraMode && !latestHasPinnedSpecialHero) restoreYandexTick++
              else restoreCarouselTick++
            } else {
              returnToSelectedDockTile()
            }
          HomeFocusZone.DOCK -> returnToSelectedDockTile()
          HomeFocusZone.TOP_BAR -> Unit
        }
      }
    }
  }

  // Keep carousel focus anchored inside the carousel area only while loading/switching apps
  LaunchedEffect(enterCarouselTick) {
    if (enterCarouselTick > 0 && state.isCarouselLoading) {
      withFrameNanos {}
      runCatching { carouselBridgeFocusRequester.requestFocus() }
    }
  }

  LaunchedEffect(state.isCarouselLoading, isCameraMode, state.settledApp?.id, state.activePreviews.size, isOverlayOpen) {
    if (state.activeTab != LauncherTab.HOME || currentLayoutId == LayoutThemeId.CINEMA) return@LaunchedEffect
    if (isOverlayOpen) {
      if (pendingSourceMenuFocus && state.isCarouselLoading && dockFocusRef.zone == HomeFocusZone.CAROUSEL) {
        allowCarouselBridgeFocus = true
        pendingCarouselFocusAfterLoad = true
      }
      return@LaunchedEffect
    }
    if (latestHasPinnedSpecialHero &&
      currentLayoutId == LayoutThemeId.STANDARD &&
      latestHeroGroupState != HeroGroupState.APP_PREVIEW &&
      !pendingSourceMenuFocus
    ) {
      allowCarouselBridgeFocus = false
      pendingCarouselFocusAfterLoad = false
      pendingSourceMenuFocus = false
      return@LaunchedEffect
    }
    val showingAppPreview =
      latestHasPinnedSpecialHero &&
        currentLayoutId == LayoutThemeId.STANDARD &&
        (latestHeroGroupState == HeroGroupState.APP_PREVIEW || pendingSourceMenuFocus)
    val showingPinnedYandexNow = forceYandexHero && !isCameraMode && !showingAppPreview
    if (state.isCarouselLoading) {
      if (dockFocusRef.zone == HomeFocusZone.CAROUSEL) {
        allowCarouselBridgeFocus = true
        pendingCarouselFocusAfterLoad = true
        withFrameNanos {}
        runCatching { carouselBridgeFocusRequester.requestFocus() }
      }
    } else if (dockFocusRef.zone == HomeFocusZone.CAROUSEL) {
      if (showingPinnedYandexNow || (isCameraMode && !showingAppPreview) || state.activePreviews.isNotEmpty() || (!state.settings.disableCamera && previewApp?.isCamera == true)) {
        // Wait 2 frames so AppVideoPreviewRow enters composition BEFORE enterCarouselTick/restoreCarouselTick fires
        withFrameNanos {}
        withFrameNanos {}
        if (pendingCarouselFocusAfterLoad || pendingSourceMenuFocus) {
          if (showingPinnedYandexNow) enterYandexTick++
          else enterCarouselTick++
          pendingCarouselFocusAfterLoad = false
          pendingSourceMenuFocus = false
        } else {
          if (showingPinnedYandexNow) restoreYandexTick++
          else restoreCarouselTick++
        }
        withFrameNanos {}
        withFrameNanos {}
        allowCarouselBridgeFocus = false
      } else {
        allowCarouselBridgeFocus = false
        pendingCarouselFocusAfterLoad = false
        pendingSourceMenuFocus = false
        dockFocusRef.zone = HomeFocusZone.DOCK
        isDockZoneActiveState.value = true
        returnToSelectedDockTile()
      }
    } else {
      allowCarouselBridgeFocus = false
      pendingCarouselFocusAfterLoad = false
      pendingSourceMenuFocus = false
    }
  }

  val activeLayoutIdNow = LocalViturLayoutTheme.current.layoutId
  val canOpenSourceMenu =
    state.activePreviewSources.size > 1 &&
      !(previewApp?.isCamera ?: false)
  val currentOnOpenSourceMenu by rememberUpdatedState(onOpenSourceMenu)
  val triggerOpenSourceMenu = remember {
    {
      if (latestHasPinnedSpecialHero && currentLayoutId == LayoutThemeId.STANDARD) {
        heroGroupState = HeroGroupState.APP_PREVIEW
      }
      dockFocusRef.zone = HomeFocusZone.CAROUSEL
      isDockZoneActiveState.value = false
      pendingSourceMenuFocus = true
      pendingCarouselFocusAfterLoad = false
      allowCarouselBridgeFocus = true
      runCatching { carouselBridgeFocusRequester.requestFocus() }
      currentOnOpenSourceMenu()
    }
  }
  if (activeLayoutIdNow == LayoutThemeId.CINEMA) {
    val isCompactMacOs = false
    val macVolume by systemVolumeFlow.collectAsStateWithLifecycle()
    val macYandex by yandexSmartHomeFlow.collectAsStateWithLifecycle()
    val macMonitor by systemMonitorFlow.collectAsStateWithLifecycle()
    val macCamRes by cameraResolutionFlow.collectAsStateWithLifecycle()
    val macState =
      remember(state, macVolume, macYandex, macMonitor, macCamRes) {
        state.copy(
          systemVolumePercent = macVolume,
          yandexSmartHome = macYandex,
          systemMonitor = macMonitor,
          cameraResolution = macCamRes,
        )
      }
    MacOsHomeContent(
      state = macState,
      appsTabFocusRequester = appsTabFocusRequester,
      returnFromTopBarTick = returnFromTopBarTick,
      isOverlayOpen = isOverlayOpen,
      onAppFocused = onAppFocused,
      onAppActivated = onAppActivated,
      onOpenTileConfig = onOpenTileConfig,
      onOpenAddTile = onOpenAddTile,
      onCarouselEntered = onCarouselEntered,
      onPreviewFocused = onPreviewFocused,
      onPreviewActivated = onPreviewActivated,
      onOpenCameraFullscreen = onOpenCameraFullscreen,
      onRetryCamera = onRetryCamera,
      onPrevCamera = onPrevCamera,
      onNextCamera = onNextCamera,
      quickInputsSlot = { onUp, _, _, canFocusInputs ->
        QuickInputsBar(
          hdmiInputs = visibleHdmiInputs,
          volumePercent = macVolume,
          isWifiConnected = state.isWifiConnected,
          wifiNetworkName = state.wifiNetworkName,
          quickInputFocusRequesters = quickInputFocusRequesters,
          canFocusInputs = canFocusInputs,
          onNavigateUp = onUp,
          onNavigateDown = null,
          onHdmiClick = onHdmiClick,
          onOpenHdmiConfig = onOpenHdmiConfig,
          onAdjustVolume = onAdjustVolume,
          onStopVolumeAdjust = onStopVolumeAdjust,
          onOpenWifiSettings = onOpenWifiSettings,
          isCompact = isCompactMacOs,
          isMacOsSlim = true,
        )
      },
      quickInputFocusRequesters = quickInputFocusRequesters,
      quickInputCount = quickInputCount,
      onAmbientArtworkChanged = { url, app -> onAmbientArtworkChanged(url, app, true) },
      onHomeBack = currentOnHomeBack,
      onOpenYandexSmartHome = onOpenYandexSmartHome,
      onRefreshYandex = onRefreshYandex,
      onSelectYandexRoom = onSelectYandexRoom,
      onToggleYandexDevice = onToggleYandexDevice,
      onChangeYandexBrightness = onChangeYandexBrightness,
      onRunYandexScenario = onRunYandexScenario,
      onRefreshSystemStats = onRefreshSystemStats,
      onBoostTv = onBoostTv,
      canOpenSourceMenu = canOpenSourceMenu,
      onOpenSourceMenu = currentOnOpenSourceMenu,
      spotlightBridgeFocusRequester = carouselBridgeFocusRequester,
      modifier = modifier,
    )
    return
  }

  if (activeLayoutIdNow == LayoutThemeId.PRISM) {
    val psVolume by systemVolumeFlow.collectAsStateWithLifecycle()
    val psYandex by yandexSmartHomeFlow.collectAsStateWithLifecycle()
    val psMonitor by systemMonitorFlow.collectAsStateWithLifecycle()
    val psCamRes by cameraResolutionFlow.collectAsStateWithLifecycle()
    val psState =
      remember(state, psVolume, psYandex, psMonitor, psCamRes) {
        state.copy(
          systemVolumePercent = psVolume,
          yandexSmartHome = psYandex,
          systemMonitor = psMonitor,
          cameraResolution = psCamRes,
        )
      }
    PlayStatoonHomeContent(
      state = psState,
      appsTabFocusRequester = appsTabFocusRequester,
      returnFromTopBarTick = returnFromTopBarTick,
      isOverlayOpen = isOverlayOpen,
      onAppFocused = onAppFocused,
      onAppActivated = onAppActivated,
      onOpenTileConfig = onOpenTileConfig,
      onOpenAddTile = onOpenAddTile,
      onCarouselEntered = onCarouselEntered,
      onPreviewFocused = onPreviewFocused,
      onPreviewActivated = onPreviewActivated,
      onOpenCameraFullscreen = onOpenCameraFullscreen,
      onRetryCamera = onRetryCamera,
      onPrevCamera = onPrevCamera,
      onNextCamera = onNextCamera,
      quickInputsSlot = { onUp, expandAsCards ->
        QuickInputsBar(
          hdmiInputs = visibleHdmiInputs,
          volumePercent = psVolume,
          isWifiConnected = state.isWifiConnected,
          wifiNetworkName = state.wifiNetworkName,
          quickInputFocusRequesters = quickInputFocusRequesters,
          onNavigateUp = onUp,
          onNavigateDown = null,
          onHdmiClick = onHdmiClick,
          onOpenHdmiConfig = onOpenHdmiConfig,
          onAdjustVolume = onAdjustVolume,
          onStopVolumeAdjust = onStopVolumeAdjust,
          onOpenWifiSettings = onOpenWifiSettings,
          isCompact = false,
          isPsTallCard = expandAsCards,
        )
      },
      quickInputFocusRequesters = quickInputFocusRequesters,
      quickInputCount = quickInputCount,
      onAmbientArtworkChanged = onAmbientArtworkChanged,
      onHomeBack = triggerHomeBackReset,
      onOpenYandexSmartHome = onOpenYandexSmartHome,
      onRefreshYandex = onRefreshYandex,
      onSelectYandexRoom = onSelectYandexRoom,
      onToggleYandexDevice = onToggleYandexDevice,
      onChangeYandexBrightness = onChangeYandexBrightness,
      onRunYandexScenario = onRunYandexScenario,
      canOpenSourceMenu = canOpenSourceMenu,
      onOpenSourceMenu = onOpenSourceMenu,
      modifier = modifier,
    )
    return
  }

  val showSpecialHeroNow =
    hasPinnedSpecialHeroInit &&
      (layoutTheme.layoutId != LayoutThemeId.STANDARD || heroGroupState != HeroGroupState.APP_PREVIEW)
  val showDockPlaceholderState =
    remember(
      showSpecialHeroNow,
      state.settledApp,
      state.focusedApp,
      state.isCarouselLoading,
      forceCameraHero,
      forceYandexHero,
      state.activePreviews,
    ) {
      derivedStateOf {
        val browsingApp = localBrowsingAppState.value ?: state.focusedApp
        shouldShowDockBrowsingPlaceholder(
          showSpecialHeroNow = showSpecialHeroNow,
          isDockZoneActive = isDockZoneActiveState.value,
          browsingApp = browsingApp,
          settledApp = state.settledApp,
          isCarouselLoading = state.isCarouselLoading,
          forceCameraHero = forceCameraHero,
          forceYandexHero = forceYandexHero,
          activePreviews = state.activePreviews,
        )
      }
    }

  val activeAmbientPreview =
    remember(state.activePreviews, state.focusedPreviewId) {
      state.activePreviews.firstOrNull { it.id == state.focusedPreviewId }
        ?: state.activePreviews.firstOrNull()
    }
  val activeAmbientUrl =
    activeAmbientPreview?.imageUrl?.takeIf { it.isNotBlank() }
      ?: activeAmbientPreview?.fallbackImageUrl?.takeIf { it.isNotBlank() }
  val hasAmbientPreviews = state.activePreviews.isNotEmpty()
  LaunchedEffect(activeAmbientUrl, previewApp?.id, hasAmbientPreviews) {
    delay(200L)
    if (showDockPlaceholderState.value) return@LaunchedEffect
    onAmbientArtworkChanged(activeAmbientUrl, previewApp, hasAmbientPreviews)
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompact = maxWidth < 680.dp
    var isHeroToCarouselSettling by remember { mutableStateOf(false) }
    var prevShowSpecialHero by remember { mutableStateOf(showSpecialHeroNow) }
    LaunchedEffect(showSpecialHeroNow) {
      val switchedToCarousel = prevShowSpecialHero && !showSpecialHeroNow
      prevShowSpecialHero = showSpecialHeroNow
      if (switchedToCarousel) {
        isHeroToCarouselSettling = true
        delay(260L)
        isHeroToCarouselSettling = false
      } else {
        isHeroToCarouselSettling = false
      }
    }
    val lockDockAndQuickInputs =
      hasPinnedSpecialHeroInit &&
        layoutTheme.layoutId == LayoutThemeId.STANDARD &&
        (heroGroupState == HeroGroupState.INNER_CONTROL ||
          heroGroupState == HeroGroupState.RIGHT_CARD_INNER ||
          holdingGroupBridgeFocus)

    val headerSlot: @Composable () -> Unit = {
      HeaderClockWeatherRow(
        focusedApp = previewApp,
        isCameraMode =
          if (showSpecialHeroNow) isCameraMode
          else !state.settings.disableCamera && previewApp?.isCamera == true,
        isYandexMode = showSpecialHeroNow && forceYandexHero,
        activeCameraTitle = state.activeCameraEntry?.title,
        activePreviewSources = state.activePreviewSources,
        activePreviewSourceId = state.activePreviewSourceId,
        weather = state.weather,
        isWifiConnected = state.isWifiConnected,
        isCompact = isCompact || layoutTheme.useCompactHeader,
      )
    }
    val heroSlot: @Composable (Modifier) -> Unit = { heroModifier ->
      Box(
        modifier = heroModifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.size(1.dp)
              .focusProperties {
                canFocus =
                  allowCarouselBridgeFocus ||
                    (state.isCarouselLoading && dockFocusRef.zone == HomeFocusZone.CAROUSEL)
              }
              .focusRequester(carouselBridgeFocusRequester)
              .onFocusChanged { carouselBridgeHasFocus = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (keyEvent.key) {
                    Key.DirectionUp -> {
                      if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                        onCarouselUpAction()
                      }
                      true
                    }
                    Key.DirectionDown -> {
                      if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                        onCarouselDownAction()
                      }
                      true
                    }
                    Key.Back -> {
                      allowCarouselBridgeFocus = false
                      pendingCarouselFocusAfterLoad = false
                      triggerHomeBackReset()
                      true
                    }
                    Key.DirectionLeft, Key.DirectionRight -> true
                    else -> false
                  }
                } else {
                  false
                }
              }
              .focusable()
        )

        val renderRightHeroPagerCard: @Composable (Boolean, Modifier) -> Unit = { hasYandexPage, cardMod ->
          RightHeroPagerCard(
            hasYandexPage = hasYandexPage,
            rightHeroPage = if (hasYandexPage) rightHeroPage else 1,
            isOutlineMode = showSpecialHeroNow && heroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE,
            isInnerMode = showSpecialHeroNow && heroGroupState == HeroGroupState.RIGHT_CARD_INNER,
            holdingBridgeFocus = showSpecialHeroNow && holdingGroupBridgeFocus,
            focusRequester = rightCardFocusRequester,
            onOutlineFocusChanged = { focused ->
              rightCardFocused = focused
              if (focused) {
                dockFocusRef.zone = HomeFocusZone.CAROUSEL
              }
            },
            onPageChange = { newPage -> rightHeroPage = newPage },
            onEnterInner = {
              holdingGroupBridgeFocus = true
              dockFocusRef.zone = HomeFocusZone.CAROUSEL
              heroGroupState = HeroGroupState.RIGHT_CARD_INNER
              enterRightInnerTick++
            },
            onNavigateLeftToCamera =
              if (isCameraMode) {
                {
                  runCatching { cameraHeroFocusRequester.requestFocus() }
                  heroGroupState = HeroGroupState.CAMERA_FOCUSED
                  dockFocusRef.zone = HomeFocusZone.CAROUSEL
                  enterCarouselTick++
                }
              } else {
                null
              },
            onNavigateUp = onCarouselUpAction,
            onNavigateDown = onCarouselDownAction,
            onBackFromOutline = {
              if (hasYandexPage && rightHeroPage == 1) {
                rightHeroPage = 0
              } else if (isCameraMode) {
                runCatching { cameraHeroFocusRequester.requestFocus() }
                heroGroupState = HeroGroupState.CAMERA_FOCUSED
                dockFocusRef.zone = HomeFocusZone.CAROUSEL
                enterCarouselTick++
              } else {
                triggerHomeBackReset()
              }
            },
            modifier = cardMod,
            yandexContent = {
              val yandexState by yandexSmartHomeFlow.collectAsStateWithLifecycle()
              HomeYandexSmartHomePanel(
                state = yandexState,
                isSplitMode = isCameraMode,
                isCompact = isCompact,
                enterTick = enterYandexTick,
                restoreTick = restoreYandexTick,
                onOpenDialog = onOpenYandexSmartHome,
                onRefresh = onRefreshYandex,
                onSelectRoom = onSelectYandexRoom,
                onToggleDevice = onToggleYandexDevice,
                onChangeBrightness = onChangeYandexBrightness,
                onRunScenario = onRunYandexScenario,
                onNavigateUp = onCarouselUpAction,
                onNavigateDown = onCarouselDownAction,
                onNavigateLeft = null,
                onHomeBack = { exitRightInnerToOutline() },
                onPanelFocusChanged = onCarouselFocusChanged,
                showPageIndicator = true,
                activePageIndex = 0,
                suppressOuterBorder = true,
                lockNavigationInside = true,
                isVisible = showSpecialHeroNow && rightHeroPage == 0,
                modifier = Modifier.fillMaxSize(),
              )
            },
            statsContent = {
              val monitorState by systemMonitorFlow.collectAsStateWithLifecycle()
              HomeSystemStatsBoostPanel(
                snapshot = monitorState.snapshot,
                isBoosting = monitorState.isCleaningRam || monitorState.isClearingCovers,
                boostCompleteTick = monitorState.homeBoostCompleteTick,
                lastFreedBytes = monitorState.lastHomeBoostFreedBytes,
                isCompact = isCompact,
                enterTick = enterStatsTick,
                restoreTick = restoreStatsTick,
                onRefresh = onRefreshSystemStats,
                onBoost = onBoostTv,
                onNavigateUp = onCarouselUpAction,
                onNavigateDown = onCarouselDownAction,
                onNavigateLeft = null,
                onHomeBack = { exitRightInnerToOutline() },
                onPanelFocusChanged = onCarouselFocusChanged,
                showPageIndicator = hasYandexPage,
                activePageIndex = 1,
                suppressOuterBorder = true,
                lockNavigationInside = true,
                isVisible = showSpecialHeroNow && (!hasYandexPage || rightHeroPage == 1),
                modifier = Modifier.fillMaxSize(),
              )
            },
          )
        }

        // Keep pinned Camera + Smart Home hero permanently mounted when enabled so switching to Favorites
        // and returning via Back/Home pauses/resumes in <1ms without ExoPlayer/MediaCodec/View teardown.
        if (hasPinnedSpecialHeroInit) {
          val latestShowSpecialHero by rememberUpdatedState(showSpecialHeroNow)
          Box(
            modifier =
              Modifier.fillMaxSize()
                .zIndex(if (showSpecialHeroNow) 1f else 0f)
                .graphicsLayer { alpha = if (showSpecialHeroNow) 1f else 0f }
                .focusProperties {
                  enter = {
                    if (latestShowSpecialHero) FocusRequester.Default else FocusRequester.Cancel
                  }
                }
                .focusGroup(),
          ) {
            when {
              hasPinnedCameraHero && hasPinnedYandexHero -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("home_yandex_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    val liveCamRes by cameraResolutionFlow.collectAsStateWithLifecycle()
                    CameraPreviewHero(
                      cameraResolution = liveCamRes,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      pauseStream = !showSpecialHeroNow || isOverlayOpen,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = if (showSpecialHeroNow) enterCarouselTick else 0,
                      restoreCarouselTick = if (showSpecialHeroNow) restoreCarouselTick else 0,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onCarouselUpAction,
                      onReturnToDock = onCarouselDownAction,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = onCarouselFocusChanged,
                      isCompact = isCompact,
                      isSplitCompact = true,
                      isCameraFocused = showSpecialHeroNow && heroGroupState == HeroGroupState.CAMERA_FOCUSED,
                      isInnerControlActive = showSpecialHeroNow && heroGroupState == HeroGroupState.INNER_CONTROL,
                      onEnterInnerControl = {
                        heroGroupState = HeroGroupState.INNER_CONTROL
                      },
                      onExitInnerControl = {
                        heroGroupState = HeroGroupState.CAMERA_FOCUSED
                        enterCarouselTick++
                      },
                      onExitCameraFocus = null,
                      onNavigateRight = {
                        rightHeroPage = 0
                        heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
                        dockFocusRef.zone = HomeFocusZone.CAROUSEL
                        rightCardFocusTick++
                      },
                      focusRequester = cameraHeroFocusRequester,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  renderRightHeroPagerCard(true, Modifier.weight(1f).fillMaxHeight())
                }
              }
              hasPinnedYandexHero -> {
                renderRightHeroPagerCard(
                  true,
                  Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
                )
              }
              else -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("home_camera_stats_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    val liveCamRes by cameraResolutionFlow.collectAsStateWithLifecycle()
                    CameraPreviewHero(
                      cameraResolution = liveCamRes,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      pauseStream = !showSpecialHeroNow || isOverlayOpen,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = if (showSpecialHeroNow) enterCarouselTick else 0,
                      restoreCarouselTick = if (showSpecialHeroNow) restoreCarouselTick else 0,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onCarouselUpAction,
                      onReturnToDock = onCarouselDownAction,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = onCarouselFocusChanged,
                      isCompact = isCompact,
                      isSplitCompact = true,
                      isCameraFocused = showSpecialHeroNow && heroGroupState == HeroGroupState.CAMERA_FOCUSED,
                      isInnerControlActive = showSpecialHeroNow && heroGroupState == HeroGroupState.INNER_CONTROL,
                      onEnterInnerControl = {
                        heroGroupState = HeroGroupState.INNER_CONTROL
                      },
                      onExitInnerControl = {
                        heroGroupState = HeroGroupState.CAMERA_FOCUSED
                        enterCarouselTick++
                      },
                      onExitCameraFocus = null,
                      onNavigateRight = {
                        rightHeroPage = 1
                        heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
                        dockFocusRef.zone = HomeFocusZone.CAROUSEL
                        rightCardFocusTick++
                      },
                      focusRequester = cameraHeroFocusRequester,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  renderRightHeroPagerCard(false, Modifier.weight(1f).fillMaxHeight())
                }
              }
            }
          }
        }

        if (!showSpecialHeroNow) {
          IsolatedDockHeroFrame(
            showPlaceholderState = showDockPlaceholderState,
            localBrowsingAppState = localBrowsingAppState,
            fallbackApp = state.focusedApp,
            isCompact = isCompact,
            alignBottom = layoutTheme.layoutId == LayoutThemeId.STANDARD,
          ) {
            when {
              !state.settings.disableCamera && previewApp?.isCamera == true -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("home_camera_stats_dock_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    val liveCamRes by cameraResolutionFlow.collectAsStateWithLifecycle()
                    DockSettledCameraHero(
                      cameraResolution = liveCamRes,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      isOverlayOpen = isOverlayOpen,
                      showPlaceholderState = showDockPlaceholderState,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = enterCarouselTick,
                      restoreCarouselTick = restoreCarouselTick,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onCarouselUpAction,
                      onReturnToDock = onCarouselDownAction,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = onCarouselFocusChanged,
                      isCompact = isCompact,
                      isSplitCompact = true,
                      onNavigateRight = { enterStatsTick++ },
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  val liveMonitor by systemMonitorFlow.collectAsStateWithLifecycle()
                  HomeSystemStatsBoostPanel(
                    snapshot = liveMonitor.snapshot,
                    isBoosting = liveMonitor.isCleaningRam || liveMonitor.isClearingCovers,
                    boostCompleteTick = liveMonitor.homeBoostCompleteTick,
                    lastFreedBytes = liveMonitor.lastHomeBoostFreedBytes,
                    isCompact = isCompact,
                    enterTick = enterStatsTick,
                    restoreTick = restoreStatsTick,
                    onRefresh = onRefreshSystemStats,
                    onBoost = onBoostTv,
                    onNavigateUp = onCarouselUpAction,
                    onNavigateDown = onCarouselDownAction,
                    onNavigateLeft = { enterCarouselTick++ },
                    onHomeBack = triggerHomeBackReset,
                    onPanelFocusChanged = onCarouselFocusChanged,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
              state.isCarouselLoading && state.activePreviews.isEmpty() -> {
                PreviewSkeletonRow(
                  isCompact = isCompact,
                  alignBottom = layoutTheme.layoutId == LayoutThemeId.STANDARD,
                )
              }
              else -> {
                AppVideoPreviewRow(
                  previews = state.activePreviews,
                  focusedPreviewId = state.focusedPreviewId,
                  autoplayEnabled = state.settings.autoplayVideoPreviews,
                  enterCarouselTick = enterCarouselTick,
                  restoreCarouselTick = restoreCarouselTick,
                  homeResetTick = state.homeResetTick,
                  onPreviewFocused = onPreviewFocused,
                  onPreviewActivated = onPreviewActivated,
                  onNavigateUpToTopBar = onCarouselUpAction,
                  onReturnToDock = onCarouselDownAction,
                  onHomeBack = triggerHomeBackReset,
                  onCarouselFocusChanged = onCarouselFocusChanged,
                  canOpenSourceMenu = canOpenSourceMenu,
                  onOpenSourceMenu = triggerOpenSourceMenu,
                  alignBottom = layoutTheme.layoutId == LayoutThemeId.STANDARD,
                  deferInitialNetworkLoad = isHeroToCarouselSettling,
                  isLoading = state.isCarouselLoading,
                  isCompact = isCompact,
                )
              }
            }
          }
        }
      }
    }
    val dockSlot: @Composable () -> Unit = {
      FavoritesDockBar(
        pageItems = pageItems,
        settledAppId = state.settledApp?.id,
        currentPage = currentPage,
        totalPages = totalPages,
        showAddTileButton = currentPage == totalPages - 1 && pageItems.size < pageSize,
        downRoutesToQuickInputs =
          layoutTheme.layoutId == LayoutThemeId.STANDARD ||
            layoutTheme.layoutId == LayoutThemeId.HORIZON,
        canFocusTiles = !lockDockAndQuickInputs && !allowCarouselBridgeFocus,
        dockFocusRequesters = dockFocusRequesters,
        dockBridgeFocusRequester = dockBridgeFocusRequester,
        allowDockBridgeFocus = allowDockBridgeFocus,
        quickInputFocusRequesters = quickInputFocusRequesters,
        quickInputCount = quickInputCount,
        onPageChange = onDockPageChange,
        onFocusUpFromDock = onDockUpAction,
        onFocusDownFromDock = onDockDownAction,
        onDockSlotFocused = { lastFocusedDockSlot = it },
        onDockFocusChanged = { focused ->
          if (focused) {
            dockFocusRef.zone = HomeFocusZone.DOCK
            isDockZoneActiveState.value = true
          }
        },
        onAppFocused = onDockAppFocused,
        onAppActivated = onAppActivated,
        onOpenTileConfig = onOpenTileConfig,
        onOpenAddTile = onOpenAddTile,
        isCompact = isCompact,
      )
    }
    val quickInputsSlot: @Composable () -> Unit = {
      val liveVolume by systemVolumeFlow.collectAsStateWithLifecycle()
      QuickInputsBar(
        hdmiInputs = visibleHdmiInputs,
        volumePercent = liveVolume,
        isWifiConnected = state.isWifiConnected,
        wifiNetworkName = state.wifiNetworkName,
        quickInputFocusRequesters = quickInputFocusRequesters,
        canFocusInputs = !lockDockAndQuickInputs,
        onNavigateUp = onQuickUpAction,
        onNavigateDown = onQuickDownAction,
        onHdmiClick = onHdmiClick,
        onOpenHdmiConfig = onOpenHdmiConfig,
        onAdjustVolume = onAdjustVolume,
        onStopVolumeAdjust = onStopVolumeAdjust,
        onOpenWifiSettings = onOpenWifiSettings,
        isCompact = isCompact,
      )
    }

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      when (layoutTheme.layoutId) {
        LayoutThemeId.STANDARD -> {
          headerSlot()
          Spacer(modifier = Modifier.height(10.dp))
          heroSlot(Modifier.weight(1f))
          Spacer(modifier = Modifier.height(10.dp))
          dockSlot()
          Spacer(modifier = Modifier.height(6.dp))
          quickInputsSlot()
        }
        LayoutThemeId.CINEMA -> {
          dockSlot()
          Spacer(modifier = Modifier.height(8.dp))
          headerSlot()
          Spacer(modifier = Modifier.height(4.dp))
          heroSlot(Modifier.weight(1f))
          Spacer(modifier = Modifier.height(8.dp))
          quickInputsSlot()
        }
        LayoutThemeId.PRISM -> {
          dockSlot()
          Spacer(modifier = Modifier.height(10.dp))
          headerSlot()
          Spacer(modifier = Modifier.height(6.dp))
          heroSlot(Modifier.weight(1f))
          Spacer(modifier = Modifier.height(10.dp))
          quickInputsSlot()
        }
        LayoutThemeId.HORIZON -> {
          headerSlot()
          Spacer(modifier = Modifier.height(6.dp))
          dockSlot()
          Spacer(modifier = Modifier.height(6.dp))
          quickInputsSlot()
          Spacer(modifier = Modifier.height(8.dp))
          heroSlot(Modifier.weight(1f))
        }
      }

      if (layoutTheme.layoutId != LayoutThemeId.STANDARD) {
        Spacer(modifier = Modifier.height(6.dp))

        FooterHintRow(
          currentPage = currentPage,
          totalPages = totalPages,
          onNextPage = onNextFooterPage,
        )
      }
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun RightHeroPagerCard(
  hasYandexPage: Boolean,
  rightHeroPage: Int,
  isOutlineMode: Boolean,
  isInnerMode: Boolean,
  holdingBridgeFocus: Boolean,
  focusRequester: FocusRequester,
  onOutlineFocusChanged: (Boolean) -> Unit,
  onPageChange: (Int) -> Unit,
  onEnterInner: () -> Unit,
  onNavigateLeftToCamera: (() -> Unit)?,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  onBackFromOutline: () -> Unit,
  modifier: Modifier = Modifier,
  yandexContent: @Composable () -> Unit,
  statsContent: @Composable () -> Unit,
) {
  val colors = ViturTheme.colors
  val cardShape = RoundedCornerShape(16.dp)
  var outlineFocused by remember { mutableStateOf(false) }
  var outlineFocusGainedTimestamp by remember { mutableLongStateOf(0L) }

  val latestHasYandexPage by rememberUpdatedState(hasYandexPage)
  val latestRightHeroPage by rememberUpdatedState(rightHeroPage)
  val latestIsOutlineMode by rememberUpdatedState(isOutlineMode)
  val latestHoldingBridge by rememberUpdatedState(holdingBridgeFocus)
  val latestCanEnterInner by rememberUpdatedState(isInnerMode || holdingBridgeFocus)
  val latestOnOutlineFocusChanged by rememberUpdatedState(onOutlineFocusChanged)
  val latestOnPageChange by rememberUpdatedState(onPageChange)
  val latestOnEnterInner by rememberUpdatedState(onEnterInner)
  val latestOnNavigateLeft by rememberUpdatedState(onNavigateLeftToCamera)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val latestOnNavigateDown by rememberUpdatedState(onNavigateDown)
  val latestOnBackFromOutline by rememberUpdatedState(onBackFromOutline)

  val pageToShow = if (hasYandexPage) rightHeroPage.coerceIn(0, 1) else 1
  val isOutlineActive = isOutlineMode && outlineFocused

  val borderColor =
    when {
      isOutlineActive -> colors.borderFocus
      isInnerMode -> colors.borderFocus.copy(alpha = 0.72f)
      else -> colors.borderSubtle
    }
  val borderWidth =
    when {
      isOutlineActive -> 3.dp
      isInnerMode -> 2.dp
      else -> 1.5.dp
    }

  BackHandler(enabled = isOutlineMode && outlineFocused) {
    latestOnBackFromOutline()
  }

  Box(
    modifier =
      modifier
        .clip(cardShape)
        .background(colors.surfaceGlass, cardShape)
        .border(width = borderWidth, color = borderColor, shape = cardShape)
        .testTag("home_right_hero_pager_card"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clipToBounds()
          .focusGroup()
          .focusProperties {
            canFocus = false
            enter = {
              if (latestCanEnterInner) FocusRequester.Default else FocusRequester.Cancel
            }
          },
    ) {
      if (!hasYandexPage || pageToShow == 1) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .focusGroup()
              .focusProperties {
                canFocus = false
                enter = {
                  if (latestCanEnterInner) FocusRequester.Default
                  else FocusRequester.Cancel
                }
              },
        ) {
          statsContent()
        }
      } else {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .focusGroup()
              .focusProperties {
                canFocus = false
                enter = {
                  if (latestCanEnterInner) FocusRequester.Default
                  else FocusRequester.Cancel
                }
              },
        ) {
          yandexContent()
        }
      }
    }

    Box(
      modifier =
        Modifier.matchParentSize()
          .zIndex(if (isOutlineMode || holdingBridgeFocus) 2f else 0f)
          .focusRequester(focusRequester)
          .focusProperties { canFocus = isOutlineMode || holdingBridgeFocus }
          .onFocusChanged {
            val gained = !outlineFocused && it.isFocused
            outlineFocused = it.isFocused
            if (gained) {
              outlineFocusGainedTimestamp = SystemClock.uptimeMillis()
            }
            latestOnOutlineFocusChanged(it.isFocused)
          }
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val nativeCode = keyEvent.nativeKeyEvent.keyCode
            val isBackKey =
              k == Key.Back ||
                k == Key.Escape ||
                nativeCode == AndroidKeyEvent.KEYCODE_BACK
            if (isBackKey) {
              if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                latestOnBackFromOutline()
              }
              return@onPreviewKeyEvent true
            }

            if (!latestIsOutlineMode && !latestHoldingBridge) {
              return@onPreviewKeyEvent false
            }

            val isSelect =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            if (isSelect) {
              if (keyEvent.type == KeyEventType.KeyDown &&
                keyEvent.nativeKeyEvent.repeatCount == 0 &&
                latestIsOutlineMode &&
                SystemClock.uptimeMillis() - outlineFocusGainedTimestamp >= 120L
              ) {
                latestOnEnterInner()
              }
              return@onPreviewKeyEvent true
            }

            if (keyEvent.type != KeyEventType.KeyDown) {
              return@onPreviewKeyEvent false
            }

            when (k) {
              Key.DirectionRight -> {
                if (latestHasYandexPage && latestRightHeroPage == 0) {
                  latestOnPageChange(1)
                }
                true
              }
              Key.DirectionLeft -> {
                if (latestHasYandexPage && latestRightHeroPage == 1) {
                  latestOnPageChange(0)
                } else {
                  latestOnNavigateLeft?.invoke()
                }
                true
              }
              Key.DirectionUp -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnNavigateUp()
                }
                true
              }
              Key.DirectionDown -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnNavigateDown()
                }
                true
              }
              else -> false
            }
          }
          .focusable()
          .then(
            if (isOutlineMode) {
              Modifier.pointerInput(Unit) {
                detectTapGestures(onTap = { latestOnEnterInner() })
              }
            } else {
              Modifier
            }
          )
          .testTag("home_right_hero_outline_node"),
    )
  }
}

@Composable
private fun HeaderClockWeatherRow(
  focusedApp: AppItem?,
  isCameraMode: Boolean,
  isYandexMode: Boolean = false,
  activeCameraTitle: String?,
  activePreviewSources: List<PreviewSourceOption>,
  activePreviewSourceId: String,
  weather: WeatherInfo,
  isWifiConnected: Boolean,
  isCompact: Boolean,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isRandomBg = LocalIsRandomWallpaperActive.current
  val isStandardTheme = layoutTheme.layoutId == LayoutThemeId.STANDARD
  val isPsStyle = layoutTheme.isPlayStationStyle
  val textShadow =
    remember(isRandomBg) {
      if (isRandomBg) Shadow(color = Color(0xF0000000), offset = Offset(0f, 2f), blurRadius = 0f)
      else null
    }
  val tempSign = if (weather.temperatureCelsius > 0) "+" else ""
  val weatherSummary = "${weather.city} $tempSign${weather.temperatureCelsius}° ${weather.conditionText}"
  val sourceLabel =
    activePreviewSources.firstOrNull { it.id == activePreviewSourceId }?.label
  val useInlineAppHeadline = !isYandexMode && !isCameraMode && !isPsStyle
  val headlineText =
    when {
      isYandexMode && isCameraMode -> "Камеры и Умный дом"
      isYandexMode -> "Умный дом Яндекс"
      isCameraMode && isPsStyle -> activeCameraTitle?.takeIf { it.isNotBlank() } ?: "Камеры"
      isCameraMode -> "Camera"
      isPsStyle -> focusedApp?.title ?: "PlayStatoon"
      else -> focusedApp?.title ?: "Vitur TV"
    }
  val inlineSourceTail =
    if (useInlineAppHeadline && focusedApp != null) {
      sourceLabel?.takeIf { it.isNotBlank() } ?: focusedApp.categoryLabel.takeIf { it.isNotBlank() }
    } else {
      null
    }
  val subtitle =
    when {
      useInlineAppHeadline -> ""
      isYandexMode && isCameraMode -> "Видеонаблюдение и управление устройствами"
      isYandexMode -> "Сценарии и устройства Яндекс на главном экране"
      isCameraMode && !activeCameraTitle.isNullOrBlank() ->
        if (isPsStyle) "PLAYSTATOON • Видеонаблюдение" else "Видеонаблюдение • $activeCameraTitle"
      isCameraMode ->
        if (isPsStyle) "PLAYSTATOON • Прямой эфир" else "Видеонаблюдение в реальном времени"
      focusedApp == null -> if (isPsStyle) "PLAYSTATOON" else ""
      isPsStyle -> {
        val tail = sourceLabel?.takeIf { it.isNotBlank() } ?: focusedApp.categoryLabel
        if (tail.isNotBlank()) "PLAYSTATOON • $tail" else "PLAYSTATOON"
      }
      else -> ""
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Bottom,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      val headlineStyle =
        (if (isCompact) MaterialTheme.typography.headlineMedium
        else MaterialTheme.typography.headlineLarge)
          .copy(shadow = textShadow)
      if (useInlineAppHeadline && !inlineSourceTail.isNullOrBlank()) {
        val annotatedHeadline =
          remember(
            headlineText,
            inlineSourceTail,
            isCompact,
            colors.textPrimary,
            colors.textSecondary,
            isRandomBg,
          ) {
            buildAnnotatedString {
              append(headlineText)
              withStyle(
                SpanStyle(
                  color =
                    if (isRandomBg) Color.White.copy(alpha = 0.86f)
                    else colors.textSecondary.copy(alpha = 0.82f),
                  fontSize = if (isCompact) 14.sp else 17.sp,
                  fontWeight = FontWeight.Medium,
                )
              ) {
                append("  •  $inlineSourceTail")
              }
            }
          }
        Text(
          text = annotatedHeadline,
          color = if (isRandomBg) Color.White else colors.textPrimary,
          style = headlineStyle,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      } else {
        Text(
          text = headlineText,
          color = if (isRandomBg) Color.White else colors.textPrimary,
          style = headlineStyle,
          fontWeight = if (isPsStyle) FontWeight.Bold else FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (subtitle.isNotBlank()) {
        Text(
          text = subtitle,
          color =
            when {
              isPsStyle -> Color(0xFFBFDBFE)
              isRandomBg -> Color(0xFFE2E8F0)
              else -> colors.textSecondary
            },
          style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
          letterSpacing = if (isPsStyle) 0.6.sp else 0.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    LiveClockAndWeather(
      weather = weather,
      weatherSummary = weatherSummary,
      isWifiConnected = isWifiConnected,
      isCompact = isCompact,
      isStandardTheme = isStandardTheme,
      isRandomBackdrop = isRandomBg,
    )
  }
}

@Composable
private fun LiveClockAndWeather(
  weather: WeatherInfo,
  weatherSummary: String,
  isWifiConnected: Boolean,
  isCompact: Boolean,
  isStandardTheme: Boolean,
  isRandomBackdrop: Boolean,
) {
  val colors = ViturTheme.colors
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(15_000L)
    }
  }

  val ruLocale = remember { Locale.forLanguageTag("ru-RU") }
  val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }
  val dateFormatter = remember(ruLocale) { SimpleDateFormat("EEE, d MMMM", ruLocale) }
  val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
  val dateText = remember(nowMillis) { dateFormatter.format(Date(nowMillis)).lowercase(ruLocale) }
  val textShadow =
    remember(isRandomBackdrop) {
      if (isRandomBackdrop) Shadow(color = Color(0xF0000000), offset = Offset(0f, 2f), blurRadius = 0f)
      else null
    }

  val clockSize =
    when {
      isStandardTheme && isCompact -> 32.sp
      isStandardTheme -> 46.sp
      isCompact -> 26.sp
      else -> 36.sp
    }
  val dateFontSize =
    when {
      isStandardTheme && isCompact -> 13.sp
      isStandardTheme -> 15.sp
      else -> 12.sp
    }

  val content: @Composable () -> Unit = {
    Column(horizontalAlignment = Alignment.End) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isStandardTheme) 12.dp else 10.dp),
      ) {
        if (!isWifiConnected) {
          Box(
            modifier =
              Modifier.size(if (isCompact) 38.dp else 46.dp)
                .background(colors.liveRed.copy(alpha = 0.22f), CircleShape)
                .border(1.5.dp, colors.liveRed.copy(alpha = 0.88f), CircleShape)
                .testTag("wifi_disconnected_badge"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.WifiOff,
              contentDescription = "Нет подключения по Wi-Fi",
              tint = colors.liveRed,
              modifier = Modifier.size(if (isCompact) 22.dp else 28.dp),
            )
          }
        }

        Text(
          text = timeText,
          color = if (isRandomBackdrop) Color.White else colors.textPrimary,
          fontSize = clockSize,
          fontWeight = if (isRandomBackdrop) FontWeight.Normal else FontWeight.Light,
          letterSpacing = (-0.5).sp,
          style = MaterialTheme.typography.displaySmall.copy(shadow = textShadow),
        )

        LargeWeatherIndicator(
          weather = weather,
          isCompact = isCompact,
          isStandardTheme = isStandardTheme,
          isRandomBackdrop = isRandomBackdrop,
        )
      }

      Text(
        text = "$dateText  •  $weatherSummary",
        color = if (isRandomBackdrop) Color(0xFFF1F5F9) else colors.textSecondary,
        style =
          MaterialTheme.typography.bodyMedium.copy(
            fontSize = dateFontSize,
            fontWeight = if (isStandardTheme || isRandomBackdrop) FontWeight.Medium else FontWeight.Normal,
            shadow = textShadow,
          ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  val layoutTheme = LocalViturLayoutTheme.current
  val dockAlpha = if (layoutTheme.dockShowContainer) layoutTheme.dockContainerAlpha else 0.42f
  val dockBorderColor =
    if (layoutTheme.layoutId == LayoutThemeId.STANDARD) {
      Color.White.copy(alpha = 0.16f)
    } else {
      colors.borderSubtle.copy(alpha = 0.45f)
    }

  if (isRandomBackdrop) {
    val clockShape = layoutTheme.dockShape
    Box(
      modifier =
        Modifier.background(colors.surfaceGlass.copy(alpha = dockAlpha), clockShape)
          .border(1.dp, dockBorderColor, clockShape)
          .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
      content()
    }
  } else {
    content()
  }
}

@Composable
private fun LargeWeatherIndicator(
  weather: WeatherInfo,
  isCompact: Boolean,
  isStandardTheme: Boolean = false,
  isRandomBackdrop: Boolean = false,
) {
  val colors = ViturTheme.colors
  val condition = weather.conditionText.lowercase()
  val (icon, iconTint, bgGlow) =
    when {
      condition.contains("ясно") || condition.contains("солн") ->
        Triple(Icons.Rounded.WbSunny, Color(0xFFFBBF24), Color(0x33FBBF24))
      condition.contains("снег") || condition.contains("мороз") || condition.contains("метел") ->
        Triple(Icons.Rounded.AcUnit, Color(0xFF67E8F9), Color(0x3367E8F9))
      condition.contains("дожд") || condition.contains("ливень") || condition.contains("морос") ->
        Triple(Icons.Rounded.WaterDrop, Color(0xFF38BDF8), Color(0x3338BDF8))
      condition.contains("гроз") ->
        Triple(Icons.Rounded.Thunderstorm, Color(0xFFF59E0B), Color(0x33F59E0B))
      condition.contains("малооблачно") || condition.contains("перемен") ->
        Triple(Icons.Rounded.WbCloudy, Color(0xFFFDE047), Color(0x3338BDF8))
      else ->
        Triple(Icons.Rounded.Cloud, Color(0xFFBAE6FD), Color(0x3338BDF8))
    }

  val sign = if (weather.temperatureCelsius > 0) "+" else ""
  val circleSize =
    when {
      isStandardTheme && isCompact -> 32.dp
      isStandardTheme -> 40.dp
      isCompact -> 28.dp
      else -> 34.dp
    }
  val iconSize =
    when {
      isStandardTheme && isCompact -> 22.dp
      isStandardTheme -> 28.dp
      isCompact -> 20.dp
      else -> 26.dp
    }
  val tempFontSize =
    when {
      isStandardTheme && isCompact -> 21.sp
      isStandardTheme -> 28.sp
      isCompact -> 18.sp
      else -> 24.sp
    }

  val weatherShape = RoundedCornerShape(14.dp)
  Row(
    modifier =
      Modifier.padding(start = 4.dp)
        .background(
          color = if (isRandomBackdrop) colors.surfaceGlass.copy(alpha = 0.56f) else colors.surfaceGlass,
          shape = weatherShape,
        )
        .border(
          width = 1.dp,
          color =
            if (isRandomBackdrop) Color.White.copy(alpha = 0.18f)
            else iconTint.copy(alpha = 0.45f),
          shape = weatherShape,
        )
        .padding(
          horizontal = if (isStandardTheme) 12.dp else 10.dp,
          vertical = if (isStandardTheme) 6.dp else 5.dp,
        )
        .testTag("large_weather_indicator"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier.size(circleSize)
          .clip(CircleShape)
          .background(bgGlow),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = weather.conditionText,
        tint = iconTint,
        modifier = Modifier.size(iconSize),
      )
    }
    Text(
      text = "$sign${weather.temperatureCelsius}°",
      color = if (isRandomBackdrop) Color.White else colors.textPrimary,
      fontSize = tempFontSize,
      fontWeight = FontWeight.Medium,
    )
  }
}

internal fun mapDockSlotToQuickIndex(dockSlot: Int, quickInputCount: Int): Int {
  if (quickInputCount <= 1) return 0
  val normalized = dockSlot.coerceIn(0, 5) / 5f
  return (normalized * (quickInputCount - 1)).roundToInt().coerceIn(0, quickInputCount - 1)
}

@Composable
private fun FavoritesDockBar(
  pageItems: List<AppItem>,
  settledAppId: String?,
  currentPage: Int,
  totalPages: Int,
  showAddTileButton: Boolean,
  downRoutesToQuickInputs: Boolean,
  canFocusTiles: Boolean = true,
  dockFocusRequesters: List<FocusRequester>,
  dockBridgeFocusRequester: FocusRequester,
  allowDockBridgeFocus: Boolean,
  quickInputFocusRequesters: List<FocusRequester>,
  quickInputCount: Int,
  onPageChange: (newPage: Int, focusIndex: Int) -> Unit,
  onFocusUpFromDock: () -> Unit,
  onFocusDownFromDock: (Int) -> Unit,
  onDockSlotFocused: (Int) -> Unit,
  onDockFocusChanged: (Boolean) -> Unit = {},
  onAppFocused: (AppItem) -> Unit,
  onAppActivated: (AppItem) -> Unit,
  onOpenTileConfig: (AppItem) -> Unit,
  onOpenAddTile: () -> Unit,
  isCompact: Boolean,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val density = LocalDensity.current
  val coroutineScope = rememberCoroutineScope()
  var isAddTileFocused by remember(showAddTileButton) { mutableStateOf(false) }
  var dockHasFocus by remember { mutableStateOf(false) }
  val dockFocusGainedMs = remember { longArrayOf(0L) }
  val focusedSlotIndexRef = remember { intArrayOf(0) }
  val dockPageShiftPx = remember { Animatable(0f) }
  var prevDockPage by remember { mutableIntStateOf(currentPage) }

  LaunchedEffect(currentPage) {
    val delta = currentPage - prevDockPage
    prevDockPage = currentPage
    if (delta != 0) {
      val startOffset = with(density) { (if (delta > 0) 24.dp else -24.dp).toPx() }
      dockPageShiftPx.snapTo(startOffset)
      dockPageShiftPx.animateTo(0f, tween(durationMillis = 105, easing = FastOutSlowInEasing))
    }
  }

  val dockShape = layoutTheme.dockShape
  val dockBg =
    if (layoutTheme.dockShowContainer) colors.surfaceGlass.copy(alpha = layoutTheme.dockContainerAlpha)
    else Color.Transparent
  val dockBorderColor =
    if (layoutTheme.layoutId == LayoutThemeId.STANDARD) {
      Color.White.copy(alpha = 0.16f)
    } else {
      colors.borderSubtle.copy(alpha = 0.45f)
    }
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(dockBg, dockShape)
        .then(
          if (layoutTheme.dockShowContainer) Modifier.border(1.dp, dockBorderColor, dockShape)
          else Modifier
        )
        .testTag("favorites_dock"),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      // Transient 1dp bridge node active ONLY during cross-page focus handoff (never focusable during D-pad navigation)
      Box(
        modifier =
          Modifier.size(1.dp)
            .focusProperties { canFocus = allowDockBridgeFocus }
            .focusRequester(dockBridgeFocusRequester)
            .focusable()
      )

      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(
              horizontal = if (layoutTheme.dockShowContainer) 10.dp else 2.dp,
              vertical = if (layoutTheme.dockShowContainer) 10.dp else 2.dp,
            )
            .focusGroup()
            .onFocusChanged {
              val wasFocused = dockHasFocus
              dockHasFocus = it.hasFocus
              if (it.hasFocus && !wasFocused) {
                dockFocusGainedMs[0] = SystemClock.uptimeMillis()
              }
              onDockFocusChanged(it.hasFocus)
            }
            .onPreviewKeyEvent { keyEvent ->
              val k = keyEvent.key
              if (keyEvent.type == KeyEventType.KeyDown) {
                when (k) {
                  Key.DirectionUp -> {
                    val elapsed = SystemClock.uptimeMillis() - dockFocusGainedMs[0]
                    if (keyEvent.nativeKeyEvent.repeatCount == 0 && elapsed >= 260L) {
                      onFocusUpFromDock()
                    }
                    true
                  }
                  Key.DirectionDown -> {
                    val elapsed = SystemClock.uptimeMillis() - dockFocusGainedMs[0]
                    if (keyEvent.nativeKeyEvent.repeatCount == 0 && elapsed >= 260L) {
                      onFocusDownFromDock(focusedSlotIndexRef[0])
                    }
                    true
                  }
                  else -> false
                }
              } else {
                false
              }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (totalPages > 1) {
          DockPageArrow(
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = "Предыдущая страница",
            enabled = currentPage > 0,
            onClick = { onPageChange(currentPage - 1, 5) },
            modifier =
              Modifier.focusProperties { canFocus = false }.testTag("dock_prev_page"),
          )
        }

        if (isCompact) {
          LazyRow(
            modifier = Modifier.weight(1f).graphicsLayer { translationX = dockPageShiftPx.value },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            itemsIndexed(pageItems, key = { _, it -> "${currentPage}_${it.id}" }) { index, app ->
              val downTargetRequester =
                quickInputFocusRequesters[mapDockSlotToQuickIndex(index, quickInputCount)]
              val tileOnFocused = remember(app.id, index) {
                {
                  isAddTileFocused = false
                  focusedSlotIndexRef[0] = index
                  onDockSlotFocused(index)
                  onAppFocused(app)
                }
              }
              val tileOnClick = remember(app.id) { { onAppActivated(app) } }
              val tileOnLongClick = remember(app.id) { { onOpenTileConfig(app) } }
              FavoriteAppTile(
                app = app,
                isSelected = !dockHasFocus && (app.id == settledAppId) && !isAddTileFocused,
                onFocused = tileOnFocused,
                onClick = tileOnClick,
                onLongClick = tileOnLongClick,
                modifier =
                    Modifier.width(124.dp)
                      .height(layoutTheme.dockTileHeightCompact)
                      .focusProperties {
                        canFocus = canFocusTiles
                        if (downRoutesToQuickInputs) down = downTargetRequester
                      }
                      .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown) {
                          when {
                            keyEvent.key == Key.DirectionLeft && index == 0 && currentPage == 0 -> true
                            keyEvent.key == Key.DirectionRight &&
                              index == pageItems.lastIndex &&
                              !showAddTileButton &&
                              currentPage == totalPages - 1 -> true
                            else -> false
                          }
                        } else {
                          false
                        }
                      },
                )
              }
              if (showAddTileButton) {
                item(key = "add_tile") {
                  val addSlot = pageItems.size
                  val addDownRequester =
                    quickInputFocusRequesters[mapDockSlotToQuickIndex(addSlot, quickInputCount)]
                  AddFavoriteTile(
                    onFocusedChanged = { focused ->
                      isAddTileFocused = focused
                      if (focused) {
                        focusedSlotIndexRef[0] = addSlot
                        onDockSlotFocused(addSlot)
                      }
                    },
                    onClick = onOpenAddTile,
                    modifier =
                      Modifier.width(124.dp)
                        .height(layoutTheme.dockTileHeightCompact)
                        .focusProperties {
                          canFocus = canFocusTiles
                          if (downRoutesToQuickInputs) down = addDownRequester
                        }
                        .onPreviewKeyEvent { keyEvent ->
                          if (keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.key == Key.DirectionRight &&
                            currentPage == totalPages - 1
                          ) {
                            true
                          } else {
                            false
                          }
                        },
                  )
                }
              }
            }
          } else {
            Row(
              modifier = Modifier.weight(1f).graphicsLayer { translationX = dockPageShiftPx.value },
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              pageItems.forEachIndexed { index, app ->
                // Key by both page and app ID so slot 0 never inherits focus across page flips
                key(currentPage, app.id) {
                  val req = dockFocusRequesters[index]
                  val downTargetRequester =
                    quickInputFocusRequesters[mapDockSlotToQuickIndex(index, quickInputCount)]
                  val tileOnFocused = remember(app.id, index) {
                    {
                      isAddTileFocused = false
                      focusedSlotIndexRef[0] = index
                      onDockSlotFocused(index)
                      onAppFocused(app)
                    }
                  }
                  val tileOnClick = remember(app.id) { { onAppActivated(app) } }
                  val tileOnLongClick = remember(app.id) { { onOpenTileConfig(app) } }
                  FavoriteAppTile(
                    app = app,
                    isSelected = !dockHasFocus && (app.id == settledAppId) && !isAddTileFocused,
                    onFocused = tileOnFocused,
                    onClick = tileOnClick,
                    onLongClick = tileOnLongClick,
                    modifier =
                      Modifier.weight(1f)
                        .height(layoutTheme.dockTileHeight)
                        .focusRequester(req)
                        .focusProperties {
                          canFocus = canFocusTiles
                          if (downRoutesToQuickInputs) down = downTargetRequester
                        }
                        .onPreviewKeyEvent { keyEvent ->
                          if (keyEvent.type == KeyEventType.KeyDown) {
                            when {
                              keyEvent.key == Key.DirectionLeft && index == 0 && currentPage > 0 -> {
                                onPageChange(currentPage - 1, 5)
                                true
                              }
                              keyEvent.key == Key.DirectionLeft && index == 0 && currentPage == 0 -> true
                              keyEvent.key == Key.DirectionRight &&
                                index == pageItems.lastIndex &&
                                !showAddTileButton &&
                                currentPage < totalPages - 1 -> {
                                onPageChange(currentPage + 1, 0)
                                true
                              }
                              keyEvent.key == Key.DirectionRight &&
                                index == pageItems.lastIndex &&
                                !showAddTileButton &&
                                currentPage == totalPages - 1 -> true
                              else -> false
                            }
                          } else {
                            false
                          }
                        },
                  )
                }
              }

              if (showAddTileButton) {
                val addSlot = pageItems.size
                val addDownRequester =
                  quickInputFocusRequesters[mapDockSlotToQuickIndex(addSlot, quickInputCount)]
                AddFavoriteTile(
                  onFocusedChanged = { focused ->
                    isAddTileFocused = focused
                    if (focused) {
                      focusedSlotIndexRef[0] = addSlot
                      onDockSlotFocused(addSlot)
                    }
                  },
                  onClick = onOpenAddTile,
                  modifier =
                    Modifier.weight(1f)
                      .height(layoutTheme.dockTileHeight)
                      .focusProperties {
                        canFocus = canFocusTiles
                        if (downRoutesToQuickInputs) down = addDownRequester
                      }
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type == KeyEventType.KeyDown) {
                        when {
                          keyEvent.key == Key.DirectionLeft && pageItems.isEmpty() && currentPage > 0 -> {
                            onPageChange(currentPage - 1, 5)
                            true
                          }
                          keyEvent.key == Key.DirectionRight && currentPage == totalPages - 1 -> true
                          keyEvent.key == Key.DirectionLeft && pageItems.isEmpty() && currentPage == 0 -> true
                          else -> false
                        }
                      } else {
                        false
                      }
                    },
              )
            }

            val filled = pageItems.size + if (showAddTileButton) 1 else 0
            repeat((6 - filled).coerceAtLeast(0)) { Spacer(modifier = Modifier.weight(1f)) }
          }
        }

        if (totalPages > 1) {
          DockPageArrow(
            icon = Icons.Rounded.ChevronRight,
            contentDescription = "Следующая страница",
            enabled = currentPage < totalPages - 1,
            onClick = { onPageChange(currentPage + 1, 0) },
            modifier =
              Modifier.focusProperties { canFocus = false }.testTag("dock_next_page"),
          )
        }
      }

      if (layoutTheme.dockShowContainer) {
        NewYearSnowCap(
          cornerRadius = layoutTheme.dockCornerRadius,
          seed = 301 + currentPage,
          modifier = Modifier.fillMaxWidth().height(14.dp).align(Alignment.TopCenter),
        )
      }
    }
  }
}

@Composable
private fun DockPageArrow(
  icon: ImageVector,
  contentDescription: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  Box(
    modifier =
      modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = if (enabled) 0.1f else 0.03f))
        .clickable(enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (enabled) colors.textPrimary else colors.textMuted,
      modifier = Modifier.size(18.dp),
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteAppTile(
  app: AppItem,
  isSelected: Boolean,
  onFocused: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val tileShape = layoutTheme.tileShape
  val tileCorner = layoutTheme.tileCornerRadius
  val tileSmallCorner = if (layoutTheme.asymmetricShapes) 6.dp else tileCorner
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val coroutineScope = rememberCoroutineScope()
  var longPressJob by remember { mutableStateOf<Job?>(null) }
  var longPressTriggered by remember { mutableStateOf(false) }
  var sawSelectKeyDown by remember { mutableStateOf(false) }
  val directlyFocused = isFocused || isHovered
  val isPsStyle = layoutTheme.isPlayStationStyle
  val isLightArtwork = rememberIsAppArtworkLight(app)
  val baseBorderColor =
    when {
      isPsStyle && isSelected -> Color.White.copy(alpha = 0.78f)
      isPsStyle -> Color.White.copy(alpha = 0.14f)
      isSelected && isLightArtwork -> Color(0xFF0F172A).copy(alpha = 0.72f)
      isSelected -> colors.glowAccent.copy(alpha = 0.55f)
      else -> colors.borderSubtle
    }
  val focusBorderColor =
    when {
      isPsStyle -> Color.White
      isLightArtwork -> Color(0xFF0F172A)
      else -> colors.borderFocus
    }
  val baseBorderDp =
    when {
      isPsStyle && isSelected -> 2.dp
      isSelected -> 1.5.dp
      else -> 1.dp
    }
  val sheenAccent =
    when {
      isPsStyle -> Color(0xFFDBEAFE)
      isLightArtwork -> Color.White
      else -> colors.glowAccent
    }
  val focusScaleDelta = if (isPsStyle) 0.06f else 0.048f

  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (directlyFocused) 1f + focusScaleDelta else 1f
          scaleX = s
          scaleY = s
          translationY = if (directlyFocused) -3.dp.toPx() else 0f
        }
        .onFocusChanged {
          isFocused = it.isFocused
          if (it.isFocused) {
            onFocused()
          } else {
            longPressJob?.cancel()
            longPressTriggered = false
            sawSelectKeyDown = false
          }
        }
        .onPreviewKeyEvent { keyEvent ->
          val key = keyEvent.key
          val isSelectKey =
            key == Key.DirectionCenter ||
              key == Key.Enter ||
              key == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          when {
            isSelectKey && keyEvent.type == KeyEventType.KeyDown -> {
              if (!sawSelectKeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                sawSelectKeyDown = true
                longPressTriggered = false
                longPressJob?.cancel()
                longPressJob =
                  coroutineScope.launch {
                    delay(480L)
                    if (!longPressTriggered) {
                      longPressTriggered = true
                      onLongClick()
                    }
                  }
              } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                longPressJob?.cancel()
                longPressTriggered = true
                onLongClick()
              }
              true
            }
            isSelectKey && keyEvent.type == KeyEventType.KeyUp -> {
              longPressJob?.cancel()
              val wasDown = sawSelectKeyDown
              sawSelectKeyDown = false
              if (longPressTriggered) {
                longPressTriggered = false
              } else if (wasDown) {
                onClick()
              }
              true
            }
            keyEvent.type == KeyEventType.KeyDown &&
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
              longPressJob?.cancel()
              onLongClick()
              true
            }
            else -> false
          }
        }
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
          onLongClick = onLongClick,
        )
        .testTag("fav_tile_${app.id}")
  ) {
    // Static rounded clip & border live inside the non-clipping scaling graphicsLayer so RenderThread
    // never reallocates an offscreen clipped layer during D-pad focus zoom animations.
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(tileShape)
          .background(colors.backgroundDeep.copy(alpha = 0.85f))
          .border(width = baseBorderDp, color = baseBorderColor, shape = tileShape)
    ) {
      AppTileArtwork(
        app = app,
        modifier = Modifier.fillMaxSize(),
      )
    }
    FocusHighlightOverlay(
      isFocused = directlyFocused,
      cornerRadius = tileCorner,
      smallCornerRadius = tileSmallCorner,
      accentColor = sheenAccent,
      borderColor = focusBorderColor,
      borderWidth =
        when {
          isPsStyle -> 3.dp
          isLightArtwork -> 3.5.dp
          else -> layoutTheme.focusBorderWidth
        },
      focusFillColor = if (isLightArtwork) Color.Transparent else Color.White.copy(alpha = 0.06f),
      outerHaloColor =
        when {
          isPsStyle -> Color(0x8893C5FD)
          isLightArtwork -> colors.glowAccent.copy(alpha = 0.9f)
          else -> null
        },
    )
  }
}

@Composable
private fun AddFavoriteTile(
  onFocusedChanged: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val tileShape = layoutTheme.tileShape
  val tileCorner = layoutTheme.tileCornerRadius
  val tileSmallCorner = if (layoutTheme.asymmetricShapes) 6.dp else tileCorner
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val idleBg = colors.surfaceGlass.copy(alpha = 0.55f)
  val activeBg = colors.surfaceGlassStrong
  val idleBorder = colors.borderSubtle
  val focusBorder = colors.borderFocus

  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = if (active) 1.04f else 1f
          scaleX = s
          scaleY = s
        }
        .background(idleBg, tileShape)
        .border(width = 1.dp, color = idleBorder, shape = tileShape)
        .onFocusChanged {
          isFocused = it.isFocused
          onFocusedChanged(it.isFocused)
        }
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.type == PointerEventType.Enter) isHovered = true
              if (event.type == PointerEventType.Exit) isHovered = false
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .testTag("add_favorite_tile"),
    contentAlignment = Alignment.Center,
  ) {
    FocusHighlightOverlay(
      isFocused = active,
      cornerRadius = tileCorner,
      smallCornerRadius = tileSmallCorner,
      accentColor = colors.glowAccent,
      borderColor = focusBorder,
      borderWidth = 2.5.dp,
      focusFillColor = activeBg.copy(alpha = 0.65f),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = "Добавить в избранное",
        tint = colors.glowAccent,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Добавить",
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun QuickInputsBar(
  hdmiInputs: List<HdmiInputItem>,
  volumePercent: Int,
  isWifiConnected: Boolean,
  wifiNetworkName: String?,
  quickInputFocusRequesters: List<FocusRequester>,
  canFocusInputs: Boolean = true,
  onNavigateUp: () -> Unit,
  onNavigateDown: (() -> Unit)? = null,
  onHdmiClick: (HdmiInputItem) -> Unit,
  onOpenHdmiConfig: (HdmiInputItem) -> Unit,
  onAdjustVolume: (Int, Boolean) -> Unit,
  onStopVolumeAdjust: () -> Unit = {},
  onOpenWifiSettings: () -> Unit,
  isCompact: Boolean,
  isMacOsSlim: Boolean = false,
  isPsTallCard: Boolean = false,
) {
  fun iconFor(type: InputIconType): ImageVector =
    when (type) {
      InputIconType.CONSOLE, InputIconType.PLAYSTATION -> Icons.Rounded.SportsEsports
      InputIconType.PC -> Icons.Rounded.Computer
      InputIconType.SOUNDBAR -> Icons.Rounded.Speaker
      InputIconType.CAMERA -> Icons.Rounded.Videocam
      InputIconType.WIFI -> Icons.Rounded.Wifi
      InputIconType.SYSTEM_SETTINGS -> Icons.Rounded.Tv
      InputIconType.HDMI -> Icons.Rounded.Input
    }

  val inputs = hdmiInputs.take(3)
  val totalPills = inputs.size + 2
  val wifiIcon = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
  val wifiSubtitle =
    when {
      !isWifiConnected -> wifiNetworkName ?: "Нет подключения"
      !wifiNetworkName.isNullOrBlank() -> wifiNetworkName
      else -> "Подключено"
    }

  val keyUpBubbleModifier =
    Modifier.onKeyEvent { keyEvent ->
      if (keyEvent.type == KeyEventType.KeyDown) {
        when (keyEvent.key) {
          Key.DirectionUp -> {
            onNavigateUp()
            true
          }
          Key.DirectionDown -> {
            if (onNavigateDown != null) {
              onNavigateDown()
              true
            } else {
              false
            }
          }
          else -> false
        }
      } else {
        false
      }
    }

  if (isCompact) {
    LazyRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth().focusGroup().then(keyUpBubbleModifier),
    ) {
      items(inputs.size, key = { inputs[it].id }) { idx ->
        val input = inputs[idx]
        val isTvHdmi = input.actionKind == QuickActionKind.TV_INPUT
        QuickPillItem(
          icon = iconFor(input.iconType),
          title = input.title,
          subtitle = input.subtitle,
          hideSubtitle = isTvHdmi,
          isHdmiInput = isTvHdmi,
          isConnected = input.isConnected,
          onClick = { onHdmiClick(input) },
          onLongClick =
            if (isTvHdmi) {
              { onOpenHdmiConfig(input) }
            } else {
              null
            },
          modifier =
            Modifier.width(142.dp)
              .focusRequester(quickInputFocusRequesters[idx])
              .focusProperties {
                canFocus = canFocusInputs
                if (onNavigateDown == null) down = FocusRequester.Cancel
                if (idx == 0) left = FocusRequester.Cancel
              },
        )
      }
      item {
        val volIdx = inputs.size
        VolumeQuickPillItem(
          volumePercent = volumePercent,
          onAdjustVolume = onAdjustVolume,
          onStopVolumeAdjust = onStopVolumeAdjust,
          modifier =
            Modifier.width(142.dp)
              .focusRequester(quickInputFocusRequesters[volIdx])
              .focusProperties {
                canFocus = canFocusInputs
                if (onNavigateDown == null) down = FocusRequester.Cancel
              }
              .testTag("quick_pill_volume"),
        )
      }
      item {
        val wifiIdx = totalPills - 1
        QuickPillItem(
          icon = wifiIcon,
          title = "Wi-Fi",
          subtitle = wifiSubtitle,
          isConnected = isWifiConnected,
          onClick = onOpenWifiSettings,
          modifier =
            Modifier.width(142.dp)
              .focusRequester(quickInputFocusRequesters[wifiIdx])
              .focusProperties {
                canFocus = canFocusInputs
                if (onNavigateDown == null) down = FocusRequester.Cancel
                right = FocusRequester.Cancel
              }
              .testTag("quick_pill_wifi"),
        )
      }
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth().focusGroup().then(keyUpBubbleModifier),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      inputs.forEachIndexed { idx, input ->
        val isTvHdmi = input.actionKind == QuickActionKind.TV_INPUT
        QuickPillItem(
          icon = iconFor(input.iconType),
          title = input.title,
          subtitle = input.subtitle,
          hideSubtitle = isTvHdmi,
          isHdmiInput = isTvHdmi,
          isConnected = input.isConnected,
          onClick = { onHdmiClick(input) },
          onLongClick =
            if (isTvHdmi) {
              { onOpenHdmiConfig(input) }
            } else {
              null
            },
          isMacOsSlim = isMacOsSlim,
          isPsTallCard = isPsTallCard,
          modifier =
            Modifier.weight(1f)
              .focusRequester(quickInputFocusRequesters[idx])
              .focusProperties {
                canFocus = canFocusInputs
                if (onNavigateDown == null) down = FocusRequester.Cancel
                if (idx == 0) left = FocusRequester.Cancel
              }
              .testTag("quick_pill_${input.id}"),
        )
      }

      val volIdx = inputs.size
      VolumeQuickPillItem(
        volumePercent = volumePercent,
        onAdjustVolume = onAdjustVolume,
        onStopVolumeAdjust = onStopVolumeAdjust,
        isMacOsSlim = isMacOsSlim,
        isPsTallCard = isPsTallCard,
        modifier =
          Modifier.weight(1f)
            .focusRequester(quickInputFocusRequesters[volIdx])
            .focusProperties {
              canFocus = canFocusInputs
              if (onNavigateDown == null) down = FocusRequester.Cancel
            }
            .testTag("quick_pill_volume"),
      )

      val wifiIdx = totalPills - 1
      QuickPillItem(
        icon = wifiIcon,
        title = "Wi-Fi",
        subtitle = wifiSubtitle,
        isConnected = isWifiConnected,
        onClick = onOpenWifiSettings,
        isMacOsSlim = isMacOsSlim,
        isPsTallCard = isPsTallCard,
        modifier =
          Modifier.weight(1f)
            .focusRequester(quickInputFocusRequesters[wifiIdx])
            .focusProperties {
              canFocus = canFocusInputs
              if (onNavigateDown == null) down = FocusRequester.Cancel
              right = FocusRequester.Cancel
            }
            .testTag("quick_pill_wifi"),
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun VolumeQuickPillItem(
  volumePercent: Int,
  onAdjustVolume: (Int, Boolean) -> Unit,
  onStopVolumeAdjust: () -> Unit = {},
  isMacOsSlim: Boolean = false,
  isPsTallCard: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val pillCorner =
    when {
      isPsTallCard -> 16.dp
      isMacOsSlim -> 12.dp
      else -> layoutTheme.pillCornerRadius
    }
  val pillSmallCorner = if (layoutTheme.asymmetricShapes && !isPsTallCard && !isMacOsSlim) 6.dp else pillCorner
  val pillShape =
    when {
      isPsTallCard -> RoundedCornerShape(16.dp)
      isMacOsSlim -> RoundedCornerShape(12.dp)
      else -> layoutTheme.pillShape
    }
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  var isVolumeEditMode by remember { mutableStateOf(false) }
  val volumeScope = rememberCoroutineScope()
  var holdRepeatJob by remember { mutableStateOf<Job?>(null) }
  var heldDirection by remember { mutableIntStateOf(0) }
  val active = isFocused || isHovered
  val isHighlighted = active || isVolumeEditMode
  val fillFraction = (volumePercent.coerceIn(0, 100) / 100f)

  // Static cached fill brush so focus movement never reallocates gradients or redraws the fill bar.
  val fillBrush =
    remember(
      colors.pillGradientStart,
      colors.pillGradientEnd,
      colors.glowAccent,
    ) {
      Brush.horizontalGradient(
        colors =
          listOf(
            colors.pillGradientStart.copy(alpha = 0.42f),
            colors.glowAccent.copy(alpha = 0.48f),
            colors.pillGradientEnd.copy(alpha = 0.42f),
          )
      )
    }

  val volumeIcon =
    when {
      volumePercent == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
      volumePercent < 45 -> Icons.AutoMirrored.Rounded.VolumeDown
      else -> Icons.AutoMirrored.Rounded.VolumeUp
    }

  val isPsStyle = layoutTheme.isPlayStationStyle
  val isMacOsStyle = layoutTheme.isMacOsStyle
  val basePillBg =
    when {
      isMacOsStyle -> Color(0x8C121622)
      isPsStyle -> Color(0xB80E1A35)
      else -> colors.surfaceGlass
    }
  val baseBorderColor =
    if (isPsStyle || isMacOsStyle) Color.White.copy(alpha = 0.14f) else colors.borderSubtle
  val focusBorderColor =
    when {
      isPsStyle && isVolumeEditMode -> Color(0xFF93C5FD)
      isPsStyle || isMacOsStyle -> Color.White
      isVolumeEditMode -> colors.glowAccent
      else -> colors.borderFocus
    }
  val focusBorderWidth =
    when {
      isVolumeEditMode -> 3.dp
      isPsStyle -> 2.5.dp
      else -> layoutTheme.focusBorderWidth
    }

  fun stopHoldRepeat() {
    holdRepeatJob?.cancel()
    holdRepeatJob = null
    heldDirection = 0
  }

  fun exitVolumeEditMode() {
    stopHoldRepeat()
    if (isVolumeEditMode) {
      isVolumeEditMode = false
      onStopVolumeAdjust()
    }
  }

  BackHandler(enabled = isVolumeEditMode) {
    exitVolumeEditMode()
  }

  DisposableEffect(Unit) {
    onDispose {
      stopHoldRepeat()
      if (isVolumeEditMode) {
        onStopVolumeAdjust()
      }
    }
  }

  val visualHeight =
    when {
      isPsTallCard -> 76.dp
      isMacOsSlim -> 36.dp
      else -> 38.dp
    }

  Box(
    modifier =
      modifier
        .height(if (isPsTallCard) 76.dp else 48.dp)
        .focusProperties {
          if (isVolumeEditMode) {
            left = FocusRequester.Cancel
            right = FocusRequester.Cancel
          }
        }
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) {
            exitVolumeEditMode()
          }
        }
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.type == PointerEventType.Enter) isHovered = true
              if (event.type == PointerEventType.Exit) isHovered = false
            }
          }
        }
        .onPreviewKeyEvent { keyEvent ->
          val key = keyEvent.key
          val isOk =
            key == Key.DirectionCenter ||
              key == Key.Enter ||
              key == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          when (keyEvent.type) {
            KeyEventType.KeyDown ->
              when {
                isOk -> {
                  if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                    if (isVolumeEditMode) {
                      exitVolumeEditMode()
                    } else {
                      isVolumeEditMode = true
                      stopHoldRepeat()
                    }
                  }
                  true
                }
                isVolumeEditMode && (key == Key.DirectionLeft || key == Key.DirectionRight) -> {
                  val delta = if (key == Key.DirectionRight) 5 else -5
                  if (keyEvent.nativeKeyEvent.isCanceled) {
                    stopHoldRepeat()
                    onStopVolumeAdjust()
                  } else if (keyEvent.nativeKeyEvent.repeatCount == 0 || heldDirection != delta) {
                    // Ignore OS repeat bursts while held in the same direction; switch cleanly on direction change
                    stopHoldRepeat()
                    heldDirection = delta
                    onAdjustVolume(delta, false)
                    holdRepeatJob =
                      volumeScope.launch {
                        delay(360L)
                        while (isVolumeEditMode && heldDirection == delta) {
                          onAdjustVolume(delta, true)
                          delay(130L)
                        }
                      }
                  }
                  true
                }
                isVolumeEditMode && (key == Key.Back || key == Key.Escape) -> {
                  exitVolumeEditMode()
                  true
                }
                isVolumeEditMode && (key == Key.DirectionUp || key == Key.DirectionDown) -> {
                  exitVolumeEditMode()
                  false
                }
                else -> false
              }
            KeyEventType.KeyUp ->
              when {
                // Consume KeyUp for OK so Compose clickable doesn't immediately flip edit mode back
                isOk -> true
                isVolumeEditMode && (key == Key.DirectionLeft || key == Key.DirectionRight) -> {
                  stopHoldRepeat()
                  onStopVolumeAdjust()
                  true
                }
                isVolumeEditMode && (key == Key.Back || key == Key.Escape) -> true
                else -> false
              }
            else -> false
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {
            if (isVolumeEditMode) {
              exitVolumeEditMode()
            } else {
              isVolumeEditMode = true
              stopHoldRepeat()
            }
          },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(visualHeight)
          .graphicsLayer {
            val s = if (isHighlighted) (if (isVolumeEditMode) 1.04f else 1.02f) else 1f
            scaleX = s
            scaleY = s
          }
          .background(basePillBg, pillShape)
          .border(width = 1.dp, color = baseBorderColor, shape = pillShape),
    ) {
      // Clip inside graphicsLayer so volume fill scaling uses zero offscreen saveLayer passes
      Box(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer {
              clip = true
              shape = pillShape
            }
      ) {
        Spacer(
          modifier =
            Modifier.fillMaxSize()
              .graphicsLayer {
                scaleX = fillFraction.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(0f, 0.5f)
              }
              .background(fillBrush)
        )
      }

      FocusHighlightOverlay(
        isFocused = isHighlighted,
        cornerRadius = pillCorner,
        smallCornerRadius = pillSmallCorner,
        accentColor = if (isPsStyle) Color(0xFFDBEAFE) else colors.glowAccent,
        borderColor = focusBorderColor,
        borderWidth = focusBorderWidth,
        focusFillColor = Color.White.copy(alpha = 0.08f),
        outerHaloColor = if (isPsStyle) Color(0x6693C5FD) else null,
      )

      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(24.dp)
              .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(7.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = volumeIcon,
            contentDescription = "Громкость $volumePercent%",
            tint = if (isVolumeEditMode || volumePercent > 0) colors.glowAccent else colors.textSecondary,
            modifier = Modifier.size(15.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Громкость",
          color = colors.textPrimary,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = if (isVolumeEditMode) "◀ $volumePercent% ▶" else "$volumePercent%",
          color = if (isVolumeEditMode) Color.White else colors.glowAccent,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }

      NewYearSnowCap(
        cornerRadius = pillCorner,
        seed = 501,
        modifier = Modifier.fillMaxWidth().height(9.dp).align(Alignment.TopCenter),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickPillItem(
  icon: ImageVector,
  title: String,
  subtitle: String,
  hideSubtitle: Boolean = false,
  isHdmiInput: Boolean = false,
  isConnected: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  isMacOsSlim: Boolean = false,
  isPsTallCard: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val pillCorner =
    when {
      isPsTallCard -> 16.dp
      isMacOsSlim -> 12.dp
      else -> layoutTheme.pillCornerRadius
    }
  val pillSmallCorner = if (layoutTheme.asymmetricShapes && !isPsTallCard && !isMacOsSlim) 6.dp else pillCorner
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val coroutineScope = rememberCoroutineScope()
  var longPressJob by remember { mutableStateOf<Job?>(null) }
  var longPressTriggered by remember { mutableStateOf(false) }
  var sawSelectKeyDown by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val pillShape =
    when {
      isPsTallCard -> RoundedCornerShape(16.dp)
      isMacOsSlim -> RoundedCornerShape(12.dp)
      else -> layoutTheme.pillShape
    }
  val isPsStyle = layoutTheme.isPlayStationStyle
  val isMacOsStyle = layoutTheme.isMacOsStyle
  val hdmiConnectedGlow = isHdmiInput && isConnected
  val connectedAccent = Color(0xFF34D399)
  val glassBgBase =
    when {
      isMacOsStyle -> Color(0x8C121622)
      isPsStyle -> Color(0xA6111B2E)
      else -> colors.surfaceGlass
    }
  val glassBg =
    if (hdmiConnectedGlow) lerp(glassBgBase, Color(0xFF065F46), 0.34f) else glassBgBase
  val subtleBorder =
    when {
      hdmiConnectedGlow -> connectedAccent.copy(alpha = 0.88f)
      isPsStyle || isMacOsStyle -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }
  val subtleBorderWidth = if (hdmiConnectedGlow) 1.8.dp else 1.dp
  val focusBorder = if (isPsStyle || isMacOsStyle) Color.White else colors.borderFocus
  val visualHeight =
    when {
      isPsTallCard -> 76.dp
      isMacOsSlim -> 36.dp
      else -> 38.dp
    }

  Box(
    modifier =
      modifier
        .height(if (isPsTallCard) 76.dp else 48.dp)
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) {
            longPressJob?.cancel()
            longPressTriggered = false
            sawSelectKeyDown = false
          }
        }
        .pointerInput(title) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              if (event.type == PointerEventType.Enter) isHovered = true
              if (event.type == PointerEventType.Exit) isHovered = false
            }
          }
        }
        .then(
          if (onLongClick != null) {
            Modifier.onPreviewKeyEvent { keyEvent ->
              val key = keyEvent.key
              val isSelectKey =
                key == Key.DirectionCenter ||
                  key == Key.Enter ||
                  key == Key.NumPadEnter ||
                  keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
              when {
                isSelectKey && keyEvent.type == KeyEventType.KeyDown -> {
                  if (!sawSelectKeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    sawSelectKeyDown = true
                    longPressTriggered = false
                    longPressJob?.cancel()
                    longPressJob =
                      coroutineScope.launch {
                        delay(480L)
                        if (!longPressTriggered) {
                          longPressTriggered = true
                          onLongClick()
                        }
                      }
                  } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                    longPressJob?.cancel()
                    longPressTriggered = true
                    onLongClick()
                  }
                  true
                }
                isSelectKey && keyEvent.type == KeyEventType.KeyUp -> {
                  longPressJob?.cancel()
                  val wasDown = sawSelectKeyDown
                  sawSelectKeyDown = false
                  if (longPressTriggered) {
                    longPressTriggered = false
                  } else if (wasDown) {
                    onClick()
                  }
                  true
                }
                keyEvent.type == KeyEventType.KeyDown &&
                  keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
                  longPressJob?.cancel()
                  onLongClick()
                  true
                }
                else -> false
              }
            }
          } else {
            Modifier
          }
        )
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
          onLongClick = onLongClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(visualHeight)
          .graphicsLayer {
            val s = if (active) 1.02f else 1f
            scaleX = s
            scaleY = s
          }
          .background(glassBg, pillShape)
          .border(width = subtleBorderWidth, color = subtleBorder, shape = pillShape),
    ) {
      FocusHighlightOverlay(
        isFocused = active,
        cornerRadius = pillCorner,
        smallCornerRadius = pillSmallCorner,
        accentColor =
          when {
            isPsStyle -> Color(0xFFDBEAFE)
            hdmiConnectedGlow -> connectedAccent
            else -> colors.glowAccent
          },
        borderColor = focusBorder,
        borderWidth = if (isPsStyle) 2.5.dp else layoutTheme.focusBorderWidth,
        focusFillColor = Color.White.copy(alpha = 0.08f),
        outerHaloColor = if (isPsStyle) Color(0x6693C5FD) else null,
      )

      if (isPsTallCard) {
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.Start,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint =
                when {
                  hdmiConnectedGlow -> connectedAccent
                  isConnected -> Color(0xFF93C5FD)
                  else -> Color.White.copy(alpha = 0.85f)
                },
              modifier = Modifier.size(22.dp),
            )
            if (hdmiConnectedGlow) {
              Box(modifier = Modifier.size(7.dp).background(connectedAccent, CircleShape))
            }
          }
          Column {
            Text(
              text = title,
              color = Color.White,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!hideSubtitle && subtitle.isNotBlank()) {
              Text(
                text = subtitle,
                color = if (isConnected) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.58f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(24.dp)
                .background(
                  color =
                    when {
                      hdmiConnectedGlow -> connectedAccent.copy(alpha = 0.20f)
                      else -> Color.White.copy(alpha = 0.08f)
                    },
                  shape = RoundedCornerShape(7.dp),
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint =
                when {
                  hdmiConnectedGlow -> connectedAccent
                  isConnected -> colors.glowAccent
                  else -> colors.textSecondary
                },
              modifier = Modifier.size(15.dp),
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          if (hideSubtitle || subtitle.isBlank() || isMacOsSlim) {
            Text(
              text = title,
              color = colors.textPrimary,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (hdmiConnectedGlow) {
              Spacer(modifier = Modifier.width(6.dp))
              Box(modifier = Modifier.size(6.dp).background(connectedAccent, CircleShape))
            }
          } else {
            Text(
              text = title,
              color = colors.textPrimary,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = subtitle,
              color = if (isConnected) colors.glowAccent else colors.textMuted,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      NewYearSnowCap(
        cornerRadius = pillCorner,
        seed = title.hashCode(),
        modifier = Modifier.fillMaxWidth().height(9.dp).align(Alignment.TopCenter),
      )
    }
  }
}

@Composable
private fun FooterHintRow(
  currentPage: Int,
  totalPages: Int,
  onNextPage: () -> Unit,
) {
  val colors = ViturTheme.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 4.dp)
        .focusProperties { canFocus = false },
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FooterKeyHint(keyLabel = "OK", description = "Открыть / Громкость")
      FooterKeyHint(keyLabel = "OK", description = "Удерживать OK • Настроить плитку / HDMI")
    }

    Text(
      text = "${currentPage + 1}/$totalPages",
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelMedium,
      modifier =
        Modifier.clip(RoundedCornerShape(6.dp))
          .focusProperties { canFocus = false }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onNextPage,
          )
          .padding(horizontal = 8.dp, vertical = 2.dp)
          .testTag("page_indicator"),
    )
  }
}

@Composable
private fun FooterKeyHint(keyLabel: String, description: String) {
  val colors = ViturTheme.colors
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier =
        Modifier.size(17.dp)
          .border(1.2.dp, colors.textSecondary, RoundedCornerShape(4.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = keyLabel,
        color = colors.textSecondary,
        fontSize = 7.sp,
        fontWeight = FontWeight.Bold,
      )
    }
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = description,
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelSmall,
    )
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun IsolatedDockHeroFrame(
  showPlaceholderState: State<Boolean>,
  localBrowsingAppState: State<AppItem?>,
  fallbackApp: AppItem?,
  isCompact: Boolean,
  alignBottom: Boolean,
  fillContainer: Boolean = true,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = modifier.then(if (fillContainer) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).zIndex(2f),
    contentAlignment = if (fillContainer) Alignment.Center else Alignment.CenterStart,
  ) {
    Box(
      modifier =
        Modifier
          .then(if (fillContainer) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
          .graphicsLayer { alpha = if (showPlaceholderState.value) 0f else 1f }
          .focusProperties {
            enter = {
              if (showPlaceholderState.value) FocusRequester.Cancel else FocusRequester.Default
            }
          },
      contentAlignment = if (fillContainer) Alignment.Center else Alignment.CenterStart,
    ) {
      content()
    }
    DockBrowsingPlaceholderOverlay(
      showPlaceholderState = showPlaceholderState,
      localBrowsingAppState = localBrowsingAppState,
      fallbackApp = fallbackApp,
      isCompact = isCompact,
      alignBottom = alignBottom,
    )
  }
}

@Composable
internal fun DockBrowsingPlaceholderOverlay(
  showPlaceholderState: State<Boolean>,
  localBrowsingAppState: State<AppItem?>,
  fallbackApp: AppItem?,
  isCompact: Boolean,
  alignBottom: Boolean,
) {
  val app = localBrowsingAppState.value ?: fallbackApp
  if (showPlaceholderState.value && app != null) {
    DockBrowsingCompactPlaceholder(
      app = app,
      isCompact = isCompact,
      alignBottom = alignBottom,
    )
  }
}

@Composable
internal fun DockSettledCameraHero(
  cameraResolution: com.example.model.StreamResolution,
  activeCameraTitle: String,
  activeCameraIndex: Int,
  selectedCameraCount: Int,
  hasCustomCameraSelection: Boolean,
  suppressStream: Boolean,
  isOverlayOpen: Boolean,
  showPlaceholderState: State<Boolean>,
  isStreamDeferred: Boolean,
  enterCarouselTick: Int,
  restoreCarouselTick: Int,
  onOpenFullscreen: () -> Unit,
  onRetry: () -> Unit,
  onPrevCamera: () -> Unit,
  onNextCamera: () -> Unit,
  onNavigateUpToTopBar: () -> Unit,
  onReturnToDock: () -> Unit,
  onHomeBack: () -> Unit,
  onCarouselFocusChanged: (Boolean) -> Unit,
  isCompact: Boolean,
  isSplitCompact: Boolean,
  onNavigateRight: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  CameraPreviewHero(
    cameraResolution = cameraResolution,
    activeCameraTitle = activeCameraTitle,
    activeCameraIndex = activeCameraIndex,
    selectedCameraCount = selectedCameraCount,
    hasCustomCameraSelection = hasCustomCameraSelection,
    suppressStream = suppressStream,
    pauseStream = isOverlayOpen || showPlaceholderState.value,
    isStreamDeferred = isStreamDeferred,
    enterCarouselTick = enterCarouselTick,
    restoreCarouselTick = restoreCarouselTick,
    onOpenFullscreen = onOpenFullscreen,
    onRetry = onRetry,
    onPrevCamera = onPrevCamera,
    onNextCamera = onNextCamera,
    onNavigateUpToTopBar = onNavigateUpToTopBar,
    onReturnToDock = onReturnToDock,
    onHomeBack = onHomeBack,
    onCarouselFocusChanged = onCarouselFocusChanged,
    isCompact = isCompact,
    isSplitCompact = isSplitCompact,
    onNavigateRight = onNavigateRight,
    modifier = modifier,
  )
}
