package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.example.MainActivity
import com.example.data.LauncherPreferencesRepository
import com.example.data.YandexSmartHomeService
import com.example.model.RemoteButtonActionType
import com.example.model.RemoteButtonBinding
import com.example.model.RemoteButtonDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Lightweight AccessibilityService used strictly for filtering hardware remote key events
 * (including branded OTT buttons such as Иви, Okko, VK Видео, Rutube, Kion, Wink, and PatchWall).
 *
 * Zero UI/FPS overhead: does NOT subscribe to accessibility window events and cannot read screen content.
 */
class RemoteKeyAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val mainHandler = Handler(Looper.getMainLooper())
  private var consumedKeyUpKeyCode: Int? = null
  private var consumedKeyUpScanCode: Int? = null

  override fun onServiceConnected() {
    super.onServiceConnected()
    runCatching {
      val info = serviceInfo ?: AccessibilityServiceInfo()
      info.eventTypes = 0
      info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
      info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
      serviceInfo = info
    }
    _isServiceConnected.value = true
    serviceScope.launch {
      runCatching {
        val repo = LauncherPreferencesRepository(applicationContext)
        cachedBindings = repo.settingsFlow.firstOrNull()?.remoteButtonBindings.orEmpty()
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

  override fun onInterrupt() = Unit

  override fun onUnbind(intent: Intent?): Boolean {
    _isServiceConnected.value = false
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    _isServiceConnected.value = false
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onKeyEvent(event: KeyEvent): Boolean {
    val keyCode = event.keyCode
    val scanCode = event.scanCode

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

    // 2. Normal operation: fast O(N) check against in-memory bindings cache
    val match =
      RemoteButtonDefaults.findMatchingBinding(
        bindings = cachedBindings,
        keyCode = keyCode,
        scanCode = scanCode,
      ) ?: return false

    if (match.actionType == RemoteButtonActionType.NONE) return false

    // Do not fire normal actions while Settings -> Кнопки пульта dialog is open
    if (isRemapDialogOpen) return false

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

  private fun isPureBackgroundAction(type: RemoteButtonActionType): Boolean =
    type == RemoteButtonActionType.TOGGLE_YANDEX_DEVICE ||
      type == RemoteButtonActionType.RUN_YANDEX_SCENARIO ||
      type == RemoteButtonActionType.TOGGLE_MUTE ||
      type == RemoteButtonActionType.OPEN_SYSTEM_SETTINGS

  private fun executeGlobalFallbackAction(binding: RemoteButtonBinding) {
    when (binding.actionType) {
      RemoteButtonActionType.NONE -> Unit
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
        // Bring Vitur TV launcher to the front for launcher UI actions (brightness slider, camera, boost, etc.)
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

    @Volatile var cachedBindings: List<RemoteButtonBinding> = emptyList()
    @Volatile var captureListener: ((keyCode: Int, scanCode: Int) -> Unit)? = null
    @Volatile var activeActionHandler: ((RemoteButtonBinding) -> Boolean)? = null
    @Volatile var isLauncherInForeground: Boolean = false
    @Volatile var isRemapDialogOpen: Boolean = false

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

    fun openAccessibilitySettings(context: Context) {
      val intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { context.startActivity(intent) }
        .onFailure {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
          }
        }
      Toast.makeText(
        context,
        "Включите «Vitur TV — Кнопки пульта» в списке спецвозможностей",
        Toast.LENGTH_LONG,
      ).show()
    }
  }
}
