package com.example.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.NavSoundEvent
import com.example.audio.NavSoundManager
import com.example.data.AppIconDiskCache
import com.example.data.CameraCheckStatus
import com.example.data.CameraStatusItem
import com.example.data.DiagnosticsState
import com.example.data.LauncherDefaults
import com.example.data.LauncherPreferencesRepository
import com.example.data.LauncherSettings
import com.example.data.NetworkDiagnosticsService
import com.example.data.NetworkReadinessMonitor
import com.example.data.StartupSnapshot
import com.example.data.StartupSnapshotCache
import com.example.data.SystemMonitorService
import com.example.data.SystemMonitorState
import com.example.data.TvAppRepository
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.data.YandexSmartHomeService
import com.example.data.YandexSmartHomeState
import com.example.model.AppItem
import com.example.model.AppUpdatePhase
import com.example.model.CameraEntry
import com.example.model.HdmiInputItem
import com.example.model.InputIconType
import com.example.model.LauncherTab
import com.example.model.PreviewItem
import com.example.model.PreviewSourceOption
import com.example.model.QuickActionKind
import com.example.model.NightBrightnessDefaults
import com.example.model.RemoteButtonActionType
import com.example.model.RemoteButtonBinding
import com.example.model.RemoteButtonDefaults
import com.example.service.RemoteKeyAccessibilityService
import com.example.model.StreamKind
import com.example.model.StreamResolution
import com.example.model.WeatherInfo
import com.example.ui.components.ScreensaverImageCache
import com.example.ui.components.ViturImageLoader
import com.example.ui.components.WeatherEffectType
import com.example.ui.components.hydrateFavoriteSquareIconsFromDisk
import com.example.ui.components.hydrateFavoriteTileArtworksFromDisk
import com.example.ui.components.preloadAppArtworks
import com.example.ui.components.preloadCarouselImages
import com.example.ui.components.preloadFavoriteSquareIcons
import com.example.ui.components.rebuildSquareIconAtlasIfNeeded
import com.example.ui.components.rebuildTileArtworkAtlasIfNeeded
import com.example.ui.components.refreshStaleAppIconsInBackground
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

@Immutable
data class LauncherUiState(
  val activeTab: LauncherTab = LauncherTab.HOME,
  val allApps: List<AppItem> = emptyList(),
  val favoriteApps: List<AppItem> = emptyList(),
  val focusedApp: AppItem? = null,
  val settledApp: AppItem? = null,
  val activePreviewSources: List<PreviewSourceOption> = emptyList(),
  val activePreviewSourceId: String = PreviewSourceOption.ID_ALL,
  val activePreviews: List<PreviewItem> = emptyList(),
  val isCarouselLoading: Boolean = false,
  val focusedPreviewId: String? = null,
  val hdmiInputs: List<HdmiInputItem> = emptyList(),
  val weather: WeatherInfo = WeatherInfo(),
  val isWifiConnected: Boolean = true,
  val wifiNetworkName: String? = null,
  val hasTvListingsPermission: Boolean = false,
  val isDefaultHome: Boolean = false,
  val requestTvPermissionTick: Int = 0,
  val settings: LauncherSettings = LauncherSettings(),
  val cameraResolution: StreamResolution =
    StreamResolution(
      url = LauncherDefaults.DEFAULT_CAMERA_URL,
      kind = StreamKind.PROBING,
    ),
  val cameraPlaylist: List<CameraEntry> = emptyList(),
  val selectedCameras: List<CameraEntry> = emptyList(),
  val activeCameraIndex: Int = 0,
  val activeCameraEntry: CameraEntry? = null,
  val isCameraPlaylistLoading: Boolean = false,
  val cameraPlaylistError: String? = null,
  val isCameraFullscreen: Boolean = false,
  val fullscreenPreview: PreviewItem? = null,
  val configuringTileApp: AppItem? = null,
  val configuringAppSources: List<PreviewSourceOption> = emptyList(),
  val configuringHdmiInput: HdmiInputItem? = null,
  val contextMenuApp: AppItem? = null,
  val isSettingsOpen: Boolean = false,
  val isWeatherSettingsOpen: Boolean = false,
  val isCarouselSettingsOpen: Boolean = false,
  val isRemoteButtonsSettingsOpen: Boolean = false,
  val isCameraSettingsOpen: Boolean = false,
  val isCameraSelectionOpen: Boolean = false,
  val isCameraReorderOpen: Boolean = false,
  val isAboutOpen: Boolean = false,
  val isAppearanceOpen: Boolean = false,
  val isThemesOpen: Boolean = false,
  val isWallpaperOpen: Boolean = false,
  val isAddTileDialogOpen: Boolean = false,
  val appUpdatePhase: AppUpdatePhase = AppUpdatePhase.Idle,
  val resumeFocusTick: Int = 0,
  val homeResetTick: Int = 0,
  val statusBanner: String? = null,
  val systemVolumePercent: Int = 70,
  val weatherDemoActive: Boolean = false,
  val weatherDemoEffectIndex: Int = 0,
  val githubBuildNumber: Int? = null,
  val isCheckingGithubBuild: Boolean = false,
  val diagnostics: DiagnosticsState = DiagnosticsState(),
  val systemMonitor: SystemMonitorState = SystemMonitorState(),
  val yandexSmartHome: YandexSmartHomeState = YandexSmartHomeState(),
  val isRefreshingRandomWallpapers: Boolean = false,
  val randomWallpaperRefreshTick: Int = 0,
  val isCameraStreamReady: Boolean = false,
  val isBrightnessSliderOpen: Boolean = false,
  val nightBrightnessPercent: Int = NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = LauncherPreferencesRepository(application)
  private val appRepo = TvAppRepository(application)
  private val startupCache = StartupSnapshotCache(application)
  private val navSoundManager = NavSoundManager(application)
  private val diagnosticsService by lazy(LazyThreadSafetyMode.PUBLICATION) {
    NetworkDiagnosticsService(application)
  }
  private val systemMonitorService by lazy(LazyThreadSafetyMode.PUBLICATION) {
    SystemMonitorService(application, diagnosticsService)
  }
  private val yandexSmartHomeService by lazy(LazyThreadSafetyMode.PUBLICATION) {
    YandexSmartHomeService(application)
  }
  private val initialSnapshot: StartupSnapshot? =
    com.example.data.BootSnapshotPreloader.consumeOrRead(application)
  @Volatile private var loadedSnapshot: StartupSnapshot? = initialSnapshot

  private val initialSettings: LauncherSettings =
    initialSnapshot?.toInitialLauncherSettings() ?: LauncherSettings()
  private val initialVisibleApps: List<AppItem> =
    initialSnapshot?.let { snap ->
      if (snap.disableCamera) snap.allApps.filterNot { it.isCamera } else snap.allApps
    }.orEmpty()
  private val initialAppMap: Map<String, AppItem> = initialVisibleApps.associateBy { it.id }
  private val initialFavoriteApps: List<AppItem> =
    initialSettings.favoriteIds.mapNotNull { initialAppMap[it] }
  private val initialResolvedSettledId: String? =
    initialSnapshot?.let { snap ->
      snap.lastSettledAppId?.takeIf { initialAppMap.containsKey(it) }
        ?: initialFavoriteApps.firstOrNull()?.id
        ?: initialVisibleApps.firstOrNull()?.id
    }
  private val initialResolvedSettledApp: AppItem? =
    initialResolvedSettledId?.let { initialAppMap[it] }
      ?: initialFavoriteApps.firstOrNull()
      ?: initialVisibleApps.firstOrNull()
  private val initialResolvedHdmi: List<HdmiInputItem> =
    initialSnapshot?.hdmiInputs.orEmpty()
      .let { list ->
        if (initialSettings.disableCamera) list.filterNot { it.actionKind == QuickActionKind.OPEN_CAMERA }
        else list
      }
      .map { item ->
        val ov = initialSettings.hdmiOverrides[item.id]
        if (ov != null) item.copy(title = ov.customTitle.ifBlank { item.title }, iconType = ov.iconType)
        else item
      }

  private val activeTab = MutableStateFlow(LauncherTab.HOME)
  private val allApps = MutableStateFlow(initialSnapshot?.allApps ?: emptyList())
  private val focusedAppId = MutableStateFlow(initialResolvedSettledId)
  private val settledAppId = MutableStateFlow(initialResolvedSettledId)
  private val activePreviewSources = MutableStateFlow<List<PreviewSourceOption>>(emptyList())
  private val activePreviewSourceId = MutableStateFlow(PreviewSourceOption.ID_ALL)
  private val activePreviews = MutableStateFlow<List<PreviewItem>>(emptyList())
  private val isCarouselLoading = MutableStateFlow(false)
  private val focusedPreviewId = MutableStateFlow<String?>(null)
  private val rawHdmiInputs = MutableStateFlow(initialSnapshot?.hdmiInputs ?: emptyList())
  private val weather = MutableStateFlow(initialSnapshot?.weather ?: WeatherInfo())
  private val isWifiConnected = MutableStateFlow(true)
  private val wifiNetworkName = MutableStateFlow<String?>(null)
  private val hasTvListingsPermission = MutableStateFlow(false)
  private val isDefaultHome = MutableStateFlow(false)
  private val requestTvPermissionTick = MutableStateFlow(0)
  private val initialCachedCameraPlaylist: List<CameraEntry> =
    if (initialSnapshot != null &&
      initialSnapshot.cachedCameraPlaylist.isNotEmpty() &&
      initialSnapshot.cachedCameraSourceUrl == initialSettings.cameraUrl
    ) {
      initialSnapshot.cachedCameraPlaylist
    } else {
      emptyList()
    }
  private val initialSelectedCameras: List<CameraEntry> =
    resolveSelectedCameras(initialCachedCameraPlaylist, initialSettings)
  private val initialActiveCameraIndex: Int =
    if (initialSelectedCameras.isEmpty()) 0
    else (initialSnapshot?.cachedCameraActiveIndex ?: 0).coerceIn(0, initialSelectedCameras.lastIndex)
  private val initialCameraResolution: StreamResolution =
    initialSelectedCameras.getOrNull(initialActiveCameraIndex)?.let { entry ->
      StreamResolution(
        url = entry.streamUrl,
        kind = streamKindForUrl(entry.streamUrl),
      )
    } ?: StreamResolution(url = initialSettings.cameraUrl, kind = StreamKind.PROBING)

  private val cameraResolution = MutableStateFlow(initialCameraResolution)
  private val cameraPlaylist = MutableStateFlow(initialCachedCameraPlaylist)
  private val activeCameraIndex = MutableStateFlow(initialActiveCameraIndex)
  private val isCameraStreamReady = MutableStateFlow(false)
  private val isCameraPlaylistLoading = MutableStateFlow(false)
  private val cameraPlaylistError = MutableStateFlow<String?>(null)
  private val isCameraFullscreen = MutableStateFlow(false)
  private val fullscreenPreview = MutableStateFlow<PreviewItem?>(null)
  private val configuringTileApp = MutableStateFlow<AppItem?>(null)
  private val configuringAppSources = MutableStateFlow<List<PreviewSourceOption>>(emptyList())
  private val configuringHdmiInput = MutableStateFlow<HdmiInputItem?>(null)
  private val contextMenuApp = MutableStateFlow<AppItem?>(null)
  private val isSettingsOpen = MutableStateFlow(false)
  private val isWeatherSettingsOpen = MutableStateFlow(false)
  private val isCarouselSettingsOpen = MutableStateFlow(false)
  private val isRemoteButtonsSettingsOpen = MutableStateFlow(false)
  private val isBrightnessSliderOpen = MutableStateFlow(false)
  private val nightBrightnessOverride = MutableStateFlow<Int?>(null)
  private var nightDimSaveJob: Job? = null
  private val isCameraSettingsOpen = MutableStateFlow(false)
  private val isCameraSelectionOpen = MutableStateFlow(false)
  private val isCameraReorderOpen = MutableStateFlow(false)
  private val isAboutOpen = MutableStateFlow(false)
  private val isAppearanceOpen = MutableStateFlow(false)
  private val isThemesOpen = MutableStateFlow(false)
  private val isWallpaperOpen = MutableStateFlow(false)
  private val isAddTileDialogOpen = MutableStateFlow(false)
  private val appUpdatePhase = MutableStateFlow<AppUpdatePhase>(AppUpdatePhase.Idle)
  private val cachedGithubBuild = MutableStateFlow(initialSnapshot?.cachedGithubBuild)
  private val isCheckingGithubBuild = MutableStateFlow(false)
  private val resumeFocusTick = MutableStateFlow(0)
  private val homeResetTick = MutableStateFlow(0)
  private val statusBanner = MutableStateFlow<String?>(null)
  private val weatherDemoActive = MutableStateFlow(false)
  private val weatherDemoEffectIndex = MutableStateFlow(0)
  private val diagnosticsState = MutableStateFlow(DiagnosticsState())
  private val systemMonitorState =
    MutableStateFlow(
      SystemMonitorState(
        snapshot =
          initialSnapshot?.let { snap ->
            com.example.data.SystemMonitorSnapshot(
              totalRamMb = snap.lastTotalRamMb,
              availRamMb = snap.lastAvailRamMb,
              usedRamMb = (snap.lastTotalRamMb - snap.lastAvailRamMb).coerceAtLeast(0L),
              usedPercent = snap.lastRamUsedPercent,
              storageTotalBytes = snap.lastStorageTotalBytes,
              storageFreeBytes = snap.lastStorageFreeBytes,
              storageUsedBytes = (snap.lastStorageTotalBytes - snap.lastStorageFreeBytes).coerceAtLeast(0L),
              storageUsedPercent = snap.lastStorageUsedPercent,
            )
          } ?: com.example.data.SystemMonitorSnapshot()
      )
    )
  private val yandexSmartHomeState =
    MutableStateFlow(
      initialSnapshot?.let { snap ->
        YandexSmartHomeState(
          hasToken = snap.cachedYandexHasToken,
          rooms = snap.cachedYandexRooms,
          devices = snap.cachedYandexDevices,
          scenarios = snap.cachedYandexScenarios,
          lastUpdatedLabel = snap.cachedYandexUpdatedLabel,
        )
      } ?: YandexSmartHomeState()
    )
  private val isRefreshingRandomWallpapers = MutableStateFlow(false)
  private val randomWallpaperRefreshTick = MutableStateFlow(0)

  private var probeJob: Job? = null
  private var focusLoadJob: Job? = null
  private var activeFocusLoadAppId: String? = null
  private var carouselPreloadJob: Job? = null
  private var bannerJob: Job? = null
  private var sourceDiscoverJob: Job? = null
  private var weatherDemoJob: Job? = null
  private var updateJob: Job? = null
  private var githubCheckJob: Job? = null
  private var snapshotPersistJob: Job? = null
  private var diagnosticsJob: Job? = null
  private var systemMonitorJob: Job? = null
  private var yandexSmartHomeJob: Job? = null
  private var pendingUpdateFilePath: String? = null
  private val _pendingInstallerPath = MutableStateFlow<String?>(null)
  val pendingInstallerPath: StateFlow<String?> = _pendingInstallerPath
  private val isLaunchingInstaller = AtomicBoolean(false)
  private var lastInstallLaunchMs: Long = 0L
  private var dismissedUpdatePromptBuild: Int? = null
  private var lastGithubCheckMs: Long = 0L
  private var lastCameraSourceUrl: String =
    if (initialCachedCameraPlaylist.isNotEmpty()) initialSettings.cameraUrl else ""
  private var lastCameraProbeTimeMs: Long =
    if (initialCachedCameraPlaylist.isNotEmpty()) (initialSnapshot?.cachedCameraLastProbeMs ?: 0L) else 0L
  private var lastCameraProbeAttemptUrl: String = ""
  @VisibleForTesting internal val cameraProbeDispatchCount = AtomicInteger(0)
  private var lastWeatherFetchMs: Long = initialSnapshot?.cachedWeatherUpdatedMs ?: 0L
  private var lastFallbackCameraResolution: StreamResolution? = null
  private val phasedBootStarted = AtomicBoolean(false)
  // Keep the initial app scan from overlapping later staged startup work.
  private var startupAppsRefreshJob: Job? = null
  private val yandexPollingStarted = AtomicBoolean(false)
  private val pendingYandexRefreshOnNetwork = AtomicBoolean(false)
  private val pendingWeatherRefreshOnNetwork = AtomicBoolean(false)
  private val pendingCameraProbeOnNetwork = AtomicBoolean(false)
  val isNetworkValidated: StateFlow<Boolean> = NetworkReadinessMonitor.isNetworkValidated
  @Volatile private var wasNetworkValidated: Boolean = true
  private var phasedBootJob: Job? = null

  private val tvInputManager: TvInputManager? by lazy(LazyThreadSafetyMode.PUBLICATION) {
    runCatching {
      application.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
    }.getOrNull()
  }

  private val audioManager: AudioManager? by lazy(LazyThreadSafetyMode.PUBLICATION) {
    runCatching {
      application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()
  }

  private val systemVolume = MutableStateFlow(70)
  private var volumeReceiver: BroadcastReceiver? = null
  private var volumeAdjustJob: Job? = null
  private var volumeSyncJob: Job? = null
  private val volumeSessionToken = AtomicInteger(0)
  private val isVolumeDispatchInFlight = AtomicBoolean(false)
  private val awaitingVolumeAck = AtomicBoolean(false)
  private val pendingTapDirection = AtomicInteger(0)
  private val lastVolumeDispatchMs = AtomicLong(0L)
  private val lastVolumeAckMs = AtomicLong(0L)
  private val activeVolumeHoldDirection = AtomicInteger(0)
  private val volumeHoldUntilMs = AtomicLong(0L)
  private val optimisticVolumeIndex = AtomicInteger(-1)
  private val volumeRepeatStepCounter = AtomicInteger(0)
  @Volatile private var cachedMaxMusicVolume: Int = 15
  @Volatile private var cachedHdmiAudioOutput: Boolean = false
  @Volatile private var lastAudioRouteCheckMs: Long = 0L

  private val connectivityManager: ConnectivityManager? by lazy(LazyThreadSafetyMode.PUBLICATION) {
    runCatching {
      application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()
  }

  private val wifiNetworkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        updateWifiStatus()
      }

      override fun onLost(network: Network) {
        updateWifiStatus()
      }

      override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
        updateWifiStatus()
      }
    }

  private val tvInputCallback =
    object : TvInputManager.TvInputCallback() {
      override fun onInputStateChanged(inputId: String, state: Int) {
        rawHdmiInputs.value = appRepo.loadHdmiInputs()
      }

      override fun onInputAdded(inputId: String) {
        rawHdmiInputs.value = appRepo.loadHdmiInputs()
      }

      override fun onInputRemoved(inputId: String) {
        rawHdmiInputs.value = appRepo.loadHdmiInputs()
      }

      override fun onTvInputInfoUpdated(inputInfo: TvInputInfo) {
        rawHdmiInputs.value = appRepo.loadHdmiInputs()
      }
    }

  private var lastSyncedNightDimPercent: Int? = null

  private val settingsFlow =
    prefsRepo.settingsFlow
      .onEach { settings ->
        RemoteKeyAccessibilityService.cachedBindings = settings.remoteButtonBindings
        val dim = settings.nightDimPercent.coerceIn(0, 80)
        if (lastSyncedNightDimPercent != dim) {
          lastSyncedNightDimPercent = dim
          val persistedBrightness = NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT - dim
          RemoteKeyAccessibilityService.applyBrightnessFromSettingsSync(persistedBrightness)
        }
      }
      .stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        initialSettings,
      )

  // High-frequency dock focus stays local to the dock. Only the settled app is
  // published through the shared UI state, avoiding a full-screen state emission
  // for every D-pad focus step.
  private val coreDataFlow =
    combine(activeTab, allApps, settledAppId, activePreviews) {
      tab,
      apps,
      settledId,
      previews ->
      CoreSnapshot(tab, apps, settledId, previews)
    }

  private val previewSourceFlow =
    combine(
      activePreviewSources,
      activePreviewSourceId,
      configuringAppSources,
      focusedPreviewId,
      isCarouselLoading,
    ) { sources, selectedId, cfgSources, previewFocusId, carouselLoading ->
      PreviewSourceSnapshot(sources, selectedId, cfgSources, previewFocusId, carouselLoading)
    }

  val cameraResolutionFlow: StateFlow<StreamResolution> = cameraResolution.asStateFlow()
  val systemVolumeFlow: StateFlow<Int> = systemVolume.asStateFlow()
  val diagnosticsFlow: StateFlow<DiagnosticsState> = diagnosticsState.asStateFlow()
  val systemMonitorFlow: StateFlow<SystemMonitorState> = systemMonitorState.asStateFlow()
  val yandexSmartHomeFlow: StateFlow<YandexSmartHomeState> = yandexSmartHomeState.asStateFlow()

  private val overlayDataFlow =
    combine(
      rawHdmiInputs,
      weather,
      isWifiConnected,
      isCameraFullscreen,
    ) { hdmi, w, wifiOk, camFull ->
      OverlaySnapshot(hdmi, w, wifiOk, camFull)
    }

  private val tvAccessFlow =
    combine(hasTvListingsPermission, isDefaultHome, requestTvPermissionTick) {
      hasPerm,
      defaultHome,
      tick ->
      TvAccessSnapshot(hasPerm, defaultHome, tick)
    }

  private val modalDataFlow =
    combine(
      fullscreenPreview,
      configuringTileApp,
      contextMenuApp,
      isSettingsOpen,
      isAddTileDialogOpen,
    ) { fullPreview, configTile, ctxApp, settingsOpen, addDialogOpen ->
      ModalSnapshot(fullPreview, configTile, ctxApp, settingsOpen, addDialogOpen)
    }

  private val extraModalFlow =
    combine(
      isAboutOpen,
      isAppearanceOpen,
      isWeatherSettingsOpen,
      configuringHdmiInput,
      isCameraSettingsOpen,
    ) { aboutOpen, appearanceOpen, weatherSettingsOpen, hdmiInput, camSettingsOpen ->
      ExtraModalSnapshot(aboutOpen, appearanceOpen, weatherSettingsOpen, hdmiInput, camSettingsOpen)
    }

  private val cameraPlaylistFlow =
    combine(
      cameraPlaylist,
      activeCameraIndex,
      isCameraPlaylistLoading,
      cameraPlaylistError,
      isCameraSelectionOpen,
    ) { playlist, activeIdx, loading, err, selOpen ->
      CameraPlaylistSnapshot(playlist, activeIdx, loading, err, selOpen)
    }

  private val weatherDemoFlow =
    combine(weatherDemoActive, weatherDemoEffectIndex, homeResetTick, appUpdatePhase) {
      active,
      idx,
      resetTick,
      updPhase ->
      WeatherDemoSnapshot(active, idx, resetTick, updPhase)
    }

  // Memoized derived collections so D-pad focus changes, carousel ticks, and overlay updates
  // keep the exact same List instances (===) for Compose Strong Skipping Mode and avoid GC churn.
  private var lastAppsRef: List<AppItem>? = null
  private var lastDisableCameraForApps: Boolean? = null
  private var lastFavIdsRef: List<String>? = null
  private var memoVisibleApps: List<AppItem> = initialVisibleApps
  private var memoAppMap: Map<String, AppItem> = initialAppMap
  private var memoFavorites: List<AppItem> = initialFavoriteApps

  private var lastHdmiRef: List<HdmiInputItem>? = null
  private var lastDisableCameraForHdmi: Boolean? = null
  private var lastHdmiOverridesRef: Map<String, com.example.model.HdmiInputOverride>? = null
  private var memoResolvedHdmi: List<HdmiInputItem> = initialResolvedHdmi

  private var lastCamPlaylistRef: List<CameraEntry>? = null
  private var lastCamSettingsKey: Pair<String, List<String>>? = null
  private var memoSelectedCameras: List<CameraEntry> = emptyList()

  val uiState: StateFlow<LauncherUiState> =
    combine(coreDataFlow, previewSourceFlow, settingsFlow, overlayDataFlow, modalDataFlow) {
        core,
        srcSnap,
        settings,
        overlay,
        modal ->
        val appsChanged =
          core.apps !== lastAppsRef || settings.disableCamera != lastDisableCameraForApps
        if (appsChanged) {
          lastAppsRef = core.apps
          lastDisableCameraForApps = settings.disableCamera
          memoVisibleApps =
            if (settings.disableCamera) core.apps.filterNot { it.isCamera } else core.apps
          memoAppMap = memoVisibleApps.associateBy { it.id }
        }
        if (appsChanged || settings.favoriteIds != lastFavIdsRef) {
          lastFavIdsRef = settings.favoriteIds
          memoFavorites = settings.favoriteIds.mapNotNull { memoAppMap[it] }
        }
        val visibleApps = memoVisibleApps
        val appMap = memoAppMap
        val favorites = memoFavorites

        val resolvedSettledApp =
          core.settledId?.let { appMap[it] } ?: favorites.firstOrNull() ?: visibleApps.firstOrNull()

        if (
          overlay.hdmi !== lastHdmiRef ||
            settings.disableCamera != lastDisableCameraForHdmi ||
            settings.hdmiOverrides != lastHdmiOverridesRef
        ) {
          lastHdmiRef = overlay.hdmi
          lastDisableCameraForHdmi = settings.disableCamera
          lastHdmiOverridesRef = settings.hdmiOverrides
          val visibleHdmi =
            if (settings.disableCamera) {
              overlay.hdmi.filterNot { it.actionKind == QuickActionKind.OPEN_CAMERA }
            } else {
              overlay.hdmi
            }
          memoResolvedHdmi =
            if (settings.hdmiOverrides.isEmpty()) {
              visibleHdmi
            } else {
              visibleHdmi.map { item ->
                val ov = settings.hdmiOverrides[item.id]
                if (ov != null) {
                  item.copy(
                    title = ov.customTitle.ifBlank { item.title },
                    iconType = ov.iconType,
                  )
                } else {
                  item
                }
              }
            }
        }
        val resolvedHdmi = memoResolvedHdmi

        LauncherUiState(
          activeTab = core.tab,
          allApps = visibleApps,
          favoriteApps = favorites,
          // Immediate dock focus is handled by HomeContent's local state;
          // this compatibility field follows the settled preview app.
          focusedApp = resolvedSettledApp,
          settledApp = resolvedSettledApp,
          activePreviewSources = srcSnap.sources,
          activePreviewSourceId = srcSnap.selectedId,
          activePreviews = core.previews,
          isCarouselLoading = srcSnap.isCarouselLoading,
          focusedPreviewId = srcSnap.previewFocusId,
          hdmiInputs = resolvedHdmi,
          weather = overlay.weather,
          isWifiConnected = overlay.isWifiConnected,
          settings = settings,
          cameraResolution = initialCameraResolution,
          isCameraFullscreen = overlay.isCameraFullscreen && !settings.disableCamera,
          fullscreenPreview = modal.fullscreenPreview,
          configuringTileApp = modal.configuringTile,
          configuringAppSources = srcSnap.configuringSources,
          contextMenuApp = modal.contextMenuApp,
          isSettingsOpen = modal.isSettingsOpen,
          isAddTileDialogOpen = modal.isAddDialogOpen,
        )
      }
      .combine(wifiNetworkName) { state, wifiName -> state.copy(wifiNetworkName = wifiName) }
      .combine(extraModalFlow) { state, extra ->
        state.copy(
          isAboutOpen = extra.isAboutOpen,
          isAppearanceOpen = extra.isAppearanceOpen,
          isWeatherSettingsOpen = extra.isWeatherSettingsOpen,
          configuringHdmiInput = extra.configuringHdmiInput,
          isCameraSettingsOpen = extra.isCameraSettingsOpen,
        )
      }
      .combine(cameraPlaylistFlow) { state, camSnap ->
        val camKey = state.settings.cameraUrl to state.settings.selectedCameraIds
        if (camSnap.playlist !== lastCamPlaylistRef || camKey != lastCamSettingsKey) {
          lastCamPlaylistRef = camSnap.playlist
          lastCamSettingsKey = camKey
          memoSelectedCameras = resolveSelectedCameras(camSnap.playlist, state.settings)
        }
        val selected = memoSelectedCameras
        val clampedIndex =
          if (selected.isEmpty()) 0 else camSnap.activeIndex.coerceIn(0, selected.lastIndex)
        val activeEntry = selected.getOrNull(clampedIndex)
        state.copy(
          cameraPlaylist = camSnap.playlist,
          selectedCameras = selected,
          activeCameraIndex = clampedIndex,
          activeCameraEntry = activeEntry,
          isCameraPlaylistLoading = camSnap.isLoading,
          cameraPlaylistError = camSnap.error,
          isCameraSelectionOpen = camSnap.isSelectionOpen,
        )
      }
      // Camera resolution is consumed through cameraResolutionFlow by the camera UI.
      // Keep it out of the aggregate UI state to avoid invalidating the full dashboard on probe updates.
      .combine(isCameraReorderOpen) { state, reorderOpen ->
        state.copy(isCameraReorderOpen = reorderOpen)
      }
      .combine(resumeFocusTick) { state, focusTick -> state.copy(resumeFocusTick = focusTick) }
      .combine(tvAccessFlow) { state, access ->
        state.copy(
          hasTvListingsPermission = access.hasTvPerm,
          isDefaultHome = access.isDefaultHome,
          requestTvPermissionTick = access.requestTick,
        )
      }
      .combine(statusBanner) { state, banner -> state.copy(statusBanner = banner) }
      .combine(weatherDemoFlow) { state, demo ->
        state.copy(
          weatherDemoActive = demo.active,
          weatherDemoEffectIndex = demo.index,
          homeResetTick = demo.homeResetTick,
          appUpdatePhase = demo.appUpdatePhase,
        )
      }
      .combine(cachedGithubBuild.combine(isCheckingGithubBuild) { b, checking -> b to checking }) {
        state,
        (ghBuild, checking) ->
        state.copy(
          githubBuildNumber = ghBuild ?: state.settings.cachedGithubBuild,
          isCheckingGithubBuild = checking,
        )
      }
      .combine(isThemesOpen) { state, themesOpen -> state.copy(isThemesOpen = themesOpen) }
      .combine(isWallpaperOpen) { state, wallpaperOpen -> state.copy(isWallpaperOpen = wallpaperOpen) }
      .combine(isCarouselSettingsOpen) { state, carouselOpen -> state.copy(isCarouselSettingsOpen = carouselOpen) }
      .combine(isRemoteButtonsSettingsOpen) { state, remoteOpen ->
        state.copy(isRemoteButtonsSettingsOpen = remoteOpen)
      }
      .combine(isRefreshingRandomWallpapers.combine(randomWallpaperRefreshTick) { r, t -> r to t }) { state, (refreshing, tick) ->
        state.copy(isRefreshingRandomWallpapers = refreshing, randomWallpaperRefreshTick = tick)
      }
      .combine(isCameraStreamReady) { state, ready -> state.copy(isCameraStreamReady = ready) }
      .combine(
        isBrightnessSliderOpen.combine(nightBrightnessOverride) { open, overrideVal ->
          open to overrideVal
        }
      ) { state, (sliderOpen, brightnessOverride) ->
        val persistedBrightness =
          NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT - state.settings.nightDimPercent.coerceIn(0, 80)
        state.copy(
          isBrightnessSliderOpen = sliderOpen,
          nightBrightnessPercent =
            NightBrightnessDefaults.clampBrightnessPercent(brightnessOverride ?: persistedBrightness),
        )
      }
      .distinctUntilChanged()
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LauncherUiState(
          allApps = initialVisibleApps,
          favoriteApps = initialFavoriteApps,
          focusedApp = initialResolvedSettledApp,
          settledApp = initialResolvedSettledApp,
          hdmiInputs = initialResolvedHdmi,
          weather = initialSnapshot?.weather ?: WeatherInfo(),
          settings = initialSettings,
          cameraResolution = initialCameraResolution,
          cameraPlaylist = initialCachedCameraPlaylist,
          selectedCameras = initialSelectedCameras,
          activeCameraIndex = initialActiveCameraIndex,
          activeCameraEntry = initialSelectedCameras.getOrNull(initialActiveCameraIndex),
          githubBuildNumber = initialSnapshot?.cachedGithubBuild,
          isCameraStreamReady = false,
        ),
      )

  init {
    // Hydrate cached carousel previews & Frame-0 favorite icon fallback only when the atlas didn't already load them
    hydrateCarouselFromDiskCache()
    if (initialFavoriteApps.isNotEmpty() && com.example.ViturApplication.bootFavAtlasCount == 0) {
      val usesSquareDock =
        initialSettings.layoutThemeId == "cinema" || initialSettings.layoutThemeId == "prism"
      viewModelScope.launch(Dispatchers.IO) {
        val appCtx = getApplication<Application>()
        val favPkgs = initialFavoriteApps.mapNotNull { it.packageName }
        if (usesSquareDock) {
          hydrateFavoriteSquareIconsFromDisk(appCtx, favPkgs)
        } else {
          hydrateFavoriteTileArtworksFromDisk(appCtx, favPkgs)
        }
      }
    }
    NetworkReadinessMonitor.register(getApplication())
    wasNetworkValidated = NetworkReadinessMonitor.isNetworkValidated.value
    observeNetworkReadiness()
    observeWeatherCity()
    observeCameraPreferences()
    observeYandexPreferences()
    observeSnapshotUpdates()
    if (initialSnapshot == null) {
      // Non-blocking restore: wait for background BootSnapshotPreloader on IO without stalling Main Thread
      viewModelScope.launch(Dispatchers.IO) {
        val asyncSnap = com.example.data.BootSnapshotPreloader.awaitSnapshot(getApplication())
        if (asyncSnap != null) {
          loadedSnapshot = asyncSnap
          applyAsyncStartupSnapshot(asyncSnap)
        } else if (allApps.value.isEmpty()) {
          // Truly fresh install (no cached snapshot): load apps asynchronously so the dock isn't empty
          refreshAppsAndInputs(deferHeavyScan = false)
        }
      }
    }
    // Safety fallback if Activity frame callback never fires (e.g., headless tests)
    viewModelScope.launch {
      delay(1_200L)
      onFirstFrameRendered()
    }
  }

  /**
   * Idle-aware cascading warm-up triggered after reportFullyDrawn().
   * Every stage yields via UiPerfThrottle.awaitIdle() whenever the user presses a remote key:
   *  - +400 ms: PackageManager apps refresh & active theme icon cache on Dispatchers.IO
   *  - +900 ms: First Yandex Smart Home API request + weather freshness check
   *  - +1400 ms: ExoPlayer camera surface activation & playlist probe
   *  - +2000 ms: Bottom video carousel previews & system monitor snapshot
   */
  fun onFirstFrameRendered() {
    if (!phasedBootStarted.compareAndSet(false, true)) return
    phasedBootJob?.cancel()
    phasedBootJob =
      viewModelScope.launch {
        val appCtx = getApplication<Application>()
        val lowRam = AppIconDiskCache.isLowRamDevice(appCtx)

        // Stage 1: Register lightweight listeners first; defer package and icon work until
        // the first interaction burst has passed on constrained Android TV hardware.
        delay(400L)
        val s1 = settingsFlow.value
        registerTvInputCallback()
        registerWifiMonitor()
        registerVolumeMonitor()
        navSoundManager.warmUpAsync(priorityThemeId = s1.layoutThemeId)
        com.example.StartupPerfDiagnostics.mark("light_listeners_registered")

        delay(if (lowRam) 4_500L else 2_500L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_500L)
        val atlasWarmupJob = launch(Dispatchers.IO) {
          com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_500L)
          val usesSquareDock = s1.layoutThemeId == "cinema" || s1.layoutThemeId == "prism"
          if (usesSquareDock) {
            com.example.ui.components.hydrateSquareIconsFromAtlas(appCtx, AppIconDiskCache.ATLAS_APPS_SQUARE, maxEntries = 18)
          } else {
            com.example.ui.components.hydrateTileArtworksFromAtlas(appCtx, AppIconDiskCache.ATLAS_APPS_TILE, maxEntries = 18)
          }
        }
        atlasWarmupJob.join()
        com.example.StartupPerfDiagnostics.mark("icon_atlas_hydrated")
        refreshAppsAndInputs(deferHeavyScan = true, deferInitialContent = true)
        startupAppsRefreshJob?.join()
        com.example.StartupPerfDiagnostics.mark("package_scan_completed")

        // Stage 2: Network-backed widgets are deliberately kept out of the cold-start burst.
        delay(if (lowRam) 1_800L else 900L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_000L)
        val s2 = settingsFlow.value
        val hasYandexToken = runCatching { yandexSmartHomeService.readTokenAsync() != null }.getOrDefault(false)
        if (yandexSmartHomeState.value.hasToken != hasYandexToken) {
          yandexSmartHomeState.value = yandexSmartHomeState.value.copy(hasToken = hasYandexToken)
        }
        if (s2.yandexInsteadOfCarousel && hasYandexToken) {
          if (NetworkReadinessMonitor.isNetworkValidated.value) {
            refreshYandexSmartHome(silent = true)
          } else {
            pendingYandexRefreshOnNetwork.set(true)
          }
        }
        val currentWeather = weather.value
        val weatherCity = s2.weatherCity
        val weatherAgeMs = System.currentTimeMillis() - lastWeatherFetchMs
        val isCachedWeatherFresh =
          currentWeather.isLive &&
            currentWeather.city.equals(weatherCity, ignoreCase = true) &&
            lastWeatherFetchMs > 0L &&
            weatherAgeMs in 0L until (20L * 60_000L)
        if (!isCachedWeatherFresh) {
          if (NetworkReadinessMonitor.isNetworkValidated.value) {
            launch {
              val fetched = appRepo.fetchWeather(weatherCity)
              if (fetched.isLive || !weather.value.isLive) {
                weather.value = fetched
                if (fetched.isLive) {
                  lastWeatherFetchMs = System.currentTimeMillis()
                }
                scheduleSnapshotPersist()
              }
            }
          } else {
            pendingWeatherRefreshOnNetwork.set(true)
          }
        }
        startYandexAutoPolling()
        com.example.StartupPerfDiagnostics.mark("network_stage_scheduled")

        // Stage 3 (+1400 ms): Initialize ExoPlayer camera surface & start stream probe
        delay(if (lowRam) 2_500L else 1_200L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_500L)
        isCameraStreamReady.value = true
        com.example.StartupPerfDiagnostics.mark("camera_stage_reached")
        val s3 = settingsFlow.value
        val activeApp = allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
        if (!s3.disableCamera && (s3.cameraInsteadOfCarousel || activeApp?.isCamera == true)) {
          if (NetworkReadinessMonitor.isNetworkValidated.value) {
            probeCameraStream(force = false)
          } else {
            pendingCameraProbeOnNetwork.set(true)
          }
        }

        // Stage 4 (+2000 ms): Load bottom video carousel previews & refresh system monitor
        delay(if (lowRam) 3_500L else 1_800L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_500L)
        val s4 = settingsFlow.value
        com.example.StartupPerfDiagnostics.mark("carousel_stage_reached")
        val settledForCarousel =
          allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
            ?: initialResolvedSettledApp
        if (settledForCarousel != null &&
          !settledForCarousel.isCamera &&
          !s4.cameraInsteadOfCarousel &&
          activePreviews.value.none { !it.isEmptyFallback } &&
          !(focusLoadJob?.isActive == true && activeFocusLoadAppId == settledForCarousel.id)
        ) {
          loadFocusedAppContent(settledForCarousel, immediate = true)
        } else if (settledForCarousel != null &&
          !settledForCarousel.isCamera &&
          activePreviews.value.none { !it.isEmptyFallback } &&
          focusLoadJob?.isActive != true
        ) {
          refreshSettledPreviewsQuietly(settledForCarousel)
        }
        refreshHomeSystemStats()

        // Stage 5: Calm low-priority background maintenance (frozen packages, cache cleanup, updates, screensaver)
        delay(if (lowRam) 6_000L else 3_500L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_500L)
        launch(Dispatchers.IO) {
          SystemMonitorService.enforceFrozenPackages(appCtx)
          appRepo.purgeExpiredCarouselCache()
        }
        checkGithubUpdateOnStartup()
        launch(Dispatchers.IO) {
          com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_200L)
          warmCachedFavoriteCoversInBackground(appCtx)
          val s5 = settingsFlow.value
          if (s5.screensaverEnabled) {
            com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_200L)
            ScreensaverImageCache.warmFirstPhoto(
              context = appCtx,
              randomCategoryId = s5.macOsRandomWallpaperCategory,
              selectedUrlsByCategory = s5.macOsRandomWallpaperSelectedUrls,
              customPoolsByCategory = s5.macOsRandomWallpaperPools,
            )
          }
        }
      }
  }

  private suspend fun warmCachedFavoriteCoversInBackground(appCtx: Context) {
    val s = settingsFlow.value
    val appsById = allApps.value.associateBy { it.id }
    val favApps = s.favoriteIds.mapNotNull { appsById[it] }.take(12)
    if (favApps.isEmpty()) return
    for (fav in favApps) {
      if (fav.isCamera || fav.id == settledAppId.value) continue
      com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_000L)
      while (focusLoadJob?.isActive == true) {
        delay(350L)
      }
      val cached =
        appRepo.readCachedPreviewsFast(
          app = fav,
          requestedSourceId = s.appPreviewSources[fav.id],
          maxCount = 6,
          showTrailers = s.showTrailers,
          randomVideos = false,
        ) ?: continue
      for (preview in cached.third.take(3)) {
        if (focusLoadJob?.isActive == true || com.example.ui.components.UiPerfThrottle.isActivelyNavigating(cooldownMs = 500L)) break
        val url = preview.imageUrl?.takeIf { it.isNotBlank() } ?: continue
        if (ViturImageLoader.getCachedPreviewImageBitmap(appCtx, url) != null) continue
        ViturImageLoader.loadPreviewImageBitmap(appCtx, url, diskCacheOnly = true)
        delay(220L)
      }
    }
  }

  private fun registerTvInputCallback() {
    runCatching {
      tvInputManager?.registerCallback(tvInputCallback, Handler(Looper.getMainLooper()))
    }
  }

  private fun registerWifiMonitor() {
    updateWifiStatus()
    runCatching {
      val req =
        NetworkRequest.Builder()
          .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
          .build()
      connectivityManager?.registerNetworkCallback(req, wifiNetworkCallback)
    }
  }

  @Suppress("DEPRECATION")
  private fun updateWifiStatus() {
    val cm = connectivityManager ?: return
    viewModelScope.launch(Dispatchers.IO) {
      val (connected, ssid) =
        runCatching {
            val active = cm.activeNetwork
            val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
            val wifiCaps =
              if (activeCaps != null && activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                activeCaps
              } else {
                cm.allNetworks
                  .mapNotNull { net -> cm.getNetworkCapabilities(net) }
                  .firstOrNull { it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) }
              }
            val isWifi = wifiCaps != null
            val resolvedName =
              if (isWifi) {
                resolveWifiSsid(wifiCaps)
              } else if (activeCaps != null && activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                "Кабель Ethernet"
              } else {
                null
              }
            isWifi to resolvedName
          }
          .getOrDefault(true to null)

      val wasConnected = isWifiConnected.value
      isWifiConnected.value = connected
      wifiNetworkName.value = ssid
      if (!wasConnected && connected) {
        if (NetworkReadinessMonitor.isNetworkValidated.value) {
          val fetched = appRepo.fetchWeather(settingsFlow.value.weatherCity)
          if (fetched.isLive || !weather.value.isLive) {
            weather.value = fetched
            if (fetched.isLive) {
              lastWeatherFetchMs = System.currentTimeMillis()
            }
            scheduleSnapshotPersist()
          }
        } else {
          pendingWeatherRefreshOnNetwork.set(true)
        }
      }
    }
  }

  private fun observeNetworkReadiness() {
    viewModelScope.launch {
      NetworkReadinessMonitor.isNetworkValidated.collect { validated ->
        val becameAvailable = !wasNetworkValidated && validated
        wasNetworkValidated = validated
        if (!becameAvailable) return@collect

        val currentSettings = settingsFlow.value
        val hasYandexToken = yandexSmartHomeService.hasToken()
        val needYandex =
          hasYandexToken &&
            (pendingYandexRefreshOnNetwork.getAndSet(false) ||
              (currentSettings.yandexInsteadOfCarousel && yandexSmartHomeState.value.devices.isEmpty()))
        if (needYandex) {
          refreshYandexSmartHome(silent = true)
        }

        val currentWeather = weather.value
        val weatherCity = currentSettings.weatherCity
        val weatherAgeMs = System.currentTimeMillis() - lastWeatherFetchMs
        val needWeather =
          pendingWeatherRefreshOnNetwork.getAndSet(false) ||
            !currentWeather.isLive ||
            !currentWeather.city.equals(weatherCity, ignoreCase = true) ||
            weatherAgeMs !in 0L until (20L * 60_000L)
        if (needWeather) {
          viewModelScope.launch {
            val fetched = appRepo.fetchWeather(weatherCity)
            if (fetched.isLive || !weather.value.isLive) {
              weather.value = fetched
              if (fetched.isLive) {
                lastWeatherFetchMs = System.currentTimeMillis()
              }
              scheduleSnapshotPersist()
            }
          }
        }

        val activeApp = allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
        val cameraVisible =
          !currentSettings.disableCamera &&
            (currentSettings.cameraInsteadOfCarousel || activeApp?.isCamera == true || isCameraFullscreen.value)
        val cameraNeedsReconnect =
          cameraResolution.value.kind == StreamKind.ERROR ||
            cameraResolution.value.kind == StreamKind.PROBING
        if (
          cameraVisible &&
            isCameraStreamReady.value &&
            (pendingCameraProbeOnNetwork.getAndSet(false) || cameraNeedsReconnect)
        ) {
          probeCameraStream(force = true)
        }
      }
    }
  }

  @Suppress("DEPRECATION")
  private fun resolveWifiSsid(caps: NetworkCapabilities?): String? {
    fun cleanSsid(raw: String?): String? {
      val trimmed = raw?.trim()?.removeSurrounding("\"") ?: return null
      if (trimmed.isBlank() ||
        trimmed.equals("<unknown ssid>", ignoreCase = true) ||
        trimmed.equals("unknown ssid", ignoreCase = true) ||
        trimmed == "0x"
      ) {
        return null
      }
      return trimmed
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val info = runCatching { caps?.transportInfo as? WifiInfo }.getOrNull()
      cleanSsid(info?.ssid)?.let { return it }
    }
    val wm =
      runCatching {
          getApplication<Application>().applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        }
        .getOrNull()
    return cleanSsid(runCatching { wm?.connectionInfo?.ssid }.getOrNull())
  }

  fun refreshWeather() {
    viewModelScope.launch {
      weather.value = appRepo.fetchWeather(settingsFlow.value.weatherCity)
      showBanner("Погода обновлена")
    }
  }

  fun startOrAdvanceWeatherDemo() {
    val count = WeatherEffectType.entries.size
    if (!weatherDemoActive.value) {
      weatherDemoActive.value = true
      weatherDemoEffectIndex.value = 0
    } else {
      weatherDemoEffectIndex.value = (weatherDemoEffectIndex.value + 1) % count
    }
    restartWeatherDemoTimer()
  }

  fun nextWeatherDemoEffect() {
    val count = WeatherEffectType.entries.size
    weatherDemoEffectIndex.value = (weatherDemoEffectIndex.value + 1) % count
    restartWeatherDemoTimer()
  }

  fun stopWeatherDemo() {
    weatherDemoActive.value = false
    weatherDemoJob?.cancel()
  }

  private fun restartWeatherDemoTimer() {
    weatherDemoJob?.cancel()
    weatherDemoJob =
      viewModelScope.launch {
        val count = WeatherEffectType.entries.size
        while (weatherDemoActive.value) {
          delay(6500L)
          if (weatherDemoActive.value) {
            weatherDemoEffectIndex.value = (weatherDemoEffectIndex.value + 1) % count
          }
        }
      }
  }

  private fun refreshHdmiAudioOutputState(force: Boolean = false): Boolean {
    val am = audioManager ?: return false
    val now = SystemClock.uptimeMillis()
    if (!force && now - lastAudioRouteCheckMs < 4_000L) {
      return cachedHdmiAudioOutput
    }
    lastAudioRouteCheckMs = now
    val hasHdmiAudio =
      runCatching {
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        outputs.any { device ->
          device.type == AudioDeviceInfo.TYPE_HDMI ||
            device.type == AudioDeviceInfo.TYPE_HDMI_ARC ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
              device.type == AudioDeviceInfo.TYPE_HDMI_EARC)
        }
      }.getOrDefault(false)
    cachedHdmiAudioOutput = hasHdmiAudio
    return hasHdmiAudio
  }

  private fun percentForVolumeIndex(index: Int, maxVolume: Int): Int =
    if (maxVolume > 0) ((index.toFloat() / maxVolume.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    else 50

  @VisibleForTesting
  internal fun shouldAcceptVolumeReadback(
    reportedPercent: Int,
    currentPercent: Int,
    holdDirection: Int,
    holdUntilMs: Long,
    nowMs: Long,
  ): Boolean {
    if (holdDirection != 0 && nowMs < holdUntilMs) {
      if (holdDirection > 0 && reportedPercent < currentPercent) return false
      if (holdDirection < 0 && reportedPercent > currentPercent) return false
    }
    return true
  }

  private fun readSystemVolumeIndexAndPercentNow(): Pair<Int, Int>? {
    val am = audioManager ?: return null
    val max = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15)
    if (max > 0) cachedMaxMusicVolume = max
    val cur = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(10).coerceIn(0, max.coerceAtLeast(1))
    return cur to percentForVolumeIndex(cur, max)
  }

  private fun readSystemVolumePercentNow(): Int? = readSystemVolumeIndexAndPercentNow()?.second

  private fun updateSystemVolume() {
    if (audioManager == null) return
    viewModelScope.launch(Dispatchers.IO) {
      refreshHdmiAudioOutputState()
      val (curIdx, percent) = readSystemVolumeIndexAndPercentNow() ?: return@launch
      val now = SystemClock.uptimeMillis()
      if (
        shouldAcceptVolumeReadback(
          reportedPercent = percent,
          currentPercent = systemVolume.value,
          holdDirection = activeVolumeHoldDirection.get(),
          holdUntilMs = volumeHoldUntilMs.get(),
          nowMs = now,
        )
      ) {
        optimisticVolumeIndex.set(curIdx)
        systemVolume.value = percent
      }
    }
  }

  private fun registerVolumeMonitor() {
    updateSystemVolume()
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
          val streamType =
            intent?.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", AudioManager.STREAM_MUSIC)
              ?: AudioManager.STREAM_MUSIC
          if (streamType != AudioManager.STREAM_MUSIC) return

          val now = SystemClock.uptimeMillis()
          val reportedIndex = intent?.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1) ?: -1
          val max = cachedMaxMusicVolume.coerceAtLeast(1)
          val reportedPercent =
            if (reportedIndex >= 0) percentForVolumeIndex(reportedIndex.coerceIn(0, max), max) else null

          val holdDir = activeVolumeHoldDirection.get()
          val holdUntil = volumeHoldUntilMs.get()
          val accepted =
            if (reportedPercent != null) {
              shouldAcceptVolumeReadback(
                reportedPercent = reportedPercent,
                currentPercent = systemVolume.value,
                holdDirection = holdDir,
                holdUntilMs = holdUntil,
                nowMs = now,
              )
            } else {
              true
            }

          if (reportedPercent != null) {
            if (accepted) {
              optimisticVolumeIndex.set(reportedIndex.coerceIn(0, max))
              systemVolume.value = reportedPercent
            }
          } else {
            updateSystemVolume()
          }

          // Ignore stale/early out-of-order CEC broadcasts when deciding if the latest step was ACKed
          val sinceDispatch = now - lastVolumeDispatchMs.get()
          val isEarlyStaleBroadcast =
            cachedHdmiAudioOutput && (!accepted || sinceDispatch < 180L)
          if (!isEarlyStaleBroadcast) {
            lastVolumeAckMs.set(now)
            val wasAwaiting = awaitingVolumeAck.getAndSet(false)
            if (wasAwaiting) {
              val queuedDir = pendingTapDirection.getAndSet(0)
              if (queuedDir != 0) {
                dispatchSingleVolumeStep(queuedDir, showSystemUi = true)
              }
            }
          }
        }
      }
    volumeReceiver = receiver
    runCatching {
      val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
      getApplication<Application>().registerReceiver(receiver, filter)
    }
  }

  fun adjustVolume(deltaPercent: Int, isRepeat: Boolean = false) {
    if (audioManager == null) return
    val dirSign = if (deltaPercent >= 0) 1 else -1
    val now = SystemClock.uptimeMillis()
    val isHdmiArc = cachedHdmiAudioOutput
    val prevDir = activeVolumeHoldDirection.getAndSet(dirSign)
    if (!isRepeat || prevDir != dirSign) {
      volumeRepeatStepCounter.set(0)
    }
    volumeHoldUntilMs.set(now + if (isHdmiArc) 900L else 300L)

    val ackTimeoutMs = computeVolumeAckTimeoutMs(isHdmiArc)
    val minStepIntervalMs = computeVolumeStepIntervalMs(isHdmiArc, isRepeat)

    // Expire stale ACK wait if the soundbar doesn't report status back (e.g. at 0%/100% or CEC-only bar)
    if (awaitingVolumeAck.get() && now - lastVolumeDispatchMs.get() >= ackTimeoutMs) {
      awaitingVolumeAck.set(false)
    }

    val waitForAck = isHdmiArc && awaitingVolumeAck.get()
    val busy =
      isVolumeDispatchInFlight.get() ||
        waitForAck ||
        (now - lastVolumeDispatchMs.get() < minStepIntervalMs)

    if (busy) {
      // Never stack repeat commands into HdmiControlService's CEC queue!
      // For a deliberate single tap, coalesce at most 1 follow-up tap (canceled immediately on OK/KeyUp).
      if (!isRepeat) {
        pendingTapDirection.set(dirSign)
      }
      return
    }

    pendingTapDirection.set(0)
    val showSystemUi = !isRepeat || (volumeRepeatStepCounter.incrementAndGet() % 3 == 0)
    dispatchSingleVolumeStep(dirSign, showSystemUi = showSystemUi)
  }

  private fun dispatchSingleVolumeStep(dirSign: Int, showSystemUi: Boolean = true) {
    val am = audioManager ?: return
    if (!isVolumeDispatchInFlight.compareAndSet(false, true)) return

    val now = SystemClock.uptimeMillis()
    lastVolumeDispatchMs.set(now)
    awaitingVolumeAck.set(cachedHdmiAudioOutput)

    val direction = if (dirSign > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
    val max = cachedMaxMusicVolume.coerceAtLeast(1)
    val currentOptimistic = optimisticVolumeIndex.get()
    val baseIdx =
      if (currentOptimistic in 0..max && now < volumeHoldUntilMs.get()) {
        currentOptimistic
      } else {
        ((systemVolume.value / 100f) * max).roundToInt().coerceIn(0, max)
      }
    val nextIdx = (baseIdx + dirSign).coerceIn(0, max)
    optimisticVolumeIndex.set(nextIdx)
    systemVolume.value = percentForVolumeIndex(nextIdx, max)

    val token = volumeSessionToken.get()
    volumeSyncJob?.cancel()
    volumeAdjustJob =
      viewModelScope.launch(Dispatchers.IO) {
        try {
          val isHdmiArc = refreshHdmiAudioOutputState()
          if (volumeSessionToken.get() != token) return@launch
          val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
          runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, flags)
          }
          // Do NOT read back getStreamVolume immediately on HDMI ARC — the soundbar replies via
          // CEC <Report Audio Status> 150-450ms later; reading immediately snaps the pill bar backwards!
          if (!isHdmiArc && volumeSessionToken.get() == token) {
            readSystemVolumeIndexAndPercentNow()?.let { (actualIdx, actualPct) ->
              if (
                shouldAcceptVolumeReadback(
                  reportedPercent = actualPct,
                  currentPercent = systemVolume.value,
                  holdDirection = activeVolumeHoldDirection.get(),
                  holdUntilMs = volumeHoldUntilMs.get(),
                  nowMs = SystemClock.uptimeMillis(),
                )
              ) {
                optimisticVolumeIndex.set(actualIdx)
                systemVolume.value = actualPct
              }
            }
          }
        } finally {
          isVolumeDispatchInFlight.set(false)
        }

        // Schedule a fallback settle sync after input goes quiet or soundbar finishes CEC reply
        val settleDelay = if (cachedHdmiAudioOutput) 540L else 180L
        volumeSyncJob?.cancel()
        volumeSyncJob =
          viewModelScope.launch(Dispatchers.IO) {
            delay(settleDelay)
            if (volumeSessionToken.get() == token) {
              awaitingVolumeAck.set(false)
              val queuedDir = pendingTapDirection.getAndSet(0)
              if (queuedDir != 0) {
                dispatchSingleVolumeStep(queuedDir, showSystemUi = true)
              } else if (!isVolumeDispatchInFlight.get()) {
                activeVolumeHoldDirection.set(0)
                readSystemVolumeIndexAndPercentNow()?.let { (actualIdx, actualPct) ->
                  optimisticVolumeIndex.set(actualIdx)
                  systemVolume.value = actualPct
                }
              }
            }
          }
      }
  }

  fun cancelPendingVolumeAdjust() {
    val token = volumeSessionToken.incrementAndGet()
    pendingTapDirection.set(0)
    awaitingVolumeAck.set(false)
    volumeRepeatStepCounter.set(0)
    volumeAdjustJob?.cancel()
    volumeAdjustJob = null
    volumeSyncJob?.cancel()
    val settleWaitMs = if (cachedHdmiAudioOutput) 720L else 200L
    volumeHoldUntilMs.set(SystemClock.uptimeMillis() + settleWaitMs)
    // Keep monotonic protection active until any final CEC reply lands, then reconcile
    volumeSyncJob =
      viewModelScope.launch(Dispatchers.IO) {
        delay(settleWaitMs)
        if (volumeSessionToken.get() == token && !isVolumeDispatchInFlight.get()) {
          activeVolumeHoldDirection.set(0)
          refreshHdmiAudioOutputState(force = true)
          readSystemVolumeIndexAndPercentNow()?.let { (actualIdx, actualPct) ->
            optimisticVolumeIndex.set(actualIdx)
            systemVolume.value = actualPct
          }
        }
      }
  }

  fun showSystemVolumeUi() {
    val am = audioManager ?: return
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
      }
      readSystemVolumeIndexAndPercentNow()?.let { (actualIdx, actualPct) ->
        optimisticVolumeIndex.set(actualIdx)
        systemVolume.value = actualPct
      }
    }
  }

  override fun onCleared() {
    volumeSessionToken.incrementAndGet()
    phasedBootJob?.cancel()
    probeJob?.cancel()
    focusLoadJob?.cancel()
    carouselPreloadJob?.cancel()
    volumeAdjustJob?.cancel()
    volumeSyncJob?.cancel()
    diagnosticsJob?.cancel()
    systemMonitorJob?.cancel()
    yandexSmartHomeJob?.cancel()
    navSoundManager.release()
    runCatching { tvInputManager?.unregisterCallback(tvInputCallback) }
    runCatching { connectivityManager?.unregisterNetworkCallback(wifiNetworkCallback) }
    NetworkReadinessMonitor.unregister()
    runCatching {
      volumeReceiver?.let { getApplication<Application>().unregisterReceiver(it) }
      volumeReceiver = null
    }
    super.onCleared()
  }

  internal fun clearForTest() {
    onCleared()
    viewModelScope.coroutineContext.cancelChildren()
  }

  private fun applyAsyncStartupSnapshot(snap: StartupSnapshot) {
    if (allApps.value.isEmpty() && snap.allApps.isNotEmpty()) {
      allApps.value = snap.allApps
      val visible = if (snap.disableCamera) snap.allApps.filterNot { it.isCamera } else snap.allApps
      val appMap = visible.associateBy { it.id }
      val favs = snap.favoriteIds.mapNotNull { appMap[it] }
      val resolvedSettled =
        snap.lastSettledAppId?.takeIf { appMap.containsKey(it) }
          ?: favs.firstOrNull()?.id
          ?: visible.firstOrNull()?.id
      if (settledAppId.value == null && resolvedSettled != null) {
        settledAppId.value = resolvedSettled
      }
      if (focusedAppId.value == null && resolvedSettled != null) {
        focusedAppId.value = resolvedSettled
      }
    }
    if (rawHdmiInputs.value.isEmpty() && snap.hdmiInputs.isNotEmpty()) {
      rawHdmiInputs.value = snap.hdmiInputs
    }
    val cachedWeather = snap.weather
    if (!weather.value.isLive && cachedWeather != null && cachedWeather.isLive) {
      weather.value = cachedWeather
      if (lastWeatherFetchMs == 0L) lastWeatherFetchMs = snap.cachedWeatherUpdatedMs
    }
    if (cachedGithubBuild.value == null && snap.cachedGithubBuild != null) {
      cachedGithubBuild.value = snap.cachedGithubBuild
    }
    if (cameraPlaylist.value.isEmpty() &&
      snap.cachedCameraPlaylist.isNotEmpty() &&
      snap.cachedCameraSourceUrl == settingsFlow.value.cameraUrl
    ) {
      lastCameraSourceUrl = snap.cachedCameraSourceUrl
      lastCameraProbeTimeMs = snap.cachedCameraLastProbeMs
      cameraPlaylist.value = snap.cachedCameraPlaylist
      val selected = resolveSelectedCameras(snap.cachedCameraPlaylist, settingsFlow.value)
      if (selected.isNotEmpty()) {
        val clampedIdx = snap.cachedCameraActiveIndex.coerceIn(0, selected.lastIndex)
        activeCameraIndex.value = clampedIdx
        val entry = selected[clampedIdx]
        cameraResolution.value =
          StreamResolution(url = entry.streamUrl, kind = streamKindForUrl(entry.streamUrl))
      }
    }
    if (systemMonitorState.value.snapshot.totalRamMb == 0L && snap.lastTotalRamMb > 0L) {
      systemMonitorState.value =
        systemMonitorState.value.copy(
          snapshot =
            com.example.data.SystemMonitorSnapshot(
              totalRamMb = snap.lastTotalRamMb,
              availRamMb = snap.lastAvailRamMb,
              usedRamMb = (snap.lastTotalRamMb - snap.lastAvailRamMb).coerceAtLeast(0L),
              usedPercent = snap.lastRamUsedPercent,
              storageTotalBytes = snap.lastStorageTotalBytes,
              storageFreeBytes = snap.lastStorageFreeBytes,
              storageUsedBytes = (snap.lastStorageTotalBytes - snap.lastStorageFreeBytes).coerceAtLeast(0L),
              storageUsedPercent = snap.lastStorageUsedPercent,
            )
        )
    }
    if (yandexSmartHomeState.value.devices.isEmpty() && snap.cachedYandexDevices.isNotEmpty()) {
      yandexSmartHomeState.value =
        yandexSmartHomeState.value.copy(
          hasToken = snap.cachedYandexHasToken,
          rooms = snap.cachedYandexRooms,
          devices = snap.cachedYandexDevices,
          scenarios = snap.cachedYandexScenarios,
          lastUpdatedLabel = snap.cachedYandexUpdatedLabel,
        )
    }
    hydrateCarouselFromDiskCache(snap)
  }

  private fun hydrateCarouselFromDiskCache(overrideSnap: StartupSnapshot? = null) {
    val snap = overrideSnap ?: loadedSnapshot ?: return
    val visible = if (snap.disableCamera) snap.allApps.filterNot { it.isCamera } else snap.allApps
    val targetSettledId =
      settledAppId.value ?: snap.lastSettledAppId ?: visible.firstOrNull()?.id ?: return
    val initialApp = visible.find { it.id == targetSettledId } ?: return
    if (initialApp.isCamera && !snap.disableCamera) {
      return
    }
    viewModelScope.launch(Dispatchers.IO) {
      val requested = snap.appPreviewSources[initialApp.id]
      val cached =
        appRepo.readCachedPreviewsFast(
          app = initialApp,
          requestedSourceId = requested,
          maxCount = snap.maxPreviews,
          showTrailers = snap.showTrailers,
          randomVideos = snap.randomCarouselVideos,
        )
      if (cached != null && (settledAppId.value == null || settledAppId.value == initialApp.id)) {
        val topUrls = cached.third.mapNotNull { it.imageUrl?.takeIf(String::isNotBlank) }.take(3)
        if (topUrls.isNotEmpty()) {
          ViturImageLoader.preloadFirstPreviewThumbnailsFromDisk(getApplication(), topUrls)
        }
        activePreviewSources.value = cached.first
        activePreviewSourceId.value = cached.second
        activePreviews.value = cached.third
        if (isCarouselLoading.value) {
          isCarouselLoading.value = false
        }
        scheduleCarouselPreload(cached.third)
      }
    }
  }

  private fun scheduleSnapshotPersist() {
    snapshotPersistJob?.cancel()
    snapshotPersistJob =
      viewModelScope.launch(Dispatchers.IO) {
        delay(5_000L)
        val apps = allApps.value
        val s = settingsFlow.value
        if (apps.isEmpty() && rawHdmiInputs.value.isEmpty() && cachedGithubBuild.value == null) {
          return@launch
        }
        val yh = yandexSmartHomeState.value
        startupCache.write(
          StartupSnapshot(
            allApps = apps,
            favoriteIds = s.favoriteIds,
            hasCustomFavorites = s.hasCustomFavorites,
            hdmiInputs = rawHdmiInputs.value,
            hdmiOverrides = s.hdmiOverrides,
            appPreviewSources = s.appPreviewSources,
            themeId = s.themeId,
            layoutThemeId = s.layoutThemeId,
            macOsWallpaperMode = s.macOsWallpaperMode,
            macOsStaticWallpaperId = s.macOsStaticWallpaperId,
            macOsLiveWallpaperId = s.macOsLiveWallpaperId,
            macOsRandomWallpaperCategory = s.macOsRandomWallpaperCategory,
            macOsRandomWallpaperPools = s.macOsRandomWallpaperPools,
            weatherCity = s.weatherCity,
            autoplayVideoPreviews = s.autoplayVideoPreviews,
            showTrailers = s.showTrailers,
            randomCarouselVideos = s.randomCarouselVideos,
            maxPreviews = s.maxPreviews,
            showWeatherTab = s.showWeatherTab,
            disableCamera = s.disableCamera,
            cameraInsteadOfCarousel = s.cameraInsteadOfCarousel,
            yandexInsteadOfCarousel = s.yandexInsteadOfCarousel,
            lastSettledAppId = settledAppId.value ?: focusedAppId.value,
            weather = weather.value.takeIf { it.isLive },
            cachedWeatherUpdatedMs = lastWeatherFetchMs,
            cachedGithubBuild = cachedGithubBuild.value ?: s.cachedGithubBuild,
            lastTotalRamMb = systemMonitorState.value.snapshot.totalRamMb,
            lastAvailRamMb = systemMonitorState.value.snapshot.availRamMb,
            lastRamUsedPercent = systemMonitorState.value.snapshot.usedPercent,
            lastStorageTotalBytes = systemMonitorState.value.snapshot.storageTotalBytes,
            lastStorageFreeBytes = systemMonitorState.value.snapshot.storageFreeBytes,
            lastStorageUsedPercent = systemMonitorState.value.snapshot.storageUsedPercent,
            cachedCameraSourceUrl = lastCameraSourceUrl,
            cachedCameraPlaylist = cameraPlaylist.value,
            cachedCameraActiveIndex = activeCameraIndex.value,
            cachedCameraLastProbeMs = lastCameraProbeTimeMs,
            cachedYandexHasToken = yh.hasToken,
            cachedYandexRooms = yh.rooms,
            cachedYandexDevices = yh.devices,
            cachedYandexScenarios = yh.scenarios,
            cachedYandexUpdatedLabel = yh.lastUpdatedLabel,
          )
        )
        val appMap = apps.associateBy { it.id }
        val favPkgs = s.favoriteIds.mapNotNull { appMap[it]?.packageName }
        val topUrls = activePreviews.value.mapNotNull { it.imageUrl?.takeIf(String::isNotBlank) }.take(3)
        AppIconDiskCache.saveBootIndex(
          context = getApplication(),
          favoritePackages = favPkgs,
          carouselUrls = topUrls.takeIf { it.isNotEmpty() },
          layoutThemeId = s.layoutThemeId,
        )
      }
  }

  private fun observeSnapshotUpdates() {
    viewModelScope.launch {
      settingsFlow
        .map { it.cachedGithubBuild }
        .distinctUntilChanged()
        .collect { stored ->
          if (stored != null && stored > 0 && cachedGithubBuild.value == null) {
            cachedGithubBuild.value = stored
          }
        }
    }
    viewModelScope.launch {
      var skipInitial = true
      settingsFlow.collect {
        if (skipInitial) {
          skipInitial = false
          return@collect
        }
        if (allApps.value.isNotEmpty() || rawHdmiInputs.value.isNotEmpty()) {
          scheduleSnapshotPersist()
        }
      }
    }
  }

  fun refreshAppsAndInputs(
    deferHeavyScan: Boolean = false,
    deferInitialContent: Boolean = false,
  ) {
    val refreshJob = viewModelScope.launch {
      if (deferHeavyScan) {
        // Let cached UI settle, then wait again in case D-pad input resumed during the delay.
        delay(1_400L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_200L)
      }
      val apps = appRepo.loadAllApps()
      allApps.value = apps

      val currentSettings = settingsFlow.value
      val visibleApps =
        if (currentSettings.disableCamera) apps.filterNot { it.isCamera } else apps
      val appIds = visibleApps.map { it.id }.toSet()
      val validStoredFavorites = currentSettings.favoriteIds.filter { appIds.contains(it) }

      val effectiveFavorites =
        if (!currentSettings.hasCustomFavorites || validStoredFavorites.isEmpty()) {
          val seeded = LauncherDefaults.buildDefaultFavoritesFromInstalled(visibleApps)
          prefsRepo.seedDefaultFavorites(seeded)
          seeded
        } else {
          validStoredFavorites
        }

      // Preload ONLY the active theme's favorite dock icons first; rebuild ONLY the active theme's 2 atlases when idle.
      val favApps = effectiveFavorites.mapNotNull { id -> visibleApps.find { it.id == id } }
      val page1Apps = visibleApps.take(18)
      val usesSquareDock =
        currentSettings.layoutThemeId == "cinema" || currentSettings.layoutThemeId == "prism"
      launch(Dispatchers.IO) {
        val appCtx = getApplication<Application>()
        if (usesSquareDock) {
          preloadFavoriteSquareIcons(appCtx, favApps)
        } else {
          preloadAppArtworks(appCtx, favApps)
        }
        delay(2_200L)
        com.example.ui.components.UiPerfThrottle.awaitStableIdle(minIdleMs = 1_200L)
        refreshStaleAppIconsInBackground(appCtx, favApps + page1Apps.filter { f -> favApps.none { it.id == f.id } })
        if (usesSquareDock) {
          rebuildSquareIconAtlasIfNeeded(appCtx, favApps, AppIconDiskCache.ATLAS_FAV_SQUARE)
          rebuildSquareIconAtlasIfNeeded(appCtx, page1Apps, AppIconDiskCache.ATLAS_APPS_SQUARE)
        } else {
          rebuildTileArtworkAtlasIfNeeded(appCtx, favApps, AppIconDiskCache.ATLAS_FAV_TILE)
          rebuildTileArtworkAtlasIfNeeded(appCtx, page1Apps, AppIconDiskCache.ATLAS_APPS_TILE)
        }
      }

      val initialFocusId =
        focusedAppId.value?.takeIf { appIds.contains(it) }
          ?: effectiveFavorites.firstOrNull()
          ?: visibleApps.firstOrNull()?.id
      focusedAppId.value = initialFocusId
      if (settledAppId.value == null || !appIds.contains(settledAppId.value)) {
        settledAppId.value = initialFocusId
      }
      rawHdmiInputs.value = withContext(Dispatchers.IO) { appRepo.loadHdmiInputs() }
      hasTvListingsPermission.value = appRepo.hasTvListingsPermission()
      isDefaultHome.value = appRepo.isDefaultHomeLauncher()
      // During phased cold start, keep the package scan separate from preview/network work.
      // Stage 3 handles camera probing and Stage 4 starts the selected app's carousel load.
      if (!deferInitialContent) {
        val targetApp = visibleApps.find { it.id == initialFocusId }
        val hasRealPreviews = activePreviews.value.any { !it.isEmptyFallback }
        if (!currentSettings.disableCamera && currentSettings.cameraInsteadOfCarousel) {
          probeCameraStream(force = false)
          if (targetApp != null && !targetApp.isCamera && !hasRealPreviews) {
            refreshSettledPreviewsQuietly(targetApp)
          }
        } else if (targetApp != null) {
          if (hasRealPreviews && settledAppId.value == targetApp.id) {
            refreshSettledPreviewsQuietly(targetApp)
          } else if (!(focusLoadJob?.isActive == true && activeFocusLoadAppId == targetApp.id)) {
            loadFocusedAppContent(targetApp, immediate = true)
          }
        }
      }
      scheduleSnapshotPersist()
    }
    if (deferHeavyScan) {
      startupAppsRefreshJob = refreshJob
    }
  }

  private fun refreshSettledPreviewsQuietly(app: AppItem) {
    if (app.isCamera) return
    viewModelScope.launch(Dispatchers.IO) {
      val s = settingsFlow.value
      val requested = s.appPreviewSources[app.id]
      val loaded =
        runCatching {
          appRepo.loadPreviewsForApp(
            app = app,
            requestedSourceId = requested,
            maxCount = s.maxPreviews,
            forceRefresh = true,
            showTrailers = s.showTrailers,
            randomVideos = s.randomCarouselVideos,
          )
        }.getOrNull() ?: return@launch
      if (settledAppId.value == app.id && loaded.third.isNotEmpty()) {
        activePreviewSources.value = loaded.first
        activePreviewSourceId.value = loaded.second
        val currentSig = activePreviews.value.map { Triple(it.id, it.imageUrl, it.isEmptyFallback) }
        val newSig = loaded.third.map { Triple(it.id, it.imageUrl, it.isEmptyFallback) }
        if (activePreviews.value.isEmpty() || currentSig != newSig) {
          warmVisiblePreviewDiskCache(loaded.third)
          if (settledAppId.value == app.id) {
            activePreviews.value = loaded.third
            scheduleCarouselPreload(loaded.third)
          }
        }
      }
    }
  }

  private suspend fun warmVisiblePreviewDiskCache(previews: List<PreviewItem>) {
    if (previews.isEmpty()) return
    val ctx = getApplication<Application>()
    withTimeoutOrNull(140L) {
      withContext(Dispatchers.IO) {
        for (item in previews.take(3)) {
          val url = item.imageUrl?.takeIf { it.isNotBlank() } ?: continue
          if (com.example.ui.components.ViturImageLoader.getCachedPreviewImageBitmap(ctx, url) != null) {
            continue
          }
          com.example.ui.components.ViturImageLoader.loadPreviewImageBitmap(
            ctx,
            url,
            diskCacheOnly = true,
          )
        }
      }
    }
  }

  private fun scheduleCarouselPreload(previews: List<PreviewItem>) {
    carouselPreloadJob?.cancel()
    val s = settingsFlow.value
    val heroCoversCarousel =
      (!s.disableCamera && s.cameraInsteadOfCarousel) || s.yandexInsteadOfCarousel
    val lowRam = com.example.data.AppIconDiskCache.isLowRamDevice(getApplication())
    val maxTargets = com.example.ui.components.ViturImageLoader.resolvePreviewBitmapCacheCapacity(lowRam)
    val targets =
      com.example.ui.components.selectCarouselPreloadTargets(
        previews = previews,
        heroCoversCarousel = heroCoversCarousel,
        maxCount = maxTargets,
      )
    if (targets.isEmpty()) return
    carouselPreloadJob =
      viewModelScope.launch {
        preloadCarouselImages(getApplication(), targets)
      }
  }

  fun onLauncherResumed() {
    viewModelScope.launch(Dispatchers.IO) {
      val hasPerm = appRepo.hasTvListingsPermission()
      val defaultHome = appRepo.isDefaultHomeLauncher()
      if (hasTvListingsPermission.value != hasPerm) hasTvListingsPermission.value = hasPerm
      if (isDefaultHome.value != defaultHome) isDefaultHome.value = defaultHome
    }
    val currentSettings = settingsFlow.value
    val phase = appUpdatePhase.value
    val pendingPath = pendingUpdateFilePath
    if (phase is AppUpdatePhase.NeedsInstallPermission && pendingPath != null) {
      val app = getApplication<Application>()
      val canInstall = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || app.packageManager.canRequestPackageInstalls()
      if (canInstall) {
        installPendingUpdateApk()
      }
    }
    if (isCameraStreamReady.value && !currentSettings.disableCamera && currentSettings.cameraInsteadOfCarousel) {
      probeCameraStream(force = false)
    } else {
      val currentApp = allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
      if (currentApp != null &&
        !currentApp.isCamera &&
        activePreviews.value.none { !it.isEmptyFallback } &&
        !(focusLoadJob?.isActive == true && activeFocusLoadAppId == currentApp.id)
      ) {
        loadFocusedAppContent(currentApp, immediate = true)
      }
    }
    resumeFocusTick.value = resumeFocusTick.value + 1
  }

  fun requestTvListingsAccess() {
    requestTvPermissionTick.value = requestTvPermissionTick.value + 1
  }

  fun onTvPermissionResult(granted: Boolean) {
    hasTvListingsPermission.value = granted || appRepo.hasTvListingsPermission()
    appRepo.clearPreviewCache()
    val currentApp = allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
    if (currentApp != null && !currentApp.isCamera) {
      loadFocusedAppContent(currentApp, immediate = true)
    }
    if (granted) {
      showBanner("Доступ к каналам ТВ получен")
    } else {
      showBanner("Назначьте Vitur TV главным экраном для чтения каналов")
    }
  }

  fun openHomeSettings() {
    if (!appRepo.openHomeLauncherSettings()) {
      showBanner("Откройте настройки Android TV → Приложения → Главный экран")
    }
  }

  private fun observeWeatherCity() {
    viewModelScope.launch {
      var isInitialColdEmission = true
      settingsFlow
        .map { it.weatherCity }
        .distinctUntilChanged()
        .collect { city ->
          if (isInitialColdEmission) {
            isInitialColdEmission = false
            // Initial weather fetch is scheduled in phased boot Stage 3
            return@collect
          }
          val fetched = appRepo.fetchWeather(city)
          val sameCity = weather.value.city.equals(city, ignoreCase = true)
          if (fetched.isLive || !sameCity || !weather.value.isLive) {
            weather.value = fetched
            if (fetched.isLive) {
              lastWeatherFetchMs = System.currentTimeMillis()
            }
            scheduleSnapshotPersist()
          }
        }
    }
  }

  private fun observeCameraPreferences() {
    viewModelScope.launch {
      var isInitialColdEmission = true
      settingsFlow
        .map {
          Triple(
            it.disableCamera,
            it.cameraInsteadOfCarousel,
            it.selectedCameraIds to it.hasCustomCameraSelection,
          )
        }
        .distinctUntilChanged()
        .collect { (disableCamera, cameraInsteadOfCarousel, _) ->
          if (isInitialColdEmission) {
            isInitialColdEmission = false
            // Initial camera probe is scheduled in phased boot Stage 2
            return@collect
          }
          prefsRepo.syncCameraFavoritePosition()
          if (disableCamera) {
            isCameraFullscreen.value = false
            isCameraSelectionOpen.value = false
            isCameraReorderOpen.value = false
            if (focusedAppId.value == LauncherDefaults.CAMERA_APP_ID ||
              settledAppId.value == LauncherDefaults.CAMERA_APP_ID
            ) {
              val fallback =
                allApps.value.firstOrNull { !it.isCamera && it.id in settingsFlow.value.favoriteIds }
                  ?: allApps.value.firstOrNull { !it.isCamera }
              focusedAppId.value = fallback?.id
              settledAppId.value = fallback?.id
              if (fallback != null) {
                loadFocusedAppContent(fallback, immediate = true)
              }
            }
          } else {
            syncResolutionWithSelection()
            if (cameraInsteadOfCarousel) {
              if (focusedAppId.value == LauncherDefaults.CAMERA_APP_ID ||
                settledAppId.value == LauncherDefaults.CAMERA_APP_ID
              ) {
                val fallback =
                  allApps.value.firstOrNull { !it.isCamera && it.id in settingsFlow.value.favoriteIds }
                    ?: allApps.value.firstOrNull { !it.isCamera }
                focusedAppId.value = fallback?.id
                settledAppId.value = fallback?.id
              }
              if (isCameraStreamReady.value) {
                probeCameraStream(force = false)
              }
            }
          }
        }
    }
  }

  private fun observeYandexPreferences() {
    viewModelScope.launch {
      var isInitialColdEmission = true
      settingsFlow
        .map { it.yandexInsteadOfCarousel }
        .distinctUntilChanged()
        .collect { enabled ->
          if (isInitialColdEmission) {
            isInitialColdEmission = false
            // Initial Yandex token decrypt & refresh are scheduled in phased boot Stages 1 & 3
            return@collect
          }
          val hasToken = yandexSmartHomeService.readTokenAsync() != null
          if (yandexSmartHomeState.value.hasToken != hasToken) {
            yandexSmartHomeState.value =
              yandexSmartHomeState.value.copy(hasToken = hasToken)
          }
          if (enabled && hasToken && yandexSmartHomeState.value.devices.isEmpty() && !yandexSmartHomeState.value.isLoading) {
            refreshYandexSmartHome()
          }
        }
    }
  }

  private fun startYandexAutoPolling() {
    if (!yandexPollingStarted.compareAndSet(false, true)) return
    viewModelScope.launch {
      while (true) {
        delay(25_000L)
        val st = yandexSmartHomeState.value
        val panelVisible = settingsFlow.value.yandexInsteadOfCarousel
        if (st.hasToken &&
          NetworkReadinessMonitor.isNetworkValidated.value &&
          (st.isOpen || panelVisible) &&
          st.busyDeviceIds.isEmpty() &&
          !st.isLoading
        ) {
          refreshYandexSmartHome(silent = true)
        }
      }
    }
  }

  fun setYandexInsteadOfCarousel(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.updateYandexInsteadOfCarousel(enabled)
      val hasToken = yandexSmartHomeService.hasToken()
      if (enabled && hasToken && yandexSmartHomeState.value.devices.isEmpty()) {
        refreshYandexSmartHome()
      }
      showBanner(
        if (enabled) "Панель Яндекса выведена на главный экран"
        else "Возвращена карусель превью",
      )
    }
  }

  private fun resolveSelectedCameras(
    playlist: List<CameraEntry>,
    settings: LauncherSettings,
  ): List<CameraEntry> {
    if (playlist.isEmpty()) return emptyList()
    if (!settings.hasCustomCameraSelection) return playlist
    val byId = playlist.associateBy { it.id }
    return settings.selectedCameraIds.mapNotNull { byId[it] }
  }

  private fun streamKindForUrl(url: String): StreamKind =
    if (url.contains(".m3u8", ignoreCase = true) ||
      (!url.endsWith(".mp4", ignoreCase = true) &&
        !url.endsWith(".webm", ignoreCase = true) &&
        !url.startsWith("rtsp://", ignoreCase = true))
    ) {
      StreamKind.EXOPLAYER_HLS
    } else {
      StreamKind.EXOPLAYER_MEDIA
    }

  private fun syncResolutionWithSelection(fallback: StreamResolution? = lastFallbackCameraResolution) {
    val currentSettings = settingsFlow.value
    val playlist = cameraPlaylist.value
    if (playlist.isEmpty()) {
      fallback?.let { cameraResolution.value = it }
      return
    }
    val selected = resolveSelectedCameras(playlist, currentSettings)
    if (currentSettings.hasCustomCameraSelection && selected.isEmpty()) {
      activeCameraIndex.value = 0
      cameraResolution.value =
        StreamResolution(
          url = currentSettings.cameraUrl,
          kind = StreamKind.ERROR,
          errorMessage = "Камеры не выбраны",
        )
      return
    }
    val clampedIdx = activeCameraIndex.value.coerceIn(0, (selected.size - 1).coerceAtLeast(0))
    if (activeCameraIndex.value != clampedIdx) {
      activeCameraIndex.value = clampedIdx
    }
    val activeEntry = selected.getOrNull(clampedIdx)
    if (activeEntry != null) {
      cameraResolution.value =
        StreamResolution(
          url = activeEntry.streamUrl,
          kind = streamKindForUrl(activeEntry.streamUrl),
          contentType = "application/vnd.apple.mpegurl",
        )
    } else if (fallback != null) {
      cameraResolution.value = fallback
    }
  }

  fun selectTab(tab: LauncherTab) {
    com.example.ui.components.UiPerfThrottle.markInteraction()
    if (tab == LauncherTab.HOME && activeTab.value == LauncherTab.HOME) {
      resetHomeToFirstFavorite()
      return
    }
    activeTab.value = tab
    if (tab != LauncherTab.WEATHER && weatherDemoActive.value) {
      stopWeatherDemo()
    }
  }

  fun dismissTransientDialogsForScreensaver() {
    isCameraFullscreen.value = false
    fullscreenPreview.value = null
    configuringTileApp.value = null
    configuringHdmiInput.value = null
    contextMenuApp.value = null
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCarouselSettingsOpen.value = false
    isRemoteButtonsSettingsOpen.value = false
    RemoteKeyAccessibilityService.isRemapDialogOpen = false
    isBrightnessSliderOpen.value = false
    isCameraSettingsOpen.value = false
    isCameraSelectionOpen.value = false
    isCameraReorderOpen.value = false
    isAboutOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    isAddTileDialogOpen.value = false
    closeNetworkDiagnostics()
  }

  fun returnToHomeScreen() {
    isCameraFullscreen.value = false
    fullscreenPreview.value = null
    configuringTileApp.value = null
    configuringHdmiInput.value = null
    contextMenuApp.value = null
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCarouselSettingsOpen.value = false
    isRemoteButtonsSettingsOpen.value = false
    RemoteKeyAccessibilityService.isRemapDialogOpen = false
    isBrightnessSliderOpen.value = false
    isCameraSettingsOpen.value = false
    isCameraSelectionOpen.value = false
    isCameraReorderOpen.value = false
    isAboutOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    isAddTileDialogOpen.value = false
    closeNetworkDiagnostics()
    when (val phase = appUpdatePhase.value) {
      is AppUpdatePhase.UpdateAvailablePrompt -> postponeAvailableUpdate()
      is AppUpdatePhase.Checking -> cancelForceUpdate()
      is AppUpdatePhase.Downloading -> Unit
      else -> if (phase !is AppUpdatePhase.Idle) appUpdatePhase.value = AppUpdatePhase.Idle
    }
    if (weatherDemoActive.value) {
      stopWeatherDemo()
    }
    activeTab.value = LauncherTab.HOME
    resetHomeToFirstFavorite()
  }

  fun resetHomeToFirstFavorite() {
    val state = uiState.value
    val s = settingsFlow.value
    val hasPinnedHero = (!s.disableCamera && s.cameraInsteadOfCarousel) || s.yandexInsteadOfCarousel
    val firstFav = state.favoriteApps.firstOrNull() ?: state.allApps.firstOrNull()
    focusedPreviewId.value = null
    if (firstFav != null) {
      val changedApp = settledAppId.value != firstFav.id || focusedAppId.value != firstFav.id
      focusedAppId.value = firstFav.id
      if (changedApp) {
        loadFocusedAppContent(firstFav, immediate = !hasPinnedHero)
      }
    }
    homeResetTick.value = homeResetTick.value + 1
  }

  fun onAppFocused(app: AppItem) {
    if (focusedAppId.value == app.id) return
    focusedAppId.value = app.id
    loadFocusedAppContent(app, immediate = false)
  }

  fun settleFocusedAppOnCarouselEnter() {
    val targetId = focusedAppId.value ?: return
    val targetApp = allApps.value.find { it.id == targetId } ?: return
    val hasRealPreviews =
      targetApp.isCamera || activePreviews.value.any { !it.isEmptyFallback }
    if (settledAppId.value == targetId && hasRealPreviews) return
    if (focusLoadJob?.isActive == true && activeFocusLoadAppId == targetId) return
    loadFocusedAppContent(targetApp, immediate = true)
  }

  private fun loadFocusedAppContent(app: AppItem, immediate: Boolean) {
    com.example.StartupPerfDiagnostics.mark("focus_load_start:${app.id}")
    focusLoadJob?.cancel()
    activeFocusLoadAppId = app.id
    focusLoadJob =
      viewModelScope.launch {
        // Wait 520ms before switching preview carousel / instantiating Camera ExoPlayer so normal
        // single-step remote taps never collide with heavy image decode or stream teardown mid-scroll
        if (!immediate) delay(DOCK_FOCUS_SETTLE_DELAY_MS)
        if (focusedAppId.value != null && focusedAppId.value != app.id) return@launch
        settledAppId.value = app.id
        focusedPreviewId.value = null
        if (app.isCamera && !settingsFlow.value.disableCamera) {
          carouselPreloadJob?.cancel()
          isCarouselLoading.value = false
          activePreviewSources.value = emptyList()
          activePreviewSourceId.value = PreviewSourceOption.ID_ALL
          activePreviews.value = emptyList()
          probeCameraStream(force = false)
        } else {
          // Cancel any previous app's background preload immediately so IO/CPU stays quiet during swap
          carouselPreloadJob?.cancel()
          val currentSettings = settingsFlow.value
          val requested = currentSettings.appPreviewSources[app.id]
          // Zero-IO RAM fast-path for already-visited apps: avoid skeletonJob and IO hop completely
          val memHit =
            appRepo.readMemoryPreviewsFast(
              app = app,
              requestedSourceId = requested,
              maxCount = currentSettings.maxPreviews,
              showTrailers = currentSettings.showTrailers,
              randomVideos = currentSettings.randomCarouselVideos,
            )
          if (memHit != null) {
            com.example.StartupPerfDiagnostics.mark("focus_preview_memory_hit:${app.id}")
            activePreviewSources.value = memHit.first
            activePreviewSourceId.value = memHit.second
            activePreviews.value = memHit.third
            isCarouselLoading.value = false
            scheduleCarouselPreload(memHit.third)
            return@launch
          }
          // Keep existing card rectangles mounted while loading so focus stays locked and cards swap in place
          val showImmediateSkeleton = immediate && activePreviews.value.none { !it.isEmptyFallback }
          if (showImmediateSkeleton) {
            isCarouselLoading.value = true
          }
          val skeletonJob =
            launch {
              if (!showImmediateSkeleton) {
                delay(220L)
                if (settledAppId.value == app.id) {
                  isCarouselLoading.value = true
                }
              }
            }
          val loaded =
            try {
              appRepo.loadPreviewsForApp(
                app = app,
                requestedSourceId = requested,
                maxCount = currentSettings.maxPreviews,
                showTrailers = currentSettings.showTrailers,
                randomVideos = currentSettings.randomCarouselVideos,
              )
            } catch (ce: CancellationException) {
              skeletonJob.cancel()
              throw ce
            } catch (_: Throwable) {
              null
            }
          skeletonJob.cancel()
          if (settledAppId.value == app.id) {
            if (loaded != null) {
              com.example.StartupPerfDiagnostics.mark("focus_preview_data_loaded:${app.id}")
              // Decode already-cached disk thumbnails on IO BEFORE emitting activePreviews so Frame 0
              // draws cached cards synchronously without 4K TV RenderThread texture upload bursts.
              warmVisiblePreviewDiskCache(loaded.third)
              com.example.StartupPerfDiagnostics.mark("focus_preview_cache_warmed:${app.id}")
              if (settledAppId.value != app.id) return@launch
              activePreviewSources.value = loaded.first
              activePreviewSourceId.value = loaded.second
              activePreviews.value = loaded.third
              isCarouselLoading.value = false
              scheduleCarouselPreload(loaded.third)
              if (currentSettings.randomCarouselVideos) {
                launch {
                  appRepo.refreshStaleRandomPoolIfNeeded(
                    app = app,
                    requestedSourceId = loaded.second,
                    maxCount = currentSettings.maxPreviews,
                    showTrailers = currentSettings.showTrailers,
                  )
                }
              }
            } else {
              isCarouselLoading.value = false
            }
          }
        }
      }
  }

  fun setAppPreviewSource(app: AppItem, source: PreviewSourceOption) {
    viewModelScope.launch {
      val matchesCurrentApp =
        (settledAppId.value == app.id || focusedAppId.value == app.id) && !app.isCamera
      if (matchesCurrentApp) {
        settledAppId.value = app.id
        focusedPreviewId.value = null
        isCarouselLoading.value = true
      }
      prefsRepo.setAppPreviewSource(app.id, source.id)
      if ((settledAppId.value == app.id || focusedAppId.value == app.id) && !app.isCamera) {
        val currentSettings = settingsFlow.value
        val loaded =
          try {
            appRepo.loadPreviewsForApp(
              app = app,
              requestedSourceId = source.id,
              maxCount = currentSettings.maxPreviews,
              forceRefresh = true,
              showTrailers = currentSettings.showTrailers,
              randomVideos = currentSettings.randomCarouselVideos,
            )
          } catch (ce: CancellationException) {
            throw ce
          } catch (_: Throwable) {
            null
          }
        if (settledAppId.value == app.id || focusedAppId.value == app.id) {
          if (loaded != null) {
            activePreviewSources.value = loaded.first
            activePreviewSourceId.value = loaded.second
            activePreviews.value = loaded.third
            isCarouselLoading.value = false
            scheduleCarouselPreload(loaded.third)
          } else {
            isCarouselLoading.value = false
          }
        }
      }
      showBanner("${app.title}: ${source.label}")
    }
  }

  fun onPreviewFocused(previewId: String?) {
    focusedPreviewId.value = previewId
  }

  fun onAppActivated(app: AppItem) {
    if (app.isCamera) {
      openCameraFullscreen()
      return
    }
    val launched = appRepo.launchApp(app)
    if (!launched) {
      showBanner("Не удалось открыть «${app.title}»")
    }
  }

  fun onPreviewActivated(preview: PreviewItem) {
    when (preview.intentUri) {
      "vitur://request_tv_access" -> {
        requestTvListingsAccess()
        return
      }
      "vitur://home_settings" -> {
        openHomeSettings()
        return
      }
      "vitur://open_settings" -> {
        openSettings()
        return
      }
    }

    val parentApp = allApps.value.find { it.id == preview.appId }
    val isSmartTubePreview =
      parentApp?.presetKey == "smarttube" ||
        preview.appId.contains("smarttube", ignoreCase = true) ||
        preview.targetPackage?.contains("smarttube", ignoreCase = true) == true ||
        preview.targetPackage?.contains("liskovsoft", ignoreCase = true) == true ||
        preview.targetPackage?.contains("teamsmart", ignoreCase = true) == true

    if (isSmartTubePreview) {
      if (!appRepo.launchSmartTubeVideo(preview, parentApp)) {
        showBanner("Не удалось открыть видео в SmartTube")
      }
      return
    }

    if (!preview.videoUrl.isNullOrBlank() || !preview.youtubeVideoId.isNullOrBlank()) {
      fullscreenPreview.value = preview
      return
    }

    if (appRepo.openPreviewInTargetApp(preview, parentApp)) return
    if (parentApp != null) {
      onAppActivated(parentApp)
    }
  }

  fun openPreviewInApp(preview: PreviewItem, app: AppItem?) {
    fullscreenPreview.value = null
    val targetApp = app ?: allApps.value.find { it.id == preview.appId }
    if (!appRepo.openPreviewInTargetApp(preview, targetApp)) {
      if (targetApp != null) {
        onAppActivated(targetApp)
      } else {
        showBanner("Не удалось открыть «${preview.title}»")
      }
    }
  }

  fun closeFullscreenPreview() {
    fullscreenPreview.value = null
  }

  fun openCameraFullscreen() {
    if (settingsFlow.value.disableCamera) return
    isCameraFullscreen.value = true
    val currentRes = cameraResolution.value
    if (currentRes.kind == StreamKind.EXOPLAYER_HLS || currentRes.kind == StreamKind.EXOPLAYER_MEDIA) {
      // Already probed and loaded — keep active stream resolution instantly
    } else {
      probeCameraStream(force = false)
    }
  }

  fun closeCameraFullscreen() {
    isCameraFullscreen.value = false
  }

  fun probeCameraStream(force: Boolean) {
    val currentSettings = settingsFlow.value
    if (currentSettings.disableCamera) return
    val url = currentSettings.cameraUrl
    val current = cameraResolution.value
    val now = System.currentTimeMillis()
    val tokenAgeMs = now - lastCameraProbeTimeMs
    val isFreshPlaylist =
      lastCameraSourceUrl == url &&
        tokenAgeMs < 90_000L &&
        cameraPlaylist.value.isNotEmpty() &&
        current.kind != StreamKind.PROBING &&
        current.kind != StreamKind.ERROR

    val isProbeInFlight = probeJob?.isActive == true && lastCameraProbeAttemptUrl == url
    if (!force && (isFreshPlaylist || isProbeInFlight)) {
      return
    }
    if (!NetworkReadinessMonitor.isNetworkValidated.value) {
      pendingCameraProbeOnNetwork.set(true)
      return
    }
    pendingCameraProbeOnNetwork.set(false)
    lastCameraProbeAttemptUrl = url
    cameraProbeDispatchCount.incrementAndGet()
    probeJob?.cancel()
    probeJob =
      viewModelScope.launch {
        isCameraPlaylistLoading.value = true
        cameraPlaylistError.value = null
        cameraResolution.value = StreamResolution(url = url, kind = StreamKind.PROBING)
        val result = appRepo.probeCameraPlaylist(url)
        lastCameraSourceUrl = url
        lastCameraProbeTimeMs = System.currentTimeMillis()
        lastFallbackCameraResolution = result.fallbackResolution
        cameraPlaylist.value = result.entries
        isCameraPlaylistLoading.value = false
        if (result.entries.isEmpty()) {
          cameraPlaylistError.value = result.fallbackResolution.errorMessage ?: "Список камер пуст"
          cameraResolution.value = result.fallbackResolution
        } else {
          cameraPlaylistError.value = null
          syncResolutionWithSelection(result.fallbackResolution)
          scheduleSnapshotPersist()
        }
      }
  }

  fun refreshCameraTokenOnError() {
    val now = System.currentTimeMillis()
    if (now - lastCameraProbeTimeMs < 2_500L) return
    probeCameraStream(force = true)
  }

  fun selectNextCamera() {
    val playlist = cameraPlaylist.value
    val selected = resolveSelectedCameras(playlist, settingsFlow.value).ifEmpty { playlist }
    if (selected.size <= 1) return
    val nextIdx = (activeCameraIndex.value + 1) % selected.size
    activeCameraIndex.value = nextIdx
    syncResolutionWithSelection()
  }

  fun selectPreviousCamera() {
    val playlist = cameraPlaylist.value
    val selected = resolveSelectedCameras(playlist, settingsFlow.value).ifEmpty { playlist }
    if (selected.size <= 1) return
    val prevIdx = if (activeCameraIndex.value <= 0) selected.lastIndex else activeCameraIndex.value - 1
    activeCameraIndex.value = prevIdx
    syncResolutionWithSelection()
  }

  @VisibleForTesting
  fun applyCameraPlaylistForTest(entries: List<CameraEntry>) {
    cameraPlaylist.value = entries
    cameraPlaylistError.value = null
    isCameraPlaylistLoading.value = false
    syncResolutionWithSelection()
  }

  fun onHdmiInputClicked(input: HdmiInputItem) {
    if (input.actionKind == QuickActionKind.OPEN_CAMERA) {
      if (!settingsFlow.value.disableCamera) {
        openCameraFullscreen()
      }
      return
    }
    val launched = appRepo.launchQuickAction(input)
    if (!launched) {
      showBanner("Вход ${input.title}: не удалось переключить источник сигнала")
    }
  }

  fun openHdmiConfig(input: HdmiInputItem) {
    if (input.actionKind == QuickActionKind.TV_INPUT) {
      configuringHdmiInput.value = input
    }
  }

  fun closeHdmiConfig() {
    configuringHdmiInput.value = null
  }

  fun saveHdmiCustomization(input: HdmiInputItem, customTitle: String, iconType: InputIconType) {
    viewModelScope.launch {
      prefsRepo.saveHdmiOverride(input.id, customTitle, iconType)
      scheduleSnapshotPersist()
    }
  }

  fun resetHdmiCustomization(input: HdmiInputItem) {
    viewModelScope.launch {
      prefsRepo.removeHdmiOverride(input.id)
      configuringHdmiInput.value = null
      showBanner("Название входа сброшено")
    }
  }

  fun openTileConfig(app: AppItem) {
    configuringTileApp.value = app
    loadConfigSourcesFor(app)
  }

  fun closeTileConfig() {
    configuringTileApp.value = null
  }

  fun openAppContextMenu(app: AppItem) {
    contextMenuApp.value = app
    loadConfigSourcesFor(app)
  }

  fun closeAppContextMenu() {
    contextMenuApp.value = null
  }

  fun openAppSystemInfo(app: AppItem) {
    closeAppContextMenu()
    if (!appRepo.openAppSystemInfo(app)) {
      showBanner("Сведения недоступны для «${app.title}»")
    }
  }

  fun uninstallApp(app: AppItem) {
    closeAppContextMenu()
    if (!appRepo.uninstallApp(app)) {
      showBanner("Системное приложение «${app.title}» нельзя удалить")
    }
  }

  private fun loadConfigSourcesFor(app: AppItem) {
    sourceDiscoverJob?.cancel()
    if (app.isCamera) {
      configuringAppSources.value = emptyList()
      return
    }
    sourceDiscoverJob =
      viewModelScope.launch {
        configuringAppSources.value =
          try {
            appRepo.discoverSourcesForApp(app)
          } catch (ce: CancellationException) {
            throw ce
          } catch (_: Throwable) {
            emptyList()
          }
      }
  }

  fun openAddTileDialog() {
    isAddTileDialogOpen.value = true
  }

  fun closeAddTileDialog() {
    isAddTileDialogOpen.value = false
  }

  fun addToFavorites(app: AppItem) {
    viewModelScope.launch {
      prefsRepo.addFavorite(app.id)
      showBanner("«${app.title}» добавлено в избранное")
    }
  }

  fun removeFromFavorites(app: AppItem) {
    viewModelScope.launch {
      prefsRepo.removeFavorite(app.id)
      if (focusedAppId.value == app.id) {
        val nextId = settingsFlow.value.favoriteIds.firstOrNull { it != app.id }
        focusedAppId.value = nextId
        allApps.value.find { it.id == nextId }?.let { loadFocusedAppContent(it, immediate = true) }
      }
      configuringTileApp.value = null
      showBanner("«${app.title}» удалено из избранного")
    }
  }

  fun toggleFavorite(app: AppItem) {
    val isFav = settingsFlow.value.favoriteIds.contains(app.id)
    if (isFav) removeFromFavorites(app) else addToFavorites(app)
  }

  fun replaceTile(oldApp: AppItem, newApp: AppItem) {
    viewModelScope.launch {
      prefsRepo.replaceFavorite(oldApp.id, newApp.id)
      focusedAppId.value = newApp.id
      loadFocusedAppContent(newApp, immediate = true)
      configuringTileApp.value = null
      showBanner("Плитка заменена на «${newApp.title}»")
    }
  }

  fun moveTile(app: AppItem, delta: Int) {
    viewModelScope.launch { prefsRepo.moveFavorite(app.id, delta) }
  }

  fun openSettings() {
    isSettingsOpen.value = true
  }

  fun openSystemSettings() {
    appRepo.openSystemSettings()
  }

  fun openAbout() {
    isAboutOpen.value = true
    val now = System.currentTimeMillis()
    if (cachedGithubBuild.value == null || now - lastGithubCheckMs > 30_000L) {
      viewModelScope.launch {
        refreshAndCacheGithubBuild(showSpinner = cachedGithubBuild.value == null)
      }
    }
  }

  fun closeAbout() {
    isAboutOpen.value = false
  }

  fun openWifiSettings() {
    appRepo.openWifiSettings()
  }

  fun openBluetoothSettings() {
    appRepo.openBluetoothSettings()
  }

  fun closeSettings() {
    isSettingsOpen.value = false
  }

  fun openWeatherSettings() {
    isSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWeatherSettingsOpen.value = true
  }

  fun closeWeatherSettings() {
    isWeatherSettingsOpen.value = false
  }

  fun openCarouselSettings() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    isCarouselSettingsOpen.value = true
  }

  fun closeCarouselSettings() {
    isCarouselSettingsOpen.value = false
  }

  fun openRemoteButtonsSettings() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCarouselSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    isRemoteButtonsSettingsOpen.value = true
    RemoteKeyAccessibilityService.isRemapDialogOpen = true
    if (yandexSmartHomeService.hasToken() &&
      yandexSmartHomeState.value.devices.isEmpty() &&
      !yandexSmartHomeState.value.isLoading
    ) {
      refreshYandexSmartHome(silent = true)
    }
  }

  fun closeRemoteButtonsSettings() {
    isRemoteButtonsSettingsOpen.value = false
    RemoteKeyAccessibilityService.isRemapDialogOpen = false
  }

  fun bindRemoteButtonKey(bindingId: String, keyCode: Int, scanCode: Int): Boolean {
    val safeKeyCode = keyCode.coerceAtLeast(0)
    val safeScanCode = scanCode.coerceAtLeast(0)
    if ((safeKeyCode <= 0 && safeScanCode <= 0) ||
      RemoteButtonDefaults.isProtectedKey(safeKeyCode, safeScanCode)
    ) {
      return false
    }
    val current = settingsFlow.value.remoteButtonBindings
    if (current.none { it.id == bindingId }) return false
    var clearedLabel: String? = null
    val updated =
      current.map { entry ->
        when {
          entry.id == bindingId -> entry.copy(keyCode = safeKeyCode, scanCode = safeScanCode)
          entry.keyCode == safeKeyCode &&
            ((safeScanCode > 0 && entry.scanCode == safeScanCode) ||
              (safeKeyCode > 0 && safeScanCode == 0 && entry.scanCode == 0)) -> {
            clearedLabel = entry.label
            entry.copy(keyCode = 0, scanCode = 0)
          }
          else -> entry
        }
      }
    RemoteKeyAccessibilityService.cachedBindings = updated
    viewModelScope.launch { prefsRepo.saveRemoteButtonBindings(updated) }
    val targetLabel = updated.firstOrNull { it.id == bindingId }?.label.orEmpty()
    val banner =
      if (clearedLabel != null) {
        "Клавиша назначена на «$targetLabel» (снята с «$clearedLabel»)"
      } else {
        "Клавиша сохранена для «$targetLabel»"
      }
    showBanner(banner)
    return true
  }

  fun clearRemoteButtonKey(bindingId: String) {
    val current = settingsFlow.value.remoteButtonBindings
    val updated =
      current.map { if (it.id == bindingId) it.copy(keyCode = 0, scanCode = 0) else it }
    viewModelScope.launch { prefsRepo.saveRemoteButtonBindings(updated) }
  }

  fun updateRemoteButtonAction(
    bindingId: String,
    actionType: RemoteButtonActionType,
    targetId: String = "",
    targetLabel: String = "",
  ) {
    val current = settingsFlow.value.remoteButtonBindings
    val updated =
      current.map {
        if (it.id == bindingId) {
          it.copy(actionType = actionType, targetId = targetId, targetLabel = targetLabel)
        } else {
          it
        }
      }
    viewModelScope.launch { prefsRepo.saveRemoteButtonBindings(updated) }
  }

  fun addCustomRemoteButton(rawLabel: String): String? {
    val label = rawLabel.trim()
    if (label.isEmpty()) {
      showBanner("Введите название кнопки")
      return null
    }
    val id = "custom_${java.util.UUID.randomUUID().toString().take(8)}"
    val updated =
      settingsFlow.value.remoteButtonBindings +
        RemoteButtonBinding(id = id, label = label, isPreset = false)
    viewModelScope.launch { prefsRepo.saveRemoteButtonBindings(updated) }
    return id
  }

  fun removeCustomRemoteButton(bindingId: String) {
    val updated =
      settingsFlow.value.remoteButtonBindings.filterNot { it.id == bindingId && !it.isPreset }
    viewModelScope.launch { prefsRepo.saveRemoteButtonBindings(updated) }
  }

  fun toggleMusicMute() {
    val am = audioManager ?: return
    runCatching {
      am.adjustStreamVolume(
        AudioManager.STREAM_MUSIC,
        AudioManager.ADJUST_TOGGLE_MUTE,
        AudioManager.FLAG_SHOW_UI,
      )
      val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
      val curVol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
      val isMuted =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) am.isStreamMute(AudioManager.STREAM_MUSIC)
        else curVol == 0
      systemVolume.value = if (isMuted) 0 else ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)
      showBanner(if (isMuted) "Звук выключен" else "Звук включён")
    }
  }

  fun openBrightnessSlider() {
    isBrightnessSliderOpen.value = true
  }

  fun closeBrightnessSlider() {
    isBrightnessSliderOpen.value = false
  }

  fun setNightBrightnessPercent(percent: Int) {
    val clamped = NightBrightnessDefaults.clampBrightnessPercent(percent)
    nightBrightnessOverride.value = clamped
    RemoteKeyAccessibilityService.applyBrightnessFromApp(clamped)
    val dimPercent = NightBrightnessDefaults.dimPercentForBrightness(clamped)
    nightDimSaveJob?.cancel()
    nightDimSaveJob =
      viewModelScope.launch {
        delay(220L)
        prefsRepo.updateNightDimPercent(dimPercent)
        nightBrightnessOverride.value = null
      }
  }

  fun adjustNightBrightness(deltaPercent: Int) {
    val current = uiState.value.nightBrightnessPercent
    setNightBrightnessPercent(current + deltaPercent)
  }

  fun cycleOrOpenBrightnessSlider() {
    if (RemoteKeyAccessibilityService.requestOpenOrCycleBrightness()) {
      isBrightnessSliderOpen.value = false
      return
    }
    if (!isBrightnessSliderOpen.value) {
      isBrightnessSliderOpen.value = true
    } else {
      val next = NightBrightnessDefaults.cycleBrightnessPercent(uiState.value.nightBrightnessPercent)
      setNightBrightnessPercent(next)
    }
  }

  fun executeRemoteButtonById(
    bindingId: String,
    onStartScreensaver: () -> Unit = {},
  ): Boolean {
    val match =
      settingsFlow.value.remoteButtonBindings.firstOrNull { it.id == bindingId } ?: return false
    if (match.actionType == RemoteButtonActionType.NONE) return false
    executeRemoteButtonAction(match, onStartScreensaver)
    return true
  }

  fun executeRemoteButtonFromService(
    binding: RemoteButtonBinding,
    onStartScreensaver: () -> Unit = {},
  ): Boolean {
    if (binding.actionType == RemoteButtonActionType.NONE) return false
    if (isRemoteButtonsSettingsOpen.value) return false
    if (isBrightnessSliderOpen.value && binding.actionType != RemoteButtonActionType.ADJUST_BRIGHTNESS) {
      return false
    }
    executeRemoteButtonAction(binding, onStartScreensaver)
    return true
  }

  fun handleRemoteButtonKeyEvent(
    keyCode: Int,
    scanCode: Int,
    onStartScreensaver: () -> Unit = {},
  ): Boolean {
    if (hasBlockingDialogOpen()) return false
    val match =
      RemoteButtonDefaults.findMatchingBinding(
        bindings = settingsFlow.value.remoteButtonBindings,
        keyCode = keyCode,
        scanCode = scanCode,
      ) ?: return false
    if (match.actionType == RemoteButtonActionType.NONE) return false
    if (isBrightnessSliderOpen.value && match.actionType != RemoteButtonActionType.ADJUST_BRIGHTNESS) {
      return false
    }
    executeRemoteButtonAction(match, onStartScreensaver)
    return true
  }

  private fun executeRemoteButtonAction(
    binding: RemoteButtonBinding,
    onStartScreensaver: () -> Unit,
  ) {
    when (binding.actionType) {
      RemoteButtonActionType.NONE -> Unit
      RemoteButtonActionType.OPEN_CAMERA -> openCameraFullscreen()
      RemoteButtonActionType.BOOST_TV -> boostTvFromHome()
      RemoteButtonActionType.OPEN_APP -> {
        val app = uiState.value.allApps.firstOrNull { it.id == binding.targetId }
        if (app != null) onAppActivated(app)
        else showBanner("Приложение «${binding.targetLabel}» не найдено")
      }
      RemoteButtonActionType.OPEN_HDMI -> {
        val input = uiState.value.hdmiInputs.firstOrNull { it.id == binding.targetId }
        if (input != null) onHdmiInputClicked(input)
        else showBanner("Вход «${binding.targetLabel}» не найден")
      }
      RemoteButtonActionType.RUN_YANDEX_SCENARIO -> {
        val scenario =
          yandexSmartHomeState.value.scenarios.firstOrNull { it.id == binding.targetId }
        if (scenario != null) runYandexScenario(scenario)
        else showBanner("Сценарий «${binding.targetLabel}» не найден")
      }
      RemoteButtonActionType.TOGGLE_YANDEX_DEVICE -> {
        val existing = yandexSmartHomeState.value.devices.firstOrNull { it.id == binding.targetId }
        if (existing != null && existing.supportsOnOff) {
          val targetOn = !existing.isOn
          toggleYandexDevice(existing)
          showBanner("${existing.name}: ${if (targetOn) "включено" else "выключено"}")
        } else if (yandexSmartHomeService.hasToken()) {
          viewModelScope.launch {
            yandexSmartHomeService
              .fetchHomeInfo()
              .onSuccess { snapshot ->
                yandexSmartHomeState.value =
                  yandexSmartHomeState.value.copy(
                    hasToken = true,
                    rooms = snapshot.rooms,
                    devices = snapshot.devices,
                    scenarios = snapshot.scenarios,
                  )
                val device = snapshot.devices.firstOrNull { it.id == binding.targetId }
                if (device != null && device.supportsOnOff) {
                  val targetOn = !device.isOn
                  toggleYandexDevice(device)
                  showBanner("${device.name}: ${if (targetOn) "включено" else "выключено"}")
                } else {
                  showBanner("Устройство «${binding.targetLabel}» не найдено")
                }
              }
              .onFailure {
                showBanner("Не удалось подключиться к Умному дому")
              }
          }
        } else {
          showBanner("Умный дом Яндекс не настроен")
        }
      }
      RemoteButtonActionType.OPEN_YANDEX_HOME -> openYandexSmartHome()
      RemoteButtonActionType.OPEN_WEATHER -> selectTab(LauncherTab.WEATHER)
      RemoteButtonActionType.START_SCREENSAVER -> onStartScreensaver()
      RemoteButtonActionType.TOGGLE_MUTE -> toggleMusicMute()
      RemoteButtonActionType.ADJUST_BRIGHTNESS -> cycleOrOpenBrightnessSlider()
      RemoteButtonActionType.OPEN_SYSTEM_SETTINGS -> openSystemSettings()
    }
  }

  fun saveCarouselSettings(
    autoplayPreviews: Boolean,
    showTrailers: Boolean,
    randomCarouselVideos: Boolean,
    maxPreviews: Int,
  ) {
    viewModelScope.launch {
      val prevSettings = settingsFlow.value
      val trailersChanged = prevSettings.showTrailers != showTrailers
      val countChanged = prevSettings.maxPreviews != maxPreviews
      val randomChanged = prevSettings.randomCarouselVideos != randomCarouselVideos
      prefsRepo.updateAutoplayPreviews(autoplayPreviews)
      prefsRepo.updateShowTrailers(showTrailers)
      prefsRepo.updateRandomCarouselVideos(randomCarouselVideos)
      prefsRepo.updateMaxPreviews(maxPreviews)
      if (trailersChanged) {
        appRepo.clearPreviewCache()
      }
      scheduleSnapshotPersist()
      if (trailersChanged || countChanged || randomChanged) {
        val currentApp = allApps.value.find { it.id == (settledAppId.value ?: focusedAppId.value) }
        if (currentApp != null && !currentApp.isCamera) {
          isCarouselLoading.value = true
          activePreviews.value = emptyList()
          val requested = settingsFlow.value.appPreviewSources[currentApp.id]
          val loaded =
            try {
              appRepo.loadPreviewsForApp(
                app = currentApp,
                requestedSourceId = requested,
                maxCount = maxPreviews,
                forceRefresh = trailersChanged,
                showTrailers = showTrailers,
                randomVideos = randomCarouselVideos,
              )
            } catch (ce: CancellationException) {
              throw ce
            } catch (_: Throwable) {
              null
            }
          isCarouselLoading.value = false
          if (loaded != null && (settledAppId.value == currentApp.id || focusedAppId.value == currentApp.id)) {
            activePreviewSources.value = loaded.first
            activePreviewSourceId.value = loaded.second
            activePreviews.value = loaded.third
            scheduleCarouselPreload(loaded.third)
          }
        }
      }
    }
  }

  fun saveWeatherSettings(
    weatherCity: String,
    showWeatherTab: Boolean,
    animatedWeather: Boolean,
    newYearMode: Boolean,
  ) {
    viewModelScope.launch {
      prefsRepo.updateWeatherCity(weatherCity)
      prefsRepo.updateShowWeatherTab(showWeatherTab)
      prefsRepo.updateAnimatedWeather(animatedWeather)
      prefsRepo.updateNewYearMode(newYearMode)
      if (!showWeatherTab && activeTab.value == LauncherTab.WEATHER) {
        activeTab.value = LauncherTab.HOME
      }
    }
  }

  fun openCameraSettings() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isCameraSettingsOpen.value = true
    if (cameraPlaylist.value.isEmpty() && !isCameraPlaylistLoading.value) {
      probeCameraStream(force = false)
    }
  }

  fun closeCameraSettings() {
    isCameraSettingsOpen.value = false
  }

  fun saveCameraSettings(
    disableCamera: Boolean,
    cameraInsteadOfCarousel: Boolean,
  ) {
    viewModelScope.launch {
      prefsRepo.updateDisableCamera(disableCamera)
      prefsRepo.updateCameraInsteadOfCarousel(cameraInsteadOfCarousel)
      if (!disableCamera && cameraInsteadOfCarousel) {
        probeCameraStream(force = false)
      }
    }
  }

  fun openCameraSelection() {
    isCameraSelectionOpen.value = true
    if (cameraPlaylist.value.isEmpty() || cameraPlaylistError.value != null) {
      probeCameraStream(force = true)
    }
  }

  fun closeCameraSelection() {
    isCameraSelectionOpen.value = false
  }

  fun refreshCameraPlaylist() {
    probeCameraStream(force = true)
  }

  fun toggleCameraSelection(cameraId: String) {
    viewModelScope.launch {
      prefsRepo.toggleSelectedCamera(cameraId)
    }
  }

  fun openCameraReorder() {
    isCameraReorderOpen.value = true
    if (cameraPlaylist.value.isEmpty() || cameraPlaylistError.value != null) {
      probeCameraStream(force = true)
    }
  }

  fun closeCameraReorder() {
    isCameraReorderOpen.value = false
  }

  fun moveSelectedCamera(cameraId: String, delta: Int) {
    val currentSettings = settingsFlow.value
    val currentList = resolveSelectedCameras(cameraPlaylist.value, currentSettings)
    if (currentList.size < 2) return
    val idx = currentList.indexOfFirst { it.id == cameraId }
    val newIdx = idx + delta
    if (idx !in currentList.indices || newIdx !in currentList.indices) return

    val activeId = currentList.getOrNull(activeCameraIndex.value.coerceIn(0, currentList.lastIndex))?.id
    val mutableIds = currentList.map { it.id }.toMutableList()
    val moved = mutableIds.removeAt(idx)
    mutableIds.add(newIdx, moved)

    if (activeId != null) {
      val updatedActiveIdx = mutableIds.indexOf(activeId)
      if (updatedActiveIdx >= 0) {
        activeCameraIndex.value = updatedActiveIdx
      }
    }
    viewModelScope.launch {
      prefsRepo.setSelectedCameraIds(mutableIds)
    }
  }

  fun openAppearance() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    isAppearanceOpen.value = true
  }

  fun closeAppearance() {
    isAppearanceOpen.value = false
  }

  fun openThemes() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isWallpaperOpen.value = false
    isThemesOpen.value = true
  }

  fun closeThemes() {
    isThemesOpen.value = false
  }

  fun openWallpaperSettings() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = true
  }

  fun closeWallpaperSettings() {
    isWallpaperOpen.value = false
  }

  fun setThemeId(themeId: String) {
    viewModelScope.launch {
      prefsRepo.updateThemeId(themeId)
      showBanner("Тема оформления обновлена")
    }
  }

  fun setLayoutThemeId(layoutThemeId: String) {
    viewModelScope.launch {
      prefsRepo.updateLayoutThemeId(layoutThemeId)
      scheduleSnapshotPersist()
      val label = com.example.ui.theme.layoutThemeForId(layoutThemeId).displayName
      showBanner("Тема «$label» применена")
    }
  }

  fun setMacOsWallpaperMode(modeId: String) {
    viewModelScope.launch {
      prefsRepo.updateMacOsWallpaperMode(modeId)
      scheduleSnapshotPersist()
      val label = com.example.model.MacOsWallpaperMode.fromId(modeId).label
      showBanner("Обои: $label")
    }
  }

  fun setMacOsStaticWallpaperId(presetId: String) {
    viewModelScope.launch {
      prefsRepo.updateMacOsStaticWallpaperId(presetId)
      prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.STATIC.id)
      scheduleSnapshotPersist()
      val label = com.example.model.MacOsStaticWallpaper.fromId(presetId).label
      showBanner("Обои: $label")
    }
  }

  fun setMacOsLiveWallpaperId(presetId: String) {
    viewModelScope.launch {
      prefsRepo.updateMacOsLiveWallpaperId(presetId)
      prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.LIVE.id)
      scheduleSnapshotPersist()
      val label = com.example.model.MacOsLiveWallpaper.fromId(presetId).label
      showBanner("Живые обои: $label")
    }
  }

  fun setMacOsRandomWallpaperCategory(categoryId: String) {
    viewModelScope.launch {
      prefsRepo.updateMacOsRandomWallpaperCategory(categoryId)
      prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.AMBIENT.id)
      scheduleSnapshotPersist()
      val label = com.example.model.MacOsRandomWallpaperCategory.fromId(categoryId).label
      showBanner("Рандомные обои: $label")
    }
  }

  fun setScreensaverEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.updateScreensaverEnabled(enabled)
      showBanner(if (enabled) "Скринсейвер включён" else "Скринсейвер выключен")
    }
  }

  fun setScreensaverTimeoutMinutes(minutes: Int) {
    viewModelScope.launch {
      prefsRepo.updateScreensaverTimeoutMinutes(minutes)
      showBanner("Скринсейвер: через $minutes мин")
    }
  }

  fun setScreensaverSlideIntervalSeconds(seconds: Int) {
    viewModelScope.launch {
      prefsRepo.updateScreensaverSlideIntervalSeconds(seconds)
      showBanner("Смена фото: каждые $seconds сек")
    }
  }

  fun setScreensaverShowClockWeather(show: Boolean) {
    viewModelScope.launch {
      prefsRepo.updateScreensaverShowClockWeather(show)
    }
  }

  fun setMacOsRandomWallpaperSelection(categoryId: String, selectedUrls: Set<String>) {
    viewModelScope.launch {
      val cat = com.example.model.MacOsRandomWallpaperCategory.fromId(categoryId)
      if (cat == com.example.model.MacOsRandomWallpaperCategory.AUTO) return@launch
      val allUrls =
        com.example.model.RandomWallpaperCatalog.urlsForCategory(
          category = cat,
          customPools = settingsFlow.value.macOsRandomWallpaperPools,
        ).toSet()
      val normalized = if (selectedUrls.size >= allUrls.size) emptySet() else selectedUrls
      prefsRepo.updateMacOsRandomWallpaperSelection(categoryId, normalized)
      prefsRepo.updateMacOsRandomWallpaperCategory(categoryId)
      prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.AMBIENT.id)
      val label = cat.label
      val count = if (normalized.isEmpty()) allUrls.size else normalized.size
      showBanner("$label: выбрано $count из ${allUrls.size} обоев")
    }
  }

  fun saveAutoRandomWallpaperSelections(selectedByCategory: Map<String, Set<String>>) {
    viewModelScope.launch {
      val pools = settingsFlow.value.macOsRandomWallpaperPools
      val normalizedUpdates = LinkedHashMap<String, Set<String>>()
      var totalActive = 0
      var totalAll = 0
      for (cat in com.example.model.MacOsRandomWallpaperCategory.contentCategories) {
        val allUrls =
          com.example.model.RandomWallpaperCatalog.urlsForCategory(
            category = cat,
            customPools = pools,
          ).toSet()
        totalAll += allUrls.size
        val incoming = selectedByCategory[cat.id]?.filter { allUrls.contains(it) }?.toSet()
        val normalized =
          when {
            incoming == null || incoming.isEmpty() || incoming.size >= allUrls.size -> emptySet()
            else -> incoming
          }
        normalizedUpdates[cat.id] = normalized
        totalActive += if (normalized.isEmpty()) allUrls.size else normalized.size
      }
      prefsRepo.updateMacOsRandomWallpaperSelectionsBatch(normalizedUpdates)
      prefsRepo.updateMacOsRandomWallpaperCategory(com.example.model.MacOsRandomWallpaperCategory.AUTO.id)
      prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.AMBIENT.id)
      showBanner("Авто: активно $totalActive из $totalAll обоев")
    }
  }

  fun refreshAllRandomWallpapers() {
    if (isRefreshingRandomWallpapers.value) return
    viewModelScope.launch {
      isRefreshingRandomWallpapers.value = true
      try {
        val currentPools = settingsFlow.value.macOsRandomWallpaperPools
        val existingCategoryUrls =
          com.example.model.MacOsRandomWallpaperCategory.contentCategories.flatMap { cat ->
            com.example.model.RandomWallpaperCatalog.urlsForCategory(cat, currentPools)
          }
        val priorSeen = prefsRepo.getMacOsRandomWallpaperSeenUrls()
        val excluded = LinkedHashSet<String>(existingCategoryUrls.size + priorSeen.size)
        excluded.addAll(existingCategoryUrls)
        excluded.addAll(priorSeen)

        val freshPools =
          com.example.model.RandomWallpaperRefreshService.fetchFreshPools(excludedUrls = excluded)
        if (freshPools == null) {
          showBanner("Не удалось обновить обои — проверьте подключение к интернету")
          return@launch
        }

        val updatedSeen = LinkedHashSet<String>(priorSeen)
        updatedSeen.addAll(existingCategoryUrls)
        freshPools.values.forEach { updatedSeen.addAll(it) }

        prefsRepo.applyRefreshedRandomWallpapers(
          newPools = freshPools,
          updatedSeenUrls = updatedSeen.toList(),
        )
        com.example.ui.components.clearRandomWallpaperMemoryCache()
        prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.AMBIENT.id)
        randomWallpaperRefreshTick.value++
        scheduleSnapshotPersist()
        val totalLoaded = freshPools.values.sumOf { it.size }
        showBanner("Обои всех категорий обновлены ($totalLoaded новых фото)")
      } finally {
        isRefreshingRandomWallpapers.value = false
      }
    }
  }

  fun refreshRandomWallpaperCategory(categoryId: String) {
    if (isRefreshingRandomWallpapers.value) return
    val category =
      com.example.model.MacOsRandomWallpaperCategory.contentCategories.firstOrNull {
        it.id == categoryId
      } ?: return
    viewModelScope.launch {
      isRefreshingRandomWallpapers.value = true
      try {
        val currentPools = settingsFlow.value.macOsRandomWallpaperPools
        val existingCategoryUrls =
          com.example.model.RandomWallpaperCatalog.urlsForCategory(category, currentPools)
        val priorSeen = prefsRepo.getMacOsRandomWallpaperSeenUrls()
        val excluded = LinkedHashSet<String>(existingCategoryUrls.size + priorSeen.size)
        excluded.addAll(existingCategoryUrls)
        excluded.addAll(priorSeen)

        val freshPool =
          com.example.model.RandomWallpaperRefreshService.fetchFreshPoolForCategory(
            category = category,
            excludedUrls = excluded,
          )
        if (freshPool == null || freshPool.isEmpty()) {
          showBanner("Не удалось обновить «${category.label}» — проверьте подключение к интернету")
          return@launch
        }

        val updatedSeen = LinkedHashSet<String>(priorSeen)
        updatedSeen.addAll(existingCategoryUrls)
        updatedSeen.addAll(freshPool)

        prefsRepo.applyRefreshedCategoryWallpapers(
          categoryId = category.id,
          newPool = freshPool,
          updatedSeenUrls = updatedSeen.toList(),
        )
        com.example.ui.components.clearRandomWallpaperMemoryCache()
        prefsRepo.updateMacOsWallpaperMode(com.example.model.MacOsWallpaperMode.AMBIENT.id)
        randomWallpaperRefreshTick.value++
        scheduleSnapshotPersist()
        showBanner("Категория «${category.label}» обновлена (${freshPool.size} новых фото)")
      } finally {
        isRefreshingRandomWallpapers.value = false
      }
    }
  }

  fun playNavSound(event: NavSoundEvent) {
    val s = settingsFlow.value
    navSoundManager.play(
      event = event,
      layoutThemeId = s.layoutThemeId,
      muted = s.muteNavSound,
      volumePercent = s.navSoundVolume,
    )
  }

  fun previewNavSound(volumePercent: Int) {
    val s = settingsFlow.value
    navSoundManager.play(
      event = NavSoundEvent.CONFIRM,
      layoutThemeId = s.layoutThemeId,
      muted = false,
      volumePercent = volumePercent,
    )
  }

  fun openNetworkDiagnostics() {
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    val conn = diagnosticsService.readConnectionInfo()
    diagnosticsState.value =
      diagnosticsState.value.copy(
        isOpen = true,
        connectionInfo = conn,
        camerasDisabled = settingsFlow.value.disableCamera,
      )
    runNetworkDiagnostics()
  }

  fun closeNetworkDiagnostics() {
    diagnosticsJob?.cancel()
    diagnosticsJob = null
    diagnosticsState.value =
      diagnosticsState.value.copy(
        isOpen = false,
        isRunning = false,
        liveSpeedMbps = null,
        phaseLabel = "",
      )
  }

  fun refreshHomeSystemStats() {
    val current = systemMonitorState.value
    if (current.isCleaningRam || current.isClearingCovers) return
    if (systemMonitorJob?.isActive == true) return
    systemMonitorJob =
      viewModelScope.launch {
        val snap =
          withContext(Dispatchers.IO) {
            systemMonitorService.readSnapshot(includeCacheSizes = false)
          }
        systemMonitorState.value =
          systemMonitorState.value.copy(
            snapshot = snap,
            lastUpdatedLabel = systemMonitorService.currentTimeLabel(),
          )
      }
  }

  fun boostTvFromHome() {
    val current = systemMonitorState.value
    if (current.isCleaningRam || current.isClearingCovers) return
    systemMonitorJob?.cancel()
    systemMonitorState.value =
      current.copy(isCleaningRam = true, lastResultMessage = null, lastResultIsWarning = false)
    systemMonitorJob =
      viewModelScope.launch {
        val ramResult = systemMonitorService.freeBackgroundRam(includeCacheSizesInResult = false)
        val totalFreed = ramResult.freedBytes + ramResult.cleanedTempBytes
        systemMonitorState.value =
          systemMonitorState.value.copy(
            snapshot = ramResult.snapshot,
            isCleaningRam = false,
            isClearingCovers = false,
            lastUpdatedLabel = systemMonitorService.currentTimeLabel(),
            homeBoostCompleteTick = systemMonitorState.value.homeBoostCompleteTick + 1,
            lastHomeBoostFreedBytes = totalFreed,
          )
        scheduleSnapshotPersist()
      }
  }

  fun openYandexSmartHome() {
    closeNetworkDiagnostics()
    isSettingsOpen.value = false
    isWeatherSettingsOpen.value = false
    isCameraSettingsOpen.value = false
    isAppearanceOpen.value = false
    isThemesOpen.value = false
    isWallpaperOpen.value = false
    val hasToken = yandexSmartHomeService.hasToken()
    yandexSmartHomeState.value =
      yandexSmartHomeState.value.copy(
        isOpen = true,
        hasToken = hasToken,
        showTokenSetup = !hasToken,
        statusMessage = null,
        statusIsError = false,
      )
    if (hasToken) {
      refreshYandexSmartHome()
    }
  }

  fun closeYandexSmartHome() {
    yandexSmartHomeJob?.cancel()
    yandexSmartHomeJob = null
    if (yandexSmartHomeState.value.isOpen) {
      yandexSmartHomeState.value =
        yandexSmartHomeState.value.copy(
          isOpen = false,
          showTokenSetup = false,
          isLoading = false,
          runningScenarioId = null,
        )
    }
  }

  fun openYandexTokenSetup() {
    yandexSmartHomeState.value =
      yandexSmartHomeState.value.copy(
        showTokenSetup = true,
        statusMessage = null,
        statusIsError = false,
      )
  }

  fun cancelYandexTokenSetup() {
    yandexSmartHomeState.value =
      yandexSmartHomeState.value.copy(
        showTokenSetup = false,
        statusMessage = null,
        statusIsError = false,
      )
  }

  fun saveYandexTokenAndLoad(rawToken: String) {
    val cleaned = YandexSmartHomeService.sanitizeToken(rawToken)
    if (cleaned.isBlank()) {
      yandexSmartHomeState.value =
        yandexSmartHomeState.value.copy(
          statusMessage = "Введите OAuth-токен Яндекса",
          statusIsError = true,
        )
      return
    }
    if (YandexSmartHomeService.isLikelyClientId(cleaned)) {
      yandexSmartHomeState.value =
        yandexSmartHomeState.value.copy(
          isLoading = false,
          statusMessage =
            "Вы ввели ClientID приложения (32 символа), а не OAuth-токен (он начинается с y0_). Откройте в браузере:\n${YandexSmartHomeService.oauthAuthorizeUrl(cleaned)}\nи вставьте сюда токен y0_... (или всю ссылку после входа).",
          statusIsError = true,
        )
      return
    }
    yandexSmartHomeJob?.cancel()
    yandexSmartHomeState.value =
      yandexSmartHomeState.value.copy(
        isLoading = true,
        statusMessage = null,
        statusIsError = false,
      )
    yandexSmartHomeJob =
      viewModelScope.launch {
        val result = yandexSmartHomeService.fetchHomeInfo(tokenOverride = cleaned)
        result
          .onSuccess { snap ->
            val saved = yandexSmartHomeService.saveToken(cleaned)
            yandexSmartHomeState.value =
              yandexSmartHomeState.value.copy(
                hasToken = saved,
                showTokenSetup = !saved,
                isLoading = false,
                rooms = snap.rooms,
                devices = snap.devices,
                scenarios = snap.scenarios,
                selectedRoomId = null,
                statusMessage =
                  if (saved) "Подключено • устройств: ${snap.devices.size}"
                  else "Не удалось безопасно сохранить токен на устройстве",
                statusIsError = !saved,
                lastUpdatedLabel = yandexSmartHomeService.currentTimeLabel(),
              )
          }
          .onFailure { err ->
            yandexSmartHomeState.value =
              yandexSmartHomeState.value.copy(
                isLoading = false,
                statusMessage = err.message ?: "Не удалось подключиться к Яндексу",
                statusIsError = true,
              )
          }
      }
  }

  fun clearYandexToken() {
    yandexSmartHomeJob?.cancel()
    yandexSmartHomeService.clearToken()
    yandexSmartHomeState.value =
      YandexSmartHomeState(
        isOpen = true,
        hasToken = false,
        showTokenSetup = true,
        statusMessage = "Аккаунт отключён, токен удалён",
        statusIsError = false,
      )
  }

  fun refreshYandexSmartHome() = refreshYandexSmartHome(silent = false)

  fun refreshYandexSmartHome(silent: Boolean) {
    if (!yandexSmartHomeService.hasToken()) {
      if (!silent) {
        yandexSmartHomeState.value =
          yandexSmartHomeState.value.copy(hasToken = false, showTokenSetup = true)
      }
      return
    }
    if (silent && (yandexSmartHomeState.value.isLoading || yandexSmartHomeState.value.busyDeviceIds.isNotEmpty())) {
      return
    }
    if (!NetworkReadinessMonitor.isNetworkValidated.value) {
      pendingYandexRefreshOnNetwork.set(true)
      if (!silent) {
        yandexSmartHomeState.value =
          yandexSmartHomeState.value.copy(
            isLoading = false,
            statusMessage = "Ожидание подключения к сети…",
            statusIsError = false,
          )
      }
      return
    }
    pendingYandexRefreshOnNetwork.set(false)
    if (!silent) {
      yandexSmartHomeJob?.cancel()
      yandexSmartHomeState.value =
        yandexSmartHomeState.value.copy(
          isLoading = true,
          statusMessage = null,
          statusIsError = false,
        )
    }
    yandexSmartHomeJob =
      viewModelScope.launch {
        val result = yandexSmartHomeService.fetchHomeInfo()
        result
          .onSuccess { snap ->
            val current = yandexSmartHomeState.value
            val currentRoom = current.selectedRoomId
            val validRoom =
              if (currentRoom != null && snap.rooms.any { it.id == currentRoom }) currentRoom
              else null
            // Preserve optimistic state for any device still mid-toggle to prevent visual flicker
            val busyIds = current.busyDeviceIds
            val mergedDevices =
              if (busyIds.isEmpty()) snap.devices
              else {
                val localById = current.devices.associateBy { it.id }
                snap.devices.map { remote ->
                  if (busyIds.contains(remote.id)) localById[remote.id] ?: remote else remote
                }
              }
            yandexSmartHomeState.value =
              current.copy(
                isLoading = false,
                rooms = snap.rooms,
                devices = mergedDevices,
                scenarios = snap.scenarios,
                selectedRoomId = validRoom,
                statusMessage = null,
                statusIsError = false,
                lastUpdatedLabel = yandexSmartHomeService.currentTimeLabel(),
              )
            scheduleSnapshotPersist()
          }
          .onFailure { err ->
            val current = yandexSmartHomeState.value
            if (!silent) {
              yandexSmartHomeState.value =
                current.copy(
                  isLoading = false,
                  statusMessage = err.message ?: "Не удалось обновить список устройств",
                  statusIsError = true,
                )
            } else if (current.devices.isNotEmpty()) {
              // Keep cached cards visible and show a quiet offline pill until the next successful sync
              yandexSmartHomeState.value =
                current.copy(
                  isLoading = false,
                  statusMessage = err.message ?: "Нет связи",
                  statusIsError = true,
                )
            }
          }
      }
  }

  fun selectYandexRoom(roomId: String?) {
    yandexSmartHomeState.value = yandexSmartHomeState.value.copy(selectedRoomId = roomId)
  }

  fun toggleYandexDevice(device: YandexSmartDevice) {
    if (!device.supportsOnOff) return
    val current = yandexSmartHomeState.value
    if (current.busyDeviceIds.contains(device.id)) return
    val targetOn = !device.isOn
    yandexSmartHomeState.value =
      current.copy(
        busyDeviceIds = current.busyDeviceIds + device.id,
        devices = current.devices.map { if (it.id == device.id) it.copy(isOn = targetOn) else it },
        statusMessage = null,
        statusIsError = false,
      )
    viewModelScope.launch {
      val res = yandexSmartHomeService.setDeviceOnOff(device.id, targetOn)
      val latest = yandexSmartHomeState.value
      res
        .onSuccess {
          yandexSmartHomeState.value =
            latest.copy(
              busyDeviceIds = latest.busyDeviceIds - device.id,
              statusMessage = "${device.name}: ${if (targetOn) "включено" else "выключено"}",
              statusIsError = false,
            )
          delay(1_800L)
          refreshYandexSmartHome(silent = true)
        }
        .onFailure { err ->
          yandexSmartHomeState.value =
            latest.copy(
              busyDeviceIds = latest.busyDeviceIds - device.id,
              devices = latest.devices.map { if (it.id == device.id) it.copy(isOn = device.isOn) else it },
              statusMessage = "${device.name}: ${err.message ?: "ошибка управления"}",
              statusIsError = true,
            )
        }
    }
  }

  fun setYandexDeviceBrightness(device: YandexSmartDevice, percent: Int) {
    if (!device.supportsBrightness) return
    val clamped = percent.coerceIn(device.brightnessMin, device.brightnessMax)
    val current = yandexSmartHomeState.value
    if (current.busyDeviceIds.contains(device.id)) return
    val prevBrightness = device.brightnessPercent
    yandexSmartHomeState.value =
      current.copy(
        busyDeviceIds = current.busyDeviceIds + device.id,
        devices =
          current.devices.map {
            if (it.id == device.id) it.copy(brightnessPercent = clamped) else it
          },
        statusMessage = null,
        statusIsError = false,
      )
    viewModelScope.launch {
      val res = yandexSmartHomeService.setDeviceBrightness(device.id, clamped)
      val latest = yandexSmartHomeState.value
      res
        .onSuccess {
          yandexSmartHomeState.value =
            latest.copy(
              busyDeviceIds = latest.busyDeviceIds - device.id,
              statusMessage = "${device.name}: яркость $clamped%",
              statusIsError = false,
            )
        }
        .onFailure { err ->
          yandexSmartHomeState.value =
            latest.copy(
              busyDeviceIds = latest.busyDeviceIds - device.id,
              devices =
                latest.devices.map {
                  if (it.id == device.id) it.copy(brightnessPercent = prevBrightness) else it
                },
              statusMessage = "${device.name}: ${err.message ?: "ошибка яркости"}",
              statusIsError = true,
            )
        }
    }
  }

  fun runYandexScenario(scenario: YandexScenario) {
    val current = yandexSmartHomeState.value
    if (current.runningScenarioId != null) return
    yandexSmartHomeState.value =
      current.copy(
        runningScenarioId = scenario.id,
        statusMessage = null,
        statusIsError = false,
      )
    viewModelScope.launch {
      val res = yandexSmartHomeService.runScenario(scenario.id)
      val latest = yandexSmartHomeState.value
      res
        .onSuccess {
          yandexSmartHomeState.value =
            latest.copy(
              runningScenarioId = null,
              statusMessage = "Сценарий «${scenario.name}» запущен",
              statusIsError = false,
            )
        }
        .onFailure { err ->
          yandexSmartHomeState.value =
            latest.copy(
              runningScenarioId = null,
              statusMessage = "«${scenario.name}»: ${err.message ?: "не удалось запустить"}",
              statusIsError = true,
            )
        }
    }
  }

  fun runNetworkDiagnostics() {
    diagnosticsJob?.cancel()
    diagnosticsJob =
      viewModelScope.launch {
        val currentSettings = settingsFlow.value
        val conn = withContext(Dispatchers.IO) { diagnosticsService.readConnectionInfo() }
        val camerasDisabled = currentSettings.disableCamera
        val initialSelected =
          if (camerasDisabled) emptyList()
          else resolveSelectedCameras(cameraPlaylist.value, currentSettings)

        diagnosticsState.value =
          DiagnosticsState(
            isOpen = true,
            isRunning = true,
            phaseLabel = "Проверка соединения и пинга…",
            progressFraction = 0.08f,
            connectionInfo = conn,
            camerasDisabled = camerasDisabled,
            cameraStatuses =
              initialSelected.map {
                CameraStatusItem(id = it.id, title = it.title, status = CameraCheckStatus.PENDING)
              },
            lastUpdatedLabel = diagnosticsState.value.lastUpdatedLabel,
          )

        var networkErr: String? = null
        var pingMs: Long? = null
        var finalMbps: Double? = null
        var totalBytes = 0L

        if (!conn.isConnected) {
          networkErr = "Нет подключения к интернету"
        } else {
          pingMs = diagnosticsService.measurePingMs()
          diagnosticsState.value =
            diagnosticsState.value.copy(
              pingMs = pingMs,
              phaseLabel = "Измерение скорости загрузки…",
              progressFraction = 0.18f,
            )

          val speedResult =
            diagnosticsService.measureDownloadSpeed { frac, liveMbps, bytes ->
              diagnosticsState.value =
                diagnosticsState.value.copy(
                  liveSpeedMbps = liveMbps,
                  testedBytes = bytes,
                  progressFraction = (0.18f + frac * 0.52f).coerceIn(0.18f, 0.72f),
                )
            }
          speedResult
            .onSuccess { (mbps, bytes) ->
              finalMbps = mbps
              totalBytes = bytes
            }
            .onFailure {
              networkErr = "Не удалось измерить скорость (сервер недоступен)"
            }
          diagnosticsState.value =
            diagnosticsState.value.copy(
              downloadMbps = finalMbps,
              liveSpeedMbps = null,
              testedBytes = totalBytes,
              networkError = networkErr,
              progressFraction = 0.74f,
            )
        }

        if (!camerasDisabled) {
          diagnosticsState.value =
            diagnosticsState.value.copy(
              phaseLabel = "Проверка доступности камер…",
              progressFraction = 0.78f,
            )
          val camerasToCheck =
            if (initialSelected.isNotEmpty()) {
              initialSelected
            } else {
              val fetched =
                runCatching { appRepo.probeCameraPlaylist(currentSettings.cameraUrl).entries }
                  .getOrDefault(emptyList())
              if (fetched.isNotEmpty()) {
                cameraPlaylist.value = fetched
              }
              resolveSelectedCameras(fetched, currentSettings)
            }

          if (camerasToCheck.isNotEmpty()) {
            val statusMap = LinkedHashMap<String, CameraStatusItem>()
            camerasToCheck.forEach {
              statusMap[it.id] =
                CameraStatusItem(id = it.id, title = it.title, status = CameraCheckStatus.PENDING)
            }
            diagnosticsState.value =
              diagnosticsState.value.copy(cameraStatuses = statusMap.values.toList())

            diagnosticsService.checkCamerasStatus(camerasToCheck) { updated ->
              synchronized(statusMap) {
                statusMap[updated.id] = updated
                val snapshot = statusMap.values.toList()
                val doneCount =
                  snapshot.count {
                    it.status == CameraCheckStatus.ONLINE ||
                      it.status == CameraCheckStatus.SLOW ||
                      it.status == CameraCheckStatus.OFFLINE
                  }
                val camProgress =
                  0.78f + (doneCount.toFloat() / snapshot.size.coerceAtLeast(1)) * 0.22f
                diagnosticsState.value =
                  diagnosticsState.value.copy(
                    cameraStatuses = snapshot,
                    progressFraction = camProgress.coerceIn(0.78f, 1f),
                  )
              }
            }
          }
        }

        diagnosticsState.value =
          diagnosticsState.value.copy(
            isRunning = false,
            phaseLabel = "",
            progressFraction = 1f,
            liveSpeedMbps = null,
            networkError = networkErr,
            lastUpdatedLabel = diagnosticsService.currentTimeLabel(),
          )
      }
  }

  fun saveSettings(
    showFpsCounter: Boolean,
    muteNavSound: Boolean,
    navSoundVolume: Int,
  ) {
    viewModelScope.launch {
      prefsRepo.updateShowFpsCounter(showFpsCounter)
      prefsRepo.updateMuteNavSound(muteNavSound)
      prefsRepo.updateNavSoundVolume(navSoundVolume)
      scheduleSnapshotPersist()
    }
  }

  private fun checkGithubUpdateOnStartup() {
    githubCheckJob?.cancel()
    githubCheckJob =
      viewModelScope.launch {
        // Allow home UI and Wi-Fi monitor to settle first
        delay(850L)
        val cached = cachedGithubBuild.value ?: settingsFlow.value.cachedGithubBuild
        if (cached != null &&
          cached != BuildConfig.VERSION_CODE &&
          dismissedUpdatePromptBuild != cached &&
          appUpdatePhase.value is AppUpdatePhase.Idle &&
          !hasBlockingDialogOpen()
        ) {
          appUpdatePhase.value =
            AppUpdatePhase.UpdateAvailablePrompt(
              currentBuild = BuildConfig.VERSION_CODE,
              remoteBuild = cached,
            )
        }

        val live = refreshAndCacheGithubBuild(showSpinner = false)
        if (live != null) {
          if (live != BuildConfig.VERSION_CODE) {
            if (dismissedUpdatePromptBuild != live &&
              (appUpdatePhase.value is AppUpdatePhase.Idle ||
                appUpdatePhase.value is AppUpdatePhase.UpdateAvailablePrompt) &&
              !hasBlockingDialogOpen()
            ) {
              appUpdatePhase.value =
                AppUpdatePhase.UpdateAvailablePrompt(
                  currentBuild = BuildConfig.VERSION_CODE,
                  remoteBuild = live,
                )
            }
          } else if (appUpdatePhase.value is AppUpdatePhase.UpdateAvailablePrompt) {
            appUpdatePhase.value = AppUpdatePhase.Idle
          }
        }
      }
  }

  private fun hasBlockingDialogOpen(): Boolean =
    isCameraFullscreen.value ||
      fullscreenPreview.value != null ||
      configuringTileApp.value != null ||
      contextMenuApp.value != null ||
      configuringHdmiInput.value != null ||
      isSettingsOpen.value ||
      isWeatherSettingsOpen.value ||
      isCarouselSettingsOpen.value ||
      isRemoteButtonsSettingsOpen.value ||
      isCameraSettingsOpen.value ||
      isCameraSelectionOpen.value ||
      isCameraReorderOpen.value ||
      isAppearanceOpen.value ||
      isThemesOpen.value ||
      isWallpaperOpen.value ||
      isAddTileDialogOpen.value ||
      isAboutOpen.value ||
      diagnosticsState.value.isOpen ||
      systemMonitorState.value.isOpen ||
      yandexSmartHomeState.value.isOpen

  private suspend fun refreshAndCacheGithubBuild(showSpinner: Boolean): Int? {
    if (showSpinner) isCheckingGithubBuild.value = true
    val fetched = fetchRemoteGithubBuild()
    if (showSpinner) isCheckingGithubBuild.value = false
    lastGithubCheckMs = System.currentTimeMillis()
    if (fetched != null && fetched > 0) {
      cachedGithubBuild.value = fetched
      prefsRepo.updateCachedGithubBuild(fetched)
      scheduleSnapshotPersist()
    }
    return fetched
  }

  private suspend fun fetchRemoteGithubBuild(): Int? =
    withContext(Dispatchers.IO) {
      val client =
        com.example.data.SharedHttpClient.base
          .newBuilder()
          .connectTimeout(3, TimeUnit.SECONDS)
          .readTimeout(4, TimeUnit.SECONDS)
          .writeTimeout(4, TimeUnit.SECONDS)
          .retryOnConnectionFailure(true)
          .followRedirects(true)
          .followSslRedirects(true)
          .build()

      // 1) Primary HTML/text check at release page
      val releasePageBuild =
        runCatching {
          val req =
            Request.Builder()
              .url(GITHUB_BUILD_INFO_URL)
              .header("User-Agent", "ViturTV-Updater/1.0")
              .get()
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body?.string().orEmpty()
            parseGithubBuildNumber(body)
          }
        }.getOrNull()
      if (releasePageBuild != null) return@withContext releasePageBuild

      // 2) Fallback: GitHub Releases API JSON body
      val apiBuild =
        runCatching {
          val req =
            Request.Builder()
              .url(GITHUB_BUILD_API_URL)
              .header("User-Agent", "ViturTV-Updater/1.0")
              .header("Accept", "application/vnd.github+json")
              .get()
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            val raw = resp.body?.string().orEmpty()
            val releaseBody = runCatching { JSONObject(raw).optString("body", raw) }.getOrDefault(raw)
            parseGithubBuildNumber(releaseBody) ?: parseGithubBuildNumber(raw)
          }
        }.getOrNull()
      if (apiBuild != null) return@withContext apiBuild

      // 3) Fallback: Raw README on main/master
      for (readmeUrl in listOf(GITHUB_README_MAIN_URL, GITHUB_README_MASTER_URL)) {
        val readmeBuild =
          runCatching {
            val req =
              Request.Builder()
                .url(readmeUrl)
                .header("User-Agent", "ViturTV-Updater/1.0")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) return@runCatching null
              parseGithubBuildNumber(resp.body?.string().orEmpty())
            }
          }.getOrNull()
        if (readmeBuild != null) return@withContext readmeBuild
      }
      null
    }

  fun checkGithubAndForceUpdate() {
    isAboutOpen.value = false
    updateJob?.cancel()
    appUpdatePhase.value = AppUpdatePhase.Checking
    updateJob =
      viewModelScope.launch {
        val remote = refreshAndCacheGithubBuild(showSpinner = true)
        if (remote == null) {
          appUpdatePhase.value =
            AppUpdatePhase.Error(
              message = "Не удалось проверить сборку на GitHub (ожидается формат «Сборка: X»).",
              fromVersionCheck = true,
            )
          return@launch
        }
        if (remote == BuildConfig.VERSION_CODE) {
          appUpdatePhase.value =
            AppUpdatePhase.UpToDate(
              currentBuild = BuildConfig.VERSION_CODE,
              remoteBuild = remote,
            )
        } else {
          startForceUpdate()
        }
      }
  }

  fun postponeAvailableUpdate() {
    val currentPhase = appUpdatePhase.value
    if (currentPhase is AppUpdatePhase.UpdateAvailablePrompt) {
      dismissedUpdatePromptBuild = currentPhase.remoteBuild
    }
    appUpdatePhase.value = AppUpdatePhase.Idle
  }

  fun startForceUpdate() {
    isAboutOpen.value = false
    updateJob?.cancel()
    appUpdatePhase.value = AppUpdatePhase.Downloading(0, 0L, 0L)
    val app = getApplication<Application>()
    updateJob =
      viewModelScope.launch(Dispatchers.IO) {
        try {
          val updatesDir = File(app.cacheDir, "updates").apply { mkdirs() }
          val partFile = File(updatesDir, "ViturTV-update.apk.part")
          val finalFile = File(updatesDir, "ViturTV-update.apk")
          if (partFile.exists()) partFile.delete()

          val client =
            OkHttpClient.Builder()
              .connectTimeout(20, TimeUnit.SECONDS)
              .readTimeout(60, TimeUnit.SECONDS)
              .followRedirects(true)
              .followSslRedirects(true)
              .build()

          val request =
            Request.Builder()
              .url(FORCE_UPDATE_APK_URL)
              .header("User-Agent", "ViturTV-Updater/1.0")
              .get()
              .build()

          client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
              appUpdatePhase.value =
                AppUpdatePhase.Error("Сервер вернул ошибку HTTP ${response.code}")
              return@launch
            }
            val body =
              response.body
                ?: run {
                  appUpdatePhase.value = AppUpdatePhase.Error("Пустой ответ при загрузке APK")
                  return@launch
                }
            val totalBytes = body.contentLength()
            var downloadedBytes = 0L
            var lastUiReportMs = 0L
            body.byteStream().use { input ->
              partFile.outputStream().use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                  val read = input.read(buffer)
                  if (read < 0) break
                  output.write(buffer, 0, read)
                  downloadedBytes += read
                  val now = System.currentTimeMillis()
                  if (now - lastUiReportMs >= 120L) {
                    lastUiReportMs = now
                    val pct =
                      if (totalBytes > 0L) {
                        ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                      } else {
                        0
                      }
                    appUpdatePhase.value = AppUpdatePhase.Downloading(pct, downloadedBytes, totalBytes)
                  }
                }
                output.flush()
              }
            }
            if (downloadedBytes <= 0L) {
              appUpdatePhase.value = AppUpdatePhase.Error("Загружен пустой файл обновления")
              return@launch
            }
            val headerBytes = ByteArray(64)
            runCatching {
              partFile.inputStream().use { it.read(headerBytes) }
            }
            val headerString = String(headerBytes, Charsets.UTF_8).lowercase()
            if (headerString.contains("<!doctype") || headerString.contains("<html") || headerString.contains("404 not found")) {
              partFile.delete()
              appUpdatePhase.value = AppUpdatePhase.Error("Сервер не вернул APK (ошибка 404 или HTML страница)")
              return@launch
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
              partFile.copyTo(finalFile, overwrite = true)
              partFile.delete()
            }
            val isValidApk =
              finalFile.length() > 100_000L &&
                runCatching {
                  val magic = ByteArray(2)
                  val readMagic = finalFile.inputStream().use { it.read(magic) }
                  readMagic == 2 && magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()
                }.getOrDefault(false) &&
                runCatching {
                  @Suppress("DEPRECATION")
                  app.packageManager.getPackageArchiveInfo(finalFile.absolutePath, 0) != null
                }.getOrDefault(false)
            if (!isValidApk) {
              finalFile.delete()
              appUpdatePhase.value =
                AppUpdatePhase.Error("Скачанный файл повреждён или не является установочным APK")
              return@launch
            }
            triggerInstallForFile(finalFile)
          }
        } catch (ce: CancellationException) {
          throw ce
        } catch (t: Throwable) {
          appUpdatePhase.value =
            AppUpdatePhase.Error("Не удалось скачать обновление: ${t.localizedMessage ?: "ошибка сети"}")
        }
      }
  }

  private fun triggerInstallForFile(apkFile: File) {
    viewModelScope.launch(Dispatchers.Main) {
      val app = getApplication<Application>()
      pendingUpdateFilePath = apkFile.absolutePath
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
        appUpdatePhase.value = AppUpdatePhase.NeedsInstallPermission(apkFile.absolutePath)
        return@launch
      }
      val now = SystemClock.elapsedRealtime()
      if (isLaunchingInstaller.get() || (lastInstallLaunchMs > 0L && now - lastInstallLaunchMs < 1500L)) {
        return@launch
      }
      isLaunchingInstaller.set(true)
      lastInstallLaunchMs = now
      // Dismiss the modal Compose DialogWindow FIRST so PackageInstaller never collides with a dialog token over a singleTask launcher
      appUpdatePhase.value = AppUpdatePhase.Idle
      delay(160L)
      _pendingInstallerPath.value = apkFile.absolutePath
    }
  }

  fun consumePendingInstallerPath() {
    _pendingInstallerPath.value = null
  }

  fun markInstallerLaunchSucceeded() {
    isLaunchingInstaller.set(false)
  }

  fun reportInstallerLaunchFailed(filePath: String) {
    isLaunchingInstaller.set(false)
    appUpdatePhase.value = AppUpdatePhase.ReadyToInstall(filePath)
    showBanner("Не удалось автоматически открыть установщик Android")
  }

  fun openInstallUnknownSourcesSettings() {
    val app = getApplication<Application>()
    val opened =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val packageUri = Uri.parse("package:${app.packageName}")
        runCatching {
          app.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri)
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
          true
        }.getOrElse {
          runCatching {
            app.startActivity(
              Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
          }.getOrElse {
            runCatching {
              app.startActivity(
                Intent(Settings.ACTION_SECURITY_SETTINGS)
                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
              true
            }.getOrDefault(false)
          }
        }
      } else {
        false
      }
    if (!opened) {
      showBanner("Откройте настройки безопасности и разрешите установку для Vitur TV")
    }
  }

  fun installPendingUpdateApk() {
    val path =
      pendingUpdateFilePath
        ?: (appUpdatePhase.value as? AppUpdatePhase.ReadyToInstall)?.filePath
        ?: (appUpdatePhase.value as? AppUpdatePhase.NeedsInstallPermission)?.filePath
        ?: return
    val file = File(path)
    if (!file.exists()) {
      appUpdatePhase.value = AppUpdatePhase.Error("Файл обновления не найден")
      return
    }
    triggerInstallForFile(file)
  }

  fun cancelForceUpdate() {
    updateJob?.cancel()
    updateJob = null
    appUpdatePhase.value = AppUpdatePhase.Idle
  }

  fun dismissUpdateDialog() {
    val phase = appUpdatePhase.value
    if (phase is AppUpdatePhase.UpdateAvailablePrompt) {
      dismissedUpdatePromptBuild = phase.remoteBuild
    }
    if (phase !is AppUpdatePhase.Downloading) {
      appUpdatePhase.value = AppUpdatePhase.Idle
    }
  }

  fun resetFavoritesToDefault() {
    viewModelScope.launch {
      startupCache.clear()
      prefsRepo.resetDefaults(allApps.value)
      showBanner("Настройки и плитки сброшены по умолчанию")
    }
  }

  fun dismissBanner() {
    statusBanner.value = null
  }

  fun showBanner(message: String) {
    statusBanner.value = message
    bannerJob?.cancel()
    bannerJob =
      viewModelScope.launch {
        delay(3000)
        statusBanner.value = null
      }
  }

  private data class CoreSnapshot(
    val tab: LauncherTab,
    val apps: List<AppItem>,
    val settledId: String?,
    val previews: List<PreviewItem>,
  )

  private data class PreviewSourceSnapshot(
    val sources: List<PreviewSourceOption>,
    val selectedId: String,
    val configuringSources: List<PreviewSourceOption>,
    val previewFocusId: String?,
    val isCarouselLoading: Boolean,
  )

  private data class TvAccessSnapshot(
    val hasTvPerm: Boolean,
    val isDefaultHome: Boolean,
    val requestTick: Int,
  )

  private data class OverlaySnapshot(
    val hdmi: List<HdmiInputItem>,
    val weather: WeatherInfo,
    val isWifiConnected: Boolean,
    val isCameraFullscreen: Boolean,
  )

  private data class ModalSnapshot(
    val fullscreenPreview: PreviewItem?,
    val configuringTile: AppItem?,
    val contextMenuApp: AppItem?,
    val isSettingsOpen: Boolean,
    val isAddDialogOpen: Boolean,
  )

  private data class ExtraModalSnapshot(
    val isAboutOpen: Boolean,
    val isAppearanceOpen: Boolean,
    val isWeatherSettingsOpen: Boolean,
    val configuringHdmiInput: HdmiInputItem?,
    val isCameraSettingsOpen: Boolean,
  )

  private data class CameraPlaylistSnapshot(
    val playlist: List<CameraEntry>,
    val activeIndex: Int,
    val isLoading: Boolean,
    val error: String?,
    val isSelectionOpen: Boolean,
  )

  private data class WeatherDemoSnapshot(
    val active: Boolean,
    val index: Int,
    val homeResetTick: Int,
    val appUpdatePhase: AppUpdatePhase,
  )

  companion object {
    const val FORCE_UPDATE_APK_URL =
      "https://github.com/Gismetio/ViturTV/releases/download/latest/app-debug.apk"
    const val GITHUB_BUILD_INFO_URL =
      "https://github.com/Gismetio/ViturTV/releases/tag/latest"
    const val GITHUB_BUILD_API_URL =
      "https://api.github.com/repos/Gismetio/ViturTV/releases/tags/latest"
    const val GITHUB_README_MAIN_URL =
      "https://raw.githubusercontent.com/Gismetio/ViturTV/main/README.md"
    const val GITHUB_README_MASTER_URL =
      "https://raw.githubusercontent.com/Gismetio/ViturTV/master/README.md"
    internal const val DOCK_FOCUS_SETTLE_DELAY_MS = 520L

    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val REMOTE_BUILD_REGEX = Regex("""(?iu)сборка\s*:\s*#?\s*(\d+)""")

    internal fun parseGithubBuildNumber(rawText: String): Int? {
      if (rawText.isBlank()) return null
      val cleaned =
        rawText
          .replace("\\r", " ")
          .replace("\\n", " ")
          .replace("&nbsp;", " ")
          .replace("&colon;", ":")
          .replace(HTML_TAG_REGEX, " ")
      return REMOTE_BUILD_REGEX.find(cleaned)
        ?.groupValues
        ?.getOrNull(1)
        ?.toIntOrNull()
        ?.takeIf { it > 0 }
    }

    internal fun isHomeNavigationIntent(intent: Intent?): Boolean {
      if (intent == null) return false
      return intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN
    }

    internal fun computeVolumeAckTimeoutMs(isHdmiArc: Boolean): Long =
      if (isHdmiArc) 480L else 90L

    internal fun computeVolumeStepIntervalMs(isHdmiArc: Boolean, isRepeat: Boolean): Long =
      if (isHdmiArc) {
        if (isRepeat) 360L else 190L
      } else {
        if (isRepeat) 85L else 35L
      }
  }
}
