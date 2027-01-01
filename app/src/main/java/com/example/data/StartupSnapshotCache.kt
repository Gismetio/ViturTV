package com.example.data

import android.content.Context
import com.example.model.AppItem
import com.example.model.CameraEntry
import com.example.model.HdmiInputItem
import com.example.model.HdmiInputOverride
import com.example.model.InputIconType
import com.example.model.QuickActionKind
import com.example.model.WeatherDayPoint
import com.example.model.WeatherHourPoint
import com.example.model.WeatherInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class StartupSnapshot(
  val allApps: List<AppItem> = emptyList(),
  val favoriteIds: List<String> = emptyList(),
  val hasCustomFavorites: Boolean = false,
  val hdmiInputs: List<HdmiInputItem> = emptyList(),
  val hdmiOverrides: Map<String, HdmiInputOverride> = emptyMap(),
  val appPreviewSources: Map<String, String> = emptyMap(),
  val themeId: String = "standard",
  val layoutThemeId: String = "standard",
  val macOsWallpaperMode: String = "static",
  val macOsStaticWallpaperId: String = "midnight",
  val macOsLiveWallpaperId: String = "aurora",
  val macOsRandomWallpaperCategory: String = "auto",
  val macOsRandomWallpaperPools: Map<String, List<String>> = emptyMap(),
  val weatherCity: String = LauncherDefaults.DEFAULT_WEATHER_CITY,
  val autoplayVideoPreviews: Boolean = true,
  val showTrailers: Boolean = true,
  val randomCarouselVideos: Boolean = true,
  val maxPreviews: Int = 15,
  val showWeatherTab: Boolean = true,
  val disableCamera: Boolean = false,
  val cameraInsteadOfCarousel: Boolean = false,
  val yandexInsteadOfCarousel: Boolean = false,
  val lastSettledAppId: String? = null,
  val weather: WeatherInfo? = null,
  val cachedWeatherUpdatedMs: Long = 0L,
  val cachedGithubBuild: Int? = null,
  val lastTotalRamMb: Long = 0L,
  val lastAvailRamMb: Long = 0L,
  val lastRamUsedPercent: Int = 0,
  val lastStorageTotalBytes: Long = 0L,
  val lastStorageFreeBytes: Long = 0L,
  val lastStorageUsedPercent: Int = 0,
  val cachedCameraSourceUrl: String = "",
  val cachedCameraPlaylist: List<CameraEntry> = emptyList(),
  val cachedCameraActiveIndex: Int = 0,
  val cachedCameraLastProbeMs: Long = 0L,
  val cachedYandexHasToken: Boolean = false,
  val cachedYandexRooms: List<YandexRoom> = emptyList(),
  val cachedYandexDevices: List<YandexSmartDevice> = emptyList(),
  val cachedYandexScenarios: List<YandexScenario> = emptyList(),
  val cachedYandexUpdatedLabel: String = "",
) {
  fun toInitialLauncherSettings(): LauncherSettings =
    LauncherSettings(
      favoriteIds =
        if (favoriteIds.isNotEmpty()) favoriteIds else LauncherDefaults.DEFAULT_FAVORITE_IDS,
      hasCustomFavorites = hasCustomFavorites,
      weatherCity = weatherCity.ifBlank { LauncherDefaults.DEFAULT_WEATHER_CITY },
      autoplayVideoPreviews = autoplayVideoPreviews,
      showTrailers = showTrailers,
      randomCarouselVideos = randomCarouselVideos,
      maxPreviews = maxPreviews.coerceIn(10, 25),
      themeId = themeId.ifBlank { "standard" },
      layoutThemeId = layoutThemeId.ifBlank { "standard" },
      macOsWallpaperMode = macOsWallpaperMode.ifBlank { "static" },
      macOsStaticWallpaperId = macOsStaticWallpaperId.ifBlank { "midnight" },
      macOsLiveWallpaperId = macOsLiveWallpaperId.ifBlank { "aurora" },
      macOsRandomWallpaperCategory = macOsRandomWallpaperCategory.ifBlank { "auto" },
      macOsRandomWallpaperPools = macOsRandomWallpaperPools,
      showWeatherTab = showWeatherTab,
      disableCamera = disableCamera,
      cameraInsteadOfCarousel = cameraInsteadOfCarousel,
      yandexInsteadOfCarousel = yandexInsteadOfCarousel,
      appPreviewSources = appPreviewSources,
      hdmiOverrides = hdmiOverrides,
      cachedGithubBuild = cachedGithubBuild,
    )
}

/**
 * Kicks off StartupSnapshot XML + JSON parsing in Application.onCreate() on a dedicated
 * high-priority thread so LauncherViewModel can consume the already-parsed snapshot on Frame 0
 * with zero duplicate disk I/O and minimal main-thread blocking.
 */
object BootSnapshotPreloader {
  private val lock = Any()
  @Volatile private var started = false
  @Volatile private var finished = false
  @Volatile private var preloaded: StartupSnapshot? = null
  private var thread: Thread? = null
  private var deferred: CompletableDeferred<StartupSnapshot?> = CompletableDeferred()

  fun startPreload(context: Context) {
    synchronized(lock) {
      if (started) return
      started = true
      finished = false
      preloaded = null
      val localDeferred = CompletableDeferred<StartupSnapshot?>()
      deferred = localDeferred
      val appCtx = context.applicationContext
      val t =
        Thread(
          {
            runCatching {
              android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE)
            }
            val result = runCatching { StartupSnapshotCache(appCtx).read() }.getOrNull()
            synchronized(lock) {
              if (deferred === localDeferred) {
                preloaded = result
                finished = true
              }
            }
            localDeferred.complete(result)
          },
          "vitur-boot-snapshot",
        )
      t.priority = Thread.MAX_PRIORITY - 1
      thread = t
      t.start()
    }
  }

  fun invalidate() {
    synchronized(lock) {
      started = false
      finished = false
      preloaded = null
      thread = null
      deferred.cancel()
      deferred = CompletableDeferred()
    }
  }

  /**
   * Non-blocking fast path for LauncherViewModel construction on the Main Thread:
   * returns the already-parsed snapshot if preload has finished, or null immediately
   * (zero Thread.join / zero synchronous JSON parsing on Main Thread).
   */
  fun consumeOrRead(context: Context): StartupSnapshot? {
    synchronized(lock) {
      if (finished) {
        val snap = preloaded
        preloaded = null
        started = false
        finished = false
        thread = null
        deferred = CompletableDeferred()
        return snap
      }
      if (!started) {
        startPreload(context.applicationContext)
      }
      return null
    }
  }

  /** Suspends on Dispatchers.IO until the background preload completes and consumes the result once. */
  suspend fun awaitSnapshot(context: Context): StartupSnapshot? {
    val activeDeferred =
      synchronized(lock) {
        if (finished) {
          val snap = preloaded
          preloaded = null
          started = false
          finished = false
          thread = null
          deferred = CompletableDeferred()
          return snap
        }
        if (!started) {
          startPreload(context.applicationContext)
        }
        deferred
      }
    val awaited = withContext(Dispatchers.IO) { runCatching { activeDeferred.await() }.getOrNull() }
    synchronized(lock) {
      if (deferred === activeDeferred && finished) {
        val snap = preloaded
        preloaded = null
        started = false
        finished = false
        thread = null
        deferred = CompletableDeferred()
        return snap
      }
    }
    return awaited
  }
}

class StartupSnapshotCache(context: Context) {
  private val appContext = context.applicationContext
  private val prefs by lazy(LazyThreadSafetyMode.PUBLICATION) {
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }
  @Volatile private var lastSnapshotJson: String? = null

  fun read(): StartupSnapshot? {
    val raw = prefs.getString(KEY_SNAPSHOT_JSON, null) ?: return null
    lastSnapshotJson = raw
    return runCatching {
        val root = JSONObject(raw)
        val apps =
          buildList {
            val arr = root.optJSONArray("allApps") ?: JSONArray()
            for (i in 0 until arr.length()) {
              val o = arr.optJSONObject(i) ?: continue
              val id = o.optString("id")
              val title = o.optString("title")
              if (id.isBlank() || title.isBlank()) continue
              add(
                AppItem(
                  id = id,
                  title = title,
                  packageName = o.optString("packageName").takeIf { it.isNotBlank() },
                  isCamera = o.optBoolean("isCamera", false),
                  isInstalled = o.optBoolean("isInstalled", false),
                  isSystemApp = o.optBoolean("isSystemApp", false),
                  presetKey = o.optString("presetKey").takeIf { it.isNotBlank() },
                  categoryLabel = o.optString("categoryLabel", "Приложение"),
                )
              )
            }
          }

        val favoriteIds =
          buildList {
            val arr = root.optJSONArray("favoriteIds") ?: JSONArray()
            for (i in 0 until arr.length()) {
              val id = arr.optString(i)
              if (id.isNotBlank() && !LauncherDefaults.isLegacyPresetId(id)) add(id)
            }
          }

        val hdmiInputs =
          buildList {
            val arr = root.optJSONArray("hdmiInputs") ?: JSONArray()
            for (i in 0 until arr.length()) {
              val o = arr.optJSONObject(i) ?: continue
              val id = o.optString("id")
              val title = o.optString("title")
              if (id.isBlank() || title.isBlank()) continue
              val actionKind =
                runCatching { QuickActionKind.valueOf(o.optString("actionKind")) }
                  .getOrDefault(QuickActionKind.TV_INPUT)
              val iconType =
                runCatching { InputIconType.valueOf(o.optString("iconType")) }
                  .getOrDefault(InputIconType.HDMI)
              add(
                HdmiInputItem(
                  id = id,
                  title = title,
                  subtitle = o.optString("subtitle", ""),
                  tvInputId = o.optString("tvInputId").takeIf { it.isNotBlank() },
                  actionKind = actionKind,
                  isConnected = o.optBoolean("isConnected", false),
                  iconType = iconType,
                )
              )
            }
          }

        val hdmiOverrides =
          buildMap {
            val obj = root.optJSONObject("hdmiOverrides") ?: JSONObject()
            obj.keys().forEach { key ->
              val inner = obj.optJSONObject(key) ?: return@forEach
              val iconType =
                runCatching { InputIconType.valueOf(inner.optString("icon", InputIconType.HDMI.name)) }
                  .getOrDefault(InputIconType.HDMI)
              put(
                key,
                HdmiInputOverride(
                  customTitle = inner.optString("title", ""),
                  iconType = iconType,
                ),
              )
            }
          }

        val appPreviewSources =
          buildMap {
            val obj = root.optJSONObject("appPreviewSources") ?: JSONObject()
            obj.keys().forEach { key ->
              val v = obj.optString(key)
              if (v.isNotBlank()) put(key, v)
            }
          }

        val weather =
          root.optJSONObject("weather")?.let { w ->
            val city = w.optString("city")
            if (city.isBlank()) null
            else {
              val hourly =
                buildList {
                  val hArr = w.optJSONArray("hourly") ?: JSONArray()
                  for (i in 0 until hArr.length()) {
                    val o = hArr.optJSONObject(i) ?: continue
                    val t = o.optString("time")
                    if (t.isNotBlank()) {
                      add(
                        WeatherHourPoint(
                          time = t,
                          temp = o.optInt("temp", 0),
                          condition = o.optString("condition", "Облачно"),
                          pop = o.optInt("pop", 0),
                          windSpeedMs = o.optInt("windMs", -1),
                        )
                      )
                    }
                  }
                }
              val daily =
                buildList {
                  val dArr = w.optJSONArray("daily") ?: JSONArray()
                  for (i in 0 until dArr.length()) {
                    val o = dArr.optJSONObject(i) ?: continue
                    val name = o.optString("dayName")
                    if (name.isNotBlank()) {
                      add(
                        WeatherDayPoint(
                          dayName = name,
                          date = o.optString("date", ""),
                          tempMax = o.optInt("tempMax", 0),
                          tempMin = o.optInt("tempMin", 0),
                          condition = o.optString("condition", "Облачно"),
                          pop = o.optInt("pop", 0),
                          windSpeedMs = o.optInt("windMs", -1),
                          precipMm = o.optDouble("precipMm", 0.0).toFloat(),
                          uvIndex = o.optDouble("uvIndex", -1.0).toFloat(),
                          sunrise = o.optString("sunrise", ""),
                          sunset = o.optString("sunset", ""),
                        )
                      )
                    }
                  }
                }
              WeatherInfo(
                city = city,
                temperatureCelsius = w.optInt("temp", -2),
                conditionText = w.optString("condition", "Облачно"),
                isLive = w.optBoolean("isLive", false),
                apparentCelsius = w.optInt("apparent", w.optInt("temp", -2)),
                windSpeedMs = w.optInt("windMs", 4),
                humidityPercent = w.optInt("humidity", 78),
                pressureMmHg = w.optInt("pressureMmHg", 0),
                cloudCoverPercent = w.optInt("cloudCover", -1),
                hourly = hourly,
                daily = daily,
              )
            }
          }

        val ghBuild =
          if (root.has("cachedGithubBuild") && !root.isNull("cachedGithubBuild")) {
            root.optInt("cachedGithubBuild", -1).takeIf { it > 0 }
          } else {
            null
          }

        StartupSnapshot(
          allApps = apps,
          favoriteIds = favoriteIds,
          hasCustomFavorites = root.optBoolean("hasCustomFavorites", false),
          hdmiInputs = hdmiInputs,
          hdmiOverrides = hdmiOverrides,
          appPreviewSources = appPreviewSources,
          themeId = root.optString("themeId", "standard").ifBlank { "standard" },
          layoutThemeId = root.optString("layoutThemeId", "standard").ifBlank { "standard" },
          macOsWallpaperMode = root.optString("macOsWallpaperMode", "static").ifBlank { "static" },
          macOsStaticWallpaperId = root.optString("macOsStaticWallpaperId", "midnight").ifBlank { "midnight" },
          macOsLiveWallpaperId = root.optString("macOsLiveWallpaperId", "aurora").ifBlank { "aurora" },
          macOsRandomWallpaperCategory = root.optString("macOsRandomWallpaperCategory", "auto").ifBlank { "auto" },
          macOsRandomWallpaperPools =
            buildMap {
              val obj = root.optJSONObject("macOsRandomWallpaperPools")
              if (obj != null) {
                obj.keys().forEach { key ->
                  val arr = obj.optJSONArray(key) ?: return@forEach
                  val list = buildList {
                    for (i in 0 until arr.length()) {
                      val u = arr.optString(i)
                      if (u.isNotBlank()) add(u)
                    }
                  }
                  if (list.isNotEmpty()) put(key, list)
                }
              }
            },
          weatherCity =
            root.optString("weatherCity", LauncherDefaults.DEFAULT_WEATHER_CITY)
              .ifBlank { LauncherDefaults.DEFAULT_WEATHER_CITY },
          autoplayVideoPreviews = root.optBoolean("autoplayVideoPreviews", true),
          showTrailers = root.optBoolean("showTrailers", true),
          randomCarouselVideos = root.optBoolean("randomCarouselVideos", true),
          maxPreviews = root.optInt("maxPreviews", 15).coerceIn(10, 25),
          showWeatherTab = root.optBoolean("showWeatherTab", true),
          disableCamera = root.optBoolean("disableCamera", false),
          cameraInsteadOfCarousel = root.optBoolean("cameraInsteadOfCarousel", false),
          yandexInsteadOfCarousel = root.optBoolean("yandexInsteadOfCarousel", false),
          lastSettledAppId = root.optString("lastSettledAppId").takeIf { it.isNotBlank() },
          weather = weather,
          cachedWeatherUpdatedMs = root.optLong("cachedWeatherUpdatedMs", 0L).coerceAtLeast(0L),
          cachedGithubBuild = ghBuild,
          lastTotalRamMb = root.optLong("lastTotalRamMb", 0L).coerceAtLeast(0L),
          lastAvailRamMb = root.optLong("lastAvailRamMb", 0L).coerceAtLeast(0L),
          lastRamUsedPercent = root.optInt("lastRamUsedPercent", 0).coerceIn(0, 100),
          lastStorageTotalBytes = root.optLong("lastStorageTotalBytes", 0L).coerceAtLeast(0L),
          lastStorageFreeBytes = root.optLong("lastStorageFreeBytes", 0L).coerceAtLeast(0L),
          lastStorageUsedPercent = root.optInt("lastStorageUsedPercent", 0).coerceIn(0, 100),
          cachedCameraSourceUrl = root.optString("cachedCameraSourceUrl", ""),
          cachedCameraPlaylist =
            buildList {
              val arr = root.optJSONArray("cachedCameraPlaylist") ?: JSONArray()
              for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val title = o.optString("title")
                val streamUrl = o.optString("streamUrl")
                if (id.isNotBlank() && streamUrl.isNotBlank()) {
                  add(CameraEntry(id = id, title = title, streamUrl = streamUrl))
                }
              }
            },
          cachedCameraActiveIndex = root.optInt("cachedCameraActiveIndex", 0).coerceAtLeast(0),
          cachedCameraLastProbeMs = root.optLong("cachedCameraLastProbeMs", 0L).coerceAtLeast(0L),
          cachedYandexHasToken = root.optBoolean("cachedYandexHasToken", false),
          cachedYandexRooms =
            buildList {
              val arr = root.optJSONArray("cachedYandexRooms") ?: JSONArray()
              for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isNotBlank() && name.isNotBlank()) {
                  add(YandexRoom(id = id, name = name))
                }
              }
            },
          cachedYandexDevices =
            buildList {
              val arr = root.optJSONArray("cachedYandexDevices") ?: JSONArray()
              for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                add(
                  YandexSmartDevice(
                    id = id,
                    name = name,
                    type = o.optString("type", ""),
                    roomId = o.optString("roomId").takeIf { it.isNotBlank() },
                    roomName = o.optString("roomName", "Без комнаты"),
                    supportsOnOff = o.optBoolean("supportsOnOff", false),
                    isOn = o.optBoolean("isOn", false),
                    supportsBrightness = o.optBoolean("supportsBrightness", false),
                    brightnessPercent =
                      if (o.has("brightnessPercent") && !o.isNull("brightnessPercent")) {
                        o.optInt("brightnessPercent")
                      } else {
                        null
                      },
                    brightnessMin = o.optInt("brightnessMin", 1),
                    brightnessMax = o.optInt("brightnessMax", 100),
                  )
                )
              }
            },
          cachedYandexScenarios =
            buildList {
              val arr = root.optJSONArray("cachedYandexScenarios") ?: JSONArray()
              for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("name")
                if (id.isNotBlank() && name.isNotBlank()) {
                  add(YandexScenario(id = id, name = name, isActive = o.optBoolean("isActive", true)))
                }
              }
            },
          cachedYandexUpdatedLabel = root.optString("cachedYandexUpdatedLabel", ""),
        )
      }
      .getOrNull()
  }

  fun write(snapshot: StartupSnapshot) {
    runCatching {
      val root =
        JSONObject().apply {
          put(
            "allApps",
            JSONArray().apply {
              snapshot.allApps.forEach { app ->
                put(
                  JSONObject().apply {
                    put("id", app.id)
                    put("title", app.title)
                    if (!app.packageName.isNullOrBlank()) put("packageName", app.packageName)
                    put("isCamera", app.isCamera)
                    put("isInstalled", app.isInstalled)
                    put("isSystemApp", app.isSystemApp)
                    if (!app.presetKey.isNullOrBlank()) put("presetKey", app.presetKey)
                    put("categoryLabel", app.categoryLabel)
                  }
                )
              }
            },
          )
          put(
            "favoriteIds",
            JSONArray().apply {
              snapshot.favoriteIds.forEach { put(it) }
            },
          )
          put("hasCustomFavorites", snapshot.hasCustomFavorites)
          put(
            "hdmiInputs",
            JSONArray().apply {
              snapshot.hdmiInputs.forEach { input ->
                put(
                  JSONObject().apply {
                    put("id", input.id)
                    put("title", input.title)
                    put("subtitle", input.subtitle)
                    if (!input.tvInputId.isNullOrBlank()) put("tvInputId", input.tvInputId)
                    put("actionKind", input.actionKind.name)
                    put("isConnected", input.isConnected)
                    put("iconType", input.iconType.name)
                  }
                )
              }
            },
          )
          put(
            "hdmiOverrides",
            JSONObject().apply {
              snapshot.hdmiOverrides.forEach { (k, ov) ->
                put(
                  k,
                  JSONObject().apply {
                    put("title", ov.customTitle)
                    put("icon", ov.iconType.name)
                  },
                )
              }
            },
          )
          put(
            "appPreviewSources",
            JSONObject().apply {
              snapshot.appPreviewSources.forEach { (k, v) -> put(k, v) }
            },
          )
          put("themeId", snapshot.themeId)
          put("layoutThemeId", snapshot.layoutThemeId)
          put("macOsWallpaperMode", snapshot.macOsWallpaperMode)
          put("macOsStaticWallpaperId", snapshot.macOsStaticWallpaperId)
          put("macOsLiveWallpaperId", snapshot.macOsLiveWallpaperId)
          put("macOsRandomWallpaperCategory", snapshot.macOsRandomWallpaperCategory)
          if (snapshot.macOsRandomWallpaperPools.isNotEmpty()) {
            put(
              "macOsRandomWallpaperPools",
              JSONObject().apply {
                snapshot.macOsRandomWallpaperPools.forEach { (k, list) ->
                  put(k, JSONArray().apply { list.forEach { put(it) } })
                }
              },
            )
          }
          put("weatherCity", snapshot.weatherCity)
          put("autoplayVideoPreviews", snapshot.autoplayVideoPreviews)
          put("showTrailers", snapshot.showTrailers)
          put("randomCarouselVideos", snapshot.randomCarouselVideos)
          put("maxPreviews", snapshot.maxPreviews)
          put("showWeatherTab", snapshot.showWeatherTab)
          put("disableCamera", snapshot.disableCamera)
          put("cameraInsteadOfCarousel", snapshot.cameraInsteadOfCarousel)
          put("yandexInsteadOfCarousel", snapshot.yandexInsteadOfCarousel)
          if (!snapshot.lastSettledAppId.isNullOrBlank()) {
            put("lastSettledAppId", snapshot.lastSettledAppId)
          }
          if (snapshot.cachedWeatherUpdatedMs > 0L) {
            put("cachedWeatherUpdatedMs", snapshot.cachedWeatherUpdatedMs)
          }
          snapshot.weather?.let { w ->
            put(
              "weather",
              JSONObject().apply {
                put("city", w.city)
                put("temp", w.temperatureCelsius)
                put("condition", w.conditionText)
                put("isLive", w.isLive)
                put("apparent", w.apparentCelsius)
                put("windMs", w.windSpeedMs)
                put("humidity", w.humidityPercent)
                put("pressureMmHg", w.pressureMmHg)
                put("cloudCover", w.cloudCoverPercent)
                if (w.hourly.isNotEmpty()) {
                  put(
                    "hourly",
                    JSONArray().apply {
                      w.hourly.take(9).forEach { h ->
                        put(
                          JSONObject().apply {
                            put("time", h.time)
                            put("temp", h.temp)
                            put("condition", h.condition)
                            put("pop", h.pop)
                            put("windMs", h.windSpeedMs)
                          }
                        )
                      }
                    },
                  )
                }
                if (w.daily.isNotEmpty()) {
                  put(
                    "daily",
                    JSONArray().apply {
                      w.daily.take(7).forEach { d ->
                        put(
                          JSONObject().apply {
                            put("dayName", d.dayName)
                            put("date", d.date)
                            put("tempMax", d.tempMax)
                            put("tempMin", d.tempMin)
                            put("condition", d.condition)
                            put("pop", d.pop)
                            put("windMs", d.windSpeedMs)
                            put("precipMm", d.precipMm.toDouble())
                            put("uvIndex", d.uvIndex.toDouble())
                            put("sunrise", d.sunrise)
                            put("sunset", d.sunset)
                          }
                        )
                      }
                    },
                  )
                }
              },
            )
          }
          if (snapshot.cachedGithubBuild != null && snapshot.cachedGithubBuild > 0) {
            put("cachedGithubBuild", snapshot.cachedGithubBuild)
          }
          if (snapshot.lastTotalRamMb > 0L) {
            put("lastTotalRamMb", snapshot.lastTotalRamMb)
            put("lastAvailRamMb", snapshot.lastAvailRamMb)
            put("lastRamUsedPercent", snapshot.lastRamUsedPercent)
          }
          if (snapshot.lastStorageTotalBytes > 0L) {
            put("lastStorageTotalBytes", snapshot.lastStorageTotalBytes)
            put("lastStorageFreeBytes", snapshot.lastStorageFreeBytes)
            put("lastStorageUsedPercent", snapshot.lastStorageUsedPercent)
          }
          if (snapshot.cachedCameraSourceUrl.isNotBlank()) {
            put("cachedCameraSourceUrl", snapshot.cachedCameraSourceUrl)
          }
          if (snapshot.cachedCameraPlaylist.isNotEmpty()) {
            put(
              "cachedCameraPlaylist",
              JSONArray().apply {
                snapshot.cachedCameraPlaylist.take(30).forEach { cam ->
                  put(
                    JSONObject().apply {
                      put("id", cam.id)
                      put("title", cam.title)
                      put("streamUrl", cam.streamUrl)
                    }
                  )
                }
              },
            )
            put("cachedCameraActiveIndex", snapshot.cachedCameraActiveIndex)
            put("cachedCameraLastProbeMs", snapshot.cachedCameraLastProbeMs)
          }
          put("cachedYandexHasToken", snapshot.cachedYandexHasToken)
          if (snapshot.cachedYandexRooms.isNotEmpty()) {
            put(
              "cachedYandexRooms",
              JSONArray().apply {
                snapshot.cachedYandexRooms.take(24).forEach { room ->
                  put(
                    JSONObject().apply {
                      put("id", room.id)
                      put("name", room.name)
                    }
                  )
                }
              },
            )
          }
          if (snapshot.cachedYandexDevices.isNotEmpty()) {
            put(
              "cachedYandexDevices",
              JSONArray().apply {
                snapshot.cachedYandexDevices.take(40).forEach { dev ->
                  put(
                    JSONObject().apply {
                      put("id", dev.id)
                      put("name", dev.name)
                      put("type", dev.type)
                      if (!dev.roomId.isNullOrBlank()) put("roomId", dev.roomId)
                      put("roomName", dev.roomName)
                      put("supportsOnOff", dev.supportsOnOff)
                      put("isOn", dev.isOn)
                      put("supportsBrightness", dev.supportsBrightness)
                      if (dev.brightnessPercent != null) put("brightnessPercent", dev.brightnessPercent)
                      put("brightnessMin", dev.brightnessMin)
                      put("brightnessMax", dev.brightnessMax)
                    }
                  )
                }
              },
            )
          }
          if (snapshot.cachedYandexScenarios.isNotEmpty()) {
            put(
              "cachedYandexScenarios",
              JSONArray().apply {
                snapshot.cachedYandexScenarios.take(20).forEach { sc ->
                  put(
                    JSONObject().apply {
                      put("id", sc.id)
                      put("name", sc.name)
                      put("isActive", sc.isActive)
                    }
                  )
                }
              },
            )
          }
          if (snapshot.cachedYandexUpdatedLabel.isNotBlank()) {
            put("cachedYandexUpdatedLabel", snapshot.cachedYandexUpdatedLabel)
          }
        }
      val encoded = root.toString()
      if (encoded != lastSnapshotJson) {
        lastSnapshotJson = encoded
        BootSnapshotPreloader.invalidate()
        prefs.edit().putString(KEY_SNAPSHOT_JSON, encoded).apply()
      }
    }
  }

  fun clear() {
    lastSnapshotJson = null
    BootSnapshotPreloader.invalidate()
    prefs.edit().clear().apply()
  }

  companion object {
    private const val PREFS_NAME = "vitur_startup_snapshot"
    private const val KEY_SNAPSHOT_JSON = "snapshot_json"
  }
}
