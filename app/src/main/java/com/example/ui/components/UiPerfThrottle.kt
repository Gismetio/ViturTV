package com.example.ui.components

import android.os.SystemClock

/**
 * Lightweight, zero-allocation navigation activity tracker used to temporarily
 * pause decorative 4K full-screen animations (live wallpaper orbs, snow overlay)
 * during active D-pad cursor movement so RenderThread gives 100% of its frame
 * budget to focus transitions and scrolling.
 */
object UiPerfThrottle {
  const val DEFAULT_COOLDOWN_MS = 450L

  @Volatile
  private var lastInteractionUptimeMs: Long = 0L

  fun markInteraction(nowUptimeMs: Long = SystemClock.uptimeMillis()) {
    lastInteractionUptimeMs = nowUptimeMs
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

  fun resetForTest() {
    lastInteractionUptimeMs = 0L
  }
}
