package com.example.ui.components

import android.os.SystemClock
import java.util.Collections
import java.util.IdentityHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure idle-evaluation logic & cross-window activity tracker for the Vitur screensaver.
 *
 * Tracks user input across BOTH MainActivity AND secondary Dialog windows (ViturDialog),
 * monitors active video playback tokens (trailers, inline autoplay previews, fullscreen camera),
 * and ensures exiting any menu/dialog/video resets the idle countdown cleanly so pressing Back
 * never accidentally launches the screensaver on the same frame.
 */
object ScreensaverActivityTracker {

  @Volatile
  var lastUserActivityUptimeMs: Long = SystemClock.uptimeMillis()
    private set

  private val activePlaybackTokens: MutableSet<Any> =
    Collections.newSetFromMap(IdentityHashMap())

  private val _isVideoPlaybackActive = MutableStateFlow(false)
  val isVideoPlaybackActive: StateFlow<Boolean> = _isVideoPlaybackActive.asStateFlow()

  fun markUserActivity(nowUptimeMs: Long = SystemClock.uptimeMillis()) {
    if (nowUptimeMs > lastUserActivityUptimeMs) {
      lastUserActivityUptimeMs = nowUptimeMs
    }
  }

  fun registerVideoPlayback(token: Any) {
    val activeNow =
      synchronized(activePlaybackTokens) {
        activePlaybackTokens.add(token)
        activePlaybackTokens.isNotEmpty()
      }
    if (_isVideoPlaybackActive.value != activeNow) {
      _isVideoPlaybackActive.value = activeNow
    }
  }

  fun unregisterVideoPlayback(
    token: Any,
    nowUptimeMs: Long = SystemClock.uptimeMillis(),
  ) {
    val activeNow =
      synchronized(activePlaybackTokens) {
        val removed = activePlaybackTokens.remove(token)
        if (removed && activePlaybackTokens.isEmpty()) {
          markUserActivity(nowUptimeMs)
        }
        activePlaybackTokens.isNotEmpty()
      }
    if (_isVideoPlaybackActive.value != activeNow) {
      _isVideoPlaybackActive.value = activeNow
    }
  }

  fun isSuppressed(
    isLauncherResumed: Boolean,
    screensaverEnabled: Boolean,
    isScreensaverActive: Boolean,
    anyDialogOpen: Boolean,
    isSettingsMenuOpen: Boolean,
    isCarouselSourceMenuOpen: Boolean,
    restoreSettingsMenuAfterDialog: Boolean,
    isCameraFullscreen: Boolean,
    isPreviewFullscreen: Boolean,
    isVideoPlaying: Boolean,
    isExternalAudioActive: Boolean = false,
  ): Boolean =
    !isLauncherResumed ||
      !screensaverEnabled ||
      isScreensaverActive ||
      anyDialogOpen ||
      isSettingsMenuOpen ||
      isCarouselSourceMenuOpen ||
      restoreSettingsMenuAfterDialog ||
      isCameraFullscreen ||
      isPreviewFullscreen ||
      isVideoPlaying ||
      isExternalAudioActive

  fun shouldLaunchAfterIdle(
    nowUptimeMs: Long,
    lastActivityUptimeMs: Long = lastUserActivityUptimeMs,
    timeoutMinutes: Int,
    isSuppressed: Boolean,
  ): Boolean {
    if (isSuppressed) return false
    val timeoutMs = timeoutMinutes.coerceIn(1, 30) * 60_000L
    val elapsed = nowUptimeMs - lastActivityUptimeMs
    return elapsed >= timeoutMs
  }

  fun resetForTest(initialUptimeMs: Long = 0L) {
    synchronized(activePlaybackTokens) {
      activePlaybackTokens.clear()
    }
    _isVideoPlaybackActive.value = false
    lastUserActivityUptimeMs = initialUptimeMs
  }
}
