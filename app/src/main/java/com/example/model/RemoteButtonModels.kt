package com.example.model

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.runtime.Immutable

enum class RemoteButtonActionType(val label: String) {
  NONE("Не назначено"),
  OPEN_CAMERA("Камера (на весь экран)"),
  BOOST_TV("Ускорить ТВ (очистка памяти)"),
  OPEN_APP("Запустить приложение"),
  OPEN_HDMI("Переключить HDMI"),
  RUN_YANDEX_SCENARIO("Сценарий Яндекс Умный дом"),
  TOGGLE_YANDEX_DEVICE("Вкл / выкл свет или устройство"),
  OPEN_YANDEX_HOME("Открыть Умный дом"),
  OPEN_WEATHER("Открыть Погоду"),
  START_SCREENSAVER("Включить заставку"),
  TOGGLE_MUTE("Выкл / вкл звук"),
  ADJUST_BRIGHTNESS("Яркость (ночной режим)"),
  OPEN_SYSTEM_SETTINGS("Настройки Android"),
}

object NightBrightnessDefaults {
  const val MIN_BRIGHTNESS_PERCENT = 20
  const val MAX_BRIGHTNESS_PERCENT = 100
  const val STEP_PERCENT = 10

  private val CYCLE_PRESETS = listOf(100, 80, 60, 40, 20)

  fun clampBrightnessPercent(value: Int): Int =
    value.coerceIn(MIN_BRIGHTNESS_PERCENT, MAX_BRIGHTNESS_PERCENT)

  fun dimPercentForBrightness(brightnessPercent: Int): Int =
    (MAX_BRIGHTNESS_PERCENT - clampBrightnessPercent(brightnessPercent))
      .coerceIn(0, MAX_BRIGHTNESS_PERCENT - MIN_BRIGHTNESS_PERCENT)

  fun cycleBrightnessPercent(currentBrightnessPercent: Int): Int {
    val clamped = clampBrightnessPercent(currentBrightnessPercent)
    return CYCLE_PRESETS.firstOrNull { it < clamped } ?: MAX_BRIGHTNESS_PERCENT
  }
}

@Immutable
data class RemoteButtonBinding(
  val id: String,
  val label: String,
  val keyCode: Int = 0,
  val scanCode: Int = 0,
  val actionType: RemoteButtonActionType = RemoteButtonActionType.NONE,
  val targetId: String = "",
  val targetLabel: String = "",
  val isPreset: Boolean = false,
)

object RemoteButtonDefaults {
  val DEFAULT_PRESETS: List<RemoteButtonBinding> =
    listOf(
      RemoteButtonBinding(id = "preset_patchwall", label = "Patch wall", isPreset = true),
      RemoteButtonBinding(id = "preset_ivi", label = "Кнопка 1", isPreset = true),
      RemoteButtonBinding(id = "preset_okko", label = "Кнопка 2", isPreset = true),
      RemoteButtonBinding(id = "preset_vk_video", label = "Кнопка 3", isPreset = true),
      RemoteButtonBinding(id = "preset_rutube", label = "Кнопка 4", isPreset = true),
      RemoteButtonBinding(id = "preset_kion", label = "Кнопка 5", isPreset = true),
      RemoteButtonBinding(id = "preset_wink", label = "Кнопка 6", isPreset = true),
    )

  /**
   * Keeps essential TV navigation, back/home, power, and volume keys safe from accidental remapping.
   * Allows KEYCODE_UNKNOWN (0) when a unique hardware scanCode > 0 is reported (common on OEM TV remotes).
   */
  fun isProtectedKey(keyCode: Int, scanCode: Int = 0): Boolean =
    when (keyCode) {
      AndroidKeyEvent.KEYCODE_DPAD_UP,
      AndroidKeyEvent.KEYCODE_DPAD_DOWN,
      AndroidKeyEvent.KEYCODE_DPAD_LEFT,
      AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
      AndroidKeyEvent.KEYCODE_DPAD_CENTER,
      AndroidKeyEvent.KEYCODE_ENTER,
      AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
      AndroidKeyEvent.KEYCODE_BACK,
      AndroidKeyEvent.KEYCODE_ESCAPE,
      AndroidKeyEvent.KEYCODE_HOME,
      AndroidKeyEvent.KEYCODE_POWER,
      AndroidKeyEvent.KEYCODE_VOLUME_UP,
      AndroidKeyEvent.KEYCODE_VOLUME_DOWN,
      AndroidKeyEvent.KEYCODE_VOLUME_MUTE -> true
      AndroidKeyEvent.KEYCODE_UNKNOWN -> scanCode <= 0
      else -> false
    }

  fun hasLearnedKey(binding: RemoteButtonBinding): Boolean =
    binding.keyCode > 0 || binding.scanCode > 0

  /**
   * Guarantees the 7 preset slots always appear in order (Patch wall, Кнопка 1..6),
   * preserving saved keycodes/actions and appending any user-created custom buttons.
   */
  fun mergeWithPresets(saved: List<RemoteButtonBinding>): List<RemoteButtonBinding> {
    val savedById = saved.associateBy { it.id }
    val presets =
      DEFAULT_PRESETS.map { preset ->
        val existing = savedById[preset.id]
        if (existing != null) existing.copy(id = preset.id, label = preset.label, isPreset = true)
        else preset
      }
    val presetIds = DEFAULT_PRESETS.map { it.id }.toSet()
    val custom = saved.filterNot { it.id in presetIds }
    return presets + custom
  }

  /**
   * Finds the best matching binding for an incoming physical key press.
   * Supports both standard keyCode matches and scanCode-only OEM buttons (keyCode == 0, scanCode > 0).
   */
  fun findMatchingBinding(
    bindings: List<RemoteButtonBinding>,
    keyCode: Int,
    scanCode: Int,
  ): RemoteButtonBinding? {
    if ((keyCode <= 0 && scanCode <= 0) || isProtectedKey(keyCode, scanCode)) return null
    if (keyCode == AndroidKeyEvent.KEYCODE_UNKNOWN && scanCode > 0) {
      return bindings.firstOrNull {
        it.keyCode == AndroidKeyEvent.KEYCODE_UNKNOWN && it.scanCode == scanCode
      }
    }
    val learned = bindings.filter { it.keyCode == keyCode && it.keyCode > 0 }
    if (learned.isEmpty()) return null
    if (scanCode > 0) {
      learned.firstOrNull { it.scanCode == scanCode }?.let { return it }
    }
    return learned.firstOrNull { it.scanCode == 0 || scanCode == 0 }
  }

  fun formatKeyLabel(keyCode: Int, scanCode: Int): String {
    if (keyCode <= 0 && scanCode <= 0) return "Не обучена"
    if (keyCode <= 0 && scanCode > 0) return "Скан-код $scanCode"
    val rawName = AndroidKeyEvent.keyCodeToString(keyCode)
    val shortName =
      if (rawName.startsWith("KEYCODE_")) rawName.removePrefix("KEYCODE_") else "Код $keyCode"
    return if (scanCode > 0) "$shortName ($keyCode) • скан $scanCode" else "$shortName ($keyCode)"
  }

  fun formatBadgeLabel(binding: RemoteButtonBinding): String =
    when {
      binding.keyCode > 0 -> "Код ${binding.keyCode}"
      binding.scanCode > 0 -> "Скан ${binding.scanCode}"
      else -> "Не обучена"
    }

  fun formatActionSummary(binding: RemoteButtonBinding): String =
    when (binding.actionType) {
      RemoteButtonActionType.NONE -> "Не назначено"
      RemoteButtonActionType.OPEN_APP ->
        binding.targetLabel.takeIf { it.isNotBlank() }?.let { "Приложение: $it" }
          ?: binding.actionType.label
      RemoteButtonActionType.OPEN_HDMI ->
        binding.targetLabel.takeIf { it.isNotBlank() }?.let { "Вход: $it" }
          ?: binding.actionType.label
      RemoteButtonActionType.RUN_YANDEX_SCENARIO ->
        binding.targetLabel.takeIf { it.isNotBlank() }?.let { "Сценарий: $it" }
          ?: binding.actionType.label
      RemoteButtonActionType.TOGGLE_YANDEX_DEVICE ->
        binding.targetLabel.takeIf { it.isNotBlank() }?.let { "Умный дом: $it" }
          ?: binding.actionType.label
      else -> binding.actionType.label
    }
}
