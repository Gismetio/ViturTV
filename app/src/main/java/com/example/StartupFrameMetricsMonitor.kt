package com.example

import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.FrameMetrics
import android.view.Window

/** Low-overhead frame breakdown; callbacks and aggregation run on a dedicated worker thread. */
object StartupFrameMetricsMonitor {
  private const val TAG = "ViturFrame"
  private const val FRAME_BUDGET_NS = 16_666_667L
  private const val REPORT_EVERY_FRAMES = 120

  private var thread: HandlerThread? = null
  private var attachedWindow: Window? = null
  private var frameCount = 0L
  private var jankyCount = 0L
  private var totalNs = 0L
  private var inputNs = 0L
  private var layoutNs = 0L
  private var drawNs = 0L
  private var maxTotalNs = 0L
  private var maxInputNs = 0L
  private var maxLayoutNs = 0L
  private var maxDrawNs = 0L

  private val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
    val total = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
    val input = metrics.getMetric(FrameMetrics.INPUT_HANDLING_DURATION)
    val layout = metrics.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION)
    val draw = metrics.getMetric(FrameMetrics.DRAW_DURATION)
    frameCount++
    if (total > FRAME_BUDGET_NS) jankyCount++
    totalNs += total
    inputNs += input
    layoutNs += layout
    drawNs += draw
    if (total > maxTotalNs) maxTotalNs = total
    if (input > maxInputNs) maxInputNs = input
    if (layout > maxLayoutNs) maxLayoutNs = layout
    if (draw > maxDrawNs) maxDrawNs = draw

    if (frameCount >= REPORT_EVERY_FRAMES) {
      val count = frameCount
      Log.i(
        TAG,
        "frames=$count janky=$jankyCount " +
          "avgMs(total/input/layout/draw)=" +
          "${ms(totalNs / count)}/${ms(inputNs / count)}/" +
          "${ms(layoutNs / count)}/${ms(drawNs / count)} " +
          "maxMs(total/input/layout/draw)=" +
          "${ms(maxTotalNs)}/${ms(maxInputNs)}/${ms(maxLayoutNs)}/${ms(maxDrawNs)}",
      )
      resetWindow()
    }
  }

  @Synchronized
  fun start(window: Window) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || attachedWindow != null) return
    val worker = HandlerThread("ViturFrameMetrics").apply { start() }
    attachedWindow = window
    resetWindow()
    window.addOnFrameMetricsAvailableListener(listener, Handler(worker.looper))
    thread = worker
    Log.i(TAG, "monitor_started")
  }

  @Synchronized
  fun stop() {
    val window = attachedWindow ?: return
    window.removeOnFrameMetricsAvailableListener(listener)
    attachedWindow = null
    thread?.quitSafely()
    thread = null
    Log.i(TAG, "monitor_stopped")
  }

  private fun resetWindow() {
    frameCount = 0L
    jankyCount = 0L
    totalNs = 0L
    inputNs = 0L
    layoutNs = 0L
    drawNs = 0L
    maxTotalNs = 0L
    maxInputNs = 0L
    maxLayoutNs = 0L
    maxDrawNs = 0L
  }

  private fun ms(nanos: Long): String =
    "%.1f".format(java.util.Locale.US, nanos / 1_000_000.0)
}
