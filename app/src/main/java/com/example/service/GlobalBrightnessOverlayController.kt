package com.example.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.model.NightBrightnessDefaults
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws a global software night-mode dim scrim and compact brightness slider HUD on top of ANY
 * Android TV app (SmartTube, Lampa, YouTube, KinoPoisk, menus, etc.) via TYPE_ACCESSIBILITY_OVERLAY.
 *
 * Zero overhead when idle: the dim window is completely removed from WindowManager at 100% brightness,
 * and the HUD window is removed automatically after 4.5s of inactivity.
 */
class GlobalBrightnessOverlayController(
  private val serviceContext: Context,
  private val onBrightnessChanged: (percent: Int) -> Unit,
  private val onOverlayError: ((Throwable) -> Unit)? = null,
) {

  private val windowManager = serviceContext.getSystemService(WindowManager::class.java)
  private val mainHandler = Handler(Looper.getMainLooper())

  private var dimView: View? = null
  private var hudView: View? = null
  private var iconView: ModeIconView? = null
  private var titleView: TextView? = null
  private var badgeView: TextView? = null
  private var trackContainer: FrameLayout? = null
  private var trackFillView: View? = null
  private var hudBgDrawable: GradientDrawable? = null
  private var badgeBgDrawable: GradientDrawable? = null
  private var iconBgDrawable: GradientDrawable? = null
  private var fillBgDrawable: GradientDrawable? = null

  @Volatile var isHudVisible: Boolean = false
    private set

  @Volatile private var currentBrightnessPercent: Int =
    NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT

  private val autoHideRunnable = Runnable { hideHud() }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      serviceContext.resources.displayMetrics,
    ).roundToInt()

  private fun dpF(value: Float): Float =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value,
      serviceContext.resources.displayMetrics,
    )

  fun applyBrightness(percent: Int, notifyListener: Boolean = false) {
    val clamped = NightBrightnessDefaults.clampBrightnessPercent(percent)
    currentBrightnessPercent = clamped
    runOnMain {
      updateDimWindow(clamped)
      if (isHudVisible) {
        updateHudVisuals(clamped)
        scheduleAutoHide()
      }
    }
    if (notifyListener) {
      onBrightnessChanged(clamped)
    }
  }

  fun openOrCycle(): Boolean {
    return if (!isHudVisible) {
      showHud()
    } else {
      val next = NightBrightnessDefaults.cycleBrightnessPercent(currentBrightnessPercent)
      applyBrightness(next, notifyListener = true)
      true
    }
  }

  fun adjust(deltaPercent: Int) {
    val next =
      NightBrightnessDefaults.clampBrightnessPercent(currentBrightnessPercent + deltaPercent)
    applyBrightness(next, notifyListener = true)
  }

  fun showHud(): Boolean {
    if (Looper.myLooper() != Looper.getMainLooper()) {
      mainHandler.post { showHud() }
      return true
    }
    if (windowManager == null) return false
    // Ensure the dim scrim window is attached BENEATH the HUD window BEFORE adding the HUD,
    // so stepping 100% -> 90% never has to remove/re-add the HUD (eliminates flicker/blink).
    if (!isHudVisible) {
      ensureDimWindowAttached(currentBrightnessPercent)
    }
    if (hudView == null) {
      hudView = buildHudView()
    }
    val view = hudView ?: return false
    updateHudVisuals(currentBrightnessPercent)
    if (!isHudVisible) {
      val params =
        WindowManager.LayoutParams(
          WindowManager.LayoutParams.WRAP_CONTENT,
          WindowManager.LayoutParams.WRAP_CONTENT,
          WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
          PixelFormat.TRANSLUCENT,
        ).apply {
          gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
          y = dp(32)
        }
      val added =
        runCatching { windowManager.addView(view, params) }
          .onFailure { err ->
            Log.e(TAG, "Failed to add brightness HUD overlay", err)
            onOverlayError?.invoke(err)
          }
          .isSuccess
      if (added) {
        isHudVisible = true
      } else {
        return false
      }
    }
    scheduleAutoHide()
    return true
  }

  fun hideHud() {
    mainHandler.removeCallbacks(autoHideRunnable)
    runOnMain {
      val view = hudView
      if (view != null && isHudVisible) {
        runCatching { windowManager?.removeViewImmediate(view) }
      }
      isHudVisible = false
      // When brightness is at 100%, remove the dim window as well so zero overlay windows stay active.
      if (NightBrightnessDefaults.dimPercentForBrightness(currentBrightnessPercent) <= 0) {
        dimView?.let { existing ->
          runCatching { windowManager?.removeViewImmediate(existing) }
        }
        dimView = null
      }
    }
  }

  fun destroy() {
    mainHandler.removeCallbacks(autoHideRunnable)
    runOnMain {
      hudView?.let { v ->
        if (isHudVisible) runCatching { windowManager?.removeViewImmediate(v) }
      }
      dimView?.let { v ->
        runCatching { windowManager?.removeViewImmediate(v) }
      }
      hudView = null
      dimView = null
      isHudVisible = false
    }
  }

  private fun scheduleAutoHide() {
    mainHandler.removeCallbacks(autoHideRunnable)
    mainHandler.postDelayed(autoHideRunnable, AUTO_HIDE_DELAY_MS)
  }

  private fun ensureDimWindowAttached(brightnessPercent: Int) {
    val wm = windowManager ?: return
    val dimPercent = NightBrightnessDefaults.dimPercentForBrightness(brightnessPercent)
    val alpha = (dimPercent / 100f).coerceIn(0f, 0.80f)
    val targetVisibility = if (dimPercent > 0) View.VISIBLE else View.GONE
    val existing = dimView
    if (existing != null) {
      existing.alpha = alpha
      if (existing.visibility != targetVisibility) {
        existing.visibility = targetVisibility
      }
      return
    }
    val scrim =
      View(serviceContext).apply {
        setBackgroundColor(Color.BLACK)
        this.alpha = alpha
        visibility = targetVisibility
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
      }
    val params =
      WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
      ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }
    val added =
      runCatching { wm.addView(scrim, params) }
        .onFailure { err ->
          Log.e(TAG, "Failed to add night dim overlay", err)
          onOverlayError?.invoke(err)
        }
        .isSuccess
    if (added) {
      dimView = scrim
    }
  }

  private fun updateDimWindow(brightnessPercent: Int) {
    val wm = windowManager ?: return
    val dimPercent = NightBrightnessDefaults.dimPercentForBrightness(brightnessPercent)
    if (dimPercent <= 0) {
      if (isHudVisible) {
        // Keep the dim window anchored beneath the HUD until hideHud() so stepping back up/down never blinks.
        dimView?.let { existing ->
          existing.alpha = 0f
          if (existing.visibility != View.GONE) {
            existing.visibility = View.GONE
          }
        }
      } else {
        dimView?.let { existing ->
          runCatching { wm.removeViewImmediate(existing) }
        }
        dimView = null
      }
      return
    }
    val alpha = (dimPercent / 100f).coerceIn(0f, 0.80f)
    val existing = dimView
    if (existing != null) {
      existing.alpha = alpha
      if (existing.visibility != View.VISIBLE) {
        existing.visibility = View.VISIBLE
      }
      return
    }
    ensureDimWindowAttached(brightnessPercent)
  }

  private fun buildHudView(): View {
    val containerBg =
      GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(22f)
        setColor(Color.parseColor("#F0111622"))
        setStroke(dp(1), Color.parseColor("#73FBBF24"))
      }
    hudBgDrawable = containerBg

    val root =
      LinearLayout(serviceContext).apply {
        orientation = LinearLayout.VERTICAL
        background = containerBg
        setPadding(dp(18), dp(14), dp(18), dp(14))
        minimumWidth = dp(380)
        elevation = dpF(12f)
      }

    // Header row: icon + title/hint + percentage badge
    val headerRow =
      LinearLayout(serviceContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
      }

    val iconBg =
      GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.parseColor("#2EFBBF24"))
      }
    iconBgDrawable = iconBg

    val iconHolder =
      FrameLayout(serviceContext).apply {
        background = iconBg
        layoutParams =
          LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(12) }
      }
    val modeIcon =
      ModeIconView(serviceContext).apply {
        layoutParams = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER)
      }
    iconView = modeIcon
    iconHolder.addView(modeIcon)
    headerRow.addView(iconHolder)

    val textCol =
      LinearLayout(serviceContext).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
      }
    val title =
      TextView(serviceContext).apply {
        setTextColor(Color.parseColor("#FFF8FAFC"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        text = "Яркость экрана"
      }
    titleView = title
    val hint =
      TextView(serviceContext).apply {
        setTextColor(Color.parseColor("#B8CBD5E1"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        text = "← / → яркость  •  OK / Назад скрыть"
        setPadding(0, dp(2), 0, 0)
      }
    textCol.addView(title)
    textCol.addView(hint)
    headerRow.addView(textCol)

    val badgeBg =
      GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(10f)
        setColor(Color.parseColor("#2AFBBF24"))
      }
    badgeBgDrawable = badgeBg
    val badge =
      TextView(serviceContext).apply {
        background = badgeBg
        setTextColor(Color.parseColor("#FFFBBF24"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setPadding(dp(11), dp(5), dp(11), dp(5))
        layoutParams =
          LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
          ).apply { marginStart = dp(12) }
      }
    badgeView = badge
    headerRow.addView(badge)

    root.addView(headerRow)

    // Slider row: - button + bar + + button
    val sliderRow =
      LinearLayout(serviceContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams =
          LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
          ).apply { topMargin = dp(10) }
      }

    val minusBtn =
      TextView(serviceContext).apply {
        text = "−"
        contentDescription = "Уменьшить яркость"
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#FFE2E8F0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        setOnClickListener { adjust(-NightBrightnessDefaults.STEP_PERCENT) }
      }
    sliderRow.addView(minusBtn)

    val trackBg =
      GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(5f)
        setColor(Color.parseColor("#26FFFFFF"))
      }
    val track =
      FrameLayout(serviceContext).apply {
        background = trackBg
        layoutParams =
          LinearLayout.LayoutParams(0, dp(9), 1f).apply {
            marginStart = dp(8)
            marginEnd = dp(8)
          }
      }
    trackContainer = track

    val fillBg =
      GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(5f)
        setColor(Color.parseColor("#FFFBBF24"))
      }
    fillBgDrawable = fillBg

    val fill =
      View(serviceContext).apply {
        background = fillBg
        layoutParams = FrameLayout.LayoutParams(dp(12), FrameLayout.LayoutParams.MATCH_PARENT)
      }
    trackFillView = fill
    track.addView(fill)
    sliderRow.addView(track)

    val plusBtn =
      TextView(serviceContext).apply {
        text = "+"
        contentDescription = "Увеличить яркость"
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#FFE2E8F0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        setOnClickListener { adjust(+NightBrightnessDefaults.STEP_PERCENT) }
      }
    sliderRow.addView(plusBtn)

    root.addView(sliderRow)
    return root
  }

  private fun updateHudVisuals(brightnessPercent: Int) {
    val isDimmed = brightnessPercent < NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT
    val accent = if (isDimmed) Color.parseColor("#FFFBBF24") else Color.parseColor("#FF38BDF8")
    val accentSoft = if (isDimmed) Color.parseColor("#2BFBBF24") else Color.parseColor("#2B38BDF8")
    val accentBorder = if (isDimmed) Color.parseColor("#73FBBF24") else Color.parseColor("#7338BDF8")

    titleView?.text = if (isDimmed) "Ночной режим" else "Яркость экрана"
    badgeView?.text = "$brightnessPercent%"
    badgeView?.setTextColor(accent)
    badgeBgDrawable?.setColor(accentSoft)
    iconBgDrawable?.setColor(accentSoft)
    hudBgDrawable?.setStroke(dp(1), accentBorder)
    fillBgDrawable?.setColor(accent)
    iconView?.setState(isDimmed = isDimmed, color = accent)

    val range =
      (NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT -
          NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT)
        .toFloat()
    val fraction =
      ((brightnessPercent - NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT) / range)
        .coerceIn(0.03f, 1f)
    val track = trackContainer
    val fill = trackFillView
    if (track != null && fill != null) {
      val applyWidth = {
        val w = track.width
        if (w > 0) {
          val targetW = (w * fraction).roundToInt().coerceIn(dp(8), w)
          val lp = fill.layoutParams
          if (lp.width != targetW) {
            lp.width = targetW
            fill.layoutParams = lp
          }
        }
      }
      if (track.width > 0) {
        applyWidth()
      } else {
        track.post { applyWidth() }
      }
    }
  }

  private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      block()
    } else {
      mainHandler.post(block)
    }
  }

  /** Lightweight vector-crisp moon/sun icon without needing extra XML assets. */
  private class ModeIconView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private var isDimmed = false
    private var iconColor = Color.parseColor("#FF38BDF8")

    fun setState(isDimmed: Boolean, color: Int) {
      if (this.isDimmed == isDimmed && this.iconColor == color) return
      this.isDimmed = isDimmed
      this.iconColor = color
      invalidate()
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val cx = width / 2f
      val cy = height / 2f
      val r = minOf(width, height) * 0.42f
      paint.color = iconColor

      if (isDimmed) {
        // Crescent moon
        paint.style = Paint.Style.FILL
        path.reset()
        rect.set(cx - r, cy - r, cx + r, cy + r)
        path.addOval(rect, Path.Direction.CW)
        val cutout = Path()
        cutout.addCircle(cx + r * 0.42f, cy - r * 0.25f, r * 0.82f, Path.Direction.CW)
        path.op(cutout, Path.Op.DIFFERENCE)
        canvas.drawPath(path, paint)
      } else {
        // Sun core + 8 crisp rays
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy, r * 0.48f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.19f
        paint.strokeCap = Paint.Cap.ROUND
        val rayStart = r * 0.72f
        val rayEnd = r * 1.02f
        for (i in 0 until 8) {
          val angle = (i * Math.PI) / 4.0
          val sx = cx + (cos(angle) * rayStart).toFloat()
          val sy = cy + (sin(angle) * rayStart).toFloat()
          val ex = cx + (cos(angle) * rayEnd).toFloat()
          val ey = cy + (sin(angle) * rayEnd).toFloat()
          canvas.drawLine(sx, sy, ex, ey, paint)
        }
      }
    }
  }

  companion object {
    private const val TAG = "GlobalBrightnessOverlay"
    private const val AUTO_HIDE_DELAY_MS = 4500L
  }
}
