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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  private val trackedViewModels = mutableListOf<LauncherViewModel>()

  private fun createViewModel(app: Application): LauncherViewModel =
    LauncherViewModel(app).also { trackedViewModels += it }

  @Before
  fun setup() {
    Dispatchers.setMain(Dispatchers.Unconfined)
  }

  @After
  fun tearDown() {
    trackedViewModels.forEach { runCatching { it.clearForTest() } }
    trackedViewModels.clear()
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
    val vm = createViewModel(app)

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
      val vm = createViewModel(app)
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
  fun `theme palette helper returns distinct colors for all 3 active themes`() {
    val themeIds = listOf("standard", "cyberpunk", "emerald")
    val palettes = themeIds.map { com.example.ui.theme.viturColorsForTheme(it) }
    assertEquals(3, palettes.map { it.backgroundDeep }.distinct().size)
    assertEquals(3, palettes.map { it.glowAccent }.distinct().size)
  }

  @Test
  fun `home back resets to first favorite app and increments reset tick`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = createViewModel(app)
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

  @Test
  fun `multi camera m3u playlist parses multiple cameras and preserves stable ids across token updates`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = TvAppRepository(context)
    val playlist1 =
      """
      #EXTM3U
      #EXTINF:-1,Камера 211098
      https://myvideo.beltelecom.by/controller-hls/adac70e0-719a-496c-917b-551f2ae398ab/live.m3u8?token=TOKEN_A
      #EXTINF:-1,Камера 211113
      https://myvideo.beltelecom.by/controller-hls/08d1c19f-aaaa-bbbb-cccc-111122223333/live.m3u8?token=TOKEN_B
      #EXTINF:-1,Камера 211114
      https://myvideo.beltelecom.by/controller-hls/11111111-aaaa-bbbb-cccc-111122223333/live.m3u8?token=TOKEN_C
      """
        .trimIndent()
    val playlist2 =
      """
      #EXTM3U
      #EXTINF:-1,Камера 211098
      https://myvideo.beltelecom.by/controller-hls/adac70e0-719a-496c-917b-551f2ae398ab/live.m3u8?token=TOKEN_NEW_XYZ
      """
        .trimIndent()

    val parsed1 = repo.parseCameraPlaylist(playlist1, LauncherDefaults.DEFAULT_CAMERA_URL)
    val parsed2 = repo.parseCameraPlaylist(playlist2, LauncherDefaults.DEFAULT_CAMERA_URL)

    assertEquals(3, parsed1.size)
    assertEquals("Камера 211098", parsed1[0].title)
    assertEquals("Камера 211113", parsed1[1].title)
    assertEquals("Камера 211114", parsed1[2].title)
    assertEquals(parsed1[0].id, parsed2[0].id)
  }

  @Test
  fun `camera preferences persist disableCamera, cameraInsteadOfCarousel, and selectedCameraIds`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)

      prefs.updateDisableCamera(true)
      prefs.updateCameraInsteadOfCarousel(true)
      prefs.setSelectedCameraIds(listOf("cam_1", "cam_2"))

      val updated =
        withTimeout(5000) {
          prefs.settingsFlow.first {
            it.disableCamera && it.cameraInsteadOfCarousel && it.hasCustomCameraSelection && it.selectedCameraIds.size == 2
          }
        }
      assertTrue(updated.disableCamera)
      assertTrue(updated.cameraInsteadOfCarousel)
      assertEquals(listOf("cam_1", "cam_2"), updated.selectedCameraIds)

      prefs.toggleSelectedCamera("cam_1")
      val toggled =
        withTimeout(5000) {
          prefs.settingsFlow.first { it.selectedCameraIds == listOf("cam_2") }
        }
      assertEquals(listOf("cam_2"), toggled.selectedCameraIds)

      prefs.resetDefaults()
    }

  @Test
  fun `view model filters selected cameras, wraps next and previous, and hides camera when disabled`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)
      prefs.resetDefaults()

      val vm = createViewModel(app)
      withTimeout(5000) { vm.uiState.first { it.allApps.isNotEmpty() } }

      val cams =
        listOf(
          com.example.model.CameraEntry("c1", "Камера 1", "https://example.com/1/live.m3u8?token=1"),
          com.example.model.CameraEntry("c2", "Камера 2", "https://example.com/2/live.m3u8?token=2"),
          com.example.model.CameraEntry("c3", "Камера 3", "https://example.com/3/live.m3u8?token=3"),
        )
      vm.applyCameraPlaylistForTest(cams)

      val allSelectedState = withTimeout(5000) { vm.uiState.first { it.cameraPlaylist.size == 3 } }
      assertEquals(3, allSelectedState.selectedCameras.size)
      assertEquals("c1", allSelectedState.activeCameraEntry?.id)

      vm.selectNextCamera()
      val secondCam = withTimeout(5000) { vm.uiState.first { it.activeCameraEntry?.id == "c2" } }
      assertEquals(1, secondCam.activeCameraIndex)

      vm.selectPreviousCamera()
      vm.selectPreviousCamera()
      val wrappedBack = withTimeout(5000) { vm.uiState.first { it.activeCameraEntry?.id == "c3" } }
      assertEquals(2, wrappedBack.activeCameraIndex)

      prefs.setSelectedCameraIds(listOf("c2", "c3"))
      val filtered = withTimeout(5000) { vm.uiState.first { it.selectedCameras.size == 2 } }
      assertEquals(listOf("c2", "c3"), filtered.selectedCameras.map { it.id })

      vm.saveCameraSettings(disableCamera = true, cameraInsteadOfCarousel = false)
      val disabled = withTimeout(5000) { vm.uiState.first { it.settings.disableCamera } }
      assertFalse(disabled.allApps.any { it.isCamera })
      assertFalse(disabled.favoriteApps.any { it.isCamera })

      vm.saveCameraSettings(disableCamera = false, cameraInsteadOfCarousel = false)
      prefs.resetDefaults()
    }

  @Test
  fun `computeIsLightArtwork detects bright white icons versus dark icons`() {
    val whiteBitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
    whiteBitmap.eraseColor(android.graphics.Color.WHITE)
    assertTrue(com.example.ui.components.computeIsLightArtwork(whiteBitmap))

    val darkBitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
    darkBitmap.eraseColor(android.graphics.Color.rgb(18, 24, 38))
    assertFalse(com.example.ui.components.computeIsLightArtwork(darkBitmap))
  }

  @Test
  fun `force update apk url points to github latest debug release`() {
    assertEquals(
      "https://github.com/Gismetio/ViturTV/releases/download/latest/app-debug.apk",
      LauncherViewModel.FORCE_UPDATE_APK_URL,
    )
  }

  @Test
  fun `app update downloading progress formatting does not throw formatting exception`() {
    val phase = com.example.model.AppUpdatePhase.Downloading(progressPercent = 0, downloadedBytes = 0L, totalBytes = 23_000_000L)
    val mbDown = phase.downloadedBytes / (1024f * 1024f)
    val mbTotal = phase.totalBytes / (1024f * 1024f)
    val downStr = "%.1f".format(java.util.Locale.US, mbDown)
    val totalStr = "%.1f".format(java.util.Locale.US, mbTotal)
    val text = "Загрузка обновления: ${phase.progressPercent}% ($downStr / $totalStr МБ)"
    assertEquals("Загрузка обновления: 0% (0.0 / 21.9 МБ)", text)
  }

  @Test
  fun `apps library column navigation calculation preserves exact column between pages`() {
    val columns = 6
    val fullPageSize = 18
    val partialNextPageSize = 12

    // Page 0 bottom row column 3 -> Page 1 row 0 column 3
    assertEquals(
      3,
      com.example.ui.components.computeTargetSlotWhenMovingDownToNextPage(
        colIndex = 3,
        nextPageSize = partialNextPageSize,
      ),
    )

    // Page 0 bottom row column 5 -> Page 1 with only 2 items clamps to last available (slot 1)
    assertEquals(
      1,
      com.example.ui.components.computeTargetSlotWhenMovingDownToNextPage(
        colIndex = 5,
        nextPageSize = 2,
      ),
    )

    // Page 1 row 0 column 3 -> Page 0 bottom row column 3 (2 * 6 + 3 = 15)
    assertEquals(
      15,
      com.example.ui.components.computeTargetSlotWhenMovingUpToPreviousPage(
        colIndex = 3,
        columns = columns,
        prevPageSize = fullPageSize,
      ),
    )

    // Column 5 when previous page has 15 items (row 2 only has cols 0..2) -> row 1 col 5 (slot 11)
    assertEquals(
      11,
      com.example.ui.components.computeTargetSlotWhenMovingUpToPreviousPage(
        colIndex = 5,
        columns = columns,
        prevPageSize = 15,
      ),
    )
  }

  @Test
  fun `three tile sliding carousel advances 4th 5th 6th cards cleanly without peeking`() {
    var state = com.example.ui.components.CarouselWindowState(windowStart = 0, focusedIndex = 0)
    // Right within initial [0, 1, 2]
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, 1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(0, 1), state)
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, 1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(0, 2), state)
    // Stepping right past 3rd card brings in 4th, 5th, 6th sequentially
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, 1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(1, 3), state)
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, 1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(2, 4), state)
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, 1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(3, 5), state)
    // Stepping left stays inside [3, 4, 5] until crossing windowStart
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, -1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(3, 4), state)
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, -1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(3, 3), state)
    state = com.example.ui.components.stepCarouselWindow(state.windowStart, state.focusedIndex, -1, 8, 3)
    assertEquals(com.example.ui.components.CarouselWindowState(2, 2), state)
  }

  @Test
  fun `parseGithubBuildNumber extracts build number from plain text markdown and html`() {
    assertEquals(60, LauncherViewModel.parseGithubBuildNumber("сборка: 60"))
    assertEquals(61, LauncherViewModel.parseGithubBuildNumber("- Сборка: #61\n- Ветка: main"))
    assertEquals(62, LauncherViewModel.parseGithubBuildNumber("<div>Сборка: <b>62</b></div>"))
    assertEquals(63, LauncherViewModel.parseGithubBuildNumber("Актуальная сборка&colon;&nbsp;63"))
    assertNull(LauncherViewModel.parseGithubBuildNumber(""))
    assertNull(LauncherViewModel.parseGithubBuildNumber("Версия 1.0.59 без номера"))
    assertNull(LauncherViewModel.parseGithubBuildNumber("сборка: 0"))
  }

  @Test
  fun `startup snapshot cache round-trips apps hdmi weather settings and github build`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val cache = com.example.data.StartupSnapshotCache(app)
    cache.clear()
    try {
      val snapshot =
        com.example.data.StartupSnapshot(
          allApps =
            listOf(
              com.example.model.AppItem(
                id = "pkg:com.example.test",
                title = "Test App",
                packageName = "com.example.test",
                isInstalled = true,
                categoryLabel = "Кино",
              )
            ),
          favoriteIds = listOf("pkg:com.example.test"),
          hasCustomFavorites = true,
          hdmiInputs =
            listOf(
              com.example.model.HdmiInputItem(
                id = "hdmi_1",
                title = "HDMI 1",
                subtitle = "TV",
                tvInputId = "tv/hdmi1",
                actionKind = com.example.model.QuickActionKind.TV_INPUT,
                isConnected = true,
                iconType = com.example.model.InputIconType.HDMI,
              )
            ),
          hdmiOverrides =
            mapOf(
              "hdmi_1" to
                com.example.model.HdmiInputOverride(
                  customTitle = "Приставка",
                  iconType = com.example.model.InputIconType.CONSOLE,
                )
            ),
          appPreviewSources = mapOf("pkg:com.example.test" to "POPULAR"),
          themeId = "emerald",
          weatherCity = "Минск",
          maxPreviews = 18,
          lastSettledAppId = "pkg:com.example.test",
          weather =
            com.example.model.WeatherInfo(
              city = "Минск",
              temperatureCelsius = 14,
              conditionText = "Ясно",
              isLive = true,
            ),
          cachedGithubBuild = 64,
        )
      cache.write(snapshot)
      val restored = cache.read()
      assertNotNull(restored)
      assertEquals(1, restored!!.allApps.size)
      assertEquals("Test App", restored.allApps.first().title)
      assertEquals(listOf("pkg:com.example.test"), restored.favoriteIds)
      assertEquals("Приставка", restored.hdmiOverrides["hdmi_1"]?.customTitle)
      assertEquals("Минск", restored.weather?.city)
      assertEquals(14, restored.weather?.temperatureCelsius)
      assertEquals("emerald", restored.themeId)
      assertEquals(64, restored.cachedGithubBuild)
      assertEquals(64, restored.toInitialLauncherSettings().cachedGithubBuild)
    } finally {
      cache.clear()
    }
  }

  @Test
  fun `preferences repository persists cachedGithubBuild across reads`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)
      prefs.resetDefaults()
      try {
        prefs.updateCachedGithubBuild(77)
        val updated = withTimeout(5000) { prefs.settingsFlow.first { it.cachedGithubBuild == 77 } }
        assertEquals(77, updated.cachedGithubBuild)
      } finally {
        prefs.resetDefaults()
      }
    }

  @Test
  fun `readCachedPreviewsFast hydrates previews synchronously from disk cache`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = TvAppRepository(app)
    repo.clearPreviewCache()
    val diskCache = com.example.data.CarouselDiskCache(app)
    val testApp =
      com.example.model.AppItem(
        id = "pkg:com.test.kinopoisk",
        title = "Кинопоиск",
        packageName = "com.test.kinopoisk",
        isInstalled = true,
      )
    val item =
      com.example.model.PreviewItem(
        id = "preview_1",
        appId = testApp.id,
        title = "Фильм из кэша",
        subtitle = "Кинопоиск",
        accentStartHex = 0xFF102030,
        accentEndHex = 0xFF203040,
      )
    diskCache.write(
      cacheKey = "${testApp.id}:__default__:st_true",
      sources = listOf(com.example.model.PreviewSourceOption.ALL),
      effectiveSourceId = com.example.model.PreviewSourceOption.ID_ALL,
      items = listOf(item),
    )

    val fast =
      repo.readCachedPreviewsFast(
        app = testApp,
        requestedSourceId = null,
        maxCount = 15,
        showTrailers = true,
        randomVideos = false,
      )
    assertNotNull(fast)
    assertEquals(1, fast!!.third.size)
    assertEquals("Фильм из кэша", fast.third.first().title)
    repo.clearPreviewCache()
  }

  @Test
  fun `isHomeNavigationIntent detects CATEGORY_HOME and ACTION_MAIN`() {
    val homeIntent =
      android.content.Intent(android.content.Intent.ACTION_MAIN)
        .addCategory(android.content.Intent.CATEGORY_HOME)
    val launcherIntent =
      android.content.Intent(android.content.Intent.ACTION_MAIN)
        .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
    val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW)

    assertTrue(LauncherViewModel.isHomeNavigationIntent(homeIntent))
    assertTrue(LauncherViewModel.isHomeNavigationIntent(launcherIntent))
    assertFalse(LauncherViewModel.isHomeNavigationIntent(viewIntent))
    assertFalse(LauncherViewModel.isHomeNavigationIntent(null))
  }

  @Test
  fun `returnToHomeScreen closes open dialogs and switches back to HOME tab`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)
      prefs.resetDefaults()
      val vm = createViewModel(app)
      withTimeout(5000) { vm.uiState.first { it.allApps.isNotEmpty() } }

      vm.selectTab(com.example.model.LauncherTab.APPS)
      vm.openAbout()
      vm.openSettings()
      val opened =
        withTimeout(5000) {
          vm.uiState.first {
            it.activeTab == com.example.model.LauncherTab.APPS && it.isAboutOpen && it.isSettingsOpen
          }
        }
      val tickBefore = opened.homeResetTick

      vm.returnToHomeScreen()
      val returned =
        withTimeout(5000) {
          vm.uiState.first {
            it.activeTab == com.example.model.LauncherTab.HOME &&
              !it.isAboutOpen &&
              !it.isSettingsOpen &&
              it.homeResetTick > tickBefore
          }
        }
      assertEquals(com.example.model.LauncherTab.HOME, returned.activeTab)
      assertFalse(returned.isAboutOpen)
      assertFalse(returned.isSettingsOpen)
      prefs.resetDefaults()
    }

  @Test
  fun `live wallpaper preset selection switches mode to LIVE and persists cleanly`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)
      prefs.resetDefaults()
      val vm = createViewModel(app)
      withTimeout(5000) { vm.uiState.first { it.allApps.isNotEmpty() } }

      vm.setMacOsLiveWallpaperId(com.example.model.MacOsLiveWallpaper.COSMOS.id)
      val afterSelect =
        withTimeout(5000) {
          vm.uiState.first {
            it.settings.macOsWallpaperMode == com.example.model.MacOsWallpaperMode.LIVE.id &&
              it.settings.macOsLiveWallpaperId == com.example.model.MacOsLiveWallpaper.COSMOS.id
          }
        }
      assertEquals(com.example.model.MacOsWallpaperMode.LIVE.id, afterSelect.settings.macOsWallpaperMode)
      assertEquals(com.example.model.MacOsLiveWallpaper.COSMOS.id, afterSelect.settings.macOsLiveWallpaperId)
      prefs.resetDefaults()
    }

  @Test
  fun `startup snapshot cache round trips camera playlist and yandex smart home state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = com.example.data.StartupSnapshotCache(context)
    val camEntry =
      com.example.model.CameraEntry(
        id = "cam-1",
        title = "Двор",
        streamUrl = "https://example.com/cam1.m3u8",
      )
    val room = com.example.data.YandexRoom(id = "r1", name = "Гостиная")
    val device =
      com.example.data.YandexSmartDevice(
        id = "d1",
        name = "Лампа",
        type = "devices.types.light",
        roomId = "r1",
        isOn = true,
        supportsOnOff = true,
        supportsBrightness = true,
        brightnessPercent = 75,
      )
    val scenario = com.example.data.YandexScenario(id = "s1", name = "Вечер", isActive = true)

    cache.write(
      com.example.data.StartupSnapshot(
        allApps = emptyList(),
        favoriteIds = LauncherDefaults.DEFAULT_FAVORITE_IDS,
        hasCustomFavorites = true,
        hdmiInputs = emptyList(),
        hdmiOverrides = emptyMap(),
        appPreviewSources = emptyMap(),
        themeId = "standard",
        layoutThemeId = "standard",
        macOsWallpaperMode = "static",
        macOsStaticWallpaperId = "midnight",
        macOsLiveWallpaperId = "aurora",
        macOsRandomWallpaperCategory = "auto",
        macOsRandomWallpaperPools = emptyMap(),
        weatherCity = LauncherDefaults.DEFAULT_WEATHER_CITY,
        cachedWeatherUpdatedMs = 987654L,
        autoplayVideoPreviews = true,
        showTrailers = true,
        randomCarouselVideos = true,
        maxPreviews = 15,
        showWeatherTab = true,
        disableCamera = false,
        cameraInsteadOfCarousel = true,
        yandexInsteadOfCarousel = true,
        cachedCameraSourceUrl = "https://example.com/list.m3u",
        cachedCameraPlaylist = listOf(camEntry),
        cachedCameraActiveIndex = 0,
        cachedCameraLastProbeMs = 123456L,
        cachedYandexHasToken = true,
        cachedYandexRooms = listOf(room),
        cachedYandexDevices = listOf(device),
        cachedYandexScenarios = listOf(scenario),
        cachedYandexUpdatedLabel = "12:34",
      )
    )

    val loaded = cache.read()
    assertNotNull(loaded)
    assertEquals(987654L, loaded!!.cachedWeatherUpdatedMs)
    assertEquals("https://example.com/list.m3u", loaded.cachedCameraSourceUrl)
    assertEquals(1, loaded.cachedCameraPlaylist.size)
    assertEquals("Двор", loaded.cachedCameraPlaylist[0].title)
    assertEquals(123456L, loaded.cachedCameraLastProbeMs)
    assertTrue(loaded.cachedYandexHasToken)
    assertEquals(1, loaded.cachedYandexRooms.size)
    assertEquals("Гостиная", loaded.cachedYandexRooms[0].name)
    assertEquals(1, loaded.cachedYandexDevices.size)
    assertTrue(loaded.cachedYandexDevices[0].isOn)
    assertEquals(75, loaded.cachedYandexDevices[0].brightnessPercent)
    assertEquals(1, loaded.cachedYandexScenarios.size)
    assertEquals("12:34", loaded.cachedYandexUpdatedLabel)
  }

  @Test
  fun `cold start skips duplicate camera probe when cached playlist is fresh`() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val cache = com.example.data.StartupSnapshotCache(app)
    val freshTs = System.currentTimeMillis()
    cache.write(
      com.example.data.StartupSnapshot(
        allApps = emptyList(),
        favoriteIds = LauncherDefaults.DEFAULT_FAVORITE_IDS,
        hasCustomFavorites = true,
        hdmiInputs = emptyList(),
        hdmiOverrides = emptyMap(),
        appPreviewSources = emptyMap(),
        themeId = "standard",
        layoutThemeId = "standard",
        macOsWallpaperMode = "static",
        macOsStaticWallpaperId = "midnight",
        macOsLiveWallpaperId = "aurora",
        macOsRandomWallpaperCategory = "auto",
        macOsRandomWallpaperPools = emptyMap(),
        weatherCity = LauncherDefaults.DEFAULT_WEATHER_CITY,
        autoplayVideoPreviews = true,
        showTrailers = true,
        randomCarouselVideos = true,
        maxPreviews = 15,
        showWeatherTab = true,
        disableCamera = false,
        cameraInsteadOfCarousel = true,
        yandexInsteadOfCarousel = false,
        cachedCameraSourceUrl = LauncherDefaults.DEFAULT_CAMERA_URL,
        cachedCameraPlaylist =
          listOf(
            com.example.model.CameraEntry(
              id = "cam-fresh",
              title = "Подъезд",
              streamUrl = "https://example.com/live.m3u8",
            )
          ),
        cachedCameraActiveIndex = 0,
        cachedCameraLastProbeMs = freshTs,
      )
    )

    val vm = createViewModel(app)
    val initial =
      kotlinx.coroutines.withTimeout(3_000L) {
        vm.uiState.first { it.cameraPlaylist.isNotEmpty() }
      }
    assertEquals(1, initial.cameraPlaylist.size)
    assertEquals("Подъезд", initial.activeCameraEntry?.title)
    assertEquals(0, vm.cameraProbeDispatchCount.get())

    vm.probeCameraStream(force = false)
    vm.probeCameraStream(force = false)
    assertEquals(0, vm.cameraProbeDispatchCount.get())
  }

  @Test
  fun `volume hold guard rejects stale backward CEC readbacks and accepts forward or settled values`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val vm = createViewModel(app)

      // Raising volume (+1) from optimistic 47% -> reject stale 40% during active hold window
      assertFalse(
        vm.shouldAcceptVolumeReadback(
          reportedPercent = 40,
          currentPercent = 47,
          holdDirection = 1,
          holdUntilMs = 2_000L,
          nowMs = 1_500L,
        )
      )
      // Accept forward or equal update while raising
      assertTrue(
        vm.shouldAcceptVolumeReadback(
          reportedPercent = 53,
          currentPercent = 47,
          holdDirection = 1,
          holdUntilMs = 2_000L,
          nowMs = 1_500L,
        )
      )

      // Lowering volume (-1) from optimistic 33% -> reject stale 40% during active hold window
      assertFalse(
        vm.shouldAcceptVolumeReadback(
          reportedPercent = 40,
          currentPercent = 33,
          holdDirection = -1,
          holdUntilMs = 2_000L,
          nowMs = 1_500L,
        )
      )
      // Accept lower update while lowering
      assertTrue(
        vm.shouldAcceptVolumeReadback(
          reportedPercent = 27,
          currentPercent = 33,
          holdDirection = -1,
          holdUntilMs = 2_000L,
          nowMs = 1_500L,
        )
      )

      // After hold window expires, accept actual hardware settled state even if different
      assertTrue(
        vm.shouldAcceptVolumeReadback(
          reportedPercent = 40,
          currentPercent = 47,
          holdDirection = 1,
          holdUntilMs = 2_000L,
          nowMs = 2_050L,
        )
      )
    }

  @Test
  fun `readMemoryPreviewsFast hits in-memory cache without disk fallback once populated`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val repo = TvAppRepository(app)
    repo.clearPreviewCache()
    val testApp =
      AppItem(
        id = "pkg:com.test.memfast",
        title = "MemFast",
        packageName = "com.test.memfast",
        isInstalled = true,
      )
    // Empty before hydration
    assertNull(repo.readMemoryPreviewsFast(testApp, null, 10, showTrailers = true))

    val diskCache = com.example.data.CarouselDiskCache(app)
    diskCache.write(
      cacheKey = "${testApp.id}:__default__:st_true",
      sources = listOf(PreviewSourceOption.ALL),
      effectiveSourceId = PreviewSourceOption.ID_ALL,
      items =
        listOf(
          com.example.model.PreviewItem(
            id = "mem_1",
            appId = testApp.id,
            title = "Из памяти",
            subtitle = "MemFast",
            accentStartHex = 0xFF102030,
            accentEndHex = 0xFF203040,
          )
        ),
    )

    // Hydrate from disk into RAM cache
    val fromDisk = repo.readCachedPreviewsFast(testApp, null, 10, showTrailers = true)
    assertNotNull(fromDisk)

    // Now delete disk cache to prove readMemoryPreviewsFast reads strictly from RAM
    diskCache.clearAll()
    val fromMemoryOnly = repo.readMemoryPreviewsFast(testApp, null, 10, showTrailers = true)
    assertNotNull(fromMemoryOnly)
    assertEquals("Из памяти", fromMemoryOnly!!.third.first().title)
    repo.clearPreviewCache()
  }

  @Test
  fun `daylight fallback provides numeric sunrise sunset and duration when missing`() {
    val blankDay =
      com.example.model.WeatherDayPoint(
        dayName = "Сегодня",
        date = "23 дек",
        tempMax = 2,
        tempMin = -3,
        condition = "Облачно",
        pop = 15,
        sunrise = "",
        sunset = "",
      )
    val (sunrise, sunset) = com.example.ui.components.resolveDaylightInfo(blankDay, 0)
    assertTrue(Regex("""\d{2}:\d{2}""").matches(sunrise))
    assertTrue(Regex("""\d{2}:\d{2}""").matches(sunset))
    val duration = com.example.ui.components.formatDaylightDuration(sunrise, sunset)
    assertNotNull(duration)
    assertTrue(duration!!.contains("ч"))

    // Preserves explicit API values when already present
    val apiDay = blankDay.copy(sunrise = "08:40", sunset = "17:15")
    val (apiRise, apiSet) = com.example.ui.components.resolveDaylightInfo(apiDay, 0)
    assertEquals("08:40", apiRise)
    assertEquals("17:15", apiSet)
    assertEquals("8 ч 35 м", com.example.ui.components.formatDaylightDuration(apiRise, apiSet))
  }

  @Test
  fun `hdmi arc volume repeat interval prevents cec command stacking`() {
    val arcRepeatMs = LauncherViewModel.computeVolumeStepIntervalMs(isHdmiArc = true, isRepeat = true)
    val arcTimeoutMs = LauncherViewModel.computeVolumeAckTimeoutMs(isHdmiArc = true)
    val tvRepeatMs = LauncherViewModel.computeVolumeStepIntervalMs(isHdmiArc = false, isRepeat = true)
    assertTrue(arcRepeatMs >= 320L)
    assertTrue(arcTimeoutMs >= 420L)
    assertTrue(tvRepeatMs < arcRepeatMs)
  }

  @Test
  fun `carousel fast scroll throttles repeat rate and settles cleanly`() {
    assertTrue(com.example.ui.components.CAROUSEL_REPEAT_STEP_MIN_INTERVAL_MS >= 80L)
    assertTrue(
      com.example.ui.components.CAROUSEL_FAST_SCROLL_IDLE_MS >=
        com.example.ui.components.CAROUSEL_REPEAT_STEP_MIN_INTERVAL_MS * 2
    )
    val stepped =
      com.example.ui.components.stepCarouselWindow(
        currentWindowStart = 0,
        currentFocusedIndex = 2,
        delta = 1,
        totalCount = 12,
        visibleCount = 3,
      )
    assertEquals(1, stepped.windowStart)
    assertEquals(3, stepped.focusedIndex)
  }

  @Test
  fun `dock focus debounce delays heavy settle on single taps and commits immediately on carousel entry`() =
    runBlocking {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val prefs = LauncherPreferencesRepository(app)
      prefs.resetDefaults()
      val pkg = "top.rootu.lampa"
      val spm = org.robolectric.Shadows.shadowOf(app.packageManager)
      val appInfo =
        android.content.pm.ApplicationInfo().apply {
          packageName = pkg
          name = "LAMPA"
          nonLocalizedLabel = "LAMPA"
          icon = android.R.drawable.sym_def_app_icon
        }
      val resolveInfo =
        android.content.pm.ResolveInfo().apply {
          nonLocalizedLabel = "LAMPA"
          activityInfo =
            android.content.pm.ActivityInfo().apply {
              packageName = pkg
              name = "$pkg.MainActivity"
              nonLocalizedLabel = "LAMPA"
              icon = android.R.drawable.sym_def_app_icon
              applicationInfo = appInfo
            }
        }
      spm.addResolveInfoForIntent(
        android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(
          android.content.Intent.CATEGORY_LAUNCHER
        ),
        resolveInfo,
      )
      try {
        val vm = createViewModel(app)
        val initial =
          withTimeout(5000) {
            vm.uiState.first { s ->
              s.allApps.any { it.id == LauncherDefaults.CAMERA_APP_ID } &&
                s.allApps.any { it.id == pkg }
            }
          }
        val camApp = initial.allApps.first { it.id == LauncherDefaults.CAMERA_APP_ID }
        val lampaApp = initial.allApps.first { it.id == pkg }

        vm.onAppFocused(camApp)
        vm.settleFocusedAppOnCarouselEnter()
        withTimeout(5000) { vm.uiState.first { it.settledApp?.id == camApp.id } }

        assertTrue(LauncherViewModel.DOCK_FOCUS_SETTLE_DELAY_MS >= 450L)
        vm.onAppFocused(lampaApp)
        val duringBrowse = withTimeout(3000) { vm.uiState.first { it.focusedApp?.id == lampaApp.id } }
        assertEquals(camApp.id, duringBrowse.settledApp?.id)

        vm.settleFocusedAppOnCarouselEnter()
        val entered = withTimeout(3000) { vm.uiState.first { it.settledApp?.id == lampaApp.id } }
        assertEquals(lampaApp.id, entered.settledApp?.id)
      } finally {
        prefs.resetDefaults()
      }
    }

  @Test
  fun `preview bitmap cache capacity expands on standard TV and stays compact on low RAM`() {
    assertEquals(48, com.example.ui.components.ViturImageLoader.resolvePreviewBitmapCacheCapacity(false))
    assertEquals(24, com.example.ui.components.ViturImageLoader.resolvePreviewBitmapCacheCapacity(true))
  }

  @Test
  fun `stream track selector caps quality and disables audio in thumbnail mode and raises limits in fullscreen`() {
    val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    val selector = androidx.media3.exoplayer.trackselection.DefaultTrackSelector(ctx)

    val thumbnailParams =
      com.example.ui.components.buildStreamTrackSelectionParameters(
        current = selector.parameters,
        isFullscreen = false,
      )
    assertEquals(720, thumbnailParams.maxVideoWidth)
    assertEquals(480, thumbnailParams.maxVideoHeight)
    assertEquals(800_000, thumbnailParams.maxVideoBitrate)
    assertTrue(thumbnailParams.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_AUDIO))

    val fullscreenParams =
      com.example.ui.components.buildStreamTrackSelectionParameters(
        current = thumbnailParams,
        isFullscreen = true,
      )
    assertEquals(1920, fullscreenParams.maxVideoWidth)
    assertEquals(1080, fullscreenParams.maxVideoHeight)
    assertEquals(4_000_000, fullscreenParams.maxVideoBitrate)
    assertFalse(fullscreenParams.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_AUDIO))
  }

  @Test
  fun `shared http client enforces tight timeouts and retry on connection failure`() {
    val client = com.example.data.SharedHttpClient.base
    assertEquals(3_000, client.connectTimeoutMillis)
    assertEquals(4_000, client.readTimeoutMillis)
    assertEquals(4_000, client.writeTimeoutMillis)
    assertTrue(client.retryOnConnectionFailure)
  }

  @Test
  fun `network readiness monitor exposes validated state transitions`() {
    val prev = com.example.data.NetworkReadinessMonitor.isNetworkValidated.value
    try {
      com.example.data.NetworkReadinessMonitor.setValidatedForTest(false)
      assertFalse(com.example.data.NetworkReadinessMonitor.isNetworkValidated.value)
      com.example.data.NetworkReadinessMonitor.setValidatedForTest(true)
      assertTrue(com.example.data.NetworkReadinessMonitor.isNetworkValidated.value)
    } finally {
      com.example.data.NetworkReadinessMonitor.setValidatedForTest(prev)
    }
  }

  @Test
  fun `carousel preload targets include cards past index 3 up to cache capacity`() {
    val previews =
      (0 until 20).map { idx ->
        com.example.model.PreviewItem(
          id = "p_$idx",
          appId = "app_a",
          title = "Card $idx",
          subtitle = "Sub $idx",
          accentStartHex = 0xFF1E3A8A,
          accentEndHex = 0xFF0F172A,
          imageUrl = "https://example.com/$idx.jpg",
        )
      }
    val visibleTargets =
      com.example.ui.components.selectCarouselPreloadTargets(
        previews = previews,
        heroCoversCarousel = false,
        maxCount = 128,
      )
    assertEquals(17, visibleTargets.size)
    assertEquals("p_3", visibleTargets.first().id)
    assertEquals("p_19", visibleTargets.last().id)

    val hiddenHeroTargets =
      com.example.ui.components.selectCarouselPreloadTargets(
        previews = previews,
        heroCoversCarousel = true,
        maxCount = 128,
      )
    assertEquals(listOf("p_0", "p_1", "p_2"), hiddenHeroTargets.map { it.id })
  }

  @Test
  fun `dock browsing placeholder triggers immediately when browsing app differs from settled app`() {
    val appA = com.example.model.AppItem(id = "a", title = "App A")
    val camera = com.example.model.AppItem(id = "cam", title = "Camera", isCamera = true)
    val previewsA =
      listOf(
        com.example.model.PreviewItem(
          id = "pa_1",
          appId = "a",
          title = "Movie",
          subtitle = "Sub",
          accentStartHex = 0xFF1E3A8A,
          accentEndHex = 0xFF0F172A,
        )
      )

    // Stepping from settled App A onto Camera shows placeholder immediately
    assertTrue(
      com.example.ui.components.shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = false,
        isDockZoneActive = true,
        browsingApp = camera,
        settledApp = appA,
        isCarouselLoading = false,
        forceCameraHero = false,
        forceYandexHero = false,
        activePreviews = previewsA,
      )
    )
    // Stepping from settled Camera onto App A also shows placeholder immediately
    assertTrue(
      com.example.ui.components.shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = false,
        isDockZoneActive = true,
        browsingApp = appA,
        settledApp = camera,
        isCarouselLoading = false,
        forceCameraHero = false,
        forceYandexHero = false,
        activePreviews = emptyList(),
      )
    )
    // Once settled on App A with matching previews, placeholder hides
    assertFalse(
      com.example.ui.components.shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = false,
        isDockZoneActive = true,
        browsingApp = appA,
        settledApp = appA,
        isCarouselLoading = false,
        forceCameraHero = false,
        forceYandexHero = false,
        activePreviews = previewsA,
      )
    )
    // Special pinned hero suppresses dock browsing placeholder
    assertFalse(
      com.example.ui.components.shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = true,
        isDockZoneActive = true,
        browsingApp = camera,
        settledApp = appA,
        isCarouselLoading = false,
        forceCameraHero = true,
        forceYandexHero = false,
        activePreviews = previewsA,
      )
    )
  }

  @Test
  fun `remote button defaults include Patch wall and 6 numbered presets and preserve custom buttons`() {
    val presetLabels = com.example.model.RemoteButtonDefaults.DEFAULT_PRESETS.map { it.label }
    assertEquals(
      listOf("Patch wall", "Кнопка 1", "Кнопка 2", "Кнопка 3", "Кнопка 4", "Кнопка 5", "Кнопка 6"),
      presetLabels,
    )

    val merged =
      com.example.model.RemoteButtonDefaults.mergeWithPresets(
        listOf(
          com.example.model.RemoteButtonBinding(
            id = "preset_okko",
            label = "Old Okko Name",
            keyCode = 190,
            scanCode = 142,
            actionType = com.example.model.RemoteButtonActionType.OPEN_CAMERA,
          ),
          com.example.model.RemoteButtonBinding(
            id = "custom_1",
            label = "Кинопоиск",
            keyCode = 191,
            scanCode = 143,
            actionType = com.example.model.RemoteButtonActionType.BOOST_TV,
            isPreset = false,
          ),
        )
      )
    assertEquals(8, merged.size)
    assertEquals("Кнопка 2", merged.first { it.id == "preset_okko" }.label)
    assertEquals(190, merged.first { it.id == "preset_okko" }.keyCode)
    assertEquals("Кинопоиск", merged.last().label)
  }

  @Test
  fun `remote button matching prioritizes scanCode and ignores protected navigation keys`() {
    val bindings =
      listOf(
        com.example.model.RemoteButtonBinding(
          id = "preset_ivi",
          label = "Иви",
          keyCode = 190,
          scanCode = 101,
          actionType = com.example.model.RemoteButtonActionType.OPEN_CAMERA,
          isPreset = true,
        ),
        com.example.model.RemoteButtonBinding(
          id = "preset_wink",
          label = "Wink",
          keyCode = 190,
          scanCode = 102,
          actionType = com.example.model.RemoteButtonActionType.BOOST_TV,
          isPreset = true,
        ),
        com.example.model.RemoteButtonBinding(
          id = "preset_kion",
          label = "Kion",
          keyCode = 195,
          scanCode = 0,
          actionType = com.example.model.RemoteButtonActionType.OPEN_WEATHER,
          isPreset = true,
        ),
      )

    assertEquals(
      "preset_ivi",
      com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 190, 101)?.id,
    )
    assertEquals(
      "preset_wink",
      com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 190, 102)?.id,
    )
    assertEquals(
      "preset_kion",
      com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 195, 444)?.id,
    )
    assertNull(
      com.example.model.RemoteButtonDefaults.findMatchingBinding(
        bindings,
        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
        0,
      )
    )
    assertNull(
      com.example.model.RemoteButtonDefaults.findMatchingBinding(
        bindings,
        android.view.KeyEvent.KEYCODE_HOME,
        0,
      )
    )
  }

  @Test
  fun `remote button bindings persist cleanly through LauncherPreferencesRepository`() =
    runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val repo = com.example.data.LauncherPreferencesRepository(context)
      val saved =
        com.example.model.RemoteButtonDefaults.mergeWithPresets(
          listOf(
            com.example.model.RemoteButtonBinding(
              id = "preset_ivi",
              label = "Иви",
              keyCode = 192,
              scanCode = 211,
              actionType = com.example.model.RemoteButtonActionType.OPEN_APP,
              targetId = "top.rootu.lampa",
              targetLabel = "LAMPA",
              isPreset = true,
            ),
            com.example.model.RemoteButtonBinding(
              id = "custom_test",
              label = "Кнопка ТВ",
              keyCode = 193,
              scanCode = 212,
              actionType = com.example.model.RemoteButtonActionType.TOGGLE_MUTE,
              isPreset = false,
            ),
          )
        )
      repo.saveRemoteButtonBindings(saved)
      val loaded = repo.settingsFlow.first().remoteButtonBindings
      assertEquals(8, loaded.size)
      val ivi = loaded.first { it.id == "preset_ivi" }
      assertEquals("Кнопка 1", ivi.label)
      assertEquals(192, ivi.keyCode)
      assertEquals(211, ivi.scanCode)
      assertEquals(com.example.model.RemoteButtonActionType.OPEN_APP, ivi.actionType)
      assertEquals("top.rootu.lampa", ivi.targetId)
      assertEquals("LAMPA", ivi.targetLabel)
      val custom = loaded.first { it.id == "custom_test" }
      assertEquals("Кнопка ТВ", custom.label)
      assertEquals(com.example.model.RemoteButtonActionType.TOGGLE_MUTE, custom.actionType)
    }

  @Test
  fun `direct accessibility settings intents target RemoteKeyAccessibilityService first`() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val intents = com.example.service.RemoteKeyAccessibilityService.buildDirectAccessibilityIntents(context)
    assertEquals(4, intents.size)
    assertEquals("android.settings.ACCESSIBILITY_DETAILS_SETTINGS", intents[0].action)
    val expectedComponent =
      android.content.ComponentName(
        context,
        com.example.service.RemoteKeyAccessibilityService::class.java,
      )
    assertEquals(
      expectedComponent,
      @Suppress("DEPRECATION") intents[0].getParcelableExtra<android.content.ComponentName>(android.content.Intent.EXTRA_COMPONENT_NAME),
    )
    assertEquals(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS, intents[1].action)
    assertEquals(
      expectedComponent.flattenToString(),
      intents[1].getStringExtra(":settings:fragment_args_key"),
    )
  }

  @Test
  fun `night brightness defaults clamp dim conversion and cycle cleanly`() {
    assertEquals(20, com.example.model.NightBrightnessDefaults.clampBrightnessPercent(0))
    assertEquals(100, com.example.model.NightBrightnessDefaults.clampBrightnessPercent(140))
    assertEquals(0, com.example.model.NightBrightnessDefaults.dimPercentForBrightness(100))
    assertEquals(80, com.example.model.NightBrightnessDefaults.dimPercentForBrightness(20))
    assertEquals(30, com.example.model.NightBrightnessDefaults.dimPercentForBrightness(70))

    assertEquals(80, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(100))
    assertEquals(60, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(80))
    assertEquals(40, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(60))
    assertEquals(20, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(40))
    assertEquals(100, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(20))
    assertEquals(60, com.example.model.NightBrightnessDefaults.cycleBrightnessPercent(70))
  }

  @Test
  fun `night dim percent persists and clamps through LauncherPreferencesRepository`() =
    runBlocking {
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val repo = com.example.data.LauncherPreferencesRepository(context)

      repo.updateNightDimPercent(45)
      assertEquals(45, repo.settingsFlow.first().nightDimPercent)

      repo.updateNightDimPercent(99)
      assertEquals(80, repo.settingsFlow.first().nightDimPercent)

      repo.updateNightDimPercent(-10)
      assertEquals(0, repo.settingsFlow.first().nightDimPercent)
    }

  @Test
  fun `remote button supports toggling Yandex Smart Home devices`() =
    runBlocking {
      val binding =
        com.example.model.RemoteButtonBinding(
          id = "custom_light",
          label = "Свет",
          keyCode = 196,
          scanCode = 301,
          actionType = com.example.model.RemoteButtonActionType.TOGGLE_YANDEX_DEVICE,
          targetId = "lamp_1",
          targetLabel = "Люстра",
          isPreset = false,
        )
      assertEquals(
        "Умный дом: Люстра",
        com.example.model.RemoteButtonDefaults.formatActionSummary(binding),
      )
      val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val repo = com.example.data.LauncherPreferencesRepository(context)
      repo.saveRemoteButtonBindings(
        com.example.model.RemoteButtonDefaults.mergeWithPresets(listOf(binding))
      )
      val loaded =
        repo.settingsFlow.first().remoteButtonBindings.first { it.id == "custom_light" }
      assertEquals(
        com.example.model.RemoteButtonActionType.TOGGLE_YANDEX_DEVICE,
        loaded.actionType,
      )
      assertEquals("lamp_1", loaded.targetId)
      assertEquals("Люстра", loaded.targetLabel)
    }

  @Test
  fun `remote buttons support scanCode-only OEM keys with KEYCODE_UNKNOWN`() {
    assertTrue(com.example.model.RemoteButtonDefaults.isProtectedKey(0, 0))
    assertFalse(com.example.model.RemoteButtonDefaults.isProtectedKey(0, 240))

    val patchwall =
      com.example.model.RemoteButtonBinding(
        id = "custom_patchwall",
        label = "PatchWall",
        keyCode = 0,
        scanCode = 240,
        actionType = com.example.model.RemoteButtonActionType.ADJUST_BRIGHTNESS,
        isPreset = false,
      )
    val bindings = com.example.model.RemoteButtonDefaults.mergeWithPresets(listOf(patchwall))

    assertTrue(com.example.model.RemoteButtonDefaults.hasLearnedKey(patchwall))
    assertEquals("Скан 240", com.example.model.RemoteButtonDefaults.formatBadgeLabel(patchwall))
    assertEquals("Скан-код 240", com.example.model.RemoteButtonDefaults.formatKeyLabel(0, 240))
    assertEquals(
      "custom_patchwall",
      com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 0, 240)?.id,
    )
    assertNull(com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 0, 241))
    assertNull(com.example.model.RemoteButtonDefaults.findMatchingBinding(bindings, 0, 0))
  }

  @Test
  fun `ivi cover resolver extracts content ids and matches blogger or fairy tale titles`() {
    val iviPreviewByContentId =
      com.example.model.PreviewItem(
        id = "ivi_1",
        appId = "ru.ivi.client",
        title = "Снежная королева. Аудиосказка",
        subtitle = "IVI",
        accentStartHex = 0xFF0F294AL,
        accentEndHex = 0xFF1E3A8AL,
        targetPackage = "ru.ivi.client",
        intentUri = "intent:#Intent;package=ru.ivi.client;S.compilation_id=518421;end",
        providerContentId = "518421",
      )
    val extractedIds = com.example.ui.components.ViturImageLoader.extractIviIds(iviPreviewByContentId)
    assertTrue(extractedIds.contains("518421"))
    assertEquals(
      "https://www.ivi.ru/watch/518421",
      com.example.ui.components.ViturImageLoader.extractIviWatchUrl(iviPreviewByContentId),
    )

    val queriesFairyTale =
      com.example.ui.components.ViturImageLoader.buildTitleSearchQueries("Снежная королева. Аудиосказка")
    assertTrue(queriesFairyTale.allowCoreSearch)
    assertEquals("Снежная королева", queriesFairyTale.coreQuery)
    assertTrue(
      com.example.ui.components.ViturImageLoader.isTitleMatch(
        "Снежная королева (1957)",
        queriesFairyTale.coreQuery,
      )
    )

    val queriesBlogger =
      com.example.ui.components.ViturImageLoader.buildTitleSearchQueries("Рим. Рындевич")
    assertFalse(queriesBlogger.allowCoreSearch)
    assertTrue(
      com.example.ui.components.ViturImageLoader.isTitleMatch(
        "Как жил Древний Рим | Рындевич",
        queriesBlogger.fullQuery,
      )
    )
    assertFalse(
      com.example.ui.components.ViturImageLoader.isTitleMatch(
        "Москва 24. Новости",
        queriesBlogger.fullQuery,
      )
    )
  }

  @Test
  fun `empty fallback previews are not fast-cached in memory and carousel enter triggers load`() =
    runBlocking {
      val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
      val repo = TvAppRepository(ctx)
      repo.clearPreviewCache()
      val appItem =
        AppItem(
          id = "ru.ivi.client.test",
          title = "IVI",
          packageName = "ru.ivi.client.test",
          isInstalled = true,
          categoryLabel = "Кино",
          presetKey = "ivi",
        )
      val firstLoad = repo.loadPreviewsForApp(appItem, requestedSourceId = null, maxCount = 15)
      assertTrue(firstLoad.third.isNotEmpty())
      assertTrue(firstLoad.third.all { it.isEmptyFallback })
      // Empty fallback must never block memory fast-path or future live provider queries
      assertNull(repo.readMemoryPreviewsFast(appItem, requestedSourceId = null, maxCount = 15))
    }

  @Test
  fun `ui perf throttle pauses ambient animations only during active navigation window`() {
    com.example.ui.components.UiPerfThrottle.resetForTest()
    assertFalse(com.example.ui.components.UiPerfThrottle.isActivelyNavigating(nowUptimeMs = 1_000L))
    com.example.ui.components.UiPerfThrottle.markInteraction(nowUptimeMs = 1_000L)
    assertTrue(com.example.ui.components.UiPerfThrottle.isActivelyNavigating(cooldownMs = 450L, nowUptimeMs = 1_200L))
    assertFalse(com.example.ui.components.UiPerfThrottle.isActivelyNavigating(cooldownMs = 450L, nowUptimeMs = 1_450L))
    assertFalse(com.example.ui.components.UiPerfThrottle.isActivelyNavigating(cooldownMs = 450L, nowUptimeMs = 2_000L))
  }

  @Test
  fun `screensaver tracker suppresses during menus or video and resets idle timer cleanly on exit`() {
    val tracker = com.example.ui.components.ScreensaverActivityTracker
    tracker.resetForTest(initialUptimeMs = 10_000L)

    // Still suppressed while any menu, dialog, or video playback is active even past timeout
    assertTrue(
      tracker.isSuppressed(
        isLauncherResumed = true,
        screensaverEnabled = true,
        isScreensaverActive = false,
        anyDialogOpen = false,
        isSettingsMenuOpen = true,
        isCarouselSourceMenuOpen = false,
        restoreSettingsMenuAfterDialog = false,
        isCameraFullscreen = false,
        isPreviewFullscreen = false,
        isVideoPlaying = false,
      )
    )
    assertFalse(
      tracker.shouldLaunchAfterIdle(
        nowUptimeMs = 130_000L,
        timeoutMinutes = 1,
        isSuppressed = true,
      )
    )

    // Registering video playback blocks launch and marks activity automatically when playback ends
    val playbackToken = Any()
    tracker.registerVideoPlayback(playbackToken)
    assertTrue(tracker.isVideoPlaybackActive.value)
    assertTrue(
      tracker.isSuppressed(
        isLauncherResumed = true,
        screensaverEnabled = true,
        isScreensaverActive = false,
        anyDialogOpen = false,
        isSettingsMenuOpen = false,
        isCarouselSourceMenuOpen = false,
        restoreSettingsMenuAfterDialog = false,
        isCameraFullscreen = false,
        isPreviewFullscreen = false,
        isVideoPlaying = tracker.isVideoPlaybackActive.value,
      )
    )
    tracker.unregisterVideoPlayback(playbackToken, nowUptimeMs = 130_000L)
    assertFalse(tracker.isVideoPlaybackActive.value)
    assertEquals(130_000L, tracker.lastUserActivityUptimeMs)

    // Immediately after exiting video or menu via Back, screensaver MUST NOT launch right away
    assertFalse(
      tracker.shouldLaunchAfterIdle(
        nowUptimeMs = 130_050L,
        timeoutMinutes = 1,
        isSuppressed = false,
      )
    )
    // Launches only after a fresh idle window has elapsed
    assertTrue(
      tracker.shouldLaunchAfterIdle(
        nowUptimeMs = 190_000L,
        timeoutMinutes = 1,
        isSuppressed = false,
      )
    )
  }

  @Test
  fun `remote accessibility xml and adb helpers expose valid Android 14 metadata`() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val unlockCmd = com.example.service.RemoteKeyAccessibilityService.buildAdbUnlockCommand(context.packageName)
    assertTrue(unlockCmd.contains("ACCESS_RESTRICTED_SETTINGS allow"))
    assertTrue(unlockCmd.contains(context.packageName))

    val enableCmd = com.example.service.RemoteKeyAccessibilityService.buildAdbEnableServiceCommand(context)
    assertTrue(enableCmd.contains("enabled_accessibility_services"))
    assertTrue(enableCmd.contains("RemoteKeyAccessibilityService"))

    val parser = context.resources.getXml(R.xml.remote_key_accessibility_service)
    var eventType = parser.eventType
    var hasWindowStateEvent = false
    var hasFlagDefault = false
    var hasFilterKeys = false
    while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
      if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "accessibility-service") {
        for (i in 0 until parser.attributeCount) {
          val attrName = parser.getAttributeName(i)
          val attrVal = parser.getAttributeValue(i).orEmpty()
          val decodedInt = runCatching { Integer.decode(attrVal) }.getOrNull()
          if (attrName == "accessibilityEventTypes") {
            hasWindowStateEvent =
              (decodedInt != null &&
                (decodedInt and android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) != 0) ||
                attrVal.contains("typeWindowStateChanged")
          }
          if (attrName == "accessibilityFlags") {
            hasFlagDefault =
              (decodedInt != null &&
                (decodedInt and android.accessibilityservice.AccessibilityServiceInfo.DEFAULT) != 0) ||
                attrVal.contains("flagDefault")
            hasFilterKeys =
              (decodedInt != null &&
                (decodedInt and android.accessibilityservice.AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS) != 0) ||
                attrVal.contains("flagRequestFilterKeyEvents")
          }
        }
      }
      eventType = parser.next()
    }
    assertTrue(hasWindowStateEvent)
    assertTrue(hasFlagDefault)
    assertTrue(hasFilterKeys)
  }
}
