package com.example.model

import androidx.compose.runtime.Immutable

enum class LauncherTab {
  HOME,
  APPS,
  WEATHER,
}

@Immutable
data class PreviewSourceOption(
  val id: String,
  val label: String,
  val channelId: Long? = null,
) {
  companion object {
    const val ID_ALL = "ALL"
    const val ID_WATCH_NEXT = "WATCH_NEXT"
    const val ID_RECOMMENDED = "RECOMMENDED"
    const val ID_POPULAR = "POPULAR"
    const val ID_NEW = "NEW"
    const val ID_CUB_FAVORITES = "CUB_FAVORITES"
    const val ID_FAVORITES = "FAVORITES"
    const val ID_HISTORY = "HISTORY"

    val ALL = PreviewSourceOption(id = ID_ALL, label = "Выводить все")
  }
}

enum class PreviewArtKind {
  FIREPLACE,
  GADGET_CAT,
  COMEDY,
  CINEMA_A,
  CINEMA_B,
  CINEMA_C,
  WEB,
  LIVE_TV,
  CAMERA,
  GENERIC,
}

enum class InputIconType {
  HDMI,
  CONSOLE,
  PLAYSTATION,
  PC,
  SOUNDBAR,
  CAMERA,
  WIFI,
  SYSTEM_SETTINGS,
}

@Immutable
data class HdmiInputOverride(
  val customTitle: String = "",
  val iconType: InputIconType = InputIconType.HDMI,
)

@Immutable
data class AppItem(
  val id: String,
  val title: String,
  val packageName: String? = null,
  val isCamera: Boolean = false,
  val isInstalled: Boolean = false,
  val isSystemApp: Boolean = false,
  val presetKey: String? = null,
  val categoryLabel: String = "Приложение",
)

@Immutable
data class PreviewItem(
  val id: String,
  val appId: String,
  val title: String,
  val subtitle: String,
  val badge: String? = null,
  val imageUrl: String? = null,
  val fallbackImageUrl: String? = null,
  val videoUrl: String? = null,
  val youtubeVideoId: String? = null,
  val intentUri: String? = null,
  val targetPackage: String? = null,
  val providerContentId: String? = null,
  val accentStartHex: Long,
  val accentEndHex: Long,
  val artKind: PreviewArtKind = PreviewArtKind.GENERIC,
  val isEmptyFallback: Boolean = false,
)

@Immutable
data class HdmiInputItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val tvInputId: String? = null,
  val actionKind: QuickActionKind = QuickActionKind.TV_INPUT,
  val isConnected: Boolean = false,
  val iconType: InputIconType = InputIconType.HDMI,
)

enum class QuickActionKind {
  TV_INPUT,
  OPEN_CAMERA,
  OPEN_WIFI_SETTINGS,
  OPEN_SYSTEM_SETTINGS,
}

@Immutable
data class WeatherHourPoint(
  val time: String,
  val temp: Int,
  val condition: String,
  val pop: Int = 0,
  val windSpeedMs: Int = -1,
)

@Immutable
data class WeatherDayPoint(
  val dayName: String,
  val date: String,
  val tempMax: Int,
  val tempMin: Int,
  val condition: String,
  val pop: Int,
  val windSpeedMs: Int = -1,
  val precipMm: Float = 0f,
  val uvIndex: Float = -1f,
  val sunrise: String = "",
  val sunset: String = "",
)

@Immutable
data class WeatherInfo(
  val city: String = "Борисов",
  val temperatureCelsius: Int = -2,
  val conditionText: String = "Облачно",
  val isLive: Boolean = false,
  val apparentCelsius: Int = temperatureCelsius,
  val windSpeedMs: Int = 4,
  val humidityPercent: Int = 78,
  val pressureMmHg: Int = 0,
  val cloudCoverPercent: Int = -1,
  val hourly: List<WeatherHourPoint> = emptyList(),
  val daily: List<WeatherDayPoint> = emptyList(),
)

enum class StreamKind {
  PROBING,
  EXOPLAYER_HLS,
  EXOPLAYER_MEDIA,
  WEB_PLAYER,
  ERROR,
}

@Immutable
data class StreamResolution(
  val url: String,
  val kind: StreamKind,
  val contentType: String = "",
  val errorMessage: String? = null,
)

@Immutable
data class VideoStreamTelemetry(
  val width: Int = 0,
  val height: Int = 0,
  val frameRate: Float = 0f,
  val bitrateBps: Int = 0,
  val codecLabel: String = "",
  val mimeType: String = "",
  val protocolLabel: String = "HLS Live",
  val bufferPercent: Int = 0,
  val bufferedDurationMs: Long = 0L,
  val droppedFrames: Int = 0,
  val audioCodecLabel: String = "",
  val audioSampleRateHz: Int = 0,
  val audioChannels: Int = 0,
  val playbackStateLabel: String = "Подключение…",
  val isPlaying: Boolean = false,
) {
  val resolutionLabel: String
    get() =
      when {
        width > 0 && height >= 2160 -> "${width}×${height} • 4K"
        width > 0 && height >= 1080 -> "${width}×${height} • Full HD"
        width > 0 && height >= 720 -> "${width}×${height} • HD"
        width > 0 && height > 0 -> "${width}×${height}"
        else -> "Автоопределение…"
      }

  val bitrateLabel: String
    get() =
      when {
        bitrateBps >= 1_000_000 -> String.format("%.2f Мбит/с", bitrateBps / 1_000_000f)
        bitrateBps >= 1_000 -> "${bitrateBps / 1_000} Кбит/с"
        else -> "Адаптивный"
      }

  val audioSummaryLabel: String
    get() =
      when {
        audioCodecLabel.isBlank() && audioSampleRateHz <= 0 -> "Нет аудиопотока"
        else ->
          buildString {
            append(audioCodecLabel.ifBlank { "Аудио" })
            if (audioSampleRateHz > 0) {
              val khz = audioSampleRateHz / 1000f
              val formatted =
                if (khz % 1f == 0f) "${khz.toInt()} кГц"
                else String.format("%.1f кГц", khz)
              append(" • $formatted")
            }
            if (audioChannels > 0) {
              append(
                when (audioChannels) {
                  1 -> " • Моно"
                  2 -> " • Стерео"
                  else -> " • ${audioChannels} кан."
                }
              )
            }
          }
      }
}

@Immutable
data class CameraEntry(
  val id: String,
  val title: String,
  val streamUrl: String,
)

@Immutable
sealed interface AppUpdatePhase {
  data object Idle : AppUpdatePhase

  data object Checking : AppUpdatePhase

  data class UpdateAvailablePrompt(
    val currentBuild: Int,
    val remoteBuild: Int,
  ) : AppUpdatePhase

  data class UpToDate(
    val currentBuild: Int,
    val remoteBuild: Int,
  ) : AppUpdatePhase

  data class Downloading(
    val progressPercent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
  ) : AppUpdatePhase

  data class ReadyToInstall(val filePath: String) : AppUpdatePhase

  data class NeedsInstallPermission(val filePath: String) : AppUpdatePhase

  data class Error(
    val message: String,
    val fromVersionCheck: Boolean = false,
  ) : AppUpdatePhase
}

enum class MacOsWallpaperMode(
  val id: String,
  val label: String,
  val description: String,
) {
  STATIC(
    id = "static",
    label = "Статические",
    description = "Спокойные тёмные обои без смены цвета — максимальный FPS",
  ),
  AMBIENT(
    id = "ambient",
    label = "Рандомные обои",
    description = "4K-фото из интернета по категориям со сменой каждые 5 минут",
  ),
  LIVE(
    id = "live",
    label = "Живые обои",
    description = "Плавное мягкое сияние в фоне (экономичный режим 60 FPS)",
  );

  companion object {
    fun fromId(id: String?): MacOsWallpaperMode =
      entries.firstOrNull { it.id == id } ?: STATIC
  }
}

enum class MacOsStaticWallpaper(
  val id: String,
  val label: String,
  val topHex: Long,
  val midHex: Long,
  val bottomHex: Long,
  val glowHex: Long,
) {
  MIDNIGHT(
    id = "midnight",
    label = "Полуночный",
    topHex = 0xFF060912,
    midHex = 0xFF0D1426,
    bottomHex = 0xFF05070E,
    glowHex = 0xFF1E3A6D,
  ),
  GRAPHITE(
    id = "graphite",
    label = "Графит",
    topHex = 0xFF090B10,
    midHex = 0xFF141821,
    bottomHex = 0xFF07080C,
    glowHex = 0xFF2B3242,
  ),
  OCEAN(
    id = "ocean",
    label = "Океан",
    topHex = 0xFF040B14,
    midHex = 0xFF081F30,
    bottomHex = 0xFF03080E,
    glowHex = 0xFF0F4C5C,
  ),
  AURORA(
    id = "aurora",
    label = "Аврора",
    topHex = 0xFF060812,
    midHex = 0xFF141029,
    bottomHex = 0xFF060A11,
    glowHex = 0xFF2E1E5C,
  );

  companion object {
    fun fromId(id: String?): MacOsStaticWallpaper =
      entries.firstOrNull { it.id == id } ?: MIDNIGHT
  }
}

enum class MacOsLiveWallpaper(
  val id: String,
  val label: String,
  val baseHex: Long,
  val wave1Hex: Long,
  val wave2Hex: Long,
  val ribbonHex: Long,
) {
  AURORA(
    id = "aurora",
    label = "Северное сияние",
    baseHex = 0xFF040B14,
    wave1Hex = 0xFF0F766E,
    wave2Hex = 0xFF1D4ED8,
    ribbonHex = 0xFF34D399,
  ),
  COSMOS(
    id = "cosmos",
    label = "Космос",
    baseHex = 0xFF050714,
    wave1Hex = 0xFF2563EB,
    wave2Hex = 0xFF7C3AED,
    ribbonHex = 0xFFA855F7,
  ),
  SUNSET(
    id = "sunset",
    label = "Неоновый закат",
    baseHex = 0xFF100614,
    wave1Hex = 0xFFBE185D,
    wave2Hex = 0xFF7C2D12,
    ribbonHex = 0xFFF59E0B,
  ),
  OCEAN(
    id = "ocean",
    label = "Ночной океан",
    baseHex = 0xFF030A14,
    wave1Hex = 0xFF0369A1,
    wave2Hex = 0xFF0F766E,
    ribbonHex = 0xFF38BDF8,
  );

  companion object {
    fun fromId(id: String?): MacOsLiveWallpaper =
      entries.firstOrNull { it.id == id } ?: AURORA
  }
}


