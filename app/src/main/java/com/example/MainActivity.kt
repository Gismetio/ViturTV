package com.example

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Display
import android.view.KeyEvent as AndroidKeyEvent
import android.view.MotionEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import com.example.audio.NavSoundEvent
import com.example.model.AppUpdatePhase
import com.example.model.LauncherTab
import com.example.model.PreviewSourceOption
import com.example.service.RemoteKeyAccessibilityService
import com.example.ui.LauncherViewModel
import com.example.ui.components.AboutAppDialog
import com.example.ui.components.AddFavoriteDialog
import com.example.ui.components.AeroTopBar
import com.example.ui.components.AppContextMenuDialog
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AppearanceDialog
import com.example.ui.components.AppsLibraryScreen
import com.example.ui.components.AmbientBackdropController
import com.example.ui.components.CameraReorderDialog
import com.example.ui.components.CameraSelectionDialog
import com.example.ui.components.MacOsWallpaperBackdrop
import com.example.ui.components.PlayStatoonHeroBackdrop
import com.example.ui.components.CameraSettingsDialog
import com.example.ui.components.CarouselSettingsDialog
import com.example.ui.components.RemoteButtonsSettingsDialog
import com.example.ui.components.NightBrightnessOverlay
import com.example.ui.components.CarouselSourceMenuOverlay
import com.example.ui.components.FullscreenCameraOverlay
import com.example.ui.components.FullscreenPreviewOverlay
import com.example.ui.components.HdmiInputConfigDialog
import com.example.ui.components.HomeDashboardContent
import com.example.ui.components.LayoutThemesDialog
import com.example.ui.components.LocalNewYearMode
import com.example.ui.components.LocalOnHomeKey
import com.example.ui.components.LocalOnNavSound
import com.example.ui.components.NetworkDiagnosticsDialog
import com.example.ui.components.ScreensaverActivityTracker
import com.example.ui.components.ScreensaverOverlay
import com.example.ui.components.ScreensaverSettingsDialog
import com.example.ui.components.UiPerfThrottle
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SettingsMenuOverlay
import com.example.ui.components.SettingsSubmenu
import com.example.ui.components.WallpaperDialog
import com.example.ui.components.YandexSmartHomeDialog
import com.example.ui.theme.LocalIsRandomWallpaperActive
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.layoutThemeForId
import com.example.ui.components.TileConfigDialog
import com.example.ui.components.WeatherAnimatedOverlay
import com.example.ui.components.WeatherEffectType
import com.example.ui.components.WeatherScreen
import com.example.ui.components.WeatherSettingsDialog
import com.example.ui.components.resolveWeatherEffect
import com.example.ui.theme.AeroTvTheme
import com.example.ui.theme.ViturTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map

internal fun Window.lockRefreshRateTo60Fps(context: Context) {
  runCatching {
    val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    val activeDisplay =
      runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) context.display else null
        }
        .getOrNull()
        ?: displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        ?: @Suppress("DEPRECATION") windowManager?.defaultDisplay
    val currentMode = activeDisplay?.mode
    val attrs = attributes
    var changed = false
    if (currentMode != null && activeDisplay != null) {
      if (currentMode.refreshRate in 59.5f..60.5f) {
        val desiredHz = currentMode.refreshRate.coerceAtMost(60f)
        if (abs(attrs.preferredRefreshRate - desiredHz) > 0.1f) {
          attrs.preferredRefreshRate = desiredHz
          changed = true
        }
      } else {
        val sameSizeModes =
          activeDisplay.supportedModes.filter {
            it.physicalWidth == currentMode.physicalWidth &&
              it.physicalHeight == currentMode.physicalHeight
          }
        val targetMode =
          sameSizeModes.filter { it.refreshRate <= 60.5f }.maxByOrNull { it.refreshRate }
            ?: sameSizeModes.minByOrNull { abs(it.refreshRate - 60f) }
            ?: currentMode
        if (attrs.preferredDisplayModeId != targetMode.modeId) {
          attrs.preferredDisplayModeId = targetMode.modeId
          changed = true
        }
        val desiredHz = targetMode.refreshRate.coerceAtMost(60f)
        if (abs(attrs.preferredRefreshRate - desiredHz) > 0.1f) {
          attrs.preferredRefreshRate = desiredHz
          changed = true
        }
      }
    } else if (abs(attrs.preferredRefreshRate - 60f) > 0.1f) {
      attrs.preferredRefreshRate = 60f
      changed = true
    }
    if (changed) {
      attributes = attrs
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
      setFrameRateBoostOnTouchEnabled(false)
      decorView.setRequestedFrameRate(60f)
    }
  }
}

class MainActivity : ComponentActivity() {
  private var launcherViewModel: LauncherViewModel? = null
  private var displayManager: DisplayManager? = null
  internal var isScreensaverCurrentlyVisible: Boolean = false
  internal var onDismissScreensaverRequest: (() -> Unit)? = null
  internal var onStartScreensaverRequest: (() -> Unit)? = null
  internal var onRemoteButtonKeyCapture: ((keyCode: Int, scanCode: Int) -> Unit)? = null
  internal var isBrightnessSliderCurrentlyVisible: Boolean = false
  internal var onAdjustBrightnessRequest: ((deltaPercent: Int) -> Unit)? = null
  internal var onDismissBrightnessSliderRequest: (() -> Unit)? = null
  private var pendingStartScreensaverFromIntent: Boolean = false
  private var consumeWakeKeyUpCode: Int? = null
  private var consumeRemoteKeyUpCode: Int? = null

  internal fun consumePendingStartScreensaverFromIntent(): Boolean {
    val pending = pendingStartScreensaverFromIntent
    pendingStartScreensaverFromIntent = false
    return pending
  }
  private val displayListener =
    object : DisplayManager.DisplayListener {
      override fun onDisplayAdded(displayId: Int) = Unit

      override fun onDisplayRemoved(displayId: Int) = Unit

      override fun onDisplayChanged(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) {
          window.lockRefreshRateTo60Fps(this@MainActivity)
        }
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val vm = ViewModelProvider(this)[LauncherViewModel::class.java]
    launcherViewModel = vm
    displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    window.lockRefreshRateTo60Fps(this)
    StartupFrameMetricsMonitor.start(window)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    setContent {
      val themeId by
        remember(vm) {
            vm.uiState.map { it.settings.themeId }.distinctUntilChanged()
          }
          .collectAsStateWithLifecycle(initialValue = vm.uiState.value.settings.themeId)
      AeroTvTheme(themeId = themeId) {
        LaunchedEffect(Unit) {
          withFrameNanos {}
          com.example.StartupPerfDiagnostics.begin()
          com.example.StartupPerfDiagnostics.mark("compose_first_frame")
          runCatching { reportFullyDrawn() }
          // Drop redundant full-screen 4K windowBackground overdraw once our opaque Compose root is drawn
          runCatching { window.setBackgroundDrawable(null) }
          vm.onFirstFrameRendered()
        }
        AeroTvLauncherScreen(viewModel = vm)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val bindingId = intent.getStringExtra(RemoteKeyAccessibilityService.EXTRA_REMOTE_BINDING_ID)
    if (!bindingId.isNullOrBlank()) {
      intent.removeExtra(RemoteKeyAccessibilityService.EXTRA_REMOTE_BINDING_ID)
      launcherViewModel?.executeRemoteButtonById(
        bindingId = bindingId,
        onStartScreensaver = {
          val handler = onStartScreensaverRequest
          if (handler != null) handler.invoke() else pendingStartScreensaverFromIntent = true
        },
      )
      return
    }
    if (LauncherViewModel.isHomeNavigationIntent(intent)) {
      launcherViewModel?.returnToHomeScreen()
    }
  }

  override fun onUserInteraction() {
    super.onUserInteraction()
    val now = android.os.SystemClock.uptimeMillis()
    ScreensaverActivityTracker.markUserActivity(now)
    UiPerfThrottle.markInteraction(now)
  }

  override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
    if (isScreensaverCurrentlyVisible) {
      val now = android.os.SystemClock.uptimeMillis()
      ScreensaverActivityTracker.markUserActivity(now)
      UiPerfThrottle.markInteraction(now)
      if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
        onDismissScreensaverRequest?.invoke()
      }
      return true
    }
    // Activity.dispatchTouchEvent() calls onUserInteraction(); keep the throttle update there
    // instead of emitting a second StateFlow update for the same touch event.
    return super.dispatchTouchEvent(ev)
  }

  override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
    val now = android.os.SystemClock.uptimeMillis()
    ScreensaverActivityTracker.markUserActivity(now)
    UiPerfThrottle.markInteraction(now)
    if (isScreensaverCurrentlyVisible) {
      return true
    }
    return super.dispatchGenericMotionEvent(ev)
  }

  override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
    if (isScreensaverCurrentlyVisible) {
      val now = android.os.SystemClock.uptimeMillis()
      ScreensaverActivityTracker.markUserActivity(now)
      UiPerfThrottle.markInteraction(now)
      if (event.action == AndroidKeyEvent.ACTION_DOWN) {
        consumeWakeKeyUpCode = event.keyCode
        onDismissScreensaverRequest?.invoke()
        return true
      }
      if (event.action == AndroidKeyEvent.ACTION_UP && consumeWakeKeyUpCode == event.keyCode) {
        consumeWakeKeyUpCode = null
        return true
      }
      return true
    }
    if (event.action == AndroidKeyEvent.ACTION_UP && consumeWakeKeyUpCode == event.keyCode) {
      consumeWakeKeyUpCode = null
      return true
    }
    if (event.action == AndroidKeyEvent.ACTION_UP && consumeRemoteKeyUpCode == event.keyCode) {
      consumeRemoteKeyUpCode = null
      return true
    }
    // Live key-learning capture inside Settings -> Кнопки пульта
    val captureCb = onRemoteButtonKeyCapture
    if (captureCb != null) {
      val isCancelKey =
        event.keyCode == AndroidKeyEvent.KEYCODE_BACK ||
          event.keyCode == AndroidKeyEvent.KEYCODE_ESCAPE
      if (!isCancelKey) {
        if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) {
          consumeRemoteKeyUpCode = event.keyCode
          captureCb(event.keyCode, event.scanCode)
        }
        return true
      }
      return super.dispatchKeyEvent(event)
    }
    val vm = launcherViewModel
    if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0 && vm != null) {
      val handledCustom =
        vm.handleRemoteButtonKeyEvent(
          keyCode = event.keyCode,
          scanCode = event.scanCode,
          onStartScreensaver = { onStartScreensaverRequest?.invoke() },
        )
      if (handledCustom) {
        consumeRemoteKeyUpCode = event.keyCode
        return true
      }
    }
    // Intercept D-pad left/right and Back/OK while the compact night-brightness HUD is visible
    if (isBrightnessSliderCurrentlyVisible) {
      when (event.keyCode) {
        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
          if (event.action == AndroidKeyEvent.ACTION_DOWN) {
            onAdjustBrightnessRequest?.invoke(-10)
          }
          return true
        }
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
          if (event.action == AndroidKeyEvent.ACTION_DOWN) {
            onAdjustBrightnessRequest?.invoke(+10)
          }
          return true
        }
        AndroidKeyEvent.KEYCODE_BACK,
        AndroidKeyEvent.KEYCODE_ESCAPE,
        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
        AndroidKeyEvent.KEYCODE_ENTER,
        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
        AndroidKeyEvent.KEYCODE_DPAD_UP,
        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
          if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            consumeRemoteKeyUpCode = event.keyCode
            onDismissBrightnessSliderRequest?.invoke()
          }
          return true
        }
      }
    }
    if (event.action == AndroidKeyEvent.ACTION_DOWN) {
      val soundEvent =
        when (event.keyCode) {
          AndroidKeyEvent.KEYCODE_DPAD_LEFT,
          AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
          AndroidKeyEvent.KEYCODE_DPAD_UP,
          AndroidKeyEvent.KEYCODE_DPAD_DOWN -> NavSoundEvent.MOVE
          AndroidKeyEvent.KEYCODE_DPAD_CENTER,
          AndroidKeyEvent.KEYCODE_ENTER,
          AndroidKeyEvent.KEYCODE_NUMPAD_ENTER ->
            if (event.repeatCount == 0) NavSoundEvent.CONFIRM else null
          AndroidKeyEvent.KEYCODE_BACK ->
            if (event.repeatCount == 0) NavSoundEvent.BACK else null
          else -> null
        }
      if (soundEvent != null) {
        vm?.playNavSound(soundEvent)
      }
    }
    if (event.keyCode == AndroidKeyEvent.KEYCODE_HOME) {
      if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) {
        vm?.returnToHomeScreen()
      }
      if (vm?.uiState?.value?.isDefaultHome == true) {
        return true
      }
    }
    return super.dispatchKeyEvent(event)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
  }

  override fun onStart() {
    super.onStart()
    runCatching {
      displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }
  }

  override fun onResume() {
    super.onResume()
    RemoteKeyAccessibilityService.isLauncherInForeground = true
    ScreensaverActivityTracker.markUserActivity()
    intent?.getStringExtra(RemoteKeyAccessibilityService.EXTRA_REMOTE_BINDING_ID)?.let { bindingId ->
      intent?.removeExtra(RemoteKeyAccessibilityService.EXTRA_REMOTE_BINDING_ID)
      launcherViewModel?.executeRemoteButtonById(
        bindingId = bindingId,
        onStartScreensaver = {
          val handler = onStartScreensaverRequest
          if (handler != null) handler.invoke() else pendingStartScreensaverFromIntent = true
        },
      )
    }
  }

  override fun onPause() {
    RemoteKeyAccessibilityService.isLauncherInForeground = false
    ScreensaverActivityTracker.markUserActivity()
    super.onPause()
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      ScreensaverActivityTracker.markUserActivity()
      window.lockRefreshRateTo60Fps(this)
    }
  }

  override fun onStop() {
    runCatching { displayManager?.unregisterDisplayListener(displayListener) }
    super.onStop()
  }

  override fun onDestroy() {
    StartupFrameMetricsMonitor.stop()
    super.onDestroy()
  }
}

@Composable
fun AeroTvLauncherScreen(viewModel: LauncherViewModel) {
  // Mask transient focusedApp changes so fast dock D-pad movement causes zero root recompositions;
  // settledApp still drives header and carousel updates after the user pauses.
  val state by
    remember(viewModel) {
        viewModel.uiState
          .map { it.copy(focusedApp = null, focusedPreviewId = null) }
          .distinctUntilChanged()
      }
      .collectAsStateWithLifecycle(
        initialValue = viewModel.uiState.value.copy(focusedApp = null, focusedPreviewId = null)
      )

  // Pause the live wallpaper while remote-control navigation is active, then resume after idle.
  var isUiNavigating by remember(viewModel) { mutableStateOf(false) }
  LaunchedEffect(viewModel) {
    UiPerfThrottle.lastInteractionMs.collectLatest { interactionAt ->
      if (interactionAt <= 0L) return@collectLatest
      isUiNavigating = true
      val remainingMs =
        (1_500L - (android.os.SystemClock.uptimeMillis() - interactionAt)).coerceAtLeast(0L)
      delay(remainingMs)
      isUiNavigating = false
    }
  }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val colors = ViturTheme.colors
  val homeTabFocusRequester = remember { FocusRequester() }
  val appsTabFocusRequester = remember { FocusRequester() }
  val settingsButtonFocusRequester = remember { FocusRequester() }
  val carouselSourceReturnFocusRequester = remember { FocusRequester() }
  var isSettingsMenuOpen by remember { mutableStateOf(false) }
  var savedSettingsSubmenu by remember { mutableStateOf(SettingsSubmenu.ROOT) }
  var savedSettingsSelectedIndex by remember { mutableIntStateOf(0) }
  var savedSettingsLastRootIndex by remember { mutableIntStateOf(1) }
  var restoreSettingsMenuAfterDialog by remember { mutableStateOf(false) }
  var sawSettingsDialogActuallyOpen by remember { mutableStateOf(false) }
  var lastHandledHomeResetTick by remember { mutableIntStateOf(state.homeResetTick) }
  var isScreensaverSettingsOpen by remember { mutableStateOf(false) }
  var isScreensaverActive by remember { mutableStateOf(false) }
  var returnToScreensaverSettingsAfterPreview by remember { mutableStateOf(false) }
  var isCarouselSourceMenuOpen by remember { mutableStateOf(false) }
  var returnFromTopBarTick by remember { mutableIntStateOf(0) }
  val hostActivity = context as? MainActivity

  val isDiagnosticsOpen by
    remember(viewModel) { viewModel.diagnosticsFlow.map { it.isOpen }.distinctUntilChanged() }
      .collectAsStateWithLifecycle(initialValue = false)
  val isYandexOpen by
    remember(viewModel) { viewModel.yandexSmartHomeFlow.map { it.isOpen }.distinctUntilChanged() }
      .collectAsStateWithLifecycle(initialValue = false)

  val anySettingsDialogOpen =
    state.isSettingsOpen ||
      state.isCameraSettingsOpen ||
      state.isCameraSelectionOpen ||
      state.isCameraReorderOpen ||
      state.isWeatherSettingsOpen ||
      state.isCarouselSettingsOpen ||
      state.isRemoteButtonsSettingsOpen ||
      state.isThemesOpen ||
      state.isWallpaperOpen ||
      state.isAppearanceOpen ||
      state.isAboutOpen ||
      isDiagnosticsOpen ||
      isYandexOpen ||
      isScreensaverSettingsOpen ||
      state.appUpdatePhase !is AppUpdatePhase.Idle

  val anyPopupDialogOpen =
    state.isAddTileDialogOpen ||
      state.configuringTileApp != null ||
      state.contextMenuApp != null ||
      state.configuringHdmiInput != null

  val anyDialogOpen = anySettingsDialogOpen || isScreensaverActive || anyPopupDialogOpen

  val isVideoPlaybackActive by ScreensaverActivityTracker.isVideoPlaybackActive.collectAsStateWithLifecycle()
  val audioManager =
    remember(context) { context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }

  DisposableEffect(hostActivity, isScreensaverActive, state.isBrightnessSliderOpen) {
    hostActivity?.isScreensaverCurrentlyVisible = isScreensaverActive
    hostActivity?.isBrightnessSliderCurrentlyVisible =
      state.isBrightnessSliderOpen && !isScreensaverActive
    hostActivity?.onAdjustBrightnessRequest = { delta ->
      viewModel.adjustNightBrightness(delta)
    }
    hostActivity?.onDismissBrightnessSliderRequest = {
      viewModel.closeBrightnessSlider()
    }
    val startScreensaver: () -> Unit = {
      isSettingsMenuOpen = false
      isCarouselSourceMenuOpen = false
      isScreensaverSettingsOpen = false
      returnToScreensaverSettingsAfterPreview = false
      restoreSettingsMenuAfterDialog = false
      viewModel.dismissTransientDialogsForScreensaver()
      ScreensaverActivityTracker.markUserActivity()
      isScreensaverActive = true
    }
    hostActivity?.onStartScreensaverRequest = startScreensaver
    if (hostActivity?.consumePendingStartScreensaverFromIntent() == true) {
      startScreensaver()
    }
    RemoteKeyAccessibilityService.activeActionHandler = { binding ->
      viewModel.executeRemoteButtonFromService(
        binding = binding,
        onStartScreensaver = { hostActivity?.onStartScreensaverRequest?.invoke() },
      )
    }
    hostActivity?.onDismissScreensaverRequest = {
      isScreensaverActive = false
      ScreensaverActivityTracker.markUserActivity()
      if (returnToScreensaverSettingsAfterPreview) {
        returnToScreensaverSettingsAfterPreview = false
        isScreensaverSettingsOpen = true
      }
    }
    onDispose {
      hostActivity?.isBrightnessSliderCurrentlyVisible = false
      hostActivity?.onAdjustBrightnessRequest = null
      hostActivity?.onDismissBrightnessSliderRequest = null
      RemoteKeyAccessibilityService.activeActionHandler = null
      RemoteKeyAccessibilityService.captureListener = null
      hostActivity?.onRemoteButtonKeyCapture = null
      if (hostActivity != null && !isScreensaverActive) {
        hostActivity.isScreensaverCurrentlyVisible = false
      }
    }
  }

  var isLauncherResumed by remember(lifecycleOwner) {
    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
  }

  val isScreensaverSuppressed =
    ScreensaverActivityTracker.isSuppressed(
      isLauncherResumed = isLauncherResumed,
      screensaverEnabled = state.settings.screensaverEnabled,
      isScreensaverActive = isScreensaverActive,
      anyDialogOpen = anyDialogOpen,
      isSettingsMenuOpen = isSettingsMenuOpen,
      isCarouselSourceMenuOpen = isCarouselSourceMenuOpen,
      restoreSettingsMenuAfterDialog = restoreSettingsMenuAfterDialog,
      isCameraFullscreen = state.isCameraFullscreen,
      isPreviewFullscreen = state.fullscreenPreview != null,
      isVideoPlaying = isVideoPlaybackActive,
    )

  var wasScreensaverSuppressed by remember { mutableStateOf(false) }

  // Reset idle countdown whenever returning from a menu, dialog, video, camera, or external app
  // so pressing Back never immediately pops up the screensaver.
  LaunchedEffect(isScreensaverSuppressed) {
    if (wasScreensaverSuppressed && !isScreensaverSuppressed) {
      ScreensaverActivityTracker.markUserActivity()
    }
    wasScreensaverSuppressed = isScreensaverSuppressed
  }

  LaunchedEffect(
    isScreensaverSuppressed,
    state.settings.screensaverTimeoutMinutes,
  ) {
    if (isScreensaverSuppressed) {
      return@LaunchedEffect
    }
    while (true) {
      val now = android.os.SystemClock.uptimeMillis()
      if (audioManager?.isMusicActive == true) {
        ScreensaverActivityTracker.markUserActivity(now)
        delay(2_000L)
        continue
      }
      if (UiPerfThrottle.isActivelyNavigating(cooldownMs = 1_500L, nowUptimeMs = now)) {
        delay(1_500L)
        continue
      }
      if (
        ScreensaverActivityTracker.shouldLaunchAfterIdle(
          nowUptimeMs = now,
          timeoutMinutes = state.settings.screensaverTimeoutMinutes,
          isSuppressed = false,
        )
      ) {
        isScreensaverActive = true
        return@LaunchedEffect
      }
      val timeoutMs = state.settings.screensaverTimeoutMinutes.coerceIn(1, 30) * 60_000L
      val elapsed = (now - ScreensaverActivityTracker.lastUserActivityUptimeMs).coerceAtLeast(0L)
      delay((timeoutMs - elapsed).coerceIn(1_000L, 10_000L))
    }
  }

  var wasSettingsDialogOpen by remember { mutableStateOf(false) }

  LaunchedEffect(state.homeResetTick) {
    if (state.homeResetTick > lastHandledHomeResetTick) {
      lastHandledHomeResetTick = state.homeResetTick
      restoreSettingsMenuAfterDialog = false
      sawSettingsDialogActuallyOpen = false
      wasSettingsDialogOpen = false
      savedSettingsSubmenu = SettingsSubmenu.ROOT
      savedSettingsSelectedIndex = 0
      savedSettingsLastRootIndex = 1
      isSettingsMenuOpen = false
      isCarouselSourceMenuOpen = false
    }
  }

  LaunchedEffect(anyDialogOpen) {
    if (anyDialogOpen) {
      isSettingsMenuOpen = false
      isCarouselSourceMenuOpen = false
    }
  }

  LaunchedEffect(anySettingsDialogOpen, isSettingsMenuOpen, isScreensaverActive) {
    if (anySettingsDialogOpen) {
      wasSettingsDialogOpen = true
      sawSettingsDialogActuallyOpen = true
    } else if (!isScreensaverActive &&
      restoreSettingsMenuAfterDialog &&
      sawSettingsDialogActuallyOpen &&
      !isSettingsMenuOpen
    ) {
      restoreSettingsMenuAfterDialog = false
      sawSettingsDialogActuallyOpen = false
      wasSettingsDialogOpen = false
      isSettingsMenuOpen = true
    } else if (wasSettingsDialogOpen &&
      sawSettingsDialogActuallyOpen &&
      !isSettingsMenuOpen &&
      !isScreensaverActive
    ) {
      wasSettingsDialogOpen = false
      sawSettingsDialogActuallyOpen = false
      delay(60L)
      repeat(3) {
        withFrameNanos { }
        runCatching { settingsButtonFocusRequester.requestFocus() }
      }
    }
  }

  val tvPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      viewModel.onTvPermissionResult(granted)
    }

  LaunchedEffect(state.requestTvPermissionTick) {
    if (state.requestTvPermissionTick > 0) {
      val alreadyGranted =
        ContextCompat.checkSelfPermission(context, "android.permission.READ_TV_LISTINGS") ==
          PackageManager.PERMISSION_GRANTED
      if (alreadyGranted) {
        viewModel.onTvPermissionResult(true)
      } else {
        runCatching { tvPermissionLauncher.launch("android.permission.READ_TV_LISTINGS") }
      }
    }
  }

  DisposableEffect(lifecycleOwner) {
    var firstResumeSkipped = false
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          ScreensaverActivityTracker.markUserActivity()
          isLauncherResumed = true
          if (firstResumeSkipped) {
            viewModel.onLauncherResumed()
          } else {
            firstResumeSkipped = true
          }
        }
        Lifecycle.Event.ON_PAUSE -> {
          isLauncherResumed = false
          ScreensaverActivityTracker.markUserActivity()
        }
        Lifecycle.Event.ON_STOP -> {
          isLauncherResumed = false
          // Never leave an old screensaver waiting underneath when returning from YouTube or another app.
          if (isScreensaverActive && !returnToScreensaverSettingsAfterPreview) {
            isScreensaverActive = false
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val pendingInstallerPath by viewModel.pendingInstallerPath.collectAsStateWithLifecycle()

  LaunchedEffect(pendingInstallerPath) {
    val path = pendingInstallerPath ?: return@LaunchedEffect
    viewModel.consumePendingInstallerPath()
    val apkFile = File(path)
    if (!apkFile.exists()) {
      viewModel.reportInstallerLaunchFailed(path)
      return@LaunchedEffect
    }
    val launched =
      runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent =
          Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("Vitur TV Update", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        @Suppress("DEPRECATION")
        val resolved =
          context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        for (info in resolved) {
          val pkg = info.activityInfo?.packageName ?: continue
          runCatching {
            context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        }
        context.startActivity(intent)
        true
      }.getOrDefault(false)
    if (launched) {
      viewModel.markInstallerLaunchSucceeded()
    } else {
      viewModel.reportInstallerLaunchFailed(path)
    }
  }

  val activeLayoutTheme = remember(state.settings.layoutThemeId) {
    layoutThemeForId(state.settings.layoutThemeId)
  }
  val isPsStyle = activeLayoutTheme.isPlayStationStyle

  val bakedBackground =
    remember(colors, isPsStyle) {
      val bw = 192
      val bh = 108
      val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.RGB_565)
      val canvas = AndroidCanvas(bmp)
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

      val bgTop = if (isPsStyle) Color(0xFF040814) else colors.backgroundDeep
      val bgMid = if (isPsStyle) Color(0xFF0A1B42) else colors.backgroundMid
      val bgBot = if (isPsStyle) Color(0xFF030712) else colors.backgroundDeep
      paint.shader =
        LinearGradient(
          0f,
          0f,
          0f,
          bh.toFloat(),
          intArrayOf(bgTop.toArgb(), bgMid.toArgb(), bgBot.toArgb()),
          floatArrayOf(0f, 0.5f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)

      val maxDim = bw.toFloat()
      val topCx = bw * 0.25f
      val topCy = bh * 0.14f
      val topRadius = maxDim * 0.65f
      val topColors =
        if (isPsStyle) {
          intArrayOf(Color(0x523B82F6).toArgb(), Color(0x1CDBEAFE).toArgb(), 0)
        } else {
          intArrayOf(
            colors.backgroundGlow.copy(alpha = 0.72f).toArgb(),
            colors.glowAccent.copy(alpha = 0.12f).toArgb(),
            0,
          )
        }
      paint.shader =
        RadialGradient(topCx, topCy, topRadius, topColors, floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
      canvas.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)

      val botCx = bw * 0.52f
      val botCy = bh * 0.92f
      val botRadius = maxDim * 0.50f
      val botColor = if (isPsStyle) Color(0x2E1D4ED8).toArgb() else colors.bottomGlow.toArgb()
      paint.shader =
        RadialGradient(botCx, botCy, botRadius, intArrayOf(botColor, 0), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
      canvas.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)

      bmp.asImageBitmap()
    }

  val ambientBackdropController = remember { AmbientBackdropController() }
  val onAmbientArtworkChanged = remember(ambientBackdropController) {
    { url: String?, app: com.example.model.AppItem?, hasPreviews: Boolean ->
      ambientBackdropController.update(url, app, hasPreviews)
    }
  }

  val returnHomeCallback = remember(viewModel) { { viewModel.returnToHomeScreen() } }
  val navSoundCallback = remember(viewModel) { { ev: NavSoundEvent -> viewModel.playNavSound(ev) } }
  val wallpaperMode =
    remember(state.settings.macOsWallpaperMode) {
      com.example.model.MacOsWallpaperMode.fromId(state.settings.macOsWallpaperMode)
    }
  val useCustomWallpaper =
    !activeLayoutTheme.isPlayStationStyle &&
      (activeLayoutTheme.isMacOsStyle ||
        wallpaperMode == com.example.model.MacOsWallpaperMode.LIVE ||
        wallpaperMode == com.example.model.MacOsWallpaperMode.AMBIENT ||
        (wallpaperMode == com.example.model.MacOsWallpaperMode.STATIC &&
          state.settings.macOsStaticWallpaperId != "midnight"))
  val isRandomWallpaperActive =
    useCustomWallpaper && wallpaperMode == com.example.model.MacOsWallpaperMode.AMBIENT

  CompositionLocalProvider(
    LocalNewYearMode provides state.settings.newYearMode,
    LocalOnHomeKey provides returnHomeCallback,
    LocalOnNavSound provides navSoundCallback,
    LocalViturLayoutTheme provides activeLayoutTheme,
    LocalIsRandomWallpaperActive provides isRandomWallpaperActive,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      when {
        useCustomWallpaper -> {
          val animateLiveOrbs =
            state.activeTab == LauncherTab.HOME &&
              !isSettingsMenuOpen &&
              !isCarouselSourceMenuOpen &&
              !anyDialogOpen &&
              !state.isCameraFullscreen &&
              state.fullscreenPreview == null &&
              !isUiNavigating
          MacOsWallpaperBackdrop(
            modeId = state.settings.macOsWallpaperMode,
            staticPresetId = state.settings.macOsStaticWallpaperId,
            livePresetId = state.settings.macOsLiveWallpaperId,
            randomCategoryId = state.settings.macOsRandomWallpaperCategory,
            selectedUrlsByCategory = state.settings.macOsRandomWallpaperSelectedUrls,
            customPoolsByCategory = state.settings.macOsRandomWallpaperPools,
            randomRefreshTick = state.randomWallpaperRefreshTick,
            controller = ambientBackdropController,
            animateLiveOrbs = animateLiveOrbs,
            modifier = Modifier.fillMaxSize(),
          )
        }
        state.activeTab == LauncherTab.HOME && activeLayoutTheme.isPlayStationStyle -> {
          PlayStatoonHeroBackdrop(
            controller = ambientBackdropController,
            modifier = Modifier.fillMaxSize(),
          )
        }
        else -> {
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawImage(
              image = bakedBackground,
              dstOffset = IntOffset.Zero,
              dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
              filterQuality = FilterQuality.Low,
            )
          }
        }
      }
      val activeWeatherOverlayEffect: WeatherEffectType? =
        if (state.settings.newYearMode && state.activeTab != LauncherTab.WEATHER) {
          WeatherEffectType.SNOW
        } else {
          null
        }

      if (activeWeatherOverlayEffect != null) {
        val weatherAnimationsEnabled =
          !isSettingsMenuOpen && !isCarouselSourceMenuOpen && !anyDialogOpen && !isScreensaverActive
        WeatherAnimatedOverlay(
          effect = activeWeatherOverlayEffect,
          animationsEnabled = weatherAnimationsEnabled,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Column(
        modifier =
          Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 14.dp)
      ) {
        val backToHomeCallback = remember(viewModel) { { viewModel.returnToHomeScreen() } }
        val retryCameraCallback = remember(viewModel) { { viewModel.probeCameraStream(force = true) } }
        val moveDownToCarouselCallback: () -> Unit = remember {
          {
            returnFromTopBarTick++
            Unit
          }
        }

        AeroTopBar(
          activeTab = state.activeTab,
          showWeatherTab = state.settings.showWeatherTab,
          homeResetTick = state.homeResetTick,
          isSettingsMenuOpen = isSettingsMenuOpen,
          blockFocus = isCarouselSourceMenuOpen,
          homeTabFocusRequester = homeTabFocusRequester,
          appsTabFocusRequester = appsTabFocusRequester,
          settingsButtonFocusRequester = settingsButtonFocusRequester,
          onSelectTab = {
            restoreSettingsMenuAfterDialog = false
            isSettingsMenuOpen = false
            isCarouselSourceMenuOpen = false
            viewModel.selectTab(it)
          },
          onMoveDownToCarousel = moveDownToCarouselCallback,
          onToggleSettingsMenu = {
            isCarouselSourceMenuOpen = false
            restoreSettingsMenuAfterDialog = false
            if (!isSettingsMenuOpen) {
              savedSettingsSubmenu = SettingsSubmenu.ROOT
              savedSettingsSelectedIndex = 0
              savedSettingsLastRootIndex = 1
            }
            isSettingsMenuOpen = !isSettingsMenuOpen
          },
          modifier = Modifier,
        )

        BackHandler(
          enabled =
            state.activeTab == LauncherTab.HOME &&
              !isSettingsMenuOpen &&
              !isCarouselSourceMenuOpen &&
              !anyDialogOpen
        ) {
          viewModel.resetHomeToFirstFavorite()
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize().padding(top = 10.dp)) {
          when (state.activeTab) {
            LauncherTab.HOME -> {
              HomeDashboardContent(
                state = state,
                appsTabFocusRequester = appsTabFocusRequester,
                returnFromTopBarTick = returnFromTopBarTick,
                isExternalOverlayOpen = isSettingsMenuOpen || isCarouselSourceMenuOpen,
                onAppFocused = viewModel::onAppFocused,
                onAppActivated = viewModel::onAppActivated,
                onOpenTileConfig = viewModel::openTileConfig,
                onOpenAddTile = viewModel::openAddTileDialog,
                onCarouselEntered = viewModel::settleFocusedAppOnCarouselEnter,
                onPreviewFocused = viewModel::onPreviewFocused,
                onPreviewActivated = viewModel::onPreviewActivated,
                onOpenCameraFullscreen = viewModel::openCameraFullscreen,
                onRetryCamera = retryCameraCallback,
                onPrevCamera = viewModel::selectPreviousCamera,
                onNextCamera = viewModel::selectNextCamera,
                onHdmiClick = viewModel::onHdmiInputClicked,
                onOpenHdmiConfig = viewModel::openHdmiConfig,
                onOpenWifiSettings = viewModel::openWifiSettings,
                onAdjustVolume = viewModel::adjustVolume,
                onStopVolumeAdjust = viewModel::cancelPendingVolumeAdjust,
                onAmbientArtworkChanged = onAmbientArtworkChanged,
                onHomeBack = viewModel::resetHomeToFirstFavorite,
                onOpenYandexSmartHome = viewModel::openYandexSmartHome,
                onRefreshYandex = viewModel::refreshYandexSmartHome,
                onSelectYandexRoom = viewModel::selectYandexRoom,
                onToggleYandexDevice = viewModel::toggleYandexDevice,
                onChangeYandexBrightness = viewModel::setYandexDeviceBrightness,
                onRunYandexScenario = viewModel::runYandexScenario,
                onRefreshSystemStats = viewModel::refreshHomeSystemStats,
                onBoostTv = viewModel::boostTvFromHome,
                onOpenSourceMenu = {
                  if (state.activePreviewSources.size > 1) {
                    isCarouselSourceMenuOpen = true
                  }
                },
                carouselBridgeFocusRequester = carouselSourceReturnFocusRequester,
                systemVolumeFlow = viewModel.systemVolumeFlow,
                yandexSmartHomeFlow = viewModel.yandexSmartHomeFlow,
                systemMonitorFlow = viewModel.systemMonitorFlow,
                diagnosticsFlow = viewModel.diagnosticsFlow,
                cameraResolutionFlow = viewModel.cameraResolutionFlow,
              )
            }
            LauncherTab.APPS -> {
              AppsLibraryScreen(
                apps = state.allApps,
                homeTabFocusRequester = homeTabFocusRequester,
                isOverlayOpen = isSettingsMenuOpen || isCarouselSourceMenuOpen || anyDialogOpen,
                onAppClick = viewModel::onAppActivated,
                onOpenAppMenu = viewModel::openAppContextMenu,
                onBackToHome = backToHomeCallback,
              )
            }
            LauncherTab.WEATHER -> {
              WeatherScreen(
                weather = state.weather,
                animatedWeather = state.settings.animatedWeather,
                weatherDemoActive = state.weatherDemoActive,
                weatherDemoEffectIndex = state.weatherDemoEffectIndex,
                isOverlayOpen = isSettingsMenuOpen || isCarouselSourceMenuOpen || anyDialogOpen,
                onThreeDaysDemoClick = viewModel::startOrAdvanceWeatherDemo,
                onNextDemoEffect = viewModel::nextWeatherDemoEffect,
                onStopDemo = viewModel::stopWeatherDemo,
                onBackToHome = backToHomeCallback,
              )
            }
          }
        }
      }

      AnimatedVisibility(
        visible = state.statusBanner != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier =
          Modifier.align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 58.dp),
      ) {
        state.statusBanner?.let { message ->
          val bannerShape = RoundedCornerShape(14.dp)
          Row(
            modifier =
              Modifier.background(colors.surfaceElevated.copy(alpha = 0.96f), bannerShape)
                .border(1.dp, colors.glowAccent.copy(alpha = 0.55f), bannerShape)
                .clickable { viewModel.dismissBanner() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("status_banner"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = colors.glowAccent,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = message,
              color = colors.textPrimary,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }

      if (state.isCameraFullscreen) {
        val fullscreenCamRes by viewModel.cameraResolutionFlow.collectAsStateWithLifecycle()
        FullscreenCameraOverlay(
          resolution = fullscreenCamRes,
          cameraTitle = state.activeCameraEntry?.title.orEmpty(),
          activeCameraIndex = state.activeCameraIndex,
          selectedCameraCount = state.selectedCameras.size,
          onPrevCamera = viewModel::selectPreviousCamera,
          onNextCamera = viewModel::selectNextCamera,
          onRetry = { viewModel.probeCameraStream(force = true) },
          onClose = viewModel::closeCameraFullscreen,
        )
      }

      state.fullscreenPreview?.let { preview ->
        val parentApp = state.allApps.find { it.id == preview.appId }
        FullscreenPreviewOverlay(
          preview = preview,
          app = parentApp,
          onLaunchPreviewInApp = viewModel::openPreviewInApp,
          onClose = viewModel::closeFullscreenPreview,
        )
      }

      state.configuringTileApp?.let { tileApp ->
        val currentSourceId =
          resolveDialogSourceId(
            app = tileApp,
            savedSourceId = state.settings.appPreviewSources[tileApp.id],
            sources = state.configuringAppSources,
          )

        TileConfigDialog(
          tileApp = tileApp,
          favoriteIds = state.settings.favoriteIds,
          availableSources = state.configuringAppSources,
          currentSourceId = currentSourceId,
          onSelectSource = { source -> viewModel.setAppPreviewSource(tileApp, source) },
          onMoveLeft = { viewModel.moveTile(tileApp, -1) },
          onMoveRight = { viewModel.moveTile(tileApp, 1) },
          onRemove = { viewModel.removeFromFavorites(tileApp) },
          onDismiss = viewModel::closeTileConfig,
        )
      }

      state.configuringHdmiInput?.let { hdmiInput ->
        HdmiInputConfigDialog(
          input = hdmiInput,
          onSave = { customTitle, iconType ->
            viewModel.saveHdmiCustomization(hdmiInput, customTitle, iconType)
          },
          onReset = { viewModel.resetHdmiCustomization(hdmiInput) },
          onDismiss = viewModel::closeHdmiConfig,
        )
      }

      state.contextMenuApp?.let { menuApp ->
        val currentSourceId =
          resolveDialogSourceId(
            app = menuApp,
            savedSourceId = state.settings.appPreviewSources[menuApp.id],
            sources = state.configuringAppSources,
          )

        AppContextMenuDialog(
          app = menuApp,
          isFavorite = state.settings.favoriteIds.contains(menuApp.id),
          availableSources = state.configuringAppSources,
          currentSourceId = currentSourceId,
          onLaunch = {
            viewModel.closeAppContextMenu()
            viewModel.onAppActivated(menuApp)
          },
          onToggleFavorite = { viewModel.toggleFavorite(menuApp) },
          onSelectSource = { source -> viewModel.setAppPreviewSource(menuApp, source) },
          onOpenSystemInfo = { viewModel.openAppSystemInfo(menuApp) },
          onUninstall = { viewModel.uninstallApp(menuApp) },
          onDismiss = viewModel::closeAppContextMenu,
        )
      }

      if (state.isAddTileDialogOpen) {
        AddFavoriteDialog(
          allApps = state.allApps,
          favoriteIds = state.settings.favoriteIds,
          onAddApp = viewModel::addToFavorites,
          onDismiss = viewModel::closeAddTileDialog,
        )
      }

      if (state.isSettingsOpen) {
        SettingsDialog(
          settings = state.settings,
          hasTvListingsPermission = state.hasTvListingsPermission,
          isDefaultHome = state.isDefaultHome,
          onRequestTvPermission = viewModel::requestTvListingsAccess,
          onOpenHomeSettings = viewModel::openHomeSettings,
          onPreviewNavSound = viewModel::previewNavSound,
          onSave = viewModel::saveSettings,
          onDismiss = viewModel::closeSettings,
        )
      }

      if (state.isWeatherSettingsOpen) {
        WeatherSettingsDialog(
          weatherCity = state.settings.weatherCity,
          showWeatherTab = state.settings.showWeatherTab,
          animatedWeather = state.settings.animatedWeather,
          newYearMode = state.settings.newYearMode,
          onSave = viewModel::saveWeatherSettings,
          onDismiss = viewModel::closeWeatherSettings,
        )
      }

      if (state.isCarouselSettingsOpen) {
        CarouselSettingsDialog(
          autoplayVideoPreviews = state.settings.autoplayVideoPreviews,
          showTrailers = state.settings.showTrailers,
          randomCarouselVideos = state.settings.randomCarouselVideos,
          maxPreviews = state.settings.maxPreviews,
          onSave = viewModel::saveCarouselSettings,
          onDismiss = viewModel::closeCarouselSettings,
        )
      }

      if (state.isRemoteButtonsSettingsOpen) {
        val yandexForRemote by viewModel.yandexSmartHomeFlow.collectAsStateWithLifecycle()
        RemoteButtonsSettingsDialog(
          bindings = state.settings.remoteButtonBindings,
          allApps = state.allApps,
          hdmiInputs = state.hdmiInputs,
          yandexScenarios = yandexForRemote.scenarios,
          yandexDevices = yandexForRemote.devices,
          onBindKey = viewModel::bindRemoteButtonKey,
          onClearKey = viewModel::clearRemoteButtonKey,
          onSelectAction = viewModel::updateRemoteButtonAction,
          onAddCustom = viewModel::addCustomRemoteButton,
          onRemoveCustom = viewModel::removeCustomRemoteButton,
          onRegisterCaptureListener = { listener ->
            hostActivity?.onRemoteButtonKeyCapture = listener
            // AccessibilityService may receive filtered hardware keys before Activity.dispatchKeyEvent.
            // Keep the service-side learning callback in sync so branded OTT keys remain learnable.
            RemoteKeyAccessibilityService.captureListener = listener
          },
          onDismiss = {
            hostActivity?.onRemoteButtonKeyCapture = null
            RemoteKeyAccessibilityService.captureListener = null
            viewModel.closeRemoteButtonsSettings()
          },
        )
      }

      if (state.isCameraSettingsOpen) {
        CameraSettingsDialog(
          disableCamera = state.settings.disableCamera,
          cameraInsteadOfCarousel = state.settings.cameraInsteadOfCarousel,
          selectedCameraCount = state.selectedCameras.size,
          totalCameraCount = state.cameraPlaylist.size,
          hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
          onOpenCameraSelection = viewModel::openCameraSelection,
          onOpenCameraReorder = viewModel::openCameraReorder,
          onSave = viewModel::saveCameraSettings,
          onDismiss = viewModel::closeCameraSettings,
        )
      }

      if (state.isCameraSelectionOpen) {
        val selectedCameraIds =
          if (state.settings.hasCustomCameraSelection) {
            state.settings.selectedCameraIds
          } else {
            state.cameraPlaylist.map { it.id }
          }
        CameraSelectionDialog(
          cameras = state.cameraPlaylist,
          selectedIds = selectedCameraIds,
          isLoading = state.isCameraPlaylistLoading,
          errorMessage = state.cameraPlaylistError,
          onToggleCamera = viewModel::toggleCameraSelection,
          onRefresh = viewModel::refreshCameraPlaylist,
          onDismiss = viewModel::closeCameraSelection,
        )
      }

      if (state.isCameraReorderOpen) {
        CameraReorderDialog(
          cameras = state.selectedCameras,
          isLoading = state.isCameraPlaylistLoading,
          onMoveCamera = viewModel::moveSelectedCamera,
          onRefresh = viewModel::refreshCameraPlaylist,
          onDismiss = viewModel::closeCameraReorder,
        )
      }

      if (state.isAboutOpen) {
        AboutAppDialog(
          githubBuildNumber = state.githubBuildNumber,
          isCheckingGithubBuild = state.isCheckingGithubBuild,
          onForceUpdate = viewModel::checkGithubAndForceUpdate,
          onOpenNetworkDiagnostics = {
            viewModel.closeAbout()
            viewModel.openNetworkDiagnostics()
          },
          onDismiss = viewModel::closeAbout,
        )
      }

      if (state.appUpdatePhase !is AppUpdatePhase.Idle) {
        AppUpdateDialog(
          phase = state.appUpdatePhase,
          onRetryDownload = viewModel::startForceUpdate,
          onDownloadUpdate = viewModel::startForceUpdate,
          onRetryVersionCheck = viewModel::checkGithubAndForceUpdate,
          onPostponeUpdate = viewModel::postponeAvailableUpdate,
          onOpenInstallPermission = viewModel::openInstallUnknownSourcesSettings,
          onInstallPendingApk = viewModel::installPendingUpdateApk,
          onCancelDownload = viewModel::cancelForceUpdate,
          onDismiss = viewModel::dismissUpdateDialog,
        )
      }

      if (state.isAppearanceOpen) {
        AppearanceDialog(
          currentThemeId = state.settings.themeId,
          onSelectTheme = viewModel::setThemeId,
          onDismiss = viewModel::closeAppearance,
        )
      }

      if (state.isThemesOpen) {
        LayoutThemesDialog(
          currentLayoutThemeId = state.settings.layoutThemeId,
          onSelectLayoutTheme = viewModel::setLayoutThemeId,
          onDismiss = viewModel::closeThemes,
        )
      }

      if (state.isWallpaperOpen) {
        WallpaperDialog(
          currentModeId = state.settings.macOsWallpaperMode,
          currentStaticId = state.settings.macOsStaticWallpaperId,
          currentLiveId = state.settings.macOsLiveWallpaperId,
          currentRandomCategoryId = state.settings.macOsRandomWallpaperCategory,
          selectedUrlsByCategory = state.settings.macOsRandomWallpaperSelectedUrls,
          customPoolsByCategory = state.settings.macOsRandomWallpaperPools,
          isRefreshingRandomWallpapers = state.isRefreshingRandomWallpapers,
          onSelectMode = viewModel::setMacOsWallpaperMode,
          onSelectStaticPreset = viewModel::setMacOsStaticWallpaperId,
          onSelectLivePreset = viewModel::setMacOsLiveWallpaperId,
          onSelectRandomCategory = viewModel::setMacOsRandomWallpaperCategory,
          onSaveCategorySelection = viewModel::setMacOsRandomWallpaperSelection,
          onSaveAutoCategorySelections = viewModel::saveAutoRandomWallpaperSelections,
          onRefreshRandomWallpapers = viewModel::refreshAllRandomWallpapers,
          onRefreshCategory = viewModel::refreshRandomWallpaperCategory,
          onDismiss = viewModel::closeWallpaperSettings,
        )
      }

      if (isSettingsMenuOpen) {
        SettingsMenuOverlay(
          initialSubmenu = savedSettingsSubmenu,
          initialSelectedIndex = savedSettingsSelectedIndex,
          initialLastRootIndex = savedSettingsLastRootIndex,
          onStateChanged = { submenu, selectedIdx, lastRoot ->
            savedSettingsSubmenu = submenu
            savedSettingsSelectedIndex = selectedIdx
            savedSettingsLastRootIndex = lastRoot
          },
          onOpenSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openSettings()
          },
          onOpenCameraSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openCameraSettings()
          },
          onOpenWeatherSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openWeatherSettings()
          },
          onOpenScreensaverSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            isSettingsMenuOpen = false
            isScreensaverSettingsOpen = true
          },
          onOpenCarouselSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openCarouselSettings()
          },
          onOpenRemoteButtonsSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openRemoteButtonsSettings()
          },
          onOpenThemes = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openThemes()
          },
          onOpenWallpaper = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openWallpaperSettings()
          },
          onOpenNetworkDiagnostics = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openNetworkDiagnostics()
          },
          onOpenYandexSmartHome = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openYandexSmartHome()
          },
          onOpenAppearance = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openAppearance()
          },
          onOpenSystemSettings = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = false
            viewModel.openSystemSettings()
          },
          onOpenAbout = {
            sawSettingsDialogActuallyOpen = false
            wasSettingsDialogOpen = true
            restoreSettingsMenuAfterDialog = true
            viewModel.openAbout()
          },
          onDismiss = { restoreFocus ->
            isSettingsMenuOpen = false
            if (restoreFocus) {
              restoreSettingsMenuAfterDialog = false
              runCatching { settingsButtonFocusRequester.requestFocus() }
            }
          },
          modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
        )
      }

      if (isCarouselSourceMenuOpen && state.activeTab == LauncherTab.HOME) {
        val targetApp = state.settledApp ?: state.favoriteApps.firstOrNull()
        if (targetApp != null && state.activePreviewSources.size > 1) {
          CarouselSourceMenuOverlay(
            appTitle = targetApp.title,
            sources = state.activePreviewSources,
            activeSourceId = state.activePreviewSourceId,
            onSelectSource = { source -> viewModel.setAppPreviewSource(targetApp, source) },
            onDismiss = {
              runCatching { carouselSourceReturnFocusRequester.requestFocus() }
              isCarouselSourceMenuOpen = false
            },
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
          )
        } else {
          isCarouselSourceMenuOpen = false
        }
      }

      if (isDiagnosticsOpen) {
        val diagnosticsState by viewModel.diagnosticsFlow.collectAsStateWithLifecycle()
        NetworkDiagnosticsDialog(
          diagnostics = diagnosticsState,
          onRunCheck = viewModel::runNetworkDiagnostics,
          onDismiss = viewModel::closeNetworkDiagnostics,
        )
      }

      if (isYandexOpen) {
        val yandexDialogState by viewModel.yandexSmartHomeFlow.collectAsStateWithLifecycle()
        YandexSmartHomeDialog(
          state = yandexDialogState,
          onSaveToken = viewModel::saveYandexTokenAndLoad,
          onClearToken = viewModel::clearYandexToken,
          onOpenTokenSetup = viewModel::openYandexTokenSetup,
          onCancelTokenSetup = viewModel::cancelYandexTokenSetup,
          onRefresh = viewModel::refreshYandexSmartHome,
          onSelectRoom = viewModel::selectYandexRoom,
          onToggleDevice = viewModel::toggleYandexDevice,
          onChangeBrightness = viewModel::setYandexDeviceBrightness,
          onRunScenario = viewModel::runYandexScenario,
          showOnHomeInsteadOfCarousel = state.settings.yandexInsteadOfCarousel,
          onToggleShowOnHome = viewModel::setYandexInsteadOfCarousel,
          onDismiss = viewModel::closeYandexSmartHome,
        )
      }

      if (isScreensaverSettingsOpen) {
        ScreensaverSettingsDialog(
          enabled = state.settings.screensaverEnabled,
          timeoutMinutes = state.settings.screensaverTimeoutMinutes,
          slideIntervalSeconds = state.settings.screensaverSlideIntervalSeconds,
          showClockWeather = state.settings.screensaverShowClockWeather,
          onToggleEnabled = viewModel::setScreensaverEnabled,
          onSelectTimeoutMinutes = viewModel::setScreensaverTimeoutMinutes,
          onSelectSlideIntervalSeconds = viewModel::setScreensaverSlideIntervalSeconds,
          onToggleShowClockWeather = viewModel::setScreensaverShowClockWeather,
          onStartNow = {
            isScreensaverSettingsOpen = false
            returnToScreensaverSettingsAfterPreview = true
            ScreensaverActivityTracker.markUserActivity()
            isScreensaverActive = true
          },
          onDismiss = {
            returnToScreensaverSettingsAfterPreview = false
            isScreensaverSettingsOpen = false
            ScreensaverActivityTracker.markUserActivity()
          },
        )
      }

      if (isScreensaverActive) {
        ScreensaverOverlay(
          weather = state.weather,
          randomCategoryId = state.settings.macOsRandomWallpaperCategory,
          selectedUrlsByCategory = state.settings.macOsRandomWallpaperSelectedUrls,
          customPoolsByCategory = state.settings.macOsRandomWallpaperPools,
          slideIntervalSeconds = state.settings.screensaverSlideIntervalSeconds,
          showClockWeather = state.settings.screensaverShowClockWeather,
          onDismiss = {
            isScreensaverActive = false
            ScreensaverActivityTracker.markUserActivity()
            if (returnToScreensaverSettingsAfterPreview) {
              returnToScreensaverSettingsAfterPreview = false
              isScreensaverSettingsOpen = true
            }
          },
        )
      }

      // Zero-cost software night-mode dim scrim: handled globally by TYPE_ACCESSIBILITY_OVERLAY
      // whenever the Accessibility service is connected (avoids double-dimming).
      val isServiceConnected by
        RemoteKeyAccessibilityService.isServiceConnected.collectAsStateWithLifecycle()
      val isGlobalOverlayAvailable by
        RemoteKeyAccessibilityService.isGlobalOverlayAvailable.collectAsStateWithLifecycle()
      val isGlobalOverlayActive = isServiceConnected && isGlobalOverlayAvailable
      if (!isGlobalOverlayActive) {
        val dimAlpha = ((100 - state.nightBrightnessPercent).coerceIn(0, 80)) / 100f
        if (dimAlpha > 0f) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha))
                .testTag("night_dim_scrim"),
          )
        }

        if (state.isBrightnessSliderOpen && !isScreensaverActive) {
          NightBrightnessOverlay(
            brightnessPercent = state.nightBrightnessPercent,
            onAdjust = viewModel::adjustNightBrightness,
            onSetBrightness = viewModel::setNightBrightnessPercent,
            onDismiss = viewModel::closeBrightnessSlider,
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 28.dp),
          )
        }
      }

      if (state.settings.showFpsCounter && !isScreensaverActive) {
        FpsCounterOverlay(
          modifier =
            Modifier.align(Alignment.TopStart)
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(start = 12.dp, top = 6.dp)
        )
      }
    }
  }
}

@Composable
private fun FpsCounterOverlay(modifier: Modifier = Modifier) {
  val colors = ViturTheme.colors
  var currentFps by remember { mutableIntStateOf(0) }

  DisposableEffect(Unit) {
    val choreographer = Choreographer.getInstance()
    var windowStartNanos = 0L
    var lastFrameNanos = 0L
    var framesInWindow = 0
    var active = true

    val callback =
      object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
          if (!active) return
          if (windowStartNanos == 0L) {
            windowStartNanos = frameTimeNanos
            lastFrameNanos = frameTimeNanos
          } else {
            val deltaNanos = frameTimeNanos - lastFrameNanos
            if (deltaNanos >= 2_000_000L) {
              framesInWindow++
              lastFrameNanos = frameTimeNanos
            }
            val elapsedNanos = frameTimeNanos - windowStartNanos
            if (elapsedNanos >= 750_000_000L) {
              val measured = ((framesInWindow * 1_000_000_000.0) / elapsedNanos).roundToInt()
              val capped = measured.coerceIn(1, 60)
              if (capped != currentFps) {
                currentFps = capped
              }
              windowStartNanos = frameTimeNanos
              framesInWindow = 0
            }
          }
          choreographer.postFrameCallback(this)
        }
      }

    choreographer.postFrameCallback(callback)
    onDispose {
      active = false
      choreographer.removeFrameCallback(callback)
    }
  }

  val fpsShape = RoundedCornerShape(10.dp)
  val fpsAccent =
    when {
      currentFps >= 55 -> Color(0xFF4ADE80)
      currentFps >= 40 -> colors.glowAccent
      else -> Color(0xFFFBBF24)
    }
  Box(
    modifier =
      modifier
        .background(colors.backgroundDeep.copy(alpha = 0.82f), fpsShape)
        .border(1.dp, fpsAccent.copy(alpha = 0.65f), fpsShape)
        .focusProperties { canFocus = false }
        .padding(horizontal = 10.dp, vertical = 4.dp)
        .testTag("fps_counter_hud"),
  ) {
    Text(
      text = if (currentFps > 0) "$currentFps FPS" else "-- FPS",
      color =
        when {
          currentFps >= 55 -> Color(0xFF4ADE80)
          currentFps >= 40 -> colors.textPrimary
          else -> Color(0xFFFBBF24)
        },
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}

private fun resolveDialogSourceId(
  app: com.example.model.AppItem,
  savedSourceId: String?,
  sources: List<PreviewSourceOption>,
): String {
  if (!savedSourceId.isNullOrBlank() && sources.any { it.id == savedSourceId }) {
    return savedSourceId
  }
  when (app.presetKey) {
    "smarttube" ->
      sources.firstOrNull {
        it.id != PreviewSourceOption.ID_ALL &&
          (it.label.contains("рекоменд", ignoreCase = true) ||
            it.label.contains("recommend", ignoreCase = true))
      }?.let { return it.id }
    "lampa" ->
      sources.firstOrNull {
        it.id == PreviewSourceOption.ID_CUB_FAVORITES ||
          (it.id != PreviewSourceOption.ID_ALL &&
            (it.label.contains("избран", ignoreCase = true) ||
              it.label.contains("заклад", ignoreCase = true) ||
              it.label.contains("favorite", ignoreCase = true) ||
              it.label.contains("bookmark", ignoreCase = true)))
      }?.let { return it.id }
    "lazymedia" ->
      sources.firstOrNull {
        it.id == PreviewSourceOption.ID_WATCH_NEXT ||
          (it.id != PreviewSourceOption.ID_ALL &&
            (it.label.contains("истор", ignoreCase = true) ||
              it.label.contains("history", ignoreCase = true) ||
              it.label.contains("избран", ignoreCase = true) ||
              it.label.contains("favorite", ignoreCase = true)))
      }?.let { return it.id }
  }
  return sources.firstOrNull()?.id ?: PreviewSourceOption.ID_ALL
}
