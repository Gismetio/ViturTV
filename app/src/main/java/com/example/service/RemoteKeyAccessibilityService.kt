package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.example.MainActivity
import com.example.data.LauncherPreferencesRepository
import com.example.data.YandexSmartHomeService
import com.example.model.NightBrightnessDefaults
import com.example.model.RemoteButtonActionType
import com.example.model.RemoteButtonBinding
import com.example.model.RemoteButtonDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Lightweight AccessibilityService used strictly for filtering hardware remote key events
 * (including branded OTT buttons such as Иви, Okko, VK Видео, Rutube, Kion, Wink, and PatchWall)
 * and drawing the global night-mode dim scrim + compact brightness slider over any app via
 * TYPE_ACCESSIBILITY_OVERLAY.
 *
 * Zero UI/FPS overhead: does NOT subscribe to accessibility window events and cannot read screen content.
 */
class RemoteKeyAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val mainHandler = Handler(Looper.getMainLooper())
  private var consumedKeyUpKeyCode: Int? = null
  private var consumedKeyUpScanCode: Int? = null
  private var brightnessOverlay: GlobalBrightnessOverlayController? = null
  private var saveBrightnessJob: Job? = null
  @Volatile private var lastUserAdjustUptimeMs: Long = 0L
  private val prefsRepo by lazy { LauncherPreferencesRepository(applicationContext) }

  override fun onServiceConnected() {
    super.onServiceConnected()
    android.util.Log.i(
      "ViturRemoteKeys",
      "service_connected filterKeys=${runCatching { serviceInfo?.flags?.and(AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0 }.getOrDefault(false)}",
    )
    runCatching {
      val existing = serviceInfo
      if (existing != null &&
        ((existing.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) == 0 ||
          (existing.flags and AccessibilityServiceInfo.DEFAULT) == 0)
      ) {
        if (existing.eventTypes == 0) {
          existing.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        }
        existing.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
        existing.flags =
          existing.flags or
            AccessibilityServiceInfo.DEFAULT or
            AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        serviceInfo = existing
      }
    }
    activeInstance = this
    _isServiceConnected.value = true

    val controller =
      runCatching {
        GlobalBrightnessOverlayController(
          serviceContext = this,
          onBrightnessChanged = { newPercent ->
            lastUserAdjustUptimeMs = SystemClock.uptimeMillis()
            _globalBrightnessPercent.value = newPercent
            schedulePersistBrightness(newPercent)
          },
          onOverlayError = {
            _isGlobalOverlayAvailable.value = false
          },
        )
      }.getOrNull()
    brightnessOverlay = controller
    _isGlobalOverlayAvailable.value = controller != null

    serviceScope.launch {
      runCatching {
        val repo = LauncherPreferencesRepository(applicationContext)
        val settings = repo.settingsFlow.firstOrNull()
        if (settings != null) {
          cachedBindings = settings.remoteButtonBindings
          val brightness =
            NightBrightnessDefaults.clampBrightnessPercent(
              NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT - settings.nightDimPercent.coerceIn(0, 80)
            )
          _globalBrightnessPercent.value = brightness
          // Defer initial TYPE_ACCESSIBILITY_OVERLAY window attachment until Android 14+ finishes
          // attaching the service window token so WindowManager.addView cannot race on connect.
          mainHandler.postDelayed(
            {
              if (activeInstance === this@RemoteKeyAccessibilityService) {
                runCatching {
                  controller?.applyBrightness(brightness, notifyListener = false)
                }
              }
            },
            150L,
          )
        }
      }
    }
  }

  private fun schedulePersistBrightness(brightnessPercent: Int) {
    val dimPercent = NightBrightnessDefaults.dimPercentForBrightness(brightnessPercent)
    saveBrightnessJob?.cancel()
    saveBrightnessJob =
      serviceScope.launch {
        delay(450L)
        runCatching {
          prefsRepo.updateNightDimPercent(dimPercent)
        }
      }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

  override fun onInterrupt() = Unit

  override fun onUnbind(intent: Intent?): Boolean {
    teardownOverlay()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    teardownOverlay()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun teardownOverlay() {
    mainHandler.removeCallbacksAndMessages(null)
    saveBrightnessJob?.cancel()
    runCatching { brightnessOverlay?.destroy() }
    brightnessOverlay = null
    if (activeInstance === this) {
      activeInstance = null
    }
    _isServiceConnected.value = false
    _isGlobalOverlayAvailable.value = false
  }

  override fun onKeyEvent(event: KeyEvent): Boolean {
    val keyCode = event.keyCode
    val scanCode = event.scanCode
    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
      keyCode != KeyEvent.KEYCODE_DPAD_UP &&
      keyCode != KeyEvent.KEYCODE_DPAD_DOWN &&
      keyCode != KeyEvent.KEYCODE_DPAD_LEFT &&
      keyCode != KeyEvent.KEYCODE_DPAD_RIGHT &&
      keyCode != KeyEvent.KEYCODE_DPAD_CENTER &&
      keyCode != KeyEvent.KEYCODE_ENTER &&
      keyCode != KeyEvent.KEYCODE_BACK
    ) {
      android.util.Log.i(
        "ViturRemoteKeys",
        "key_down code=$keyCode scan=$scanCode capture=${captureListener != null} binding=${RemoteButtonDefaults.findMatchingBinding(cachedBindings, keyCode, scanCode)?.id ?: "none"} foreground=$isLauncherInForeground handler=${activeActionHandler != null}",
      )
    }

    if (event.action == KeyEvent.ACTION_UP &&
      consumedKeyUpKeyCode == keyCode &&
      consumedKeyUpScanCode == scanCode
    ) {
      consumedKeyUpKeyCode = null
      consumedKeyUpScanCode = null
      return true
    }

    // 1. Key-learning mode inside Settings -> Кнопки пульта takes top priority
    val capture = captureListener
    if (capture != null) {
      val isCancelOrNavKey =
        keyCode == KeyEvent.KEYCODE_BACK ||
          keyCode == KeyEvent.KEYCODE_ESCAPE ||
          keyCode == KeyEvent.KEYCODE_DPAD_UP ||
          keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
          keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
          keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
          keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
          keyCode == KeyEvent.KEYCODE_ENTER ||
          keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
          keyCode == KeyEvent.KEYCODE_HOME ||
          keyCode == KeyEvent.KEYCODE_POWER ||
          keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
          keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
          keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
      if (isCancelOrNavKey) {
        return false
      }
      if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
        consumedKeyUpKeyCode = keyCode
        consumedKeyUpScanCode = scanCode
        mainHandler.post { capture(keyCode, scanCode) }
      }
      return true
    }

    // 2. Check for a matching bound remote button (allows cycling brightness while HUD is open!)
    val match =
      RemoteButtonDefaults.findMatchingBinding(
        bindings = cachedBindings,
        keyCode = keyCode,
        scanCode = scanCode,
      )
    val overlay = brightnessOverlay
    val isHudShowing = overlay?.isHudVisible == true

    if (match != null && match.actionType != RemoteButtonActionType.NONE && !isRemapDialogOpen) {
      if (match.actionType == RemoteButtonActionType.ADJUST_BRIGHTNESS) {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
          consumedKeyUpKeyCode = keyCode
          consumedKeyUpScanCode = scanCode
          val shown = overlay?.openOrCycle() == true
          if (!shown) {
            val handler = activeActionHandler
            if (handler != null && isLauncherInForeground) {
              mainHandler.post { handler(match) }
            } else {
              showToast("Не удалось показать ползунок яркости")
            }
          }
        }
        return true
      }

      if (!isHudShowing) {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
          consumedKeyUpKeyCode = keyCode
          consumedKeyUpScanCode = scanCode
          val handler = activeActionHandler
          if (handler != null && (isLauncherInForeground || !isPureBackgroundAction(match.actionType))) {
            mainHandler.post {
              val handled = handler(match)
              if (!handled) {
                executeGlobalFallbackAction(match)
              }
            }
          } else {
            executeGlobalFallbackAction(match)
          }
        }
        return true
      }
    }

    // 3. While the global brightness HUD is visible over any video player/app,
    //    capture Left/Right to dim/brighten and Back/OK/Up/Down to close cleanly without pausing video.
    if (isHudShowing && overlay != null) {
      when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> {
          if (event.action == KeyEvent.ACTION_DOWN) {
            overlay.adjust(-NightBrightnessDefaults.STEP_PERCENT)
          }
          return true
        }
        KeyEvent.KEYCODE_DPAD_RIGHT -> {
          if (event.action == KeyEvent.ACTION_DOWN) {
            overlay.adjust(+NightBrightnessDefaults.STEP_PERCENT)
          }
          return true
        }
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_ESCAPE,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN -> {
          if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            consumedKeyUpKeyCode = keyCode
            consumedKeyUpScanCode = scanCode
            overlay.hideHud()
          }
          return true
        }
      }
    }

    return false
  }

  private fun isPureBackgroundAction(type: RemoteButtonActionType): Boolean =
    type == RemoteButtonActionType.TOGGLE_YANDEX_DEVICE ||
      type == RemoteButtonActionType.RUN_YANDEX_SCENARIO ||
      type == RemoteButtonActionType.TOGGLE_MUTE ||
      type == RemoteButtonActionType.OPEN_SYSTEM_SETTINGS

  private fun executeGlobalFallbackAction(binding: RemoteButtonBinding) {
    when (binding.actionType) {
      RemoteButtonActionType.NONE -> Unit
      RemoteButtonActionType.ADJUST_BRIGHTNESS -> brightnessOverlay?.openOrCycle()
      RemoteButtonActionType.TOGGLE_MUTE -> {
        val am = getSystemService(AudioManager::class.java)
        runCatching {
          am?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_TOGGLE_MUTE,
            AudioManager.FLAG_SHOW_UI,
          )
        }
      }
      RemoteButtonActionType.OPEN_SYSTEM_SETTINGS -> {
        runCatching {
          val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          startActivity(intent)
        }
      }
      RemoteButtonActionType.TOGGLE_YANDEX_DEVICE -> {
        serviceScope.launch {
          val yandex = YandexSmartHomeService(applicationContext)
          if (!yandex.hasToken()) {
            showToast("Умный дом Яндекс не настроен")
            return@launch
          }
          yandex
            .fetchHomeInfo()
            .onSuccess { snapshot ->
              val device = snapshot.devices.firstOrNull { it.id == binding.targetId }
              if (device == null || !device.supportsOnOff) {
                showToast("Устройство «${binding.targetLabel}» не найдено")
                return@onSuccess
              }
              val targetOn = !device.isOn
              yandex
                .setDeviceOnOff(device.id, targetOn)
                .onSuccess {
                  showToast("${device.name}: ${if (targetOn) "включено" else "выключено"}")
                }
                .onFailure {
                  showToast("Ошибка управления «${device.name}»")
                }
            }
            .onFailure {
              showToast("Не удалось подключиться к Умному дому")
            }
        }
      }
      RemoteButtonActionType.RUN_YANDEX_SCENARIO -> {
        serviceScope.launch {
          val yandex = YandexSmartHomeService(applicationContext)
          if (!yandex.hasToken()) {
            showToast("Умный дом Яндекс не настроен")
            return@launch
          }
          yandex
            .runScenario(binding.targetId)
            .onSuccess { showToast("Сценарий «${binding.targetLabel}» запущен") }
            .onFailure { showToast("Ошибка сценария «${binding.targetLabel}»") }
        }
      }
      else -> {
        runCatching {
          val intent =
            Intent(applicationContext, MainActivity::class.java).apply {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
              putExtra(EXTRA_REMOTE_BINDING_ID, binding.id)
            }
          startActivity(intent)
        }
      }
    }
  }

  private fun showToast(message: String) {
    mainHandler.post {
      Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
    }
  }

  companion object {
    const val EXTRA_REMOTE_BINDING_ID = "extra_remote_binding_id"

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _isGlobalOverlayAvailable = MutableStateFlow(false)
    val isGlobalOverlayAvailable: StateFlow<Boolean> = _isGlobalOverlayAvailable.asStateFlow()

    private val _globalBrightnessPercent =
      MutableStateFlow(NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT)
    val globalBrightnessPercent: StateFlow<Int> = _globalBrightnessPercent.asStateFlow()

    @Volatile private var activeInstance: RemoteKeyAccessibilityService? = null
    @Volatile var cachedBindings: List<RemoteButtonBinding> = emptyList()
    @Volatile var captureListener: ((keyCode: Int, scanCode: Int) -> Unit)? = null
    @Volatile var activeActionHandler: ((RemoteButtonBinding) -> Boolean)? = null
    @Volatile var isLauncherInForeground: Boolean = false
    @Volatile var isRemapDialogOpen: Boolean = false

    fun applyBrightnessFromApp(percent: Int) {
      val clamped = NightBrightnessDefaults.clampBrightnessPercent(percent)
      activeInstance?.lastUserAdjustUptimeMs = SystemClock.uptimeMillis()
      _globalBrightnessPercent.value = clamped
      activeInstance?.brightnessOverlay?.applyBrightness(clamped, notifyListener = false)
    }

    /**
     * Passive sync from DataStore emissions. Never overrides the live global HUD or an
     * in-flight debounced save, preventing the slider from bouncing back (e.g. 50% -> 40% -> 50% -> 40%).
     */
    fun applyBrightnessFromSettingsSync(percent: Int) {
      val service = activeInstance ?: run {
        _globalBrightnessPercent.value = NightBrightnessDefaults.clampBrightnessPercent(percent)
        return
      }
      val overlay = service.brightnessOverlay
      if (overlay?.isHudVisible == true) return
      if (service.saveBrightnessJob?.isActive == true) return
      val lastAdjust = service.lastUserAdjustUptimeMs
      if (lastAdjust > 0L && SystemClock.uptimeMillis() - lastAdjust < 1_500L) return
      val clamped = NightBrightnessDefaults.clampBrightnessPercent(percent)
      if (_globalBrightnessPercent.value == clamped) return
      _globalBrightnessPercent.value = clamped
      overlay?.applyBrightness(clamped, notifyListener = false)
    }

    fun requestOpenOrCycleBrightness(): Boolean {
      if (!_isGlobalOverlayAvailable.value) return false
      val overlay = activeInstance?.brightnessOverlay ?: return false
      return overlay.openOrCycle()
    }

    fun isServiceEnabledInSettings(context: Context): Boolean =
      runCatching {
        val enabled =
          Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
          ) ?: return@runCatching false
        val comp = ComponentName(context, RemoteKeyAccessibilityService::class.java)
        val full = comp.flattenToString()
        val short = comp.flattenToShortString()
        enabled.split(':').any { it.equals(full, ignoreCase = true) || it.equals(short, ignoreCase = true) }
      }.getOrDefault(false)

    internal fun buildDirectAccessibilityIntents(context: Context): List<Intent> {
      val component = ComponentName(context, RemoteKeyAccessibilityService::class.java)
      val flattened = component.flattenToString()
      val detailsIntent =
        Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS").apply {
          putExtra(Intent.EXTRA_COMPONENT_NAME, component)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      val highlightedListIntent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
          putExtra(":settings:fragment_args_key", flattened)
          putExtra(
            ":settings:show_fragment_args",
            android.os.Bundle().apply { putString(":settings:fragment_args_key", flattened) },
          )
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      val plainListIntent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      val generalSettingsIntent =
        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return listOf(detailsIntent, highlightedListIntent, plainListIntent, generalSettingsIntent)
    }

    fun openAccessibilitySettings(context: Context) {
      val candidates = buildDirectAccessibilityIntents(context)
      val pm = context.packageManager
      var launchedIndex = -1
      for ((idx, intent) in candidates.withIndex()) {
        val resolvable = runCatching { intent.resolveActivity(pm) != null }.getOrDefault(false)
        if (!resolvable && idx < candidates.lastIndex) continue
        val started = runCatching { context.startActivity(intent) }.isSuccess
        if (started) {
          launchedIndex = idx
          break
        }
      }
      // Show a short hint when the TV firmware opens the general list instead of the service toggle
      if (launchedIndex != 0) {
        Toast.makeText(
          context,
          "Включите «Vitur TV — Кнопки пульта» в списке спецвозможностей",
          Toast.LENGTH_LONG,
        ).show()
      }
    }

    fun buildAdbUnlockCommand(packageName: String): String =
      "adb shell appops set $packageName ACCESS_RESTRICTED_SETTINGS allow"

    fun buildAdbEnableServiceCommand(context: Context): String {
      val component = ComponentName(context, RemoteKeyAccessibilityService::class.java).flattenToString()
      return "adb shell settings put secure enabled_accessibility_services $component"
    }

    fun isRestrictedSettingsBlocked(context: Context): Boolean {
      if (Build.VERSION.SDK_INT >= 35) {
        val ecmBlocked =
          runCatching {
            val ecm = context.getSystemService("enhanced_confirmation") ?: return@runCatching false
            val method =
              ecm.javaClass.methods.firstOrNull {
                it.name == "isRestricted" && it.parameterTypes.size == 2
              } ?: return@runCatching false
            (method.invoke(ecm, context.packageName, "android:access_restricted_settings") as? Boolean == true) ||
              (method.invoke(ecm, context.packageName, android.Manifest.permission.BIND_ACCESSIBILITY_SERVICE) as? Boolean == true)
          }.getOrDefault(false)
        if (ecmBlocked) return true
      }
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
      return runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return@runCatching false
        val mode =
          appOps.unsafeCheckOpNoThrow(
            "android:access_restricted_settings",
            Process.myUid(),
            context.packageName,
          )
        mode == AppOpsManager.MODE_IGNORED || mode == AppOpsManager.MODE_ERRORED
      }.getOrDefault(false)
    }

    fun openAppInfoSettings(context: Context) {
      val detailsIntent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.fromParts("package", context.packageName, null)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      val started = runCatching { context.startActivity(detailsIntent) }.isSuccess
      if (started) {
        Toast.makeText(
          context,
          "Внизу экрана «О приложении» нажмите «Разрешить ограниченные настройки» (или ADBTV)",
          Toast.LENGTH_LONG,
        ).show()
      } else {
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
      }
    }
  }
}
