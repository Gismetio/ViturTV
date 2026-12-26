package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppItem
import com.example.model.HdmiInputOverride
import com.example.model.InputIconType
import com.example.model.RemoteButtonActionType
import com.example.model.RemoteButtonBinding
import com.example.model.RemoteButtonDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "aero_tv_prefs")

object LauncherDefaults {
  const val CAMERA_APP_ID = "camera_live"
  private const val LEGACY_CAMERA_URL = "https://camera.jokerfull82.workers.dev/"
  const val DEFAULT_CAMERA_URL =
    "https://script.google.com/macros/s/AKfycbyNCpEcqcnYKjgOB1dfF0mOyTY0aHhjfKH4kRFGw5JMw3lv7v5IcsE0UmV3uYW8o4Ht/exec"
  const val DEFAULT_WEATHER_CITY = "Борисов"

  val DEFAULT_FAVORITE_IDS = listOf(CAMERA_APP_ID)

  private val LEGACY_PRESET_IDS =
    setOf(
      "preset_smarttube",
      "preset_lampa",
      "preset_lmdeluxe",
      "preset_kinopoisk",
      "preset_tvbro",
      "preset_livetv",
    )

  fun isLegacyPresetId(id: String): Boolean = LEGACY_PRESET_IDS.contains(id)

  fun normalizeCameraUrl(stored: String?): String {
    val trimmed = stored?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed == LEGACY_CAMERA_URL) {
      return DEFAULT_CAMERA_URL
    }
    return trimmed
  }

  fun buildDefaultFavoritesFromInstalled(allApps: List<AppItem>): List<String> {
    val realApps = allApps.filter { !it.isCamera && it.isInstalled }.take(6).map { it.id }
    return (realApps + CAMERA_APP_ID).distinct()
  }
}

data class LauncherSettings(
  val favoriteIds: List<String> = LauncherDefaults.DEFAULT_FAVORITE_IDS,
  val hasCustomFavorites: Boolean = false,
  val cameraUrl: String = LauncherDefaults.DEFAULT_CAMERA_URL,
  val weatherCity: String = LauncherDefaults.DEFAULT_WEATHER_CITY,
  val autoplayVideoPreviews: Boolean = true,
  val showTrailers: Boolean = true,
  val randomCarouselVideos: Boolean = true,
  val animatedWeather: Boolean = true,
  val newYearMode: Boolean = false,
  val maxPreviews: Int = 15,
  val themeId: String = "standard",
  val layoutThemeId: String = "standard",
  val macOsWallpaperMode: String = "static",
  val macOsStaticWallpaperId: String = "midnight",
  val macOsLiveWallpaperId: String = "aurora",
  val macOsRandomWallpaperCategory: String = "auto",
  val macOsRandomWallpaperSelectedUrls: Map<String, Set<String>> = emptyMap(),
  val macOsRandomWallpaperPools: Map<String, List<String>> = emptyMap(),
  val showFpsCounter: Boolean = false,
  val muteNavSound: Boolean = false,
  val navSoundVolume: Int = 75,
  val showWeatherTab: Boolean = true,
  val disableCamera: Boolean = false,
  val cameraInsteadOfCarousel: Boolean = false,
  val yandexInsteadOfCarousel: Boolean = false,
  val selectedCameraIds: List<String> = emptyList(),
  val hasCustomCameraSelection: Boolean = false,
  val appPreviewSources: Map<String, String> = emptyMap(),
  val hdmiOverrides: Map<String, HdmiInputOverride> = emptyMap(),
  val cachedGithubBuild: Int? = null,
  val screensaverEnabled: Boolean = true,
  val screensaverTimeoutMinutes: Int = 5,
  val screensaverSlideIntervalSeconds: Int = 30,
  val screensaverShowClockWeather: Boolean = true,
  val remoteButtonBindings: List<RemoteButtonBinding> = RemoteButtonDefaults.DEFAULT_PRESETS,
  val nightDimPercent: Int = 0,
)

class LauncherPreferencesRepository(private val context: Context) {

  private object Keys {
    val FAVORITE_IDS_JSON = stringPreferencesKey("favorite_ids_json")
    val HAS_CUSTOM_FAVORITES = booleanPreferencesKey("has_custom_favorites")
    val CAMERA_URL = stringPreferencesKey("camera_url")
    val WEATHER_CITY = stringPreferencesKey("weather_city")
    val AUTOPLAY_PREVIEWS = booleanPreferencesKey("autoplay_previews")
    val SHOW_TRAILERS = booleanPreferencesKey("show_trailers")
    val RANDOM_CAROUSEL_VIDEOS = booleanPreferencesKey("random_carousel_videos")
    val ANIMATED_WEATHER = booleanPreferencesKey("animated_weather")
    val NEW_YEAR_MODE = booleanPreferencesKey("new_year_mode")
    val THEME_ID = stringPreferencesKey("app_theme_id")
    val LAYOUT_THEME_ID = stringPreferencesKey("layout_theme_id")
    val MACOS_WALLPAPER_MODE = stringPreferencesKey("macos_wallpaper_mode")
    val MACOS_STATIC_WALLPAPER_ID = stringPreferencesKey("macos_static_wallpaper_id")
    val MACOS_LIVE_WALLPAPER_ID = stringPreferencesKey("macos_live_wallpaper_id")
    val MACOS_RANDOM_WALLPAPER_CATEGORY = stringPreferencesKey("macos_random_wallpaper_category")
    val MACOS_RANDOM_WALLPAPER_SELECTED_JSON = stringPreferencesKey("macos_random_wallpaper_selected_json")
    val MACOS_RANDOM_WALLPAPER_POOLS_JSON = stringPreferencesKey("macos_random_wallpaper_pools_json")
    val MACOS_RANDOM_WALLPAPER_SEEN_JSON = stringPreferencesKey("macos_random_wallpaper_seen_json")
    val SHOW_FPS_COUNTER = booleanPreferencesKey("show_fps_counter")
    val MUTE_NAV_SOUND = booleanPreferencesKey("mute_nav_sound")
    val NAV_SOUND_VOLUME = intPreferencesKey("nav_sound_volume")
    val SHOW_WEATHER_TAB = booleanPreferencesKey("show_weather_tab")
    val DISABLE_CAMERA = booleanPreferencesKey("disable_camera")
    val CAMERA_INSTEAD_OF_CAROUSEL = booleanPreferencesKey("camera_instead_of_carousel")
    val CACHED_CAMERA_FAV_INDEX = intPreferencesKey("cached_camera_fav_index")
    val YANDEX_INSTEAD_OF_CAROUSEL = booleanPreferencesKey("yandex_instead_of_carousel")
    val SELECTED_CAMERA_IDS_JSON = stringPreferencesKey("selected_camera_ids_json")
    val HAS_CUSTOM_CAMERA_SELECTION = booleanPreferencesKey("has_custom_camera_selection")
    val MAX_PREVIEWS = intPreferencesKey("max_preview_count")
    val APP_PREVIEW_SOURCES_JSON = stringPreferencesKey("app_preview_sources_json")
    val HDMI_OVERRIDES_JSON = stringPreferencesKey("hdmi_overrides_json")
    val CACHED_GITHUB_BUILD = intPreferencesKey("cached_github_build")
    val SCREENSAVER_ENABLED = booleanPreferencesKey("screensaver_enabled")
    val SCREENSAVER_TIMEOUT_MINUTES = intPreferencesKey("screensaver_timeout_minutes")
    val SCREENSAVER_SLIDE_INTERVAL_SECONDS = intPreferencesKey("screensaver_slide_interval_seconds")
    val SCREENSAVER_SHOW_CLOCK_WEATHER = booleanPreferencesKey("screensaver_show_clock_weather")
    val REMOTE_BUTTON_BINDINGS_JSON = stringPreferencesKey("remote_button_bindings_json")
    val NIGHT_DIM_PERCENT = intPreferencesKey("night_dim_percent")
  }

  val settingsFlow: Flow<LauncherSettings> =
    context.launcherDataStore.data.map { prefs ->
      val storedList =
        prefs[Keys.FAVORITE_IDS_JSON]
          ?.let(::decodeStringList)
          ?.filterNot { LauncherDefaults.isLegacyPresetId(it) }
      val favorites =
        if (storedList != null && storedList.isNotEmpty()) storedList
        else LauncherDefaults.DEFAULT_FAVORITE_IDS
      val sources =
        prefs[Keys.APP_PREVIEW_SOURCES_JSON]?.let(::decodeStringMap) ?: emptyMap()
      val hdmiMap =
        prefs[Keys.HDMI_OVERRIDES_JSON]?.let(::decodeHdmiOverrides) ?: emptyMap()
      val maxCount = (prefs[Keys.MAX_PREVIEWS] ?: 15).coerceIn(10, 25)
      val selectedCameraIds =
        prefs[Keys.SELECTED_CAMERA_IDS_JSON]?.let(::decodeStringList) ?: emptyList()
      val hasCustomCameraSelection =
        (prefs[Keys.HAS_CUSTOM_CAMERA_SELECTION] ?: false) || prefs.contains(Keys.SELECTED_CAMERA_IDS_JSON)
      LauncherSettings(
        favoriteIds = favorites,
        hasCustomFavorites = prefs[Keys.HAS_CUSTOM_FAVORITES] ?: false,
        cameraUrl = LauncherDefaults.normalizeCameraUrl(prefs[Keys.CAMERA_URL]),
        weatherCity =
          prefs[Keys.WEATHER_CITY]?.takeIf { it.isNotBlank() }
            ?: LauncherDefaults.DEFAULT_WEATHER_CITY,
        autoplayVideoPreviews = prefs[Keys.AUTOPLAY_PREVIEWS] ?: true,
        showTrailers = prefs[Keys.SHOW_TRAILERS] ?: true,
        randomCarouselVideos = prefs[Keys.RANDOM_CAROUSEL_VIDEOS] ?: true,
        animatedWeather = prefs[Keys.ANIMATED_WEATHER] ?: true,
        newYearMode = prefs[Keys.NEW_YEAR_MODE] ?: false,
        maxPreviews = maxCount,
        themeId = prefs[Keys.THEME_ID]?.takeIf { it.isNotBlank() } ?: "standard",
        layoutThemeId = prefs[Keys.LAYOUT_THEME_ID]?.takeIf { it.isNotBlank() } ?: "standard",
        macOsWallpaperMode = prefs[Keys.MACOS_WALLPAPER_MODE]?.takeIf { it.isNotBlank() } ?: "static",
        macOsStaticWallpaperId = prefs[Keys.MACOS_STATIC_WALLPAPER_ID]?.takeIf { it.isNotBlank() } ?: "midnight",
        macOsLiveWallpaperId = prefs[Keys.MACOS_LIVE_WALLPAPER_ID]?.takeIf { it.isNotBlank() } ?: "aurora",
        macOsRandomWallpaperCategory = prefs[Keys.MACOS_RANDOM_WALLPAPER_CATEGORY]?.takeIf { it.isNotBlank() } ?: "auto",
        macOsRandomWallpaperSelectedUrls =
          prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON]?.let(::decodeStringSetMap) ?: emptyMap(),
        macOsRandomWallpaperPools =
          prefs[Keys.MACOS_RANDOM_WALLPAPER_POOLS_JSON]?.let(::decodeStringListMap) ?: emptyMap(),
        showFpsCounter = prefs[Keys.SHOW_FPS_COUNTER] ?: false,
        muteNavSound = prefs[Keys.MUTE_NAV_SOUND] ?: false,
        navSoundVolume = (prefs[Keys.NAV_SOUND_VOLUME] ?: 75).coerceIn(0, 100),
        showWeatherTab = prefs[Keys.SHOW_WEATHER_TAB] ?: true,
        disableCamera = prefs[Keys.DISABLE_CAMERA] ?: false,
        cameraInsteadOfCarousel = prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] ?: false,
        yandexInsteadOfCarousel = prefs[Keys.YANDEX_INSTEAD_OF_CAROUSEL] ?: false,
        selectedCameraIds = selectedCameraIds,
        hasCustomCameraSelection = hasCustomCameraSelection,
        appPreviewSources = sources,
        hdmiOverrides = hdmiMap,
        cachedGithubBuild = prefs[Keys.CACHED_GITHUB_BUILD]?.takeIf { it > 0 },
        screensaverEnabled = prefs[Keys.SCREENSAVER_ENABLED] ?: true,
        screensaverTimeoutMinutes = (prefs[Keys.SCREENSAVER_TIMEOUT_MINUTES] ?: 5).coerceIn(1, 30),
        screensaverSlideIntervalSeconds = (prefs[Keys.SCREENSAVER_SLIDE_INTERVAL_SECONDS] ?: 30).coerceIn(10, 120),
        screensaverShowClockWeather = prefs[Keys.SCREENSAVER_SHOW_CLOCK_WEATHER] ?: true,
        remoteButtonBindings =
          RemoteButtonDefaults.mergeWithPresets(
            prefs[Keys.REMOTE_BUTTON_BINDINGS_JSON]?.let(::decodeRemoteButtonBindings) ?: emptyList()
          ),
        nightDimPercent = (prefs[Keys.NIGHT_DIM_PERCENT] ?: 0).coerceIn(0, 80),
      )
    }

  suspend fun seedDefaultFavorites(ids: List<String>) {
    context.launcherDataStore.edit { prefs ->
      if (prefs[Keys.HAS_CUSTOM_FAVORITES] != true) {
        prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(ids)
        prefs.syncCameraFavoriteForCarouselMode(prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] ?: false)
      }
    }
  }

  suspend fun saveFavoriteIds(ids: List<String>) {
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(ids)
      prefs[Keys.HAS_CUSTOM_FAVORITES] = true
    }
  }

  suspend fun addFavorite(appId: String) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_IDS_JSON]?.let(::decodeStringList)
            ?: LauncherDefaults.DEFAULT_FAVORITE_IDS)
          .filterNot { LauncherDefaults.isLegacyPresetId(it) }
          .toMutableList()
      if (!current.contains(appId)) {
        current.add(appId)
        prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
        prefs[Keys.HAS_CUSTOM_FAVORITES] = true
      }
    }
  }

  suspend fun removeFavorite(appId: String) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_IDS_JSON]?.let(::decodeStringList)
            ?: LauncherDefaults.DEFAULT_FAVORITE_IDS)
          .filterNot { LauncherDefaults.isLegacyPresetId(it) }
          .toMutableList()
      current.remove(appId)
      prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
      prefs[Keys.HAS_CUSTOM_FAVORITES] = true
    }
  }

  suspend fun replaceFavorite(oldAppId: String, newAppId: String) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_IDS_JSON]?.let(::decodeStringList)
            ?: LauncherDefaults.DEFAULT_FAVORITE_IDS)
          .filterNot { LauncherDefaults.isLegacyPresetId(it) }
          .toMutableList()
      val existingNewIndex = current.indexOf(newAppId)
      val targetIndex = current.indexOf(oldAppId)
      if (targetIndex >= 0) {
        if (existingNewIndex >= 0 && existingNewIndex != targetIndex) {
          current[existingNewIndex] = oldAppId
        }
        current[targetIndex] = newAppId
      } else if (!current.contains(newAppId)) {
        current.add(newAppId)
      }
      prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
      prefs[Keys.HAS_CUSTOM_FAVORITES] = true
    }
  }

  suspend fun moveFavorite(appId: String, delta: Int) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.FAVORITE_IDS_JSON]?.let(::decodeStringList)
            ?: LauncherDefaults.DEFAULT_FAVORITE_IDS)
          .filterNot { LauncherDefaults.isLegacyPresetId(it) }
          .toMutableList()
      val idx = current.indexOf(appId)
      val newIdx = idx + delta
      if (idx in current.indices && newIdx in current.indices) {
        val item = current.removeAt(idx)
        current.add(newIdx, item)
        prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
        prefs[Keys.HAS_CUSTOM_FAVORITES] = true
      }
    }
  }

  suspend fun setAppPreviewSource(appId: String, sourceId: String) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.APP_PREVIEW_SOURCES_JSON]?.let(::decodeStringMap) ?: emptyMap()).toMutableMap()
      current[appId] = sourceId
      prefs[Keys.APP_PREVIEW_SOURCES_JSON] = encodeStringMap(current)
    }
  }

  suspend fun saveHdmiOverride(inputId: String, customTitle: String, iconType: InputIconType) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.HDMI_OVERRIDES_JSON]?.let(::decodeHdmiOverrides) ?: emptyMap()).toMutableMap()
      current[inputId] = HdmiInputOverride(customTitle = customTitle.trim(), iconType = iconType)
      prefs[Keys.HDMI_OVERRIDES_JSON] = encodeHdmiOverrides(current)
    }
  }

  suspend fun removeHdmiOverride(inputId: String) {
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.HDMI_OVERRIDES_JSON]?.let(::decodeHdmiOverrides) ?: emptyMap()).toMutableMap()
      current.remove(inputId)
      prefs[Keys.HDMI_OVERRIDES_JSON] = encodeHdmiOverrides(current)
    }
  }

  suspend fun updateCameraUrl(url: String) {
    val normalized = url.trim().ifEmpty { LauncherDefaults.DEFAULT_CAMERA_URL }
    context.launcherDataStore.edit { prefs -> prefs[Keys.CAMERA_URL] = normalized }
  }

  suspend fun updateWeatherCity(city: String) {
    val normalized = city.trim().ifEmpty { LauncherDefaults.DEFAULT_WEATHER_CITY }
    context.launcherDataStore.edit { prefs -> prefs[Keys.WEATHER_CITY] = normalized }
  }

  suspend fun updateAutoplayPreviews(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.AUTOPLAY_PREVIEWS] = enabled }
  }

  suspend fun updateShowTrailers(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_TRAILERS] = enabled }
  }

  suspend fun updateRandomCarouselVideos(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.RANDOM_CAROUSEL_VIDEOS] = enabled }
  }

  suspend fun updateAnimatedWeather(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.ANIMATED_WEATHER] = enabled }
  }

  suspend fun updateNewYearMode(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.NEW_YEAR_MODE] = enabled }
  }

  suspend fun updateScreensaverEnabled(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.SCREENSAVER_ENABLED] = enabled }
  }

  suspend fun updateScreensaverTimeoutMinutes(minutes: Int) {
    val clamped = minutes.coerceIn(1, 30)
    context.launcherDataStore.edit { prefs -> prefs[Keys.SCREENSAVER_TIMEOUT_MINUTES] = clamped }
  }

  suspend fun updateScreensaverSlideIntervalSeconds(seconds: Int) {
    val clamped = seconds.coerceIn(10, 120)
    context.launcherDataStore.edit { prefs -> prefs[Keys.SCREENSAVER_SLIDE_INTERVAL_SECONDS] = clamped }
  }

  suspend fun updateScreensaverShowClockWeather(show: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.SCREENSAVER_SHOW_CLOCK_WEATHER] = show }
  }

  suspend fun updateMaxPreviews(count: Int) {
    val clamped = count.coerceIn(10, 25)
    context.launcherDataStore.edit { prefs -> prefs[Keys.MAX_PREVIEWS] = clamped }
  }

  suspend fun updateThemeId(themeId: String) {
    val cleanId = themeId.trim().ifEmpty { "standard" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.THEME_ID] = cleanId }
  }

  suspend fun updateLayoutThemeId(layoutThemeId: String) {
    val cleanId = layoutThemeId.trim().ifEmpty { "standard" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.LAYOUT_THEME_ID] = cleanId }
  }

  suspend fun updateMacOsWallpaperMode(modeId: String) {
    val cleanId = modeId.trim().ifEmpty { "static" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.MACOS_WALLPAPER_MODE] = cleanId }
  }

  suspend fun updateMacOsStaticWallpaperId(presetId: String) {
    val cleanId = presetId.trim().ifEmpty { "midnight" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.MACOS_STATIC_WALLPAPER_ID] = cleanId }
  }

  suspend fun updateMacOsLiveWallpaperId(presetId: String) {
    val cleanId = presetId.trim().ifEmpty { "aurora" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.MACOS_LIVE_WALLPAPER_ID] = cleanId }
  }

  suspend fun updateMacOsRandomWallpaperCategory(categoryId: String) {
    val cleanId = categoryId.trim().ifEmpty { "auto" }
    context.launcherDataStore.edit { prefs -> prefs[Keys.MACOS_RANDOM_WALLPAPER_CATEGORY] = cleanId }
  }

  suspend fun updateMacOsRandomWallpaperSelection(categoryId: String, selectedUrls: Set<String>) {
    val cleanId = categoryId.trim().ifEmpty { return }
    context.launcherDataStore.edit { prefs ->
      val current =
        prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON]?.let(::decodeStringSetMap)?.toMutableMap()
          ?: mutableMapOf()
      if (selectedUrls.isEmpty()) {
        current.remove(cleanId)
      } else {
        current[cleanId] = selectedUrls
      }
      prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON] = encodeStringSetMap(current)
    }
  }

  suspend fun updateMacOsRandomWallpaperSelectionsBatch(updates: Map<String, Set<String>>) {
    if (updates.isEmpty()) return
    context.launcherDataStore.edit { prefs ->
      val current =
        prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON]?.let(::decodeStringSetMap)?.toMutableMap()
          ?: mutableMapOf()
      for ((rawId, selectedUrls) in updates) {
        val cleanId = rawId.trim()
        if (cleanId.isEmpty()) continue
        if (selectedUrls.isEmpty()) {
          current.remove(cleanId)
        } else {
          current[cleanId] = selectedUrls
        }
      }
      prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON] = encodeStringSetMap(current)
    }
  }

  suspend fun getMacOsRandomWallpaperSeenUrls(): Set<String> =
    context.launcherDataStore.data
      .firstOrNull()
      ?.get(Keys.MACOS_RANDOM_WALLPAPER_SEEN_JSON)
      ?.let(::decodeStringList)
      ?.toSet()
      ?: emptySet()

  suspend fun applyRefreshedRandomWallpapers(
    newPools: Map<String, List<String>>,
    updatedSeenUrls: List<String>,
  ) {
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.MACOS_RANDOM_WALLPAPER_POOLS_JSON] = encodeStringListMap(newPools)
      prefs.remove(Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON)
      prefs[Keys.MACOS_RANDOM_WALLPAPER_SEEN_JSON] = encodeStringList(updatedSeenUrls.takeLast(600))
    }
  }

  suspend fun applyRefreshedCategoryWallpapers(
    categoryId: String,
    newPool: List<String>,
    updatedSeenUrls: List<String>,
  ) {
    val cleanId = categoryId.trim().ifEmpty { return }
    context.launcherDataStore.edit { prefs ->
      val currentPools =
        prefs[Keys.MACOS_RANDOM_WALLPAPER_POOLS_JSON]?.let(::decodeStringListMap)?.toMutableMap()
          ?: mutableMapOf()
      currentPools[cleanId] = newPool
      prefs[Keys.MACOS_RANDOM_WALLPAPER_POOLS_JSON] = encodeStringListMap(currentPools)

      val currentSelected =
        prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON]?.let(::decodeStringSetMap)?.toMutableMap()
      if (currentSelected != null && currentSelected.remove(cleanId) != null) {
        if (currentSelected.isEmpty()) {
          prefs.remove(Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON)
        } else {
          prefs[Keys.MACOS_RANDOM_WALLPAPER_SELECTED_JSON] = encodeStringSetMap(currentSelected)
        }
      }

      prefs[Keys.MACOS_RANDOM_WALLPAPER_SEEN_JSON] = encodeStringList(updatedSeenUrls.takeLast(600))
    }
  }

  suspend fun updateShowFpsCounter(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_FPS_COUNTER] = enabled }
  }

  suspend fun updateMuteNavSound(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.MUTE_NAV_SOUND] = enabled }
  }

  suspend fun updateNavSoundVolume(volumePercent: Int) {
    val clamped = volumePercent.coerceIn(0, 100)
    context.launcherDataStore.edit { prefs -> prefs[Keys.NAV_SOUND_VOLUME] = clamped }
  }

  suspend fun updateShowWeatherTab(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.SHOW_WEATHER_TAB] = enabled }
  }

  suspend fun updateDisableCamera(enabled: Boolean) {
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.DISABLE_CAMERA] = enabled
      prefs.syncCameraFavoriteForCarouselMode(prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] ?: false)
    }
  }

  suspend fun updateCameraInsteadOfCarousel(enabled: Boolean) {
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] = enabled
      prefs.syncCameraFavoriteForCarouselMode(enabled)
    }
  }

  suspend fun syncCameraFavoritePosition() {
    context.launcherDataStore.edit { prefs ->
      prefs.syncCameraFavoriteForCarouselMode(prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] ?: false)
    }
  }

  private fun MutablePreferences.syncCameraFavoriteForCarouselMode(cameraInsteadOfCarousel: Boolean) {
    val current =
      (this[Keys.FAVORITE_IDS_JSON]?.let(::decodeStringList)
          ?: LauncherDefaults.DEFAULT_FAVORITE_IDS)
        .filterNot { LauncherDefaults.isLegacyPresetId(it) }
        .toMutableList()
    val disableCam = this[Keys.DISABLE_CAMERA] ?: false
    if (cameraInsteadOfCarousel && !disableCam) {
      val idx = current.indexOf(LauncherDefaults.CAMERA_APP_ID)
      if (idx >= 0) {
        this[Keys.CACHED_CAMERA_FAV_INDEX] = idx
        current.removeAt(idx)
        this[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
      }
    } else if (!cameraInsteadOfCarousel) {
      val cachedIdx = this[Keys.CACHED_CAMERA_FAV_INDEX] ?: -1
      if (cachedIdx >= 0) {
        if (!current.contains(LauncherDefaults.CAMERA_APP_ID)) {
          val insertAt = cachedIdx.coerceIn(0, current.size)
          current.add(insertAt, LauncherDefaults.CAMERA_APP_ID)
          this[Keys.FAVORITE_IDS_JSON] = encodeStringList(current)
        }
        this.remove(Keys.CACHED_CAMERA_FAV_INDEX)
      }
    }
  }

  suspend fun updateYandexInsteadOfCarousel(enabled: Boolean) {
    context.launcherDataStore.edit { prefs -> prefs[Keys.YANDEX_INSTEAD_OF_CAROUSEL] = enabled }
  }

  suspend fun toggleSelectedCamera(cameraId: String) {
    val cleanId = cameraId.trim()
    if (cleanId.isEmpty()) return
    context.launcherDataStore.edit { prefs ->
      val current =
        (prefs[Keys.SELECTED_CAMERA_IDS_JSON]?.let(::decodeStringList) ?: emptyList()).toMutableList()
      if (current.contains(cleanId)) {
        current.removeAll { it == cleanId }
      } else {
        current.add(cleanId)
      }
      prefs[Keys.SELECTED_CAMERA_IDS_JSON] = encodeStringList(current)
      prefs[Keys.HAS_CUSTOM_CAMERA_SELECTION] = true
    }
  }

  suspend fun setSelectedCameraIds(ids: List<String>) {
    val cleaned = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.SELECTED_CAMERA_IDS_JSON] = encodeStringList(cleaned)
      prefs[Keys.HAS_CUSTOM_CAMERA_SELECTION] = true
    }
  }

  suspend fun updateCachedGithubBuild(buildNumber: Int) {
    if (buildNumber <= 0) return
    context.launcherDataStore.edit { prefs -> prefs[Keys.CACHED_GITHUB_BUILD] = buildNumber }
  }

  suspend fun resetDefaults(installedApps: List<AppItem> = emptyList()) {
    val defaults =
      if (installedApps.isNotEmpty()) {
        LauncherDefaults.buildDefaultFavoritesFromInstalled(installedApps)
      } else {
        LauncherDefaults.DEFAULT_FAVORITE_IDS
      }
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.FAVORITE_IDS_JSON] = encodeStringList(defaults)
      prefs[Keys.HAS_CUSTOM_FAVORITES] = false
      prefs[Keys.CAMERA_URL] = LauncherDefaults.DEFAULT_CAMERA_URL
      prefs[Keys.WEATHER_CITY] = LauncherDefaults.DEFAULT_WEATHER_CITY
      prefs[Keys.AUTOPLAY_PREVIEWS] = true
      prefs[Keys.SHOW_TRAILERS] = true
      prefs[Keys.RANDOM_CAROUSEL_VIDEOS] = true
      prefs[Keys.ANIMATED_WEATHER] = true
      prefs[Keys.NEW_YEAR_MODE] = false
      prefs[Keys.THEME_ID] = "standard"
      prefs[Keys.LAYOUT_THEME_ID] = "standard"
      prefs[Keys.MACOS_WALLPAPER_MODE] = "static"
      prefs[Keys.MACOS_STATIC_WALLPAPER_ID] = "midnight"
      prefs[Keys.MACOS_LIVE_WALLPAPER_ID] = "aurora"
      prefs[Keys.SHOW_FPS_COUNTER] = false
      prefs[Keys.MUTE_NAV_SOUND] = false
      prefs[Keys.NAV_SOUND_VOLUME] = 75
      prefs[Keys.SHOW_WEATHER_TAB] = true
      prefs[Keys.DISABLE_CAMERA] = false
      prefs[Keys.CAMERA_INSTEAD_OF_CAROUSEL] = false
      prefs.remove(Keys.CACHED_CAMERA_FAV_INDEX)
      prefs[Keys.YANDEX_INSTEAD_OF_CAROUSEL] = false
      prefs.remove(Keys.SELECTED_CAMERA_IDS_JSON)
      prefs[Keys.HAS_CUSTOM_CAMERA_SELECTION] = false
      prefs[Keys.MAX_PREVIEWS] = 15
      prefs[Keys.APP_PREVIEW_SOURCES_JSON] = "{}"
      prefs[Keys.HDMI_OVERRIDES_JSON] = "{}"
      prefs[Keys.NIGHT_DIM_PERCENT] = 0
    }
  }

  private fun encodeStringList(list: List<String>): String {
    val array = JSONArray()
    list.forEach { array.put(it) }
    return array.toString()
  }

  private fun decodeStringList(json: String): List<String>? =
    runCatching {
        val array = JSONArray(json)
        buildList {
          for (i in 0 until array.length()) {
            val v = array.optString(i)
            if (v.isNotBlank()) add(v)
          }
        }
      }
      .getOrNull()

  private fun encodeStringMap(map: Map<String, String>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun decodeStringMap(json: String): Map<String, String>? =
    runCatching {
        val obj = JSONObject(json)
        buildMap {
          obj.keys().forEach { key ->
            val value = obj.optString(key)
            if (value.isNotBlank()) put(key, value)
          }
        }
      }
      .getOrNull()

  private fun encodeStringSetMap(map: Map<String, Set<String>>): String {
    val obj = JSONObject()
    map.forEach { (k, set) ->
      val arr = JSONArray()
      set.forEach { arr.put(it) }
      obj.put(k, arr)
    }
    return obj.toString()
  }

  private fun decodeStringSetMap(json: String): Map<String, Set<String>>? =
    runCatching {
        val obj = JSONObject(json)
        buildMap {
          obj.keys().forEach { key ->
            val arr = obj.optJSONArray(key) ?: return@forEach
            val set = buildSet {
              for (i in 0 until arr.length()) {
                val url = arr.optString(i)
                if (url.isNotBlank()) add(url)
              }
            }
            if (set.isNotEmpty()) put(key, set)
          }
        }
      }
      .getOrNull()

  private fun encodeStringListMap(map: Map<String, List<String>>): String {
    val obj = JSONObject()
    map.forEach { (k, list) ->
      val arr = JSONArray()
      list.forEach { arr.put(it) }
      obj.put(k, arr)
    }
    return obj.toString()
  }

  private fun decodeStringListMap(json: String): Map<String, List<String>>? =
    runCatching {
        val obj = JSONObject(json)
        buildMap {
          obj.keys().forEach { key ->
            val arr = obj.optJSONArray(key) ?: return@forEach
            val list = buildList {
              for (i in 0 until arr.length()) {
                val url = arr.optString(i)
                if (url.isNotBlank()) add(url)
              }
            }
            if (list.isNotEmpty()) put(key, list)
          }
        }
      }
      .getOrNull()

  private fun encodeHdmiOverrides(map: Map<String, HdmiInputOverride>): String {
    val obj = JSONObject()
    map.forEach { (k, v) ->
      val inner =
        JSONObject().apply {
          put("title", v.customTitle)
          put("icon", v.iconType.name)
        }
      obj.put(k, inner)
    }
    return obj.toString()
  }

  private fun decodeHdmiOverrides(json: String): Map<String, HdmiInputOverride>? =
    runCatching {
        val obj = JSONObject(json)
        buildMap {
          obj.keys().forEach { key ->
            val inner = obj.optJSONObject(key) ?: return@forEach
            val title = inner.optString("title", "")
            val iconName = inner.optString("icon", InputIconType.HDMI.name)
            val iconType =
              if (iconName == "XBOX") InputIconType.SOUNDBAR
              else runCatching { InputIconType.valueOf(iconName) }.getOrDefault(InputIconType.HDMI)
            put(key, HdmiInputOverride(customTitle = title, iconType = iconType))
          }
        }
      }
      .getOrNull()

  suspend fun saveRemoteButtonBindings(bindings: List<RemoteButtonBinding>) {
    context.launcherDataStore.edit { prefs ->
      prefs[Keys.REMOTE_BUTTON_BINDINGS_JSON] = encodeRemoteButtonBindings(bindings)
    }
  }

  suspend fun updateNightDimPercent(dimPercent: Int) {
    val clamped = dimPercent.coerceIn(0, 80)
    context.launcherDataStore.edit { prefs -> prefs[Keys.NIGHT_DIM_PERCENT] = clamped }
  }

  private fun encodeRemoteButtonBindings(bindings: List<RemoteButtonBinding>): String {
    val arr = JSONArray()
    bindings.forEach { b ->
      arr.put(
        JSONObject().apply {
          put("id", b.id)
          put("label", b.label)
          put("keyCode", b.keyCode)
          put("scanCode", b.scanCode)
          put("actionType", b.actionType.name)
          put("targetId", b.targetId)
          put("targetLabel", b.targetLabel)
          put("isPreset", b.isPreset)
        }
      )
    }
    return arr.toString()
  }

  private fun decodeRemoteButtonBindings(json: String): List<RemoteButtonBinding>? =
    runCatching {
        val arr = JSONArray(json)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val label = obj.optString("label").takeIf { it.isNotBlank() } ?: continue
            val actionName = obj.optString("actionType", RemoteButtonActionType.NONE.name)
            val actionType =
              runCatching { RemoteButtonActionType.valueOf(actionName) }
                .getOrDefault(RemoteButtonActionType.NONE)
            add(
              RemoteButtonBinding(
                id = id,
                label = label,
                keyCode = obj.optInt("keyCode", 0).coerceAtLeast(0),
                scanCode = obj.optInt("scanCode", 0).coerceAtLeast(0),
                actionType = actionType,
                targetId = obj.optString("targetId", ""),
                targetLabel = obj.optString("targetLabel", ""),
                isPreset = obj.optBoolean("isPreset", false),
              )
            )
          }
        }
      }
      .getOrNull()
}
