package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LauncherDefaults
import com.example.data.LauncherPreferencesRepository
import com.example.data.TvAppRepository
import com.example.model.AppItem
import com.example.model.HdmiInputItem
import com.example.model.PreviewSourceOption
import com.example.model.StreamKind
import com.example.ui.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Before
  fun setup() {
    Dispatchers.setMain(Dispatchers.Unconfined)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Vitur TV", appName)
  }

  @Test
  fun `default camera url uses apps script endpoint and favorites contain camera`() {
    assertEquals(
      "https://script.google.com/macros/s/AKfycbyNCpEcqcnYKjgOB1dfF0mOyTY0aHhjfKH4kRFGw5JMw3lv7v5IcsE0UmV3uYW8o4Ht/exec",
      LauncherDefaults.DEFAULT_CAMERA_URL,
    )
    assertTrue(LauncherDefaults.DEFAULT_FAVORITE_IDS.contains(LauncherDefaults.CAMERA_APP_ID))
  }

  @Test
  fun `m3u response from apps script extracts tokenized beltelecom hls stream`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val body =
      """
      #EXTM3U
      #EXTINF:-1,Камера
      https://myvideo.beltelecom.by/controller-hls/adac70e0-719a-496c-917b-551f2ae398ab/de039c0f-4f9d-440b-b9e9-8e34a850bc08/live.m3u8?token=TEST_TOKEN_123
      """
        .trimIndent()

    val resolution =
      repo.parseStreamResponse(
        snippet = body,
        contentType = "text/plain; charset=utf-8",
        finalUrl = LauncherDefaults.DEFAULT_CAMERA_URL,
      )

    assertEquals(StreamKind.EXOPLAYER_HLS, resolution.kind)
    assertEquals(
      "https://myvideo.beltelecom.by/controller-hls/adac70e0-719a-496c-917b-551f2ae398ab/de039c0f-4f9d-440b-b9e9-8e34a850bc08/live.m3u8?token=TEST_TOKEN_123",
      resolution.url,
    )
  }

  @Test
  fun `hdmi input filter excludes AV and sorts HDMI 1 2 3 numerically`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)

    val raw =
      listOf(
        Triple(HdmiInputItem("av", "AV", "Нет сигнала"), false, "AV"),
        Triple(HdmiInputItem("h3", "PlayStation", "Подключён"), true, "HDMI 3"),
        Triple(HdmiInputItem("h2", "HDMI 2", "Ожидание сигнала"), true, "HDMI 2"),
        Triple(HdmiInputItem("h1", "HDMI 1", "Ожидание сигнала"), true, "HDMI 1"),
      )

    val sorted = repo.sortAndFilterHdmiInputs(raw)
    assertEquals(3, sorted.size)
    assertEquals(listOf("HDMI 1", "HDMI 2", "PlayStation"), sorted.map { it.title })
  }

  @Test
  fun `per app preview source persists cleanly`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = LauncherPreferencesRepository(app)
    prefs.setAppPreviewSource("com.teamsmart.videomanager.tv", PreviewSourceOption.ID_RECOMMENDED)

    val loadedSettings = withTimeout(5000) {
      prefs.settingsFlow.first {
        it.appPreviewSources["com.teamsmart.videomanager.tv"] == PreviewSourceOption.ID_RECOMMENDED
      }
    }
    assertEquals(
      PreviewSourceOption.ID_RECOMMENDED,
      loadedSettings.appPreviewSources["com.teamsmart.videomanager.tv"],
    )
  }

  @Test
  fun `smarttube prefers recommended source and generic app has empty sources when no tv channels`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = TvAppRepository(context)
      val smartTube =
        AppItem(
          id = "org.smarttube.stable",
          title = "SmartTube",
          packageName = "org.smarttube.stable",
          presetKey = "smarttube",
          isInstalled = true,
        )
      val discovered =
        listOf(
          PreviewSourceOption.ALL,
          PreviewSourceOption("ch_10", "Подписки", channelId = 10L),
          PreviewSourceOption("ch_11", "Рекомендованные", channelId = 11L),
        )
      val picked = repo.pickDefaultSourceId(smartTube, discovered)
      assertEquals("ch_11", picked)

      val settingsApp =
        AppItem(
          id = "com.example.calculator",
          title = "Calculator",
          packageName = "com.example.calculator",
          presetKey = null,
          isInstalled = true,
        )
      val genericSources = repo.discoverSourcesForApp(settingsApp)
      assertTrue(genericSources.isEmpty())
    }

  @Test
  fun `loadAllApps includes camera and excludes non-installed fake presets`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val apps = repo.loadAllApps()

    assertTrue(apps.any { it.id == LauncherDefaults.CAMERA_APP_ID && it.isCamera })
    assertFalse(apps.any { it.title.contains("LM Deluxe", ignoreCase = true) })
    assertTrue(apps.all { it.isInstalled })
  }

  @Test
  fun `view model opens camera fullscreen and updates focused app`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)

    val cameraApp =
      AppItem(
        id = LauncherDefaults.CAMERA_APP_ID,
        title = "Camera",
        isCamera = true,
        isInstalled = true,
      )
    vm.onAppActivated(cameraApp)
    val openedState = withTimeout(5000) { vm.uiState.first { it.isCameraFullscreen } }
    assertTrue(openedState.isCameraFullscreen)

    vm.closeCameraFullscreen()
    val closedState = withTimeout(5000) { vm.uiState.first { !it.isCameraFullscreen } }
    assertFalse(closedState.isCameraFullscreen)
  }

  @Test
  fun `calman package is excluded and telemetry formats stream stats`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val apps = repo.loadAllApps()
    assertFalse(apps.any { it.packageName == "com.mediatek.calman" })

    val telemetry =
      com.example.model.VideoStreamTelemetry(
        width = 1920,
        height = 1080,
        frameRate = 25f,
        bitrateBps = 2_500_000,
        codecLabel = "H.264 / AVC",
        isPlaying = true,
      )
    assertEquals("1920×1080 • Full HD", telemetry.resolutionLabel)
    assertTrue(telemetry.bitrateLabel.contains("2"))
  }

  @Test
  fun `focusing camera updates focusedApp immediately without immediately switching settledApp`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val vm = LauncherViewModel(app)
      val initial = withTimeout(5000) { vm.uiState.first { it.allApps.isNotEmpty() } }
      val initialSettledId = initial.settledApp?.id

      val cameraApp =
        AppItem(
          id = LauncherDefaults.CAMERA_APP_ID,
          title = "Camera",
          isCamera = true,
          isInstalled = true,
        )
      vm.onAppFocused(cameraApp)

      val afterFocus =
        withTimeout(5000) { vm.uiState.first { it.focusedApp?.id == LauncherDefaults.CAMERA_APP_ID } }
      assertEquals(LauncherDefaults.CAMERA_APP_ID, afterFocus.focusedApp?.id)
      // During rapid D-pad scrolling (<1.2s), settledApp must not jump straight to Camera
      assertEquals(initialSettledId, afterFocus.settledApp?.id)
    }

  @Test
  fun `lampa parses CUB favorite bookmarks and prioritizes favorites source`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val lampa =
      AppItem(
        id = "top.rootu.lampa",
        title = "LAMPA",
        packageName = "top.rootu.lampa",
        presetKey = "lampa",
        isInstalled = true,
      )

    val sources =
      listOf(
        PreviewSourceOption.ALL,
        PreviewSourceOption("ch_20", "История", channelId = 20L),
        PreviewSourceOption("ch_21", "Избранное", channelId = 21L),
      )
    assertEquals("ch_21", repo.pickDefaultSourceId(lampa, sources))

    val cubJson =
      """
      [
        {
          "id": 101,
          "type": "favorite",
          "card": {
            "id": 550,
            "title": "Бойцовский клуб",
            "backdrop_path": "/hZkgoQYus5vegHoetLkCJzb17zJ.jpg",
            "poster_path": "/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg",
            "release_date": "1999-10-15",
            "vote_average": 8.4
          }
        },
        {
          "id": 102,
          "type": "history",
          "card": {
            "id": 680,
            "title": "Криминальное чтиво",
            "poster_path": "/d5iIlFn5s0ImszYzBPb8JPIfbXD.jpg"
          }
        }
      ]
      """
        .trimIndent()

    val parsed = repo.parseCubBookmarksJson(cubJson, lampa)
    assertEquals(1, parsed.size)
    assertEquals("Бойцовский клуб", parsed.first().title)
    assertEquals("ИЗБРАННОЕ", parsed.first().badge)
    assertTrue(parsed.first().imageUrl?.contains("image.tmdb.org/t/p/w780") == true)
  }

  @Test
  fun `lazymedia prioritizes history and favorites sources`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val lazyMedia =
      AppItem(
        id = "com.lazycatsoftware.lmd",
        title = "LazyMedia Deluxe",
        packageName = "com.lazycatsoftware.lmd",
        presetKey = "lazymedia",
        isInstalled = true,
      )

    val sources =
      listOf(
        PreviewSourceOption.ALL,
        PreviewSourceOption("ch_30", "История просмотра", channelId = 30L),
        PreviewSourceOption("ch_31", "Новинки", channelId = 31L),
      )
    assertEquals("ch_30", repo.pickDefaultSourceId(lazyMedia, sources))

    val watchNextOnly =
      listOf(
        PreviewSourceOption.ALL,
        PreviewSourceOption(PreviewSourceOption.ID_WATCH_NEXT, "Продолжить просмотр"),
      )
    assertEquals(PreviewSourceOption.ID_WATCH_NEXT, repo.pickDefaultSourceId(lazyMedia, watchNextOnly))
  }

  @Test
  fun `animated weather preference persists cleanly`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = LauncherPreferencesRepository(app)
    assertTrue(prefs.settingsFlow.first().animatedWeather)

    prefs.updateAnimatedWeather(false)
    val disabledSettings = withTimeout(5000) {
      prefs.settingsFlow.first { !it.animatedWeather }
    }
    assertFalse(disabledSettings.animatedWeather)

    prefs.updateAnimatedWeather(true)
    val enabledSettings = withTimeout(5000) {
      prefs.settingsFlow.first { it.animatedWeather }
    }
    assertTrue(enabledSettings.animatedWeather)
  }

  @Test
  fun `weather effect resolver correctly categorizes weather conditions`() {
    assertEquals(
      com.example.ui.components.WeatherEffectType.SNOW,
      com.example.ui.components.resolveWeatherEffect("Сильный снегопад"),
    )
    assertEquals(
      com.example.ui.components.WeatherEffectType.RAIN,
      com.example.ui.components.resolveWeatherEffect("Небольшой дождь"),
    )
    assertEquals(
      com.example.ui.components.WeatherEffectType.THUNDERSTORM,
      com.example.ui.components.resolveWeatherEffect("Гроза с ливнем"),
    )
    assertEquals(
      com.example.ui.components.WeatherEffectType.FOG,
      com.example.ui.components.resolveWeatherEffect("Пасмурно и туман"),
    )
    assertEquals(
      com.example.ui.components.WeatherEffectType.CLOUDS,
      com.example.ui.components.resolveWeatherEffect("Переменная облачность"),
    )
    assertEquals(
      com.example.ui.components.WeatherEffectType.SUNNY,
      com.example.ui.components.resolveWeatherEffect("Ясно"),
    )
  }

  @Test
  fun `new year mode and hdmi overrides persist cleanly`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = LauncherPreferencesRepository(app)

    prefs.updateNewYearMode(true)
    val enabledState = withTimeout(5000) { prefs.settingsFlow.first { it.newYearMode } }
    assertTrue(enabledState.newYearMode)

    prefs.saveHdmiOverride("hdmi_1", "PlayStation 5", com.example.model.InputIconType.PLAYSTATION)
    val withOverride =
      withTimeout(5000) {
        prefs.settingsFlow.first { it.hdmiOverrides["hdmi_1"]?.customTitle == "PlayStation 5" }
      }
    assertEquals(
      com.example.model.InputIconType.PLAYSTATION,
      withOverride.hdmiOverrides["hdmi_1"]?.iconType,
    )

    prefs.removeHdmiOverride("hdmi_1")
    prefs.updateNewYearMode(false)
    val cleaned =
      withTimeout(5000) {
        prefs.settingsFlow.first { !it.newYearMode && !it.hdmiOverrides.containsKey("hdmi_1") }
      }
    assertFalse(cleaned.newYearMode)
    assertFalse(cleaned.hdmiOverrides.containsKey("hdmi_1"))
  }

  @Test
  fun `carousel disk cache serves valid items and expires after two unused days`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val diskCache = com.example.data.CarouselDiskCache(context)
    diskCache.clearAll()

    val item =
      com.example.model.PreviewItem(
        id = "p_1",
        appId = "top.rootu.lampa",
        title = "Интерстеллар",
        subtitle = "Фантастика",
        accentStartHex = 0xFF0F294A,
        accentEndHex = 0xFF1E3A8A,
      )
    val t0 = 1_700_000_000_000L
    diskCache.write(
      cacheKey = "test_key",
      sources = listOf(PreviewSourceOption.ALL),
      effectiveSourceId = PreviewSourceOption.ID_ALL,
      items = listOf(item),
      nowMs = t0,
      lastAccessedAtMs = t0,
    )

    // Still valid after 1 day
    val hit = diskCache.readIfValid("test_key", nowMs = t0 + 24L * 60L * 60L * 1000L)
    assertEquals("Интерстеллар", hit?.items?.firstOrNull()?.title)

    // Expired after > 2 days since last access
    val expired =
      diskCache.readIfValid(
        "test_key",
        nowMs = t0 + 3L * 24L * 60L * 60L * 1000L + 60_000L,
      )
    assertEquals(null, expired)
  }

  @Test
  fun `hidden system utilities exclude disclaimer tvservices and webview`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)

    assertTrue(repo.isHiddenSystemUtility("com.android.tv.settings", "Disclaimer"))
    assertTrue(repo.isHiddenSystemUtility("com.mediatek.tvservices", "TvServices"))
    assertTrue(repo.isHiddenSystemUtility("com.google.android.webview", "Android System WebView"))
    assertFalse(repo.isHiddenSystemUtility("top.rootu.lampa", "LAMPA"))
    assertFalse(repo.isHiddenSystemUtility("org.smarttube.stable", "SmartTube"))
  }

  @Test
  fun `theme palette helper returns distinct colors for all 6 themes`() {
    val themeIds = listOf("standard", "cyberpunk", "emerald", "sunset", "gold", "arctic")
    val palettes = themeIds.map { com.example.ui.theme.viturColorsForTheme(it) }
    assertEquals(6, palettes.map { it.backgroundDeep }.distinct().size)
    assertEquals(6, palettes.map { it.glowAccent }.distinct().size)
  }

  @Test
  fun `home back resets to first favorite app and increments reset tick`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = LauncherViewModel(app)
    val initial = withTimeout(5000) { vm.uiState.first { it.favoriteApps.isNotEmpty() } }
    val firstFav = initial.favoriteApps.first()

    vm.resetHomeToFirstFavorite()
    val afterReset =
      withTimeout(5000) { vm.uiState.first { it.homeResetTick > initial.homeResetTick } }
    assertEquals(firstFav.id, afterReset.focusedApp?.id)
  }

  @Test
  fun `fps counter preference persists and soundbar icon replaces legacy xbox`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = LauncherPreferencesRepository(app)

    assertFalse(prefs.settingsFlow.first().showFpsCounter)
    prefs.updateShowFpsCounter(true)
    val enabled = withTimeout(5000) { prefs.settingsFlow.first { it.showFpsCounter } }
    assertTrue(enabled.showFpsCounter)

    prefs.saveHdmiOverride("hdmi_2", "SoundBar", com.example.model.InputIconType.SOUNDBAR)
    val withSoundbar =
      withTimeout(5000) {
        prefs.settingsFlow.first { it.hdmiOverrides["hdmi_2"]?.iconType == com.example.model.InputIconType.SOUNDBAR }
      }
    assertEquals("SoundBar", withSoundbar.hdmiOverrides["hdmi_2"]?.customTitle)

    prefs.removeHdmiOverride("hdmi_2")
    prefs.updateShowFpsCounter(false)
    val cleaned =
      withTimeout(5000) {
        prefs.settingsFlow.first { !it.showFpsCounter && !it.hdmiOverrides.containsKey("hdmi_2") }
      }
    assertFalse(cleaned.showFpsCounter)
  }

  @Test
  fun `loadPreviewsForApp restores valid disk cache across maxCount sizes`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val diskCache = com.example.data.CarouselDiskCache(context)
    diskCache.clearAll()

    val app =
      AppItem(
        id = "top.rootu.lampa",
        title = "LAMPA",
        packageName = "top.rootu.lampa",
        presetKey = "lampa",
        isInstalled = true,
      )
    val cachedItems =
      (1..20).map { idx ->
        com.example.model.PreviewItem(
          id = "cached_$idx",
          appId = app.id,
          title = "Фильм $idx",
          subtitle = "2025 • 8.1",
          accentStartHex = 0xFF0F294A,
          accentEndHex = 0xFF1E3A8A,
        )
      }
    val sources =
      listOf(
        PreviewSourceOption.ALL,
        PreviewSourceOption(PreviewSourceOption.ID_CUB_FAVORITES, "Избранное / Закладки"),
      )
    diskCache.write(
      cacheKey = "${app.id}:${PreviewSourceOption.ID_CUB_FAVORITES}:st_true",
      sources = sources,
      effectiveSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
      items = cachedItems,
    )

    val repo = TvAppRepository(context)
    val (loadedSources10, resolvedId10, items10) =
      repo.loadPreviewsForApp(
        app = app,
        requestedSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
        maxCount = 10,
        forceRefresh = false,
        showTrailers = true,
      )
    assertEquals(PreviewSourceOption.ID_CUB_FAVORITES, resolvedId10)
    assertEquals(10, items10.size)
    assertEquals("Фильм 1", items10.first().title)
    assertTrue(loadedSources10.any { it.id == PreviewSourceOption.ID_CUB_FAVORITES })

    val (_, _, items20) =
      repo.loadPreviewsForApp(
        app = app,
        requestedSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
        maxCount = 20,
        forceRefresh = false,
        showTrailers = true,
      )
    assertEquals(20, items20.size)
    assertEquals("Фильм 20", items20.last().title)
  }

  @Test
  fun `random carousel videos preference defaults enabled and persists cleanly`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val prefs = LauncherPreferencesRepository(app)

    assertTrue(prefs.settingsFlow.first().randomCarouselVideos)

    prefs.updateRandomCarouselVideos(false)
    val disabled = withTimeout(5000) { prefs.settingsFlow.first { !it.randomCarouselVideos } }
    assertFalse(disabled.randomCarouselVideos)

    prefs.updateRandomCarouselVideos(true)
    val enabled = withTimeout(5000) { prefs.settingsFlow.first { it.randomCarouselVideos } }
    assertTrue(enabled.randomCarouselVideos)
  }

  @Test
  fun `loadPreviewsForApp randomizes cached items and preserves cached videoUrl when randomVideos is enabled`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val diskCache = com.example.data.CarouselDiskCache(context)
      diskCache.clearAll()

      val app =
        AppItem(
          id = "top.rootu.lampa",
          title = "LAMPA",
          packageName = "top.rootu.lampa",
          presetKey = "lampa",
          isInstalled = true,
        )
      val cachedItems =
        (1..20).map { idx ->
          com.example.model.PreviewItem(
            id = "cached_vid_$idx",
            appId = app.id,
            title = "Трейлер $idx",
            subtitle = "2025",
            videoUrl = "https://cdn.example.com/trailer_$idx.mp4",
            accentStartHex = 0xFF0F294A,
            accentEndHex = 0xFF1E3A8A,
          )
        }
      val sources =
        listOf(
          PreviewSourceOption.ALL,
          PreviewSourceOption(PreviewSourceOption.ID_CUB_FAVORITES, "Избранное / Закладки"),
        )
      diskCache.write(
        cacheKey = "${app.id}:${PreviewSourceOption.ID_CUB_FAVORITES}:st_true",
        sources = sources,
        effectiveSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
        items = cachedItems,
      )

      val repo = TvAppRepository(context)
      val (_, _, firstBatch) =
        repo.loadPreviewsForApp(
          app = app,
          requestedSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
          maxCount = 10,
          forceRefresh = false,
          showTrailers = true,
          randomVideos = true,
        )
      val (_, _, secondBatch) =
        repo.loadPreviewsForApp(
          app = app,
          requestedSourceId = PreviewSourceOption.ID_CUB_FAVORITES,
          maxCount = 10,
          forceRefresh = false,
          showTrailers = true,
          randomVideos = true,
        )

      assertEquals(10, firstBatch.size)
      assertEquals(10, secondBatch.size)
      assertTrue(firstBatch.all { !it.videoUrl.isNullOrBlank() })
      assertTrue(secondBatch.all { !it.videoUrl.isNullOrBlank() })
      // At least one of the randomized runs differs from strictly sorted [1..10]
      val deterministicIds = (1..10).map { "cached_vid_$it" }
      assertTrue(
        firstBatch.map { it.id } != deterministicIds || secondBatch.map { it.id } != deterministicIds
      )
    }
}
