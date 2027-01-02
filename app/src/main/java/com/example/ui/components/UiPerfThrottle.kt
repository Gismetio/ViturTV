package com.example.ui.components

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, zero-allocation navigation activity tracker used to temporarily
 * pause decorative 4K full-screen animations (live wallpaper orbs, snow overlay)
 * and defer heavy cold-start background jobs during active D-pad cursor movement
 * so RenderThread and the main thread give 100% of their budget to user input.
 */
object UiPerfThrottle {
  const val DEFAULT_COOLDOWN_MS = 750L

  @Volatile
  private var lastInteractionUptimeMs: Long = 0L

  private val _lastInteractionMs = MutableStateFlow(0L)
  /** Reactive timestamp emitted only when user input arrives (zero wakeups while idle). */
  val lastInteractionMs: StateFlow<Long> = _lastInteractionMs.asStateFlow()

  fun markInteraction(nowUptimeMs: Long = SystemClock.uptimeMillis()) {
    lastInteractionUptimeMs = nowUptimeMs
    _lastInteractionMs.value = nowUptimeMs
  }

  fun isActivelyNavigating(
    cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    nowUptimeMs: Long = SystemClock.uptimeMillis(),
  ): Boolean {
    val last = lastInteractionUptimeMs
    if (last <= 0L) return false
    val elapsed = nowUptimeMs - last
    return elapsed in 0L until cooldownMs
  }

  /** Suspends until input has genuinely settled; cancellation is inherited from the caller. */
  suspend fun awaitStableIdle(
    minIdleMs: Long = DEFAULT_COOLDOWN_MS,
    pollMs: Long = 120L,
  ) {
    while (isActivelyNavigating(cooldownMs = minIdleMs)) {
      delay(pollMs)
    }
  }

  /** Suspends until no remote/touch input has arrived for [minIdleMs] (capped at [maxWaitMs]). */
  suspend fun awaitIdle(
    minIdleMs: Long = DEFAULT_COOLDOWN_MS,
    pollMs: Long = 120L,
    maxWaitMs: Long = 4_000L,
  ) {
    val deadline = SystemClock.uptimeMillis() + maxWaitMs
    while (isActivelyNavigating(cooldownMs = minIdleMs)) {
      val now = SystemClock.uptimeMillis()
      if (now >= deadline) break
      delay(pollMs)
    }
  }

  fun resetForTest() {
    lastInteractionUptimeMs = 0L
    _lastInteractionMs.value = 0L
  }
}
