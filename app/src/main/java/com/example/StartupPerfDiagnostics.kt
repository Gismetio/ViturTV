package com.example

import android.os.SystemClock
import android.util.Log
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight cold-start breadcrumbs for physical Android TV profiling.
 * Emits elapsed milestones only; no per-frame logging or UI work.
 */
object StartupPerfDiagnostics {
  private const val TAG = "ViturStartup"
  private val startMs = AtomicLong(0L)

  fun begin() {
    startMs.set(SystemClock.elapsedRealtime())
    mark("first_frame_callback")
  }

  fun mark(stage: String) {
    val start = startMs.get()
    if (start == 0L) return
    val elapsed = SystemClock.elapsedRealtime() - start
    Log.i(TAG, "$stage +${elapsed}ms")
  }
}
