package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.LruCache
import android.view.LayoutInflater
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.NetworkReadinessMonitor
import com.example.model.StreamKind
import com.example.model.StreamResolution
import com.example.model.VideoStreamTelemetry
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

private class VideoLoadTracker(
  var loadedUrl: String? = null,
  var loadedForceHls: Boolean = false,
  var loadedLoop: Boolean = false,
  var readyNotified: Boolean = false,
)

private class ManagedExoPlayer(
  val player: ExoPlayer,
  val trackSelector: DefaultTrackSelector,
)

internal const val THUMBNAIL_MAX_VIDEO_WIDTH = 720
internal const val THUMBNAIL_MAX_VIDEO_HEIGHT = 480
internal const val THUMBNAIL_MAX_VIDEO_BITRATE_BPS = 800_000
internal const val FULLSCREEN_MAX_VIDEO_WIDTH = 1920
internal const val FULLSCREEN_MAX_VIDEO_HEIGHT = 1080
internal const val FULLSCREEN_MAX_VIDEO_BITRATE_BPS = 4_000_000

@OptIn(UnstableApi::class)
internal fun buildStreamTrackSelectionParameters(
  current: DefaultTrackSelector.Parameters,
  isFullscreen: Boolean,
): DefaultTrackSelector.Parameters =
  current
    .buildUpon()
    .apply {
      if (isFullscreen) {
        setMaxVideoSize(FULLSCREEN_MAX_VIDEO_WIDTH, FULLSCREEN_MAX_VIDEO_HEIGHT)
        setMaxVideoBitrate(FULLSCREEN_MAX_VIDEO_BITRATE_BPS)
        setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
      } else {
        setMaxVideoSize(THUMBNAIL_MAX_VIDEO_WIDTH, THUMBNAIL_MAX_VIDEO_HEIGHT)
        setMaxVideoBitrate(THUMBNAIL_MAX_VIDEO_BITRATE_BPS)
        setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
      }
    }
    .build()

@OptIn(UnstableApi::class)
@Composable
fun Media3VideoBox(
  videoUrl: String,
  forceHlsMimeType: Boolean,
  muted: Boolean,
  autoPlay: Boolean,
  loop: Boolean,
  modifier: Modifier = Modifier,
  isFullscreen: Boolean = false,
  useTextureView: Boolean = false,
  resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
  isPaused: Boolean = false,
  enableTelemetry: Boolean = true,
  switchDebounceMs: Long = 0L,
  suppressScreensaverWhilePlaying: Boolean = false,
  keepScreenOnWhilePlaying: Boolean = false,
  onPlaybackReady: () -> Unit = {},
  onPlaybackError: (String) -> Unit = {},
  onTelemetryUpdated: (VideoStreamTelemetry) -> Unit = {},
  onSnapshotCapturedOnDispose: ((String, ImageBitmap) -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val latestVideoUrl by rememberUpdatedState(videoUrl)
  val latestForceHls by rememberUpdatedState(forceHlsMimeType)
  val latestMuted by rememberUpdatedState(muted)
  val latestIsFullscreen by rememberUpdatedState(isFullscreen)
  val latestAutoPlay by rememberUpdatedState(autoPlay)
  val latestIsPaused by rememberUpdatedState(isPaused)
  val latestEnableTelemetry by rememberUpdatedState(enableTelemetry)
  val latestSuppressScreensaver by rememberUpdatedState(suppressScreensaverWhilePlaying)
  val latestKeepScreenOn by rememberUpdatedState(keepScreenOnWhilePlaying)
  val latestOnPlaybackReady by rememberUpdatedState(onPlaybackReady)
  val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)
  val latestOnTelemetryUpdated by rememberUpdatedState(onTelemetryUpdated)
  val latestOnSnapshotCaptured by rememberUpdatedState(onSnapshotCapturedOnDispose)
  val isNetworkValidated by NetworkReadinessMonitor.isNetworkValidated.collectAsStateWithLifecycle()
  val latestIsNetworkValidated by rememberUpdatedState(isNetworkValidated)
  var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
  var isPlaybackActiveForGuard by remember { mutableStateOf(false) }
  val playbackGuardToken = remember { Any() }
  var isReleasedForBackground by remember {
    mutableStateOf(!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
  }
  var playerGeneration by remember { mutableIntStateOf(0) }
  var needsDelayedRecreate by remember { mutableStateOf(false) }

  // Release ExoPlayer and hardware MediaCodec completely in ON_STOP so background movie apps
  // never trigger Low Memory Killer; recreate in ON_START with an 850ms cascade delay.
  DisposableEffect(lifecycleOwner) {
    val bgObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_STOP -> {
          isPlaybackActiveForGuard = false
          needsDelayedRecreate = false
          isReleasedForBackground = true
        }
        Lifecycle.Event.ON_START -> {
          if (isReleasedForBackground) {
            needsDelayedRecreate = true
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(bgObserver)
    onDispose { lifecycleOwner.lifecycle.removeObserver(bgObserver) }
  }

  LaunchedEffect(needsDelayedRecreate, isReleasedForBackground) {
    if (needsDelayedRecreate && isReleasedForBackground) {
      delay(850L)
      if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
        playerGeneration++
        needsDelayedRecreate = false
        isReleasedForBackground = false
      }
    }
  }

  // Keep a single ExoPlayer + DefaultTrackSelector alive across URL and fullscreen changes while
  // visible so switching cameras or toggling fullscreen never tears down MediaCodec / loader threads.
  val managedPlayer: ManagedExoPlayer? =
    remember(context, isReleasedForBackground, playerGeneration) {
      if (isReleasedForBackground) {
        null
      } else {
        val httpFactory =
          DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android TV) Vitur/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(12_000)

        val renderersFactory =
          DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)

        val loadControl =
          DefaultLoadControl.Builder()
            .setBufferDurationsMs(1_200, 2_500, 400, 800)
            .setTargetBufferBytes(6 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        val selector =
          DefaultTrackSelector(context).apply {
            parameters =
              buildStreamTrackSelectionParameters(
                current = parameters,
                isFullscreen = latestIsFullscreen,
              )
          }

        val player =
          ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(selector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setLoadControl(loadControl)
            .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF)
            .build()
        player.volume = if (latestIsFullscreen && !latestMuted) 1f else 0f
        ManagedExoPlayer(player = player, trackSelector = selector)
      }
    }
  val exoPlayer: ExoPlayer? = managedPlayer?.player
  val trackSelector: DefaultTrackSelector? = managedPlayer?.trackSelector
  val loadTracker = remember(exoPlayer) { VideoLoadTracker() }

  fun notifyReadyIfCurrent() {
    if (loadTracker.loadedUrl == latestVideoUrl && !loadTracker.readyNotified) {
      loadTracker.readyNotified = true
      latestOnPlaybackReady()
    }
  }

  fun pushTelemetry(sizeOverride: VideoSize? = null) {
    val player = exoPlayer ?: return
    if (!latestEnableTelemetry) return
    val vf = player.videoFormat
    val af = player.audioFormat
    val vSize = sizeOverride ?: player.videoSize
    val w = if (vSize.width > 0) vSize.width else (vf?.width?.coerceAtLeast(0) ?: 0)
    val h = if (vSize.height > 0) vSize.height else (vf?.height?.coerceAtLeast(0) ?: 0)
    val fps = vf?.frameRate?.takeIf { it > 0f } ?: 0f
    val bitrate = vf?.bitrate?.takeIf { it > 0 } ?: 0
    val codec = mapMimeToCodecLabel(vf?.sampleMimeType)
    val protocol = if (latestForceHls) "HLS • M3U8" else "Прямой поток"
    val dropped = player.videoDecoderCounters?.droppedBufferCount ?: 0
    val playbackLabel =
      when (player.playbackState) {
        Player.STATE_READY -> if (player.isPlaying) "Воспроизведение" else "Пауза"
        Player.STATE_BUFFERING -> "Буферизация…"
        Player.STATE_ENDED -> "Завершён"
        else -> "Подключение…"
      }
    latestOnTelemetryUpdated(
      VideoStreamTelemetry(
        width = w,
        height = h,
        frameRate = fps,
        bitrateBps = bitrate,
        codecLabel = codec,
        mimeType = vf?.sampleMimeType.orEmpty(),
        protocolLabel = protocol,
        bufferPercent = player.bufferedPercentage.coerceIn(0, 100),
        bufferedDurationMs = player.totalBufferedDuration.coerceAtLeast(0L),
        droppedFrames = dropped.coerceAtLeast(0),
        audioCodecLabel = mapAudioMimeToLabel(af?.sampleMimeType),
        audioSampleRateHz = af?.sampleRate?.takeIf { it > 0 } ?: 0,
        audioChannels = af?.channelCount?.takeIf { it > 0 } ?: 0,
        playbackStateLabel = playbackLabel,
        isPlaying = player.isPlaying || player.playbackState == Player.STATE_READY,
      )
    )
  }

  LaunchedEffect(exoPlayer, videoUrl, forceHlsMimeType, loop, isNetworkValidated) {
    val player = exoPlayer ?: return@LaunchedEffect
    if (!isNetworkValidated) {
      // Wait for validated Wi-Fi/Ethernet before firing network loads or retry loops on TV boot.
      player.playWhenReady = false
      return@LaunchedEffect
    }
    val alreadyLoadedSame =
      loadTracker.loadedUrl == videoUrl &&
        loadTracker.loadedForceHls == forceHlsMimeType &&
        loadTracker.loadedLoop == loop
    if (alreadyLoadedSame) {
      player.playWhenReady = latestAutoPlay && !latestIsPaused
      if (!latestIsPaused && (player.playbackState == Player.STATE_IDLE || player.playerError != null)) {
        player.prepare()
      } else if (player.playbackState == Player.STATE_READY && player.isPlaying) {
        notifyReadyIfCurrent()
      }
      return@LaunchedEffect
    }

    val isSwitch = loadTracker.loadedUrl != null
    if (isSwitch && switchDebounceMs > 0L) {
      // Pause current decode immediately during fast scrubbing and only prepare once settled.
      player.playWhenReady = false
      delay(switchDebounceMs)
    }

    loadTracker.loadedUrl = videoUrl
    loadTracker.loadedForceHls = forceHlsMimeType
    loadTracker.loadedLoop = loop
    loadTracker.readyNotified = false

    val itemBuilder = MediaItem.Builder().setUri(videoUrl)
    if (forceHlsMimeType) {
      itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }
    player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    player.volume = if (latestIsFullscreen && !latestMuted) 1f else 0f
    player.playWhenReady = latestAutoPlay && !latestIsPaused
    player.setMediaItem(itemBuilder.build(), /* resetPosition = */ true)
    if (!latestIsPaused) {
      player.prepare()
    }
  }

  // Dynamically switch quality caps and audio decoding on fullscreen transitions without recreating ExoPlayer.
  LaunchedEffect(isFullscreen, exoPlayer, trackSelector) {
    val player = exoPlayer ?: return@LaunchedEffect
    val selector = trackSelector ?: return@LaunchedEffect
    selector.parameters =
      buildStreamTrackSelectionParameters(
        current = selector.parameters,
        isFullscreen = isFullscreen,
      )
    player.volume = if (isFullscreen && !latestMuted) 1f else 0f
  }

  LaunchedEffect(exoPlayer, muted) {
    exoPlayer?.volume = if (latestIsFullscreen && !muted) 1f else 0f
  }

  LaunchedEffect(exoPlayer, autoPlay, isPaused) {
    val player = exoPlayer ?: return@LaunchedEffect
    if (loadTracker.loadedUrl == videoUrl) {
      val shouldPlay = autoPlay && !isPaused && latestIsNetworkValidated
      player.playWhenReady = shouldPlay
      if (latestIsNetworkValidated && !isPaused && player.playbackState == Player.STATE_IDLE) {
        player.prepare()
      }
    }
  }

  LaunchedEffect(exoPlayer, videoUrl, enableTelemetry, isPaused) {
    val player = exoPlayer ?: return@LaunchedEffect
    if (!enableTelemetry || isPaused) return@LaunchedEffect
    while (true) {
      delay(1_500L)
      if (player.playbackState == Player.STATE_READY) {
        pushTelemetry()
      }
    }
  }

  DisposableEffect(exoPlayer, lifecycleOwner) {
    val player = exoPlayer
    if (player == null) {
      ScreensaverActivityTracker.unregisterVideoPlayback(playbackGuardToken)
      return@DisposableEffect onDispose {}
    }
    val listener =
      object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          val playingNow =
            !latestIsPaused &&
              latestAutoPlay &&
              (player.isPlaying || playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING)
          isPlaybackActiveForGuard = playingNow
          if (playbackState == Player.STATE_READY) {
            pushTelemetry()
            if (player.isPlaying) {
              notifyReadyIfCurrent()
            }
          }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
          val playingNow =
            !latestIsPaused &&
              latestAutoPlay &&
              (isPlaying || player.playbackState == Player.STATE_BUFFERING)
          isPlaybackActiveForGuard = playingNow
          if (isPlaying && player.playbackState == Player.STATE_READY) {
            notifyReadyIfCurrent()
            pushTelemetry()
          }
        }

        override fun onRenderedFirstFrame() {
          isPlaybackActiveForGuard = !latestIsPaused && latestAutoPlay
          notifyReadyIfCurrent()
          pushTelemetry()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
          pushTelemetry(videoSize)
        }

        override fun onPlayerError(error: PlaybackException) {
          isPlaybackActiveForGuard = false
          if (loadTracker.loadedUrl == latestVideoUrl) {
            if (latestIsNetworkValidated) {
              latestOnPlaybackError(error.localizedMessage ?: "Ошибка декодирования видео")
            } else {
              // Suppress error/retry churn until ConnectivityManager reports a validated network.
              player.playWhenReady = false
            }
          }
        }
      }
    val lifecycleObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> player.pause()
        Lifecycle.Event.ON_RESUME -> if (latestAutoPlay && !latestIsPaused && latestIsNetworkValidated) player.play()
        else -> Unit
      }
    }
    player.addListener(listener)
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
    onDispose {
      ScreensaverActivityTracker.unregisterVideoPlayback(playbackGuardToken)
      runCatching {
        val cb = latestOnSnapshotCaptured
        val activeUrl = loadTracker.loadedUrl
        if (cb != null && !activeUrl.isNullOrBlank() && loadTracker.readyNotified) {
          val tex = findTextureViewInHierarchy(playerViewRef)
          if (tex != null && tex.isAvailable && tex.width > 0 && tex.height > 0) {
            val targetW = tex.width.coerceAtMost(640)
            val targetH = (targetW * tex.height / tex.width).coerceAtLeast(1)
            tex.getBitmap(targetW, targetH)?.let { raw ->
              if (isBitmapLikelyPopulated(raw)) {
                val compact =
                  runCatching { raw.copy(Bitmap.Config.RGB_565, false) }.getOrNull()
                val finalBmp =
                  if (compact != null) {
                    raw.recycle()
                    compact
                  } else {
                    raw
                  }
                cb(activeUrl, finalBmp.asImageBitmap())
              } else {
                raw.recycle()
              }
            }
          }
        }
      }
      runCatching { lifecycleOwner.lifecycle.removeObserver(lifecycleObserver) }
      runCatching { player.removeListener(listener) }
      // Detach Surface/TextureView before stopping & releasing MediaCodec to prevent TV VDEC hang
      runCatching {
        playerViewRef?.keepScreenOn = false
        playerViewRef?.player = null
      }
      playerViewRef = null
      runCatching {
        player.stop()
        player.clearMediaItems()
        player.release()
      }
    }
  }

  val shouldGuardActiveVideo =
    !isPaused &&
      autoPlay &&
      exoPlayer != null &&
      (isPlaybackActiveForGuard || exoPlayer.isPlaying)

  DisposableEffect(suppressScreensaverWhilePlaying, shouldGuardActiveVideo) {
    if (suppressScreensaverWhilePlaying && shouldGuardActiveVideo) {
      ScreensaverActivityTracker.registerVideoPlayback(playbackGuardToken)
    } else {
      ScreensaverActivityTracker.unregisterVideoPlayback(playbackGuardToken)
    }
    onDispose {}
  }

  AndroidView(
    factory = { ctx ->
      val view =
        if (useTextureView) {
          LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView
        } else {
          PlayerView(ctx)
        }
      playerViewRef = view
      view.apply {
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        useController = false
        this.resizeMode = resizeMode
        setShutterBackgroundColor(AndroidColor.TRANSPARENT)
        isFocusable = false
        isFocusableInTouchMode = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        clipToOutline = true
        visibility = if (isPaused) View.GONE else View.VISIBLE
        keepScreenOn = latestKeepScreenOn && !isPaused
        player = exoPlayer
      }
    },
    update = { view ->
      if (playerViewRef !== view) playerViewRef = view
      if (view.player !== exoPlayer) view.player = exoPlayer
      if (view.resizeMode != resizeMode) {
        view.resizeMode = resizeMode
      }
      val wantKeepScreenOn = latestKeepScreenOn && shouldGuardActiveVideo
      if (view.keepScreenOn != wantKeepScreenOn) {
        view.keepScreenOn = wantKeepScreenOn
      }
      val targetVisibility = if (isPaused) View.GONE else View.VISIBLE
      if (view.visibility != targetVisibility) {
        view.visibility = targetVisibility
      }
    },
    onRelease = { view ->
      runCatching {
        view.keepScreenOn = false
        view.player = null
      }
      if (playerViewRef === view) playerViewRef = null
    },
    modifier = modifier,
  )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePreviewBox(
  videoId: String,
  modifier: Modifier = Modifier,
  suppressScreensaverWhilePlaying: Boolean = true,
  keepScreenOnWhilePlaying: Boolean = true,
  onPlaybackReady: () -> Unit = {},
) {
  val playbackGuardToken = remember { Any() }
  DisposableEffect(suppressScreensaverWhilePlaying, videoId) {
    if (suppressScreensaverWhilePlaying && videoId.isNotBlank()) {
      ScreensaverActivityTracker.registerVideoPlayback(playbackGuardToken)
    }
    onDispose {
      ScreensaverActivityTracker.unregisterVideoPlayback(playbackGuardToken)
    }
  }
  val embedHtml =
    remember(videoId) {
      """
      <!DOCTYPE html>
      <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
        <style>
          html, body {
            margin: 0;
            padding: 0;
            width: 100%;
            height: 100%;
            overflow: hidden;
            background: #000;
          }
          iframe {
            position: absolute;
            top: 0;
            left: 0;
            width: 100%;
            height: 100%;
            border: 0;
            pointer-events: none;
          }
        </style>
      </head>
      <body>
        <iframe
          src="https://www.youtube.com/embed/$videoId?autoplay=1&mute=1&controls=0&playsinline=1&rel=0&modestbranding=1&iv_load_policy=3&loop=1&playlist=$videoId"
          allow="autoplay; encrypted-media; picture-in-picture"
          allowfullscreen>
        </iframe>
      </body>
      </html>
      """.trimIndent()
    }

  AndroidView(
    factory = { ctx ->
      WebView(ctx).apply {
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
        setBackgroundColor(AndroidColor.TRANSPARENT)
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        keepScreenOn = keepScreenOnWhilePlaying
        isFocusable = false
        isFocusableInTouchMode = false
        isClickable = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          mediaPlaybackRequiresUserGesture = false
          useWideViewPort = true
          loadWithOverviewMode = true
          mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
          userAgentString =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        }
        webChromeClient = WebChromeClient()
        webViewClient =
          object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
              onPlaybackReady()
            }
          }
        tag = videoId
        loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "utf-8", null)
      }
    },
    update = { webView ->
      if (webView.keepScreenOn != keepScreenOnWhilePlaying) {
        webView.keepScreenOn = keepScreenOnWhilePlaying
      }
      if (webView.tag != videoId) {
        webView.tag = videoId
        webView.loadDataWithBaseURL("https://www.youtube.com", embedHtml, "text/html", "utf-8", null)
      }
    },
    onRelease = { webView ->
      runCatching {
        webView.keepScreenOn = false
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = null
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.removeAllViews()
        webView.destroy()
      }
    },
    modifier = modifier,
  )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CameraStreamSurface(
  resolution: StreamResolution,
  isMuted: Boolean,
  reloadNonce: Int,
  modifier: Modifier = Modifier,
  isFullscreen: Boolean = false,
  useTextureView: Boolean = false,
  isPaused: Boolean = false,
  enableTelemetry: Boolean = true,
  switchDebounceMs: Long = 0L,
  suppressScreensaverWhilePlaying: Boolean = false,
  keepScreenOnWhilePlaying: Boolean = false,
  onTokenRefreshNeeded: () -> Unit = {},
  onTelemetryUpdated: (VideoStreamTelemetry) -> Unit = {},
  onError: (String) -> Unit = {},
) {
  val isNetworkValidated by NetworkReadinessMonitor.isNetworkValidated.collectAsStateWithLifecycle()
  var wasNetworkValidated by remember { mutableStateOf(isNetworkValidated) }
  var pendingReconnectOnNetwork by remember(resolution.url, reloadNonce) { mutableStateOf(false) }
  var networkReconnectNonce by remember(resolution.url, reloadNonce) { mutableIntStateOf(0) }
  var exoError by remember(resolution.url, resolution.kind, reloadNonce, networkReconnectNonce) {
    mutableStateOf<String?>(null)
  }
  var autoRefreshCount by remember(resolution.url, reloadNonce) { mutableIntStateOf(0) }
  var webLoading by remember(resolution.url, resolution.kind, reloadNonce) { mutableStateOf(true) }

  val latestIsMuted by rememberUpdatedState(isMuted)
  val latestIsFullscreen by rememberUpdatedState(isFullscreen)
  val latestOnTokenRefreshNeeded by rememberUpdatedState(onTokenRefreshNeeded)
  val latestOnError by rememberUpdatedState(onError)

  LaunchedEffect(isNetworkValidated) {
    val becameAvailable = !wasNetworkValidated && isNetworkValidated
    wasNetworkValidated = isNetworkValidated
    if (becameAvailable && (exoError != null || pendingReconnectOnNetwork)) {
      pendingReconnectOnNetwork = false
      exoError = null
      autoRefreshCount = 0
      networkReconnectNonce++
      latestOnTokenRefreshNeeded()
    }
  }

  val colors = ViturTheme.colors
  val bgBrush =
    remember(colors.backgroundDeep, colors.backgroundMid, colors.backgroundGlow) {
      Brush.linearGradient(
        listOf(colors.backgroundDeep, colors.backgroundMid, colors.backgroundGlow)
      )
    }

  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    when {
      resolution.kind == StreamKind.PROBING -> {
        CameraConnectingState(isPaused = isPaused)
      }
      resolution.kind == StreamKind.ERROR -> {
        CameraErrorState(message = resolution.errorMessage ?: "Не удалось открыть поток камеры")
      }
      (resolution.kind == StreamKind.EXOPLAYER_HLS ||
        resolution.kind == StreamKind.EXOPLAYER_MEDIA) && exoError == null -> {
        var ready by remember(resolution.url, reloadNonce, networkReconnectNonce) { mutableStateOf(false) }
        val cachedFrame = remember(resolution.url) { CameraSnapshotCache.get(resolution.url) }
        Media3VideoBox(
          videoUrl = resolution.url,
          forceHlsMimeType = resolution.kind == StreamKind.EXOPLAYER_HLS,
          muted = isMuted,
          autoPlay = true,
          loop = false,
          isFullscreen = isFullscreen,
          useTextureView = useTextureView,
          isPaused = isPaused,
          enableTelemetry = enableTelemetry,
          switchDebounceMs = switchDebounceMs,
          suppressScreensaverWhilePlaying = suppressScreensaverWhilePlaying,
          keepScreenOnWhilePlaying = keepScreenOnWhilePlaying,
          modifier = Modifier.fillMaxSize(),
          onPlaybackReady = {
            ready = true
            autoRefreshCount = 0
          },
          onTelemetryUpdated = onTelemetryUpdated,
          onSnapshotCapturedOnDispose = { url, bmp ->
            CameraSnapshotCache.put(url, bmp)
          },
          onPlaybackError = { err ->
            if (!isNetworkValidated) {
              pendingReconnectOnNetwork = true
              return@Media3VideoBox
            }
            // Automatically refresh Apps Script token when the Beltelecom HLS token expires
            if (autoRefreshCount < 3) {
              autoRefreshCount++
              onTokenRefreshNeeded()
            } else {
              exoError = err
              onError(err)
            }
          },
        )
        if (!ready && !isPaused) {
          if (cachedFrame != null && !cachedFrame.asAndroidBitmap().isRecycled) {
            Image(
              bitmap = cachedFrame,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              filterQuality = FilterQuality.Low,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(
                color = colors.glowAccent.copy(alpha = 0.85f),
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
              )
            }
          } else {
            CameraConnectingState(isPaused = false)
          }
        }
      }
      exoError != null -> {
        CameraErrorState(message = "Ошибка потока: $exoError")
      }
      else -> {
        val lifecycleOwner = LocalLifecycleOwner.current
        var webViewRef by remember { mutableStateOf<WebView?>(null) }
        val latestIsPaused by rememberUpdatedState(isPaused)
        val latestWebNetworkValidated by rememberUpdatedState(isNetworkValidated)
        DisposableEffect(lifecycleOwner, webViewRef) {
          val wv = webViewRef ?: return@DisposableEffect onDispose {}
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> runCatching { wv.onPause() }
              Lifecycle.Event.ON_RESUME -> if (!latestIsPaused) runCatching { wv.onResume() }
              else -> Unit
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val wantMutedNow = isMuted || !isFullscreen
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
              setBackgroundColor(AndroidColor.parseColor("#060C1C"))
              setLayerType(View.LAYER_TYPE_HARDWARE, null)
              isFocusable = false
              isFocusableInTouchMode = false
              descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
              settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                useWideViewPort = true
                loadWithOverviewMode = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                cacheMode = WebSettings.LOAD_NO_CACHE
              }
              webChromeClient = WebChromeClient()
              webViewClient =
                object : WebViewClient() {
                  override fun onPageFinished(view: WebView?, url: String?) {
                    webLoading = false
                    val shouldMute = latestIsMuted || !latestIsFullscreen
                    view?.evaluateJavascript(
                      """
                      (function() {
                        var style = document.createElement('style');
                        style.innerHTML = 'html, body { margin:0!important; padding:0!important; background:#060C1C!important; overflow:hidden!important; width:100vw!important; height:100vh!important; display:flex!important; align-items:center!important; justify-content:center!important; } video, img, canvas { width:100vw!important; height:100vh!important; object-fit:cover!important; max-width:100vw!important; max-height:100vh!important; }';
                        document.head.appendChild(style);
                        var vids = document.querySelectorAll('video');
                        vids.forEach(function(v) { v.muted = $shouldMute; v.play && v.play().catch(function(){}); });
                      })();
                      """
                        .trimIndent(),
                      null,
                    )
                  }

                  override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                  ) {
                    if (request?.isForMainFrame == true) {
                      webLoading = false
                      if (!latestWebNetworkValidated) {
                        pendingReconnectOnNetwork = true
                      } else {
                        latestOnError("Ошибка загрузки (${error?.errorCode ?: -1})")
                      }
                    }
                  }
                }
              webViewRef = this
              tag =
                CameraWebViewTag(
                  url = resolution.url,
                  reloadNonce = reloadNonce + networkReconnectNonce,
                  muted = wantMutedNow,
                  loaded = isNetworkValidated,
                )
              if (isNetworkValidated) {
                loadUrl(resolution.url)
              }
            }
          },
          update = { webView ->
            if (webViewRef !== webView) webViewRef = webView
            val currentTag = webView.tag as? CameraWebViewTag
            val effectiveNonce = reloadNonce + networkReconnectNonce
            val needsLoad =
              currentTag == null ||
                currentTag.url != resolution.url ||
                currentTag.reloadNonce != effectiveNonce ||
                (!currentTag.loaded && isNetworkValidated)
            if (needsLoad) {
              webView.tag =
                CameraWebViewTag(
                  url = resolution.url,
                  reloadNonce = effectiveNonce,
                  muted = wantMutedNow,
                  loaded = isNetworkValidated,
                )
              if (isNetworkValidated) {
                webLoading = true
                webView.loadUrl(resolution.url)
              } else {
                pendingReconnectOnNetwork = true
              }
            } else if (currentTag.muted != wantMutedNow) {
              currentTag.muted = wantMutedNow
              runCatching {
                webView.evaluateJavascript(
                  "document.querySelectorAll('video').forEach(function(v){v.muted=$wantMutedNow;});",
                  null,
                )
              }
            }
            val targetVisibility = if (isPaused) View.INVISIBLE else View.VISIBLE
            if (webView.visibility != targetVisibility) {
              webView.visibility = targetVisibility
              if (isPaused) {
                runCatching { webView.onPause() }
              } else {
                runCatching { webView.onResume() }
              }
            }
          },
          onRelease = { webView ->
            if (webViewRef === webView) webViewRef = null
            runCatching {
              webView.webViewClient = WebViewClient()
              webView.webChromeClient = null
              webView.stopLoading()
              webView.loadUrl("about:blank")
              webView.removeAllViews()
              webView.destroy()
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
        if (webLoading) {
          CameraConnectingState()
        }
      }
    }
  }
}

private class CameraWebViewTag(
  val url: String,
  val reloadNonce: Int,
  var muted: Boolean,
  val loaded: Boolean,
)

@Composable
private fun CameraConnectingState(isPaused: Boolean = false) {
  val colors = ViturTheme.colors
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.size(48.dp)
          .background(colors.cameraAccent.copy(alpha = 0.16f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Videocam,
        contentDescription = null,
        tint = colors.cameraAccent,
        modifier = Modifier.size(26.dp),
      )
    }
    if (!isPaused) {
      Spacer(modifier = Modifier.height(8.dp))
      CircularProgressIndicator(
        color = colors.glowAccent,
        strokeWidth = 2.dp,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Подключение к камере…",
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textSecondary,
    )
  }
}

private fun mapMimeToCodecLabel(mimeType: String?): String =
  when (mimeType?.lowercase()) {
    MimeTypes.VIDEO_H264 -> "H.264 / AVC"
    MimeTypes.VIDEO_H265 -> "H.265 / HEVC"
    MimeTypes.VIDEO_VP9 -> "VP9"
    MimeTypes.VIDEO_AV1 -> "AV1"
    MimeTypes.VIDEO_MP4V -> "MPEG-4"
    null, "" -> "Авто"
    else -> mimeType.substringAfter('/').uppercase()
  }

private fun mapAudioMimeToLabel(mimeType: String?): String =
  when (mimeType?.lowercase()) {
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_MPEG -> "MP3"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_VORBIS -> "Vorbis"
    MimeTypes.AUDIO_AC3 -> "AC-3"
    MimeTypes.AUDIO_E_AC3 -> "E-AC-3"
    MimeTypes.AUDIO_FLAC -> "FLAC"
    null, "" -> ""
    else -> mimeType.substringAfter('/').uppercase()
  }

@Composable
private fun CameraErrorState(message: String) {
  val colors = ViturTheme.colors
  Column(
    modifier = Modifier.padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.WarningAmber,
      contentDescription = null,
      tint = colors.cameraAccent,
      modifier = Modifier.size(30.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textPrimary,
      textAlign = TextAlign.Center,
    )
  }
}

internal object CameraSnapshotCache {
  private val cache = LruCache<String, ImageBitmap>(24)

  fun get(url: String): ImageBitmap? {
    val bmp = cache.get(url) ?: return null
    if (bmp.asAndroidBitmap().isRecycled) {
      cache.remove(url)
      return null
    }
    return bmp
  }

  fun put(url: String, bitmap: ImageBitmap) {
    if (url.isNotBlank() && !bitmap.asAndroidBitmap().isRecycled) {
      cache.put(url, bitmap)
    }
  }

  fun clear() {
    cache.evictAll()
  }
}

private fun findTextureViewInHierarchy(view: View?): TextureView? {
  if (view == null) return null
  if (view is TextureView) return view
  if (view is ViewGroup) {
    for (i in 0 until view.childCount) {
      findTextureViewInHierarchy(view.getChildAt(i))?.let { return it }
    }
  }
  return null
}

private fun isBitmapLikelyPopulated(bitmap: Bitmap): Boolean {
  val w = bitmap.width
  val h = bitmap.height
  if (w <= 0 || h <= 0) return false
  val steps = 4
  for (ix in 1..steps) {
    val x = (w * ix / (steps + 1)).coerceIn(0, w - 1)
    for (iy in 1..steps) {
      val y = (h * iy / (steps + 1)).coerceIn(0, h - 1)
      val px = bitmap.getPixel(x, y)
      val alpha = (px ushr 24) and 0xFF
      val r = (px ushr 16) and 0xFF
      val g = (px ushr 8) and 0xFF
      val b = px and 0xFF
      if (alpha > 16 && (r > 3 || g > 3 || b > 3)) {
        return true
      }
    }
  }
  return false
}

@OptIn(UnstableApi::class)
@Composable
fun CameraSnapshotProbePlayer(
  streamUrl: String,
  onSnapshotCaptured: (ImageBitmap) -> Unit,
  onProbeFailed: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val latestOnCaptured by rememberUpdatedState(onSnapshotCaptured)
  val latestOnFailed by rememberUpdatedState(onProbeFailed)

  var playerViewRef by remember(streamUrl) { mutableStateOf<PlayerView?>(null) }
  var firstFrameReady by remember(streamUrl) { mutableStateOf(false) }
  var settledResult by remember(streamUrl) { mutableStateOf(false) }

  val exoPlayer =
    remember(context, streamUrl) {
      val httpFactory =
        DefaultHttpDataSource.Factory()
          .setUserAgent("Mozilla/5.0 (Linux; Android TV) Vitur/1.0")
          .setAllowCrossProtocolRedirects(true)
          .setConnectTimeoutMs(5_500)
          .setReadTimeoutMs(7_500)

      val loadControl =
        DefaultLoadControl.Builder()
          .setBufferDurationsMs(1_000, 3_500, 350, 700)
          .setPrioritizeTimeOverSizeThresholds(true)
          .build()

      ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
        .setLoadControl(loadControl)
        .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF)
        .build()
    }

  LaunchedEffect(exoPlayer, streamUrl) {
    val itemBuilder = MediaItem.Builder().setUri(streamUrl)
    if (streamUrl.contains(".m3u8", ignoreCase = true) ||
      streamUrl.contains("playlist", ignoreCase = true)
    ) {
      itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }
    exoPlayer.repeatMode = Player.REPEAT_MODE_OFF
    exoPlayer.volume = 0f
    exoPlayer.playWhenReady = true
    exoPlayer.setMediaItem(itemBuilder.build())
    exoPlayer.prepare()
  }

  DisposableEffect(exoPlayer, lifecycleOwner) {
    val listener =
      object : Player.Listener {
        override fun onRenderedFirstFrame() {
          firstFrameReady = true
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState == Player.STATE_READY && exoPlayer.isPlaying) {
            firstFrameReady = true
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          if (!settledResult) {
            settledResult = true
            latestOnFailed("Нет сигнала")
          }
        }
      }
    val lifecycleObserver = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
        Lifecycle.Event.ON_RESUME -> if (!settledResult) exoPlayer.play()
        else -> Unit
      }
    }
    exoPlayer.addListener(listener)
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
    onDispose {
      runCatching { lifecycleOwner.lifecycle.removeObserver(lifecycleObserver) }
      runCatching { exoPlayer.removeListener(listener) }
      // Detach TextureView before stopping & releasing MediaCodec to prevent TV VDEC hang
      runCatching { playerViewRef?.player = null }
      playerViewRef = null
      runCatching {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.release()
      }
    }
  }

  LaunchedEffect(firstFrameReady, streamUrl) {
    if (!firstFrameReady || settledResult) return@LaunchedEffect
    delay(180L)
    for (attempt in 0 until 4) {
      if (settledResult) break
      val tv = findTextureViewInHierarchy(playerViewRef)
      if (tv != null && tv.isAvailable && tv.width > 0 && tv.height > 0) {
        val rawCaptured = runCatching { tv.getBitmap(384, 216) }.getOrNull()
        if (rawCaptured != null && (isBitmapLikelyPopulated(rawCaptured) || attempt >= 2)) {
          val compact =
            runCatching { rawCaptured.copy(Bitmap.Config.RGB_565, false) }.getOrNull()
          val finalBmp =
            if (compact != null) {
              rawCaptured.recycle()
              compact
            } else {
              rawCaptured
            }
          settledResult = true
          runCatching { exoPlayer.pause() }
          latestOnCaptured(finalBmp.asImageBitmap())
          break
        }
        rawCaptured?.recycle()
      }
      delay(150L)
    }
    if (!settledResult) {
      settledResult = true
      latestOnFailed("Нет сигнала")
    }
  }

  LaunchedEffect(streamUrl) {
    delay(7_000L)
    if (!settledResult) {
      settledResult = true
      latestOnFailed("Нет сигнала")
    }
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { ctx ->
        (LayoutInflater.from(ctx).inflate(R.layout.player_texture_view, null) as PlayerView).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          useController = false
          resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
          setShutterBackgroundColor(AndroidColor.TRANSPARENT)
          isFocusable = false
          isFocusableInTouchMode = false
          descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
          clipToOutline = true
          player = exoPlayer
          playerViewRef = this
        }
      },
      update = { view ->
        playerViewRef = view
        if (view.player !== exoPlayer) view.player = exoPlayer
      },
      modifier = Modifier.fillMaxSize(),
    )

    if (!firstFrameReady) {
      CameraConnectingState()
    }
  }
}
