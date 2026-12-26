package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WeatherDayPoint
import com.example.model.WeatherHourPoint
import com.example.model.WeatherInfo
import com.example.ui.theme.ViturTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

val LocalNewYearMode = compositionLocalOf { false }

/**
 * Cozy animated snow drift that gathers along top edges of UI blocks during New Year Mode.
 * Draws a thicker soft-edge snowbank with subtle frost shadow and crystalline sparkles.
 */
@Composable
fun NewYearSnowCap(
  cornerRadius: Dp = 16.dp,
  modifier: Modifier = Modifier,
  seed: Int = 0,
  simplified: Boolean = false,
) {
  if (!LocalNewYearMode.current) return

  val snowTopBrush = remember {
    Brush.verticalGradient(
      colors =
        listOf(
          Color(0xE8FFFFFF),
          Color(0xC2F1F7FD),
          Color(0x70DBEAFE),
          Color(0x00BAE6FD),
        )
    )
  }

  val frostHaloBrush = remember {
    Brush.verticalGradient(
      colors = listOf(Color(0x3D93C5FD), Color(0x0093C5FD))
    )
  }

  val randomSeed = remember(seed, cornerRadius) {
    val raw = seed * 73 + (cornerRadius.value * 137).toInt() + 19
    raw and 0x7FFFFFFF
  }

  Box(
    modifier =
      modifier
        .offset(y = (-1).dp)
        .drawWithCache {
          val w = size.width
          val h = size.height
          if (w <= 0f || h <= 0f) {
            onDrawBehind {}
          } else {
            val effectiveSeed = (randomSeed xor (w.toInt() * 17)) and 0x7FFFFFFF
            val rng = Random(effectiveSeed)
            val maxThick = (h * 0.68f).coerceAtMost(8.5.dp.toPx())
            val minGap = 0.6.dp.toPx()
            // Build organic, irregular drift nodes with non-uniform widths so snow never looks stamped
            val nodeCount = (w / 22.dp.toPx()).toInt().coerceIn(5, 22)
            val xs = FloatArray(nodeCount + 1)
            xs[0] = 0f
            xs[nodeCount] = w
            val rawWidths = FloatArray(nodeCount) { 0.55f + rng.nextFloat() * 1.15f }
            val totalWeight = rawWidths.sum().coerceAtLeast(1f)
            var acc = 0f
            for (i in 0 until nodeCount - 1) {
              acc += rawWidths[i]
              xs[i + 1] = (acc / totalWeight) * w
            }

            // Occasionally taper edges or random dips almost to zero for an airy, windswept look
            val phase = rng.nextFloat() * 6.283f
            val peakHeights =
              FloatArray(nodeCount) { i ->
                val wave = 0.5f + 0.5f * sin((i * 1.7 + phase)).toFloat()
                val roll = rng.nextFloat()
                when {
                  roll < 0.22f -> maxThick * (0.12f + rng.nextFloat() * 0.20f) // delicate thin dip
                  roll > 0.78f -> maxThick * (0.78f + rng.nextFloat() * 0.30f) // fluffy soft mound
                  else -> maxThick * (0.28f + 0.44f * wave * (0.65f + rng.nextFloat() * 0.55f))
                }
              }
            val valleyHeights =
              FloatArray(nodeCount + 1) { i ->
                val edgeTaper = if (i == 0 || i == nodeCount) 0.35f + rng.nextFloat() * 0.3f else 1f
                val base =
                  if (i == 0) peakHeights[0] * 0.55f
                  else if (i == nodeCount) peakHeights[nodeCount - 1] * 0.55f
                  else ((peakHeights[i - 1] + peakHeights[i]) * 0.32f)
                (base * edgeTaper).coerceIn(minGap * 0.4f, maxThick * 0.75f)
              }

            val shadowPath = Path().apply {
              moveTo(0f, 0f)
              lineTo(w, 0f)
              lineTo(w, valleyHeights[nodeCount] * 1.25f)
              for (i in nodeCount - 1 downTo 0) {
                val xMid = (xs[i] + xs[i + 1]) * 0.5f + (rng.nextFloat() - 0.5f) * (xs[i + 1] - xs[i]) * 0.22f
                val yMid = (peakHeights[i] * 1.22f).coerceAtMost(h)
                val yEnd = (valleyHeights[i] * 1.18f).coerceAtMost(h)
                quadraticTo(xMid, yMid, xs[i], yEnd)
              }
              close()
            }

            val driftPath = Path().apply {
              moveTo(0f, 0f)
              lineTo(w, 0f)
              lineTo(w, valleyHeights[nodeCount])
              for (i in nodeCount - 1 downTo 0) {
                val xMid = (xs[i] + xs[i + 1]) * 0.5f
                val yMid = peakHeights[i].coerceAtLeast(minGap)
                val yEnd = valleyHeights[i]
                quadraticTo(xMid, yMid, xs[i], yEnd)
              }
              close()
            }

            // Soft individual puff highlights & faint drifting powder dots (no harsh full-width bar)
            val glints = ArrayList<Triple<Float, Float, Float>>()
            for (i in 0 until nodeCount) {
              if (peakHeights[i] > maxThick * 0.48f && rng.nextFloat() > 0.25f) {
                val gx = xs[i] + (xs[i + 1] - xs[i]) * (0.28f + rng.nextFloat() * 0.44f)
                val gy = peakHeights[i] * (0.22f + rng.nextFloat() * 0.26f)
                glints.add(Triple(gx, gy, (0.75f + rng.nextFloat() * 0.75f).dp.toPx()))
              }
            }
            val specksCount = (w / 48.dp.toPx()).toInt().coerceIn(2, 10)
            val specks =
              Array(specksCount) {
                val sx = rng.nextFloat() * w
                val sy = maxThick * (0.75f + rng.nextFloat() * 0.6f).coerceAtMost(h - 1f)
                Triple(sx, sy, (0.55f + rng.nextFloat() * 0.55f).dp.toPx())
              }

            if (simplified) {
              // Lightweight single-path snow rim without stencil clipPath or specks for dense 4K grids
              onDrawBehind {
                drawPath(path = driftPath, brush = snowTopBrush)
              }
            } else {
              val rPx = cornerRadius.toPx().coerceAtMost(w * 0.5f)
              val topClipPath = Path().apply {
                addRoundRect(
                  RoundRect(
                    left = 0f,
                    top = 0f,
                    right = w,
                    bottom = h + rPx,
                    topLeftCornerRadius = CornerRadius(rPx, rPx),
                    topRightCornerRadius = CornerRadius(rPx, rPx),
                  )
                )
              }

              onDrawBehind {
                clipPath(topClipPath) {
                  drawPath(path = shadowPath, brush = frostHaloBrush)
                  drawPath(path = driftPath, brush = snowTopBrush)
                  for (glint in glints) {
                    drawCircle(
                      color = Color(0xCCFFFFFF),
                      radius = glint.third,
                      center = Offset(glint.first, glint.second),
                    )
                  }
                  for (speck in specks) {
                    drawCircle(
                      color = Color(0x66F0F9FF),
                      radius = speck.third,
                      center = Offset(speck.first, speck.second),
                    )
                  }
                }
              }
            }
          }
        }
  )
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun WeatherScreen(
  weather: WeatherInfo,
  animatedWeather: Boolean = true,
  weatherDemoActive: Boolean,
  weatherDemoEffectIndex: Int,
  isOverlayOpen: Boolean = false,
  onThreeDaysDemoClick: () -> Unit,
  onNextDemoEffect: () -> Unit,
  onStopDemo: () -> Unit,
  onBackToHome: () -> Unit,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  val newYearMode = LocalNewYearMode.current
  var selectedRangeDays by remember { mutableIntStateOf(3) }
  var activePage by remember { mutableIntStateOf(0) } // 0 = Now + Hourly, 1 = 3-day / 7-day Forecast
  var pageFocusTick by remember { mutableIntStateOf(0) }
  var pendingFocusTarget by remember { mutableIntStateOf(-1) } // 0 = hourly, 1 = forecast
  var lastFocusedHourIdx by remember { mutableIntStateOf(0) }
  var allowPageBridgeFocus by remember { mutableStateOf(false) }
  var threeDaysClickCount by remember { mutableIntStateOf(0) }
  var lastThreeDaysClickTime by remember { mutableLongStateOf(0L) }

  val demoEffects = remember { WeatherEffectType.entries }
  val range3FocusRequester = remember { FocusRequester() }
  val range7FocusRequester = remember { FocusRequester() }
  val pageBridgeFocusRequester = remember { FocusRequester() }
  val hourFocusRequesters = remember { List(9) { FocusRequester() } }
  val firstForecastFocusRequester = remember { FocusRequester() }

  val pageProgressState =
    animateFloatAsState(
      targetValue = activePage.toFloat(),
      animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
      label = "weather_page_slide",
    )
  val isPageTransitioning by remember {
    derivedStateOf {
      val p = pageProgressState.value
      p > 0.01f && p < 0.99f
    }
  }
  val latestActivePage by rememberUpdatedState(activePage)

  fun switchToPage(targetPage: Int, focusContent: Boolean = true) {
    val clamped = targetPage.coerceIn(0, 1)
    if (clamped == activePage) {
      if (focusContent) {
        pendingFocusTarget = clamped
        pageFocusTick++
      }
      return
    }
    if (focusContent) {
      allowPageBridgeFocus = true
      runCatching { pageBridgeFocusRequester.requestFocus() }
      pendingFocusTarget = clamped
      pageFocusTick++
    }
    activePage = clamped
  }

  LaunchedEffect(pageFocusTick) {
    if (pageFocusTick <= 0 || pendingFocusTarget < 0) return@LaunchedEffect
    val target = pendingFocusTarget
    pendingFocusTarget = -1
    withFrameNanos {}
    withFrameNanos {}
    val requester =
      if (target == 0) {
        hourFocusRequesters[lastFocusedHourIdx.coerceIn(0, hourFocusRequesters.lastIndex)]
      } else {
        firstForecastFocusRequester
      }
    val ok = runCatching { requester.requestFocus() }.isSuccess
    if (!ok) {
      delay(40L)
      runCatching { requester.requestFocus() }
    }
    withFrameNanos {}
    allowPageBridgeFocus = false
  }

  BackHandler(
    enabled = !isOverlayOpen,
    onBack = {
      when {
        weatherDemoActive -> onStopDemo()
        activePage == 1 -> switchToPage(0, focusContent = true)
        else -> onBackToHome()
      }
    },
  )

  val baseTemp = weather.temperatureCelsius
  val condition = weather.conditionText
  val ruLocale = remember { Locale.forLanguageTag("ru-RU") }

  val hourlyList =
    remember(weather.hourly, baseTemp, condition, ruLocale) {
      if (weather.hourly.isNotEmpty()) {
        weather.hourly
      } else {
        val baseCal = Calendar.getInstance()
        val timeFmt = SimpleDateFormat("HH:00", ruLocale)
        listOf(0, 3, 6, 9, 12, 15, 18, 21, 24).mapIndexed { idx, offsetH ->
          val label =
            if (idx == 0) {
              "Сейчас"
            } else {
              val cal = (baseCal.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, offsetH) }
              timeFmt.format(cal.time)
            }
          val delta =
            when (idx) {
              0 -> 0
              1 -> 1
              2 -> 2
              3 -> 0
              4 -> -2
              5 -> -3
              6 -> -4
              7 -> -3
              else -> -1
            }
          val cond = if (idx in 4..5 && !condition.contains("снег", true)) "Ясно" else condition
          val pop =
            when (idx) {
              0, 1 -> 15
              2 -> 25
              3 -> 35
              4, 5 -> 10
              else -> 20
            }
          WeatherHourPoint(
            time = label,
            temp = baseTemp + delta,
            condition = cond,
            pop = pop,
            windSpeedMs = weather.windSpeedMs,
          )
        }
      }
    }

  val weeklyList =
    remember(weather.daily, baseTemp, condition, weather.windSpeedMs, ruLocale) {
      if (weather.daily.isNotEmpty()) {
        weather.daily
      } else {
        val todayCal = Calendar.getInstance()
        val dateFmt = SimpleDateFormat("d MMM", ruLocale)
        val dayFmt = SimpleDateFormat("EEEE", ruLocale)
        (0 until 7).map { i ->
          val dayCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
          val name =
            when (i) {
              0 -> "Сегодня"
              1 -> "Завтра"
              else -> dayFmt.format(dayCal.time).replaceFirstChar { it.uppercase(ruLocale) }
            }
          val cond =
            when (i) {
              0 -> condition
              1 -> "Малооблачно"
              2 -> "Небольшой снег"
              3 -> "Облачно"
              4 -> "Ясно"
              5 -> "Переменная облачность"
              else -> "Небольшой дождь"
            }
          val pop =
            when (i) {
              0 -> 15
              1 -> 10
              2 -> 60
              3 -> 35
              4 -> 5
              5 -> 20
              else -> 45
            }
          val (estSunrise, estSunset) = estimateSolarTimesForDayOfYear(dayCal.get(Calendar.DAY_OF_YEAR))
          WeatherDayPoint(
            dayName = name,
            date = dateFmt.format(dayCal.time).trimEnd('.'),
            tempMax = baseTemp + (2 - (i % 3)),
            tempMin = baseTemp - (3 + (i % 2)),
            condition = cond,
            pop = pop,
            windSpeedMs = (weather.windSpeedMs + (i % 3) - 1).coerceAtLeast(1),
            precipMm = if (pop >= 40) 2.4f else if (pop >= 25) 0.6f else 0f,
            sunrise = estSunrise,
            sunset = estSunset,
          )
        }
      }
    }

  val firstDayForSolar = weeklyList.firstOrNull()
  val todaySolar = remember(firstDayForSolar) { resolveDaylightInfo(firstDayForSolar, 0) }

  val threeDayList = remember(weeklyList) { weeklyList.take(3) }
  val activeForecastList = if (selectedRangeDays == 3) threeDayList else weeklyList
  val rangeMin = remember(activeForecastList) { activeForecastList.minOfOrNull { it.tempMin } ?: (baseTemp - 5) }
  val rangeMax = remember(activeForecastList) { activeForecastList.maxOfOrNull { it.tempMax } ?: (baseTemp + 5) }
  val todayDetail = weeklyList.firstOrNull()

  val heroGradient =
    remember(colors.heroGradientStart, colors.heroGradientMid, colors.heroGradientEnd, isMacOs) {
      if (isMacOs) {
        Brush.verticalGradient(listOf(Color(0x78151B29), Color(0x5A0E131D)))
      } else {
        Brush.horizontalGradient(
          listOf(
            colors.heroGradientStart.copy(alpha = 0.46f),
            colors.heroGradientMid.copy(alpha = 0.32f),
            colors.heroGradientEnd.copy(alpha = 0.46f),
          )
        )
      }
    }
  val cardBg =
    remember(isMacOs, colors.surfaceGlass) {
      if (isMacOs) Color(0x94121622) else colors.surfaceGlass.copy(alpha = 0.78f)
    }
  val cardBorder =
    remember(isMacOs, colors.borderSubtle) {
      if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle
    }

  val navigateUpToToggle = {
    val targetReq = if (selectedRangeDays == 3) range3FocusRequester else range7FocusRequester
    runCatching { targetReq.requestFocus() }
    Unit
  }

  val navigateDownFromToggle = {
    if (activePage == 0) {
      val idx = lastFocusedHourIdx.coerceIn(0, (hourlyList.size - 1).coerceAtLeast(0))
      runCatching { hourFocusRequesters[idx].requestFocus() }
    } else {
      runCatching { firstForecastFocusRequester.requestFocus() }
    }
    Unit
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
  ) {
    val isCompact = maxWidth < 700.dp
    val maxHourlyCount = if (isCompact) 5 else 8
    val visibleHourlyList =
      remember(hourlyList, maxHourlyCount) { hourlyList.take(maxHourlyCount) }
    val safeLastHourIdx = (visibleHourlyList.size - 1).coerceAtLeast(0)
    if (lastFocusedHourIdx > safeLastHourIdx) {
      lastFocusedHourIdx = safeLastHourIdx
    }

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Pinned Header & Range Toggle
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .focusProperties {
              enter = {
                if (!allowPageBridgeFocus) FocusRequester.Default else FocusRequester.Cancel
              }
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          WeatherOutlinedText(
            text = "Погода • ${weather.city}",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            strokeWidth = 2.6.dp,
            maxLines = 1,
          )
          WeatherOutlinedText(
            text =
              when {
                newYearMode -> "Новогодний режим • Праздничный снегопад"
                activePage == 0 -> "Сейчас и почасовой обзор"
                selectedRangeDays == 3 -> "Подробный прогноз на 3 дня"
                else -> "Расширенный прогноз на 7 дней"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.94f),
            fontWeight = FontWeight.Medium,
            strokeWidth = 2.1.dp,
            maxLines = 1,
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        if (weatherDemoActive && !isCompact) {
          val safeIdx = weatherDemoEffectIndex.coerceIn(0, demoEffects.lastIndex)
          val currentEffect = demoEffects[safeIdx]
          WeatherDemoBadge(
            displayName = currentEffect.displayName,
            index = safeIdx,
            total = demoEffects.size,
            showHint = true,
            onNextDemoEffect = onNextDemoEffect,
            onStopDemo = onStopDemo,
          )
          Spacer(modifier = Modifier.width(10.dp))
        }

        Box(
          modifier =
            Modifier.background(
              color = if (isMacOs) Color(0x99121622) else colors.surfaceGlass,
              shape = RoundedCornerShape(50),
            )
              .border(
                width = 1.dp,
                color = if (isMacOs) Color.White.copy(alpha = 0.16f) else colors.borderSubtle,
                shape = RoundedCornerShape(50),
              )
              .padding(4.dp)
        ) {
          Row(
            modifier = Modifier.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            WeatherRangeButton(
              label = "На 3 дня",
              icon = Icons.Rounded.CalendarViewDay,
              selected = selectedRangeDays == 3,
              onClick = {
                selectedRangeDays = 3
                val now = System.currentTimeMillis()
                if (now - lastThreeDaysClickTime > 2500L) {
                  threeDaysClickCount = 1
                } else {
                  threeDaysClickCount++
                }
                lastThreeDaysClickTime = now

                if (threeDaysClickCount >= 5) {
                  onThreeDaysDemoClick()
                }
              },
              modifier =
                Modifier.focusRequester(range3FocusRequester)
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                      navigateDownFromToggle()
                      true
                    } else {
                      false
                    }
                  }
                  .testTag("weather_range_3_days"),
            )
            WeatherRangeButton(
              label = "На 7 дней",
              icon = Icons.Rounded.CalendarMonth,
              selected = selectedRangeDays == 7,
              onClick = {
                selectedRangeDays = 7
                if (weatherDemoActive) onStopDemo()
              },
              modifier =
                Modifier.focusRequester(range7FocusRequester)
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                      navigateDownFromToggle()
                      true
                    } else {
                      false
                    }
                  }
                  .testTag("weather_range_7_days"),
            )
          }
        }
      }

      if (weatherDemoActive && isCompact) {
        val safeIdx = weatherDemoEffectIndex.coerceIn(0, demoEffects.lastIndex)
        val currentEffect = demoEffects[safeIdx]
        WeatherDemoBadge(
          displayName = currentEffect.displayName,
          index = safeIdx,
          total = demoEffects.size,
          showHint = false,
          onNextDemoEffect = onNextDemoEffect,
          onStopDemo = onStopDemo,
        )
      }

      // Two-page GPU-composited viewport + separate dedicated far-right vertical indicator lane
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f)
            .padding(bottom = 8.dp),
      ) {
        // Invisible focus bridge prevents D-pad focus from jumping to top tabs during page swaps
        Box(
          modifier =
            Modifier.size(1.dp)
              .align(Alignment.TopStart)
              .focusRequester(pageBridgeFocusRequester)
              .focusProperties { canFocus = allowPageBridgeFocus }
              .focusable()
        )

        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.weight(1f)
                .fillMaxHeight()
                .clipToBounds()
                .testTag("weather_pager_viewport"),
          ) {
          // PAGE 0: Current Weather Hero + Exact-Fit Focusable Hourly Forecast Row
          val visual = weatherConditionVisual(condition)
          val heroRadius = if (isMacOs) 24.dp else 22.dp
          val heroShape = remember(heroRadius) { RoundedCornerShape(heroRadius) }
          val heroCardWeatherEffect: WeatherEffectType? =
            remember(weatherDemoActive, weatherDemoEffectIndex, animatedWeather, condition, newYearMode) {
              when {
                weatherDemoActive ->
                  demoEffects.getOrElse(weatherDemoEffectIndex) { WeatherEffectType.SNOW }
                animatedWeather -> resolveWeatherEffect(condition)
                newYearMode -> WeatherEffectType.SNOW
                else -> null
              }
            }

          Column(
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer {
                  val p = pageProgressState.value
                  translationY = -p * size.height
                  alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                }
                .focusProperties {
                  enter = {
                    if (latestActivePage == 0) FocusRequester.Default else FocusRequester.Cancel
                  }
                }
                .focusGroup()
                .testTag("weather_page_now"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // Hero Card (stretches nicely to fill upper half/two-thirds of Page 1)
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .weight(1f)
                  .clip(heroShape)
                  .background(heroGradient, heroShape)
                  .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.22f),
                    shape = heroShape,
                  )
            ) {
              if (heroCardWeatherEffect != null) {
                WeatherAnimatedOverlay(
                  effect = heroCardWeatherEffect,
                  animationsEnabled = activePage == 0 && !isPageTransitioning,
                  modifier = Modifier.matchParentSize(),
                )
              }

              Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                // Top badge row + daylight pill
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.background(Color(0xC809101C), CircleShape)
                        .border(1.dp, colors.glowAccent.copy(alpha = 0.72f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(7.dp)
                            .clip(CircleShape)
                            .background(colors.glowAccent)
                      )
                      Text(
                        text =
                          if (weather.isLive) "СЕЙЧАС • В РЕАЛЬНОМ ВРЕМЕНИ"
                          else "СЕЙЧАС • АКТУАЛЬНО",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  WeatherMetricChip(
                    icon = Icons.Rounded.WbTwilight,
                    label = "${todaySolar.first} – ${todaySolar.second}",
                  )
                }

                // Center temperature + condition + large glowing icon
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.Bottom,
                      horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                      Text(
                        text = formatSignedTemp(baseTemp) + "C",
                        fontSize = if (isCompact) 48.sp else 64.sp,
                        lineHeight = if (isCompact) 52.sp else 68.sp,
                        color = Color.White,
                        fontWeight = if (isMacOs) FontWeight.Light else FontWeight.ExtraBold,
                      )
                      Text(
                        text = condition,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White.copy(alpha = 0.94f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = if (isCompact) 6.dp else 10.dp),
                      )
                    }
                    if (todayDetail != null) {
                      Text(
                        text = "Сегодня: днём ${formatSignedTemp(todayDetail.tempMax)}, ночью ${formatSignedTemp(todayDetail.tempMin)}" +
                          if (todayDetail.pop > 0) " • Осадки ${todayDetail.pop}%" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Spacer(modifier = Modifier.width(16.dp))

                  Box(
                    modifier =
                      Modifier.size(if (isCompact) 80.dp else 108.dp)
                        .background(visual.glowColor, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = visual.icon,
                      contentDescription = condition,
                      tint = visual.tint,
                      modifier = Modifier.size(if (isCompact) 48.dp else 64.dp),
                    )
                  }
                }

                // Bottom metrics row
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  WeatherMetricChip(
                    icon = Icons.Rounded.Thermostat,
                    label = "Ощущается ${formatSignedTemp(weather.apparentCelsius)}",
                  )
                  WeatherMetricChip(
                    icon = Icons.Rounded.Air,
                    label = "Ветер ${weather.windSpeedMs} м/с",
                  )
                  WeatherMetricChip(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Влажность ${weather.humidityPercent}%",
                  )
                  if (weather.pressureMmHg > 0) {
                    WeatherMetricChip(
                      icon = Icons.Rounded.Compress,
                      label = "${weather.pressureMmHg} мм рт. ст.",
                    )
                  }
                  if (weather.cloudCoverPercent in 0..100) {
                    WeatherMetricChip(
                      icon = Icons.Rounded.Cloud,
                      label = "Облачность ${weather.cloudCoverPercent}%",
                    )
                  }
                  if (todayDetail != null && todayDetail.uvIndex >= 0f) {
                    WeatherMetricChip(
                      icon = Icons.Rounded.WbSunny,
                      label = "УФ ${formatUvShort(todayDetail.uvIndex)}",
                    )
                  }
                }
              }

              NewYearSnowCap(
                cornerRadius = heroRadius,
                modifier = Modifier.fillMaxWidth().height(14.dp).align(Alignment.TopCenter),
              )
            }

            // Hourly Forecast Row — Equal-width exact fit, zero clipped items, full D-pad cursor support
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                WeatherOutlinedText(
                  text = "Погода сегодня по часам",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.textPrimary,
                  fontWeight = FontWeight.Bold,
                  strokeWidth = 2.2.dp,
                  maxLines = 1,
                )
                Row(
                  modifier =
                    Modifier.clip(RoundedCornerShape(50))
                      .background(Color(0xB309101C))
                      .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                      .clickable { switchToPage(1, focusContent = true) }
                      .padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = if (selectedRangeDays == 3) "Прогноз на 3 дня" else "Прогноз на 7 дней",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF86EFAC),
                    fontWeight = FontWeight.SemiBold,
                  )
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Открыть прогноз",
                    tint = Color(0xFF86EFAC),
                    modifier = Modifier.size(16.dp),
                  )
                }
              }

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .focusGroup()
                    .testTag("weather_hourly_row"),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
              ) {
                visibleHourlyList.forEachIndexed { idx, item ->
                  WeatherHourCard(
                    item = item,
                    isCurrent = idx == 0,
                    isCompact = isCompact,
                    onFocused = { lastFocusedHourIdx = idx },
                    onNavigateUp = navigateUpToToggle,
                    onNavigateDown = { switchToPage(1, focusContent = true) },
                    isFirst = idx == 0,
                    isLast = idx == visibleHourlyList.lastIndex,
                    modifier =
                      Modifier.weight(1f)
                        .height(if (isCompact) 118.dp else 134.dp)
                        .focusRequester(hourFocusRequesters[idx])
                        .testTag("weather_hour_card_$idx"),
                  )
                }
              }
            }
          }

          // PAGE 1: Full-screen 3-day or 7-day Forecast
          Column(
            modifier =
              Modifier.fillMaxSize()
                .graphicsLayer {
                  val p = pageProgressState.value
                  translationY = (1f - p) * size.height
                  alpha = (p * 1.15f).coerceIn(0f, 1f)
                }
                .focusProperties {
                  enter = {
                    if (latestActivePage == 1) FocusRequester.Default else FocusRequester.Cancel
                  }
                }
                .focusGroup()
                .testTag("weather_page_forecast"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              WeatherOutlinedText(
                text =
                  if (selectedRangeDays == 3) "Прогноз на 3 дня"
                  else "Подробный прогноз на 7 дней",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                strokeWidth = 2.4.dp,
                maxLines = 1,
              )

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                WeatherMetricChip(
                  icon = Icons.Rounded.Thermostat,
                  label = "${formatSignedTemp(rangeMax)} … ${formatSignedTemp(rangeMin)}",
                )
                if (!isCompact) {
                  WeatherMetricChip(
                    icon = Icons.Rounded.WbTwilight,
                    label = "${todaySolar.first} – ${todaySolar.second}",
                  )
                }
              }
            }

            if (selectedRangeDays == 3) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .weight(1f)
                    .focusGroup()
                    .testTag("weather_3day_container"),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                threeDayList.forEachIndexed { idx, day ->
                  ThreeDayForecastCard(
                    day = day,
                    dayOffset = idx,
                    weekMin = rangeMin,
                    weekMax = rangeMax,
                    isToday = idx == 0,
                    isCompact = isCompact,
                    onNavigateUp = { switchToPage(0, focusContent = true) },
                    isFirst = idx == 0,
                    isLast = idx == threeDayList.lastIndex,
                    modifier =
                      Modifier.weight(1f)
                        .fillMaxHeight()
                        .then(if (idx == 0) Modifier.focusRequester(firstForecastFocusRequester) else Modifier)
                        .testTag("weather_3day_card_$idx"),
                  )
                }
              }
            } else {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .weight(1f)
                    .focusGroup()
                    .testTag("weather_7day_container"),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp),
              ) {
                weeklyList.forEachIndexed { idx, day ->
                  SevenDayForecastCard(
                    day = day,
                    dayOffset = idx,
                    weekMin = rangeMin,
                    weekMax = rangeMax,
                    isToday = idx == 0,
                    isCompact = isCompact,
                    onNavigateUp = { switchToPage(0, focusContent = true) },
                    isFirst = idx == 0,
                    isLast = idx == weeklyList.lastIndex,
                    modifier =
                      Modifier.weight(1f)
                        .fillMaxHeight()
                        .then(if (idx == 0) Modifier.focusRequester(firstForecastFocusRequester) else Modifier)
                        .testTag("weather_7day_card_$idx"),
                  )
                }
              }
            }
          }
        }

          // Dedicated right-edge lane so the vertical dot indicator never overlaps cards
          Box(
            modifier = Modifier.width(44.dp).fillMaxHeight(),
            contentAlignment = Alignment.CenterEnd,
          ) {
            WeatherVerticalPageIndicator(
              activePage = activePage,
              pageCount = 2,
              onSelectPage = { page -> switchToPage(page, focusContent = true) },
              modifier = Modifier.testTag("weather_page_indicator"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherVerticalPageIndicator(
  activePage: Int,
  pageCount: Int,
  onSelectPage: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerShape = remember { RoundedCornerShape(999.dp) }
  Box(
    modifier = modifier,
    contentAlignment = Alignment.CenterEnd,
  ) {
    // Slim visual capsule pinned flush right with clear dark backdrop and crisp outline
    Column(
      modifier =
        Modifier.clip(containerShape)
          .background(Color(0xC7080D18))
          .border(1.2.dp, Color.White.copy(alpha = 0.42f), containerShape)
          .padding(horizontal = 6.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      repeat(pageCount) { index ->
        val isActive = index == activePage
        val dotColor by
          animateColorAsState(
            targetValue =
              if (isActive) Color(0xFF22C55E) else Color.White.copy(alpha = 0.34f),
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "weather_page_dot_color_$index",
          )
        val dotBorderColor by
          animateColorAsState(
            targetValue =
              if (isActive) Color(0xFFBBF7D0) else Color.White.copy(alpha = 0.86f),
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "weather_page_dot_border_$index",
          )
        val dotSize by
          animateDpAsState(
            targetValue = if (isActive) 10.dp else 8.dp,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "weather_page_dot_size_$index",
          )
        Box(
          modifier =
            Modifier.size(dotSize)
              .clip(CircleShape)
              .background(dotColor)
              .border(
                width = if (isActive) 1.4.dp else 1.2.dp,
                color = dotBorderColor,
                shape = CircleShape,
              )
        )
      }
    }

    // Accessible 48dp touch targets aligned right over the slim pill without inflating the visual border
    Column(
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      repeat(pageCount) { index ->
        Box(
          modifier =
            Modifier.size(width = 44.dp, height = 48.dp)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onSelectPage(index) },
              )
        )
      }
    }
  }
}

@Composable
private fun WeatherOutlinedText(
  text: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
  fontWeight: FontWeight? = null,
  strokeWidth: Dp = 2.2.dp,
  outlineColor: Color = Color(0xDE040812),
  maxLines: Int = 1,
) {
  val strokeWidthPx = with(LocalDensity.current) { strokeWidth.toPx() }
  val outlineShadow = remember { Shadow(color = Color(0xA6000000), offset = Offset(0f, 1.5f), blurRadius = 5f) }
  val resolvedFontWeight = fontWeight ?: style.fontWeight
  Box(modifier = modifier) {
    Text(
      text = text,
      style =
        style.copy(
          drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round, cap = StrokeCap.Round),
          shadow = outlineShadow,
        ),
      color = outlineColor,
      fontWeight = resolvedFontWeight,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = text,
      style = style,
      color = color,
      fontWeight = resolvedFontWeight,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun WeatherHourCard(
  item: WeatherHourPoint,
  isCurrent: Boolean,
  isCompact: Boolean,
  onFocused: () -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  isFirst: Boolean,
  isLast: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  val visual = weatherConditionVisual(item.condition)
  val hourRadius = if (isMacOs) 18.dp else 16.dp
  val hourShape = remember(hourRadius) { RoundedCornerShape(hourRadius) }
  val latestOnFocused by rememberUpdatedState(onFocused)
  val latestOnUp by rememberUpdatedState(onNavigateUp)
  val latestOnDown by rememberUpdatedState(onNavigateDown)

  val bgColor =
    when {
      isFocused && isMacOs -> Color(0xD61E293B)
      isFocused -> colors.surfaceGlassStrong.copy(alpha = 0.94f)
      isCurrent -> Color(0xB316263A)
      isMacOs -> Color(0x90121622)
      else -> colors.surfaceGlass
    }
  val borderColor =
    when {
      isFocused -> Color.White
      isCurrent -> colors.glowAccent.copy(alpha = 0.72f)
      isMacOs -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }
  val borderWidth = if (isFocused) 2.5.dp else if (isCurrent) 1.5.dp else 1.dp

  Box(
    modifier =
      modifier
        .background(color = bgColor, shape = hourShape)
        .border(width = borderWidth, color = borderColor, shape = hourShape)
        .onFocusChanged {
          isFocused = it.isFocused
          if (it.isFocused) latestOnFocused()
        }
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          when (keyEvent.key) {
            Key.DirectionUp -> {
              latestOnUp()
              true
            }
            Key.DirectionDown -> {
              latestOnDown()
              true
            }
            Key.DirectionLeft -> isFirst
            Key.DirectionRight -> isLast
            else -> false
          }
        }
        .focusable()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = if (isCompact) 8.dp else 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = item.time,
        style = MaterialTheme.typography.labelMedium,
        color = if (isFocused || isCurrent) Color.White else colors.textSecondary,
        fontWeight = if (isCurrent || isFocused) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1,
      )
      Box(
        modifier =
          Modifier.size(if (isCompact) 34.dp else 40.dp)
            .background(visual.glowColor, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = visual.icon,
          contentDescription = item.condition,
          tint = visual.tint,
          modifier = Modifier.size(if (isCompact) 20.dp else 24.dp),
        )
      }
      Text(
        text = formatSignedTemp(item.temp),
        style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
        color = if (isFocused) Color.White else colors.textPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      val subLabel =
        when {
          item.pop > 0 -> "${item.pop}%"
          item.windSpeedMs >= 0 -> "${item.windSpeedMs} м/с"
          else -> item.condition
        }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        if (item.pop > 0) {
          Icon(
            imageVector = Icons.Rounded.WaterDrop,
            contentDescription = null,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(11.dp),
          )
        } else if (item.windSpeedMs >= 0) {
          Icon(
            imageVector = Icons.Rounded.Air,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(11.dp),
          )
        }
        Text(
          text = subLabel,
          style = MaterialTheme.typography.labelSmall,
          color = if (item.pop > 0) Color(0xFFBAE6FD) else colors.textSecondary,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    NewYearSnowCap(
      cornerRadius = hourRadius,
      modifier = Modifier.fillMaxWidth().height(9.dp).align(Alignment.TopCenter),
    )
  }
}

@Composable
private fun WeatherRangeButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusScale by
    animateFloatAsState(
      targetValue = if (active) 1.05f else 1f,
      animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
      label = "weather_range_scale",
    )

  // Distinct ocean-teal for selected-idle vs crisp high-contrast light pill for D-pad focus cursor
  val pillBrush =
    remember(selected, active, isMacOs) {
      when {
        active ->
          Brush.horizontalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)))
        selected ->
          Brush.horizontalGradient(listOf(Color(0xFF0E7490), Color(0xFF0F766E)))
        isMacOs ->
          Brush.horizontalGradient(listOf(Color(0x661E293B), Color(0x661E293B)))
        else ->
          Brush.horizontalGradient(listOf(Color(0x551E293B), Color(0x551E293B)))
      }
    }
  val borderColor =
    when {
      active -> Color(0xFF38BDF8)
      selected -> Color(0xFF22D3EE)
      else -> Color.White.copy(alpha = 0.14f)
    }
  val borderWidth =
    when {
      active -> 2.5.dp
      selected -> 1.5.dp
      else -> 1.dp
    }
  val contentTint =
    when {
      active -> Color(0xFF0F172A)
      selected -> Color.White
      isMacOs -> Color.White.copy(alpha = 0.84f)
      else -> colors.textSecondary
    }
  val pillShape = RoundedCornerShape(50)

  Box(
    modifier =
      modifier
        .defaultMinSize(minWidth = 142.dp, minHeight = 48.dp)
        .graphicsLayer {
          scaleX = focusScale
          scaleY = focusScale
        }
        .background(brush = pillBrush, shape = pillShape)
        .border(width = borderWidth, color = borderColor, shape = pillShape)
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              when (event.type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (selected && !active) Color(0xFF67E8F9) else contentTint,
        modifier = Modifier.size(17.dp),
      )
      Text(
        text = label,
        color = contentTint,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected || active) FontWeight.Bold else FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 1,
      )
      if (selected) {
        Box(
          modifier =
            Modifier.size(7.dp)
              .background(if (active) Color(0xFF0E7490) else Color(0xFF5EEAD4), CircleShape)
        )
      }
    }
  }
}

@Composable
private fun WeatherMetricChip(
  icon: ImageVector,
  label: String,
) {
  val colors = ViturTheme.colors
  val chipShape = RoundedCornerShape(12.dp)
  Box(
    modifier =
      Modifier.background(Color.White.copy(alpha = 0.12f), chipShape)
        .border(1.dp, Color.White.copy(alpha = 0.16f), chipShape),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.glowAccent,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        color = Color.White.copy(alpha = 0.92f),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
private fun ThreeDayForecastCard(
  day: WeatherDayPoint,
  dayOffset: Int = 0,
  weekMin: Int,
  weekMax: Int,
  isToday: Boolean,
  isCompact: Boolean,
  onNavigateUp: () -> Unit,
  isFirst: Boolean,
  isLast: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val cardShape = remember { RoundedCornerShape(22.dp) }
  val bgColor =
    when {
      active && isMacOs -> Color(0xD41B2638)
      active -> colors.surfaceGlassStrong.copy(alpha = 0.94f)
      isToday -> Color(0xA6132234)
      isMacOs -> Color(0x90121622)
      else -> colors.surfaceGlass.copy(alpha = 0.80f)
    }
  val borderColor =
    when {
      active -> Color.White
      isToday -> colors.glowAccent.copy(alpha = 0.56f)
      isMacOs -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }

  Box(
    modifier =
      modifier
        .background(color = bgColor, shape = cardShape)
        .border(width = if (active) 2.5.dp else if (isToday) 1.5.dp else 1.dp, color = borderColor, shape = cardShape)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          when (keyEvent.key) {
            Key.DirectionUp -> {
              latestOnNavigateUp()
              true
            }
            Key.DirectionDown -> true
            Key.DirectionLeft -> isFirst
            Key.DirectionRight -> isLast
            else -> false
          }
        }
        .pointerInput(day.dayName) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              when (event.type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .focusable()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = if (isCompact) 14.dp else 18.dp, vertical = if (isCompact) 12.dp else 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top: Day name + date + precipitation badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = day.dayName,
            color = if (active) Color.White else colors.textPrimary,
            style = if (isCompact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = day.date,
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Box(
          modifier =
            Modifier.background(
              color = if (day.pop > 0) colors.glowAccent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
              shape = RoundedCornerShape(10.dp),
            )
              .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WaterDrop,
              contentDescription = "Вероятность осадков",
              tint = if (day.pop > 0) Color(0xFF38BDF8) else colors.textSecondary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${day.pop}%",
              color = Color.White,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Middle: Large weather icon + condition + big Day/Night temps + range bar
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(if (isCompact) 50.dp else 62.dp)
              .background(visual.glowColor, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = visual.icon,
            contentDescription = day.condition,
            tint = visual.tint,
            modifier = Modifier.size(if (isCompact) 28.dp else 36.dp),
          )
        }
        Text(
          text = day.condition,
          color = Color.White,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = formatSignedTemp(day.tempMax),
            fontSize = if (isCompact) 28.sp else 36.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "/ ${formatSignedTemp(day.tempMin)}",
            style = MaterialTheme.typography.titleLarge,
            color = colors.textSecondary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }
        TemperatureRangeBar(
          dayMin = day.tempMin,
          dayMax = day.tempMax,
          weekMin = weekMin,
          weekMax = weekMax,
          modifier = Modifier.fillMaxWidth().height(7.dp),
        )
      }

      val (resolvedSunrise, resolvedSunset) =
        remember(day.sunrise, day.sunset, dayOffset) { resolveDaylightInfo(day, dayOffset) }
      val daylightDuration =
        remember(resolvedSunrise, resolvedSunset) {
          formatDaylightDuration(resolvedSunrise, resolvedSunset)
        }
      val daylightText =
        if (daylightDuration != null) "$resolvedSunrise–$resolvedSunset • $daylightDuration"
        else "$resolvedSunrise–$resolvedSunset"

      // Bottom useful weather detail grid (Wind + Precip + full-width horizontal Daylight bar)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ForecastStatTile(
            icon = Icons.Rounded.Air,
            label = "Ветер",
            value = if (day.windSpeedMs >= 0) "${day.windSpeedMs} м/с" else "—",
            modifier = Modifier.weight(1f),
          )
          ForecastStatTile(
            icon = Icons.Rounded.WaterDrop,
            label = "Осадки",
            value = if (day.precipMm > 0f) "${formatPrecipMm(day.precipMm)} мм" else "${day.pop}%",
            modifier = Modifier.weight(1f),
          )
        }
        val daylightTileShape = remember { RoundedCornerShape(12.dp) }
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(Color.White.copy(alpha = 0.08f), daylightTileShape)
              .border(1.dp, Color.White.copy(alpha = 0.12f), daylightTileShape)
              .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WbTwilight,
            contentDescription = "Световой день",
            tint = colors.glowAccent,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Световой день",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = daylightText,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            softWrap = false,
            maxLines = 1,
          )
        }
      }
    }
    NewYearSnowCap(
      cornerRadius = 22.dp,
      modifier = Modifier.fillMaxWidth().height(12.dp).align(Alignment.TopCenter),
    )
  }
}

@Composable
private fun ForecastStatTile(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val tileShape = remember { RoundedCornerShape(12.dp) }
  Box(
    modifier =
      modifier
        .background(Color.White.copy(alpha = 0.08f), tileShape)
        .border(1.dp, Color.White.copy(alpha = 0.12f), tileShape)
        .padding(horizontal = 10.dp, vertical = 6.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.glowAccent,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = label,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun shortDayTitle(raw: String): String {
  val trimmed = raw.trim()
  return when (trimmed.lowercase(Locale.ROOT)) {
    "понедельник", "пн." -> "Пн"
    "вторник", "вт." -> "Вт"
    "среда", "ср." -> "Ср"
    "четверг", "чт." -> "Чт"
    "пятница", "пт." -> "Пт"
    "суббота", "сб." -> "Сб"
    "воскресенье", "вс." -> "Вс"
    else -> trimmed
  }
}

internal fun estimateSolarTimesForDayOfYear(dayOfYear: Int): Pair<String, String> {
  val safeDay = dayOfYear.coerceIn(1, 366)
  val declDeg = -23.44 * cos(2.0 * PI * (safeDay + 10) / 365.0)
  val latRad = 53.9 * PI / 180.0
  val declRad = declDeg * PI / 180.0
  val cosHour = (-kotlin.math.tan(latRad) * kotlin.math.tan(declRad)).coerceIn(-0.92, 0.92)
  val halfDayMinutes = (kotlin.math.acos(cosHour) * 180.0 / PI / 15.0) * 60.0
  val solarNoonMinutes = 13 * 60 + 8
  val sunriseMin = (solarNoonMinutes - halfDayMinutes).roundToInt().coerceIn(210, 620)
  val sunsetMin = (solarNoonMinutes + halfDayMinutes).roundToInt().coerceIn(920, 1340)
  return String.format(Locale.US, "%02d:%02d", sunriseMin / 60, sunriseMin % 60) to
    String.format(Locale.US, "%02d:%02d", sunsetMin / 60, sunsetMin % 60)
}

internal fun resolveDaylightInfo(day: WeatherDayPoint?, dayOffset: Int): Pair<String, String> {
  val rawSunrise = day?.sunrise?.trim().orEmpty()
  val rawSunset = day?.sunset?.trim().orEmpty()
  if (rawSunrise.isNotEmpty() && rawSunset.isNotEmpty()) {
    return rawSunrise to rawSunset
  }
  val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
  val (estSunrise, estSunset) = estimateSolarTimesForDayOfYear(cal.get(Calendar.DAY_OF_YEAR))
  return (rawSunrise.ifEmpty { estSunrise }) to (rawSunset.ifEmpty { estSunset })
}

internal fun formatDaylightDuration(sunrise: String, sunset: String): String? {
  fun parseMin(hhmm: String): Int? {
    val parts = hhmm.trim().split(':')
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
  }
  val start = parseMin(sunrise) ?: return null
  val end = parseMin(sunset) ?: return null
  val diff = end - start
  if (diff <= 0) return null
  return "${diff / 60} ч ${diff % 60} м"
}

@Composable
private fun SevenDayForecastCard(
  day: WeatherDayPoint,
  dayOffset: Int = 0,
  weekMin: Int,
  weekMax: Int,
  isToday: Boolean,
  isCompact: Boolean,
  onNavigateUp: () -> Unit,
  isFirst: Boolean,
  isLast: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val cardShape = remember { RoundedCornerShape(20.dp) }
  val badgeShape = remember { RoundedCornerShape(8.dp) }
  val dayTitle = remember(day.dayName) { shortDayTitle(day.dayName) }
  val bgColor =
    when {
      active && isMacOs -> Color(0xD41B2638)
      active -> colors.surfaceGlassStrong.copy(alpha = 0.94f)
      isToday -> Color(0xA6132234)
      isMacOs -> Color(0x90121622)
      else -> colors.surfaceGlass.copy(alpha = 0.80f)
    }
  val borderColor =
    when {
      active -> Color.White
      isToday -> colors.glowAccent.copy(alpha = 0.56f)
      isMacOs -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }

  Box(
    modifier =
      modifier
        .background(color = bgColor, shape = cardShape)
        .border(
          width = if (active) 2.5.dp else if (isToday) 1.5.dp else 1.dp,
          color = borderColor,
          shape = cardShape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          when (keyEvent.key) {
            Key.DirectionUp -> {
              latestOnNavigateUp()
              true
            }
            Key.DirectionDown -> true
            Key.DirectionLeft -> isFirst
            Key.DirectionRight -> isLast
            else -> false
          }
        }
        .pointerInput(day.dayName, day.date) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              when (event.type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .focusable()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(
            horizontal = if (isCompact) 6.dp else 9.dp,
            vertical = if (isCompact) 10.dp else 12.dp,
          ),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top: Day name + date + precipitation pill badge
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = dayTitle,
          color = if (active || isToday) Color.White else colors.textPrimary,
          style = if (isCompact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
        Text(
          text = day.date,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
          modifier =
            Modifier.background(
              color =
                if (day.pop > 0) colors.glowAccent.copy(alpha = 0.20f)
                else Color.White.copy(alpha = 0.08f),
              shape = badgeShape,
            )
              .padding(horizontal = 7.dp, vertical = 2.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WaterDrop,
              contentDescription = "Вероятность осадков",
              tint = if (day.pop > 0) Color(0xFF38BDF8) else colors.textSecondary,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = "${day.pop}%",
              color = Color.White,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      // Middle: Glowing icon + condition + Day/Night temperatures + range bar
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(if (isCompact) 38.dp else 48.dp)
              .background(visual.glowColor, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = visual.icon,
            contentDescription = day.condition,
            tint = visual.tint,
            modifier = Modifier.size(if (isCompact) 22.dp else 28.dp),
          )
        }
        Text(
          text = day.condition,
          color = Color.White.copy(alpha = 0.94f),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          minLines = if (isCompact) 1 else 2,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
          Text(
            text = formatSignedTemp(day.tempMax),
            fontSize = if (isCompact) 20.sp else 26.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
          Text(
            text = formatSignedTemp(day.tempMin),
            style = if (isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
          )
        }
        TemperatureRangeBar(
          dayMin = day.tempMin,
          dayMax = day.tempMax,
          weekMin = weekMin,
          weekMax = weekMax,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp).height(6.dp),
        )
      }

      // Bottom: Compact stat pills echoing ThreeDayForecastCard (no UV)
      val (daySunrise, daySunset) =
        remember(day.sunrise, day.sunset, dayOffset) { resolveDaylightInfo(day, dayOffset) }
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SevenDayCompactStatPill(
          icon = Icons.Rounded.Air,
          value = if (day.windSpeedMs >= 0) "${day.windSpeedMs} м/с" else "—",
          iconTint = colors.glowAccent,
        )
        SevenDayCompactStatPill(
          icon = Icons.Rounded.WaterDrop,
          value = if (day.precipMm > 0f) "${formatPrecipMm(day.precipMm)} мм" else "0 мм",
          iconTint = if (day.pop > 0 || day.precipMm > 0f) Color(0xFF38BDF8) else colors.textSecondary,
        )
        if (!isCompact) {
          SevenDayCompactStatPill(
            icon = Icons.Rounded.WbTwilight,
            value = "$daySunrise–$daySunset",
            iconTint = colors.glowAccent,
          )
        }
      }
    }
    NewYearSnowCap(
      cornerRadius = 20.dp,
      modifier = Modifier.fillMaxWidth().height(10.dp).align(Alignment.TopCenter),
    )
  }
}

@Composable
private fun SevenDayCompactStatPill(
  icon: ImageVector,
  value: String,
  iconTint: Color,
  modifier: Modifier = Modifier,
) {
  val tileShape = remember { RoundedCornerShape(9.dp) }
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(Color.White.copy(alpha = 0.08f), tileShape)
        .border(1.dp, Color.White.copy(alpha = 0.11f), tileShape)
        .padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(11.dp),
    )
    Text(
      text = value,
      color = Color.White.copy(alpha = 0.92f),
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun TemperatureRangeBar(
  dayMin: Int,
  dayMax: Int,
  weekMin: Int,
  weekMax: Int,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val span = (weekMax - weekMin).coerceAtLeast(1).toFloat()
  val startFraction = ((dayMin - weekMin) / span).coerceIn(0f, 0.85f)
  val endFraction = ((dayMax - weekMin) / span).coerceIn(startFraction + 0.15f, 1f)
  val fillColor = if (dayMax >= 15) Color(0xFFFBBF24) else colors.glowAccent
  val trackColor = Color.White.copy(alpha = 0.14f)

  Canvas(modifier = modifier) {
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
      color = trackColor,
      topLeft = Offset.Zero,
      size = size,
      cornerRadius = radius,
    )
    val barX = size.width * startFraction
    val barW = (size.width * (endFraction - startFraction)).coerceAtLeast(size.height)
    drawRoundRect(
      color = fillColor,
      topLeft = Offset(barX, 0f),
      size = Size(barW.coerceAtMost(size.width - barX), size.height),
      cornerRadius = radius,
    )
  }
}

private fun formatPrecipMm(mm: Float): String =
  if (mm >= 10f) "${mm.roundToInt()}" else String.format(Locale.US, "%.1f", mm).replace('.', ',')

private fun formatUvShort(uv: Float): String =
  if (uv % 1f == 0f || uv >= 10f) "${uv.roundToInt()}"
  else String.format(Locale.US, "%.1f", uv).replace('.', ',')

private data class WeatherVisual(
  val icon: ImageVector,
  val tint: Color,
  val glowColor: Color,
)

private fun weatherConditionVisual(condition: String): WeatherVisual {
  val c = condition.lowercase()
  return when {
    c.contains("ясно") || c.contains("солн") ->
      WeatherVisual(Icons.Rounded.WbSunny, Color(0xFFFBBF24), Color(0x33FBBF24))
    c.contains("снег") || c.contains("метель") || c.contains("мороз") ->
      WeatherVisual(Icons.Rounded.AcUnit, Color(0xFF67E8F9), Color(0x3367E8F9))
    c.contains("дожд") || c.contains("ливень") || c.contains("морос") ->
      WeatherVisual(Icons.Rounded.WaterDrop, Color(0xFF38BDF8), Color(0x3338BDF8))
    c.contains("гроза") ->
      WeatherVisual(Icons.Rounded.Thunderstorm, Color(0xFFF59E0B), Color(0x33F59E0B))
    c.contains("туман") || c.contains("дымк") ->
      WeatherVisual(Icons.Rounded.Cloud, Color(0xFFCBD5E1), Color(0x33CBD5E1))
    c.contains("малооблачно") || c.contains("перемен") ->
      WeatherVisual(Icons.Rounded.WbCloudy, Color(0xFFFDE047), Color(0x3338BDF8))
    else ->
      WeatherVisual(Icons.Rounded.Cloud, Color(0xFFBAE6FD), Color(0x3338BDF8))
  }
}

private fun formatSignedTemp(temp: Int): String = if (temp > 0) "+$temp°" else "$temp°"

enum class WeatherEffectType(val displayName: String) {
  SNOW("Снег"),
  RAIN("Дождь"),
  THUNDERSTORM("Гроза"),
  FOG("Туман"),
  CLOUDS("Облачно"),
  SUNNY("Ясно / Солнце"),
}

fun resolveWeatherEffect(conditionText: String): WeatherEffectType {
  val lower = conditionText.lowercase(Locale.ROOT)
  return when {
    lower.contains("гроз") || lower.contains("шторм") -> WeatherEffectType.THUNDERSTORM
    lower.contains("снег") || lower.contains("метел") || lower.contains("пург") || lower.contains("град") ->
      WeatherEffectType.SNOW
    lower.contains("дожд") || lower.contains("ливен") || lower.contains("морос") || lower.contains("кап") ->
      WeatherEffectType.RAIN
    lower.contains("туман") || lower.contains("дымк") || lower.contains("мгл") ->
      WeatherEffectType.FOG
    lower.contains("пасмур") || lower.contains("облач") ->
      WeatherEffectType.CLOUDS
    else -> WeatherEffectType.SUNNY
  }
}

private data class SnowflakeParticle(
  val initialX: Float,
  val speed: Float,
  val swayFreq: Float,
  val swayAmp: Float,
  val sizePx: Float,
  val alpha: Float,
  val spinSpeed: Float,
  val variant: Int,
  val seed: Float,
)

private data class RainParticle(
  val xRatio: Float,
  val speed: Float,
  val length: Float,
  val strokeWidth: Float,
  val alpha: Float,
  val isNear: Boolean,
  val seed: Float,
)

private data class CardDropletParticle(
  val xRatio: Float,
  val yRatio: Float,
  val radius: Float,
  val alpha: Float,
  val slideSpeed: Float,
  val trailLen: Float,
  val seed: Float,
)

private data class CloudParticle(
  val initialX: Float,
  val yRatio: Float,
  val widthFactor: Float,
  val heightFactor: Float,
  val speed: Float,
  val alpha: Float,
  val seed: Float,
  val variant: Int,
)

private data class MistStreakParticle(
  val initialX: Float,
  val yRatio: Float,
  val widthFactor: Float,
  val heightFactor: Float,
  val speed: Float,
  val direction: Float,
  val alpha: Float,
  val seed: Float,
)

private data class SunMoteParticle(
  val xRatio: Float,
  val speed: Float,
  val radius: Float,
  val color: Color,
  val seed: Float,
)

private fun createSoftRadialSprite(colors: IntArray, stops: FloatArray, sizePx: Int = 64): ImageBitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val half = sizePx / 2f
  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    shader = RadialGradient(half, half, half, colors, stops, Shader.TileMode.CLAMP)
  }
  canvas.drawCircle(half, half, half, paint)
  return bmp.asImageBitmap()
}

private fun createCumulusCloudSprite(variant: Int = 0): ImageBitmap {
  val w = 240
  val h = 116
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)

  val puffs =
    if (variant == 0) {
      listOf(
        Triple(0.24f * w, 0.62f * h, 0.23f * h),
        Triple(0.41f * w, 0.44f * h, 0.31f * h),
        Triple(0.58f * w, 0.48f * h, 0.29f * h),
        Triple(0.75f * w, 0.62f * h, 0.22f * h),
        Triple(0.50f * w, 0.64f * h, 0.27f * h),
      )
    } else {
      listOf(
        Triple(0.22f * w, 0.64f * h, 0.21f * h),
        Triple(0.36f * w, 0.50f * h, 0.27f * h),
        Triple(0.54f * w, 0.41f * h, 0.33f * h),
        Triple(0.72f * w, 0.55f * h, 0.26f * h),
        Triple(0.84f * w, 0.66f * h, 0.17f * h),
      )
    }

  val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
  // Soft cool under-shadow layer for 3D depth
  for ((cx, cy, r) in puffs) {
    basePaint.shader =
      RadialGradient(
        cx,
        cy + r * 0.18f,
        r * 1.15f,
        intArrayOf(0xAA94A3B8.toInt(), 0x5564748B.toInt(), 0x0064748B),
        floatArrayOf(0f, 0.65f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy + r * 0.14f, r * 1.05f, basePaint)
  }

  // Luminous upper cumulus domes
  for ((cx, cy, r) in puffs) {
    basePaint.shader =
      RadialGradient(
        cx - r * 0.12f,
        cy - r * 0.22f,
        r * 1.05f,
        intArrayOf(0xFFF8FAFC.toInt(), 0xE6E2E8F0.toInt(), 0x00CBD5E1),
        floatArrayOf(0f, 0.68f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, r, basePaint)
  }

  // Horizontal base deck connecting puffs cleanly
  val deckPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        LinearGradient(
          0f,
          h * 0.48f,
          0f,
          h * 0.92f,
          intArrayOf(0x00E2E8F0, 0xDCE2E8F0.toInt(), 0x8894A3B8.toInt(), 0x0064748B),
          floatArrayOf(0f, 0.35f, 0.72f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawRoundRect(w * 0.12f, h * 0.48f, w * 0.88f, h * 0.90f, h * 0.20f, h * 0.20f, deckPaint)

  return bmp.asImageBitmap()
}

private fun createHorizontalMistSprite(): ImageBitmap {
  val w = 256
  val h = 56
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val cx = w / 2f
  val cy = h / 2f
  val paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        RadialGradient(
          cx,
          cy,
          cx,
          intArrayOf(0xCCE2E8F0.toInt(), 0x77CBD5E1.toInt(), 0x2294A3B8, 0x0094A3B8),
          floatArrayOf(0f, 0.45f, 0.78f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.save()
  canvas.scale(1f, h.toFloat() / w.toFloat(), cx, cy)
  canvas.drawCircle(cx, cy, cx, paint)
  canvas.restore()
  return bmp.asImageBitmap()
}

/** Soft multi-lobed fluffy snowflake puff for realistic depth-of-field snow. */
private fun createFluffySnowSprite(sizePx: Int = 64): ImageBitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val c = sizePx / 2f
  val paint = Paint(Paint.ANTI_ALIAS_FLAG)
  val lobes =
    listOf(
      Triple(0f, 0f, c * 0.62f),
      Triple(-c * 0.22f, -c * 0.14f, c * 0.36f),
      Triple(c * 0.20f, -c * 0.18f, c * 0.34f),
      Triple(-c * 0.18f, c * 0.22f, c * 0.36f),
      Triple(c * 0.22f, c * 0.16f, c * 0.32f),
      Triple(0f, -c * 0.28f, c * 0.26f),
    )
  for ((ox, oy, r) in lobes) {
    paint.shader =
      RadialGradient(
        c + ox,
        c + oy,
        r,
        intArrayOf(0xFFFFFFFF.toInt(), 0xCCEEF6FF.toInt(), 0x55DCEBFF, 0x00DCEBFF),
        floatArrayOf(0f, 0.38f, 0.72f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(c + ox, c + oy, r, paint)
  }
  return bmp.asImageBitmap()
}

/** Delicate 6-arm crystalline snowflake with soft halo glow. */
private fun createCrystalSnowflakeSprite(sizePx: Int = 72): ImageBitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val c = sizePx / 2f
  val armLen = c * 0.80f

  val haloPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        RadialGradient(
          c,
          c,
          c * 0.88f,
          intArrayOf(0xAAFFFFFF.toInt(), 0x44E0F2FE, 0x00E0F2FE),
          floatArrayOf(0f, 0.50f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawCircle(c, c, c * 0.88f, haloPaint)

  val armPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xF2F8FAFC.toInt()
      strokeWidth = sizePx * 0.045f
      strokeCap = Paint.Cap.ROUND
      style = Paint.Style.STROKE
    }
  val branchPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xDDE0F2FE.toInt()
      strokeWidth = sizePx * 0.032f
      strokeCap = Paint.Cap.ROUND
      style = Paint.Style.STROKE
    }

  for (i in 0 until 6) {
    canvas.save()
    canvas.rotate(i * 60f, c, c)
    canvas.drawLine(c, c, c, c - armLen, armPaint)
    val b1Y = c - armLen * 0.44f
    val b1Len = armLen * 0.30f
    canvas.drawLine(c, b1Y, c - b1Len * 0.72f, b1Y - b1Len * 0.68f, branchPaint)
    canvas.drawLine(c, b1Y, c + b1Len * 0.72f, b1Y - b1Len * 0.68f, branchPaint)
    val b2Y = c - armLen * 0.72f
    val b2Len = armLen * 0.22f
    canvas.drawLine(c, b2Y, c - b2Len * 0.70f, b2Y - b2Len * 0.70f, branchPaint)
    canvas.drawLine(c, b2Y, c + b2Len * 0.70f, b2Y - b2Len * 0.70f, branchPaint)
    canvas.restore()
  }

  val corePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFFFFFF.toInt()
      style = Paint.Style.FILL
    }
  canvas.drawCircle(c, c, sizePx * 0.065f, corePaint)
  return bmp.asImageBitmap()
}

/** Realistic layered solar corona and bright photosphere core. */
private fun createSunCoronaSprite(sizePx: Int = 192): ImageBitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val c = sizePx / 2f

  // Wide warm atmospheric scatter
  val outerPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        RadialGradient(
          c,
          c,
          c,
          intArrayOf(
            0xB8FEF3C7.toInt(),
            0x78FDE047,
            0x3BF59E0B,
            0x14EA580C,
            0x00EA580C,
          ),
          floatArrayOf(0f, 0.22f, 0.45f, 0.72f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawCircle(c, c, c, outerPaint)

  // Intense solar photosphere disc with soft chromosphere edge
  val corePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader =
        RadialGradient(
          c,
          c,
          c * 0.28f,
          intArrayOf(
            0xFFFFFFFF.toInt(),
            0xF8FFFBEB.toInt(),
            0xCCFDE047.toInt(),
            0x00F59E0B,
          ),
          floatArrayOf(0f, 0.45f, 0.78f, 1f),
          Shader.TileMode.CLAMP,
        )
    }
  canvas.drawCircle(c, c, c * 0.28f, corePaint)
  return bmp.asImageBitmap()
}

private class WeatherOverlayParticles {
  val snowflakes = run {
    val rand = Random(42)
    List(36) { idx ->
      val depth =
        when {
          idx % 6 == 0 -> 2 // near fluffy / crystal
          idx % 2 == 0 -> 1 // mid crisp flakes
          else -> 0 // far bokeh snow
        }
      val speed =
        when (depth) {
          2 -> 0.088f + rand.nextFloat() * 0.068f
          1 -> 0.056f + rand.nextFloat() * 0.048f
          else -> 0.032f + rand.nextFloat() * 0.030f
        }
      val sizePx =
        when (depth) {
          2 -> 16f + rand.nextFloat() * 14f
          1 -> 10f + rand.nextFloat() * 9f
          else -> 5.5f + rand.nextFloat() * 5.0f
        }
      val alpha =
        when (depth) {
          2 -> 0.74f + rand.nextFloat() * 0.24f
          1 -> 0.56f + rand.nextFloat() * 0.30f
          else -> 0.28f + rand.nextFloat() * 0.28f
        }
      val variant =
        when (depth) {
          2 -> if (rand.nextFloat() < 0.55f) 1 else 2 // crystal or fluffy
          1 -> if (rand.nextFloat() < 0.42f) 1 else 2
          else -> 0 // soft bokeh puff
        }
      SnowflakeParticle(
        initialX = rand.nextFloat(),
        speed = speed,
        swayFreq = 0.7f + rand.nextFloat() * 1.4f,
        swayAmp = (if (depth == 2) 22f else 12f) + rand.nextFloat() * 18f,
        sizePx = sizePx,
        alpha = alpha,
        spinSpeed = (rand.nextFloat() - 0.5f) * 38f,
        variant = variant,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val raindrops = run {
    val rand = Random(101)
    List(42) { idx ->
      val isNear = idx % 3 == 0
      RainParticle(
        xRatio = rand.nextFloat(),
        speed = if (isNear) 0.92f + rand.nextFloat() * 0.65f else 0.62f + rand.nextFloat() * 0.48f,
        length = if (isNear) 28f + rand.nextFloat() * 28f else 16f + rand.nextFloat() * 18f,
        strokeWidth = if (isNear) 2.2f + rand.nextFloat() * 0.8f else 1.2f + rand.nextFloat() * 0.6f,
        alpha = if (isNear) 0.42f + rand.nextFloat() * 0.34f else 0.18f + rand.nextFloat() * 0.22f,
        isNear = isNear,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val cardDroplets = run {
    val rand = Random(777)
    List(28) { idx ->
      val isSlider = idx < 6
      val radius =
        when {
          isSlider -> 3.6f + rand.nextFloat() * 2.4f
          idx % 4 == 0 -> 3.0f + rand.nextFloat() * 2.6f
          else -> 1.4f + rand.nextFloat() * 1.8f
        }
      CardDropletParticle(
        xRatio = 0.03f + rand.nextFloat() * 0.94f,
        yRatio = rand.nextFloat(),
        radius = radius,
        alpha = 0.50f + rand.nextFloat() * 0.36f,
        slideSpeed = if (isSlider) 0.038f + rand.nextFloat() * 0.052f else 0f,
        trailLen = if (isSlider) 22f + rand.nextFloat() * 34f else 0f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val clouds =
    listOf(
      CloudParticle(0.08f, 0.14f, 0.26f, 0.30f, 0.014f, 0.56f, 0.12f, 0),
      CloudParticle(0.46f, 0.26f, 0.32f, 0.36f, 0.019f, 0.64f, 0.45f, 1),
      CloudParticle(0.78f, 0.16f, 0.22f, 0.26f, 0.012f, 0.48f, 0.73f, 0),
      CloudParticle(0.24f, 0.48f, 0.28f, 0.32f, 0.023f, 0.52f, 0.31f, 1),
      CloudParticle(0.66f, 0.40f, 0.25f, 0.28f, 0.016f, 0.44f, 0.88f, 0),
    )

  val mistStreaks =
    listOf(
      MistStreakParticle(0.10f, 0.40f, 0.68f, 0.16f, 0.022f, 1f, 0.30f, 0.1f),
      MistStreakParticle(0.55f, 0.54f, 0.76f, 0.18f, 0.017f, -1f, 0.34f, 0.4f),
      MistStreakParticle(0.28f, 0.68f, 0.82f, 0.20f, 0.026f, 1f, 0.36f, 0.7f),
      MistStreakParticle(0.72f, 0.80f, 0.70f, 0.17f, 0.019f, -1f, 0.28f, 0.9f),
    )

  val sunMotes = run {
    val rand = Random(999)
    List(14) {
      val alpha = 0.22f + rand.nextFloat() * 0.42f
      SunMoteParticle(
        xRatio = rand.nextFloat(),
        speed = 0.025f + rand.nextFloat() * 0.05f,
        radius = 1.6f + rand.nextFloat() * 2.8f,
        color = Color(0xFFFEF08A).copy(alpha = alpha),
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  // Sculpted volumetric cumulus clouds replace indistinct radial ovals
  val cumulusCloud0: ImageBitmap = createCumulusCloudSprite(variant = 0)
  val cumulusCloud1: ImageBitmap = createCumulusCloudSprite(variant = 1)
  val mistStreakSprite: ImageBitmap = createHorizontalMistSprite()
  val snowflakeBokeh: ImageBitmap =
    createSoftRadialSprite(
      colors = intArrayOf(0xEEFFFFFF.toInt(), 0x88E0F2FE.toInt(), 0x00E0F2FE),
      stops = floatArrayOf(0f, 0.48f, 1f),
      sizePx = 48,
    )
  val snowflakeCrystal: ImageBitmap = createCrystalSnowflakeSprite()
  val snowflakeFluffy: ImageBitmap = createFluffySnowSprite()
  val sunCoronaSprite: ImageBitmap = createSunCoronaSprite()
  val flashGlowSprite: ImageBitmap =
    createSoftRadialSprite(
      colors = intArrayOf(0xE0E0F2FE.toInt(), 0x7760A5FA, 0x337C3AED, 0x007C3AED),
      stops = floatArrayOf(0f, 0.35f, 0.68f, 1f),
      sizePx = 96,
    )

  val fogPathBack = Path()
  val fogPathFront = Path()
  val fogCrestPath = Path()
  val mainBoltPath = Path()
  val branchBoltPath1 = Path()
  val branchBoltPath2 = Path()
  val branchBoltPath3 = Path()
  val sunRayPath = Path()
}

@Composable
private fun WeatherDemoBadge(
  displayName: String,
  index: Int,
  total: Int,
  showHint: Boolean,
  onNextDemoEffect: () -> Unit,
  onStopDemo: () -> Unit,
) {
  val colors = ViturTheme.colors
  Surface(
    shape = RoundedCornerShape(50),
    color = colors.surfaceElevated.copy(alpha = 0.92f),
    border = BorderStroke(1.5.dp, colors.glowAccent),
    modifier =
      Modifier.clickable { onNextDemoEffect() }
        .testTag("weather_demo_indicator"),
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = colors.glowAccent,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = "ДЕМО: $displayName (${index + 1}/$total)",
        color = colors.textPrimary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      if (showHint) {
        Text(
          text = "• «На 3 дня»",
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
        )
      }
      Box(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clickable { onStopDemo() },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.size(22.dp)
              .background(Color.White.copy(alpha = 0.16f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Выйти из демо",
            tint = Color.White,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}

@Composable
fun WeatherAnimatedOverlay(
  effect: WeatherEffectType,
  animationsEnabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var timeSec by remember { mutableFloatStateOf(0f) }

  val context = LocalContext.current
  val isHighRes4K =
    remember(context) {
      val dm = context.resources.displayMetrics
      dm.widthPixels >= 2560 || dm.heightPixels >= 1440
    }

  val rainSheenBrush =
    remember {
      Brush.verticalGradient(
        0.0f to Color(0x180F172A),
        0.55f to Color(0x0E38BDF8),
        1.0f to Color(0x1E0C4A6E),
      )
    }
  val stormCanopyBrush =
    remember {
      Brush.verticalGradient(
        0.0f to Color(0x70020617),
        0.42f to Color(0x400F172A),
        1.0f to Color(0x28020617),
      )
    }

  LaunchedEffect(effect, isHighRes4K, animationsEnabled) {
    if (!animationsEnabled) return@LaunchedEffect
    var lastNanos = 0L
    var lastEmitNanos = 0L
    // Lower frame rate for slow ambient weather saves massive 4K GPU fill-rate on 65" TVs
    val minFrameStepNanos =
      when (effect) {
        WeatherEffectType.CLOUDS, WeatherEffectType.FOG, WeatherEffectType.SUNNY ->
          if (isHighRes4K) 62_000_000L else 48_000_000L // ~16 FPS on 4K, ~20 FPS on HD
        WeatherEffectType.SNOW, WeatherEffectType.RAIN, WeatherEffectType.THUNDERSTORM ->
          if (isHighRes4K) 41_666_666L else 33_333_333L // ~24 FPS on 4K, 30 FPS on HD
      }
    while (isActive) {
      withFrameNanos { now ->
        // Yield full 4K GPU/RenderThread frame budget during active D-pad cursor navigation
        if (UiPerfThrottle.isActivelyNavigating()) {
          lastNanos = now
          lastEmitNanos = now
        } else if (lastNanos > 0L && now - lastEmitNanos >= minFrameStepNanos) {
          val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.08f)
          timeSec += dt
          lastEmitNanos = now
          lastNanos = now
        } else if (lastNanos == 0L) {
          lastNanos = now
          lastEmitNanos = now
        }
      }
    }
  }

  val particles = remember { WeatherOverlayParticles() }

  var lightningFlashAlpha by remember { mutableFloatStateOf(0f) }
  var lightningX by remember { mutableFloatStateOf(0.5f) }
  var lightningVariant by remember { mutableIntStateOf(0) }

  LaunchedEffect(effect, animationsEnabled) {
    if (effect == WeatherEffectType.THUNDERSTORM && animationsEnabled) {
      val rand = Random(1234)
      while (isActive) {
        delay(rand.nextLong(3200, 5600))
        lightningX = 0.18f + rand.nextFloat() * 0.64f
        lightningVariant = rand.nextInt(3)
        lightningFlashAlpha = 0.55f
        delay(60)
        lightningFlashAlpha = 0.18f
        delay(40)
        lightningFlashAlpha = 0.85f
        delay(95)
        val steps = 6
        for (i in 1..steps) {
          lightningFlashAlpha = 0.85f * (1f - (i.toFloat() / steps))
          delay(35)
        }
        lightningFlashAlpha = 0f
      }
    } else {
      lightningFlashAlpha = 0f
    }
  }

  Canvas(modifier = modifier.graphicsLayer {}) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return@Canvas

    val resScale = (width / 1280f).coerceIn(0.85f, 1.85f)
    val isBannerCard = height < width * 0.45f
    val verticalSpeedMult = if (isBannerCard) 2.2f else 1f
    val rainLengthMult = if (isBannerCard) 0.72f else 1f
    when (effect) {
      WeatherEffectType.SNOW -> {
        val windDrift = timeSec * 0.012f
        val maxFlakes = if (isHighRes4K) 20 else particles.snowflakes.size
        val step = if (isHighRes4K) 2 else 1
        var drawn = 0
        var idx = 0
        while (idx < particles.snowflakes.size && drawn < maxFlakes) {
          val flake = particles.snowflakes[idx]
          idx += step
          drawn++
          val y = ((timeSec * flake.speed * verticalSpeedMult + flake.seed) % 1.18f - 0.09f) * height
          val sway =
            (sin((timeSec * flake.swayFreq + flake.seed).toDouble()).toFloat() * 0.72f +
              cos((timeSec * flake.swayFreq * 0.48f + flake.seed * 1.7f).toDouble()).toFloat() * 0.28f) *
              flake.swayAmp * resScale
          val xRatioWrapped = ((flake.initialX + windDrift + flake.seed * 0.01f) % 1.08f + 1.08f) % 1.08f - 0.04f
          val x = xRatioWrapped * width + sway
          val drawSize = (flake.sizePx * resScale).roundToInt().coerceAtLeast(4)
          val sprite =
            when (flake.variant) {
              1 -> particles.snowflakeCrystal
              2 -> particles.snowflakeFluffy
              else -> particles.snowflakeBokeh
            }
          val twinkle =
            0.84f + 0.16f * sin((timeSec * 2.2f + flake.seed * 3f).toDouble()).toFloat()
          val dstOffset = IntOffset((x - drawSize / 2f).roundToInt(), (y - drawSize / 2f).roundToInt())
          val dstSize = IntSize(drawSize, drawSize)
          if (isHighRes4K || flake.variant == 0) {
            drawImage(
              image = sprite,
              dstOffset = dstOffset,
              dstSize = dstSize,
              alpha = (flake.alpha * twinkle).coerceIn(0f, 1f),
              filterQuality = FilterQuality.Low,
            )
          } else {
            val angle = (timeSec * flake.spinSpeed + flake.seed * 15f) % 360f
            rotate(angle, Offset(x, y)) {
              drawImage(
                image = sprite,
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = (flake.alpha * twinkle).coerceIn(0f, 1f),
                filterQuality = FilterQuality.Low,
              )
            }
          }
        }
      }

      WeatherEffectType.RAIN -> {
        // Cool humid sheen across wet glass
        drawRect(
          brush = rainSheenBrush,
          size = size,
        )

        val slantBase = 9.5f * resScale * rainLengthMult
        particles.raindrops.forEach { drop ->
          val y = ((timeSec * drop.speed * verticalSpeedMult + drop.seed) % 1.24f - 0.14f) * height
          val x = ((drop.xRatio * width - (timeSec * 24f * resScale)) % width + width) % width
          val len = drop.length * rainLengthMult * resScale
          val slant = slantBase * (if (drop.isNear) 1.15f else 0.85f)
          val start = Offset(x, y)
          val end = Offset(x - slant, y + len)
          val tipStart = Offset(x - slant * 0.62f, y + len * 0.62f)
          val baseColor = if (drop.isNear) Color(0xFFBAE6FD) else Color(0xFF7DD3FC)
          drawLine(
            color = baseColor.copy(alpha = drop.alpha * 0.62f),
            start = start,
            end = end,
            strokeWidth = drop.strokeWidth * resScale,
            cap = StrokeCap.Round,
          )
          // Bright leading specular streak at the tip of the falling drop
          drawLine(
            color = Color(0xFFE0F2FE).copy(alpha = (drop.alpha * 0.92f).coerceAtMost(0.95f)),
            start = tipStart,
            end = end,
            strokeWidth = drop.strokeWidth * resScale * 0.88f,
            cap = StrokeCap.Round,
          )
        }

        // Clinging water droplets on the weather card glass surface
        particles.cardDroplets.forEach { d ->
          val yNorm =
            if (d.slideSpeed > 0f) {
              ((d.yRatio + timeSec * d.slideSpeed) % 1.16f) - 0.08f
            } else {
              d.yRatio
            }
          val wobbleX =
            if (d.slideSpeed > 0f) {
              sin((timeSec * 1.8f + d.seed).toDouble()).toFloat() * 1.6f * resScale
            } else {
              0f
            }
          val cx = d.xRatio * width + wobbleX
          val cy = yNorm * height
          val r = d.radius * resScale

          if (d.trailLen > 0f) {
            drawLine(
              color = Color(0xFFBAE6FD).copy(alpha = d.alpha * 0.24f),
              start = Offset(cx, cy - d.trailLen * resScale),
              end = Offset(cx, cy - r * 0.5f),
              strokeWidth = (r * 0.72f).coerceAtLeast(1.2f),
              cap = StrokeCap.Round,
            )
          }

          // Subtle refraction shadow under the bead
          drawCircle(
            color = Color(0xFF020617).copy(alpha = d.alpha * 0.34f),
            radius = r * 1.14f,
            center = Offset(cx + r * 0.14f, cy + r * 0.22f),
          )
          // Translucent glassy water body
          drawCircle(
            color = Color(0xFFBAE6FD).copy(alpha = d.alpha * 0.28f),
            radius = r,
            center = Offset(cx, cy),
          )
          // Crisp rim contour
          drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = d.alpha * 0.42f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (0.9f * resScale).coerceAtLeast(0.8f)),
          )
          // Bottom bright caustic glow
          drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = d.alpha * 0.50f),
            radius = r * 0.36f,
            center = Offset(cx + r * 0.18f, cy + r * 0.32f),
          )
          // Top-left sharp specular highlight
          drawCircle(
            color = Color.White.copy(alpha = (d.alpha * 1.05f).coerceAtMost(0.95f)),
            radius = (r * 0.26f).coerceAtLeast(0.75f),
            center = Offset(cx - r * 0.30f, cy - r * 0.30f),
          )
        }
      }

      WeatherEffectType.THUNDERSTORM -> {
        // Dramatic storm atmosphere with dark cloud canopy overhead
        drawRect(
          brush = stormCanopyBrush,
          size = size,
        )

        val stormSlant = 16f * resScale * rainLengthMult
        particles.raindrops.forEach { drop ->
          val speedMult = if (drop.isNear) 1.65f else 1.38f
          val y = ((timeSec * drop.speed * speedMult * verticalSpeedMult + drop.seed) % 1.24f - 0.14f) * height
          val x = ((drop.xRatio * width - (timeSec * 68f * resScale)) % width + width) % width
          val len = drop.length * 1.38f * rainLengthMult * resScale
          val slant = stormSlant * (if (drop.isNear) 1.15f else 0.85f)
          val start = Offset(x, y)
          val end = Offset(x - slant, y + len)
          val tipStart = Offset(x - slant * 0.58f, y + len * 0.58f)
          val baseColor = if (drop.isNear) Color(0xFF93C5FD) else Color(0xFF60A5FA)
          drawLine(
            color = baseColor.copy(alpha = drop.alpha * 0.68f),
            start = start,
            end = end,
            strokeWidth = (drop.strokeWidth * 1.12f) * resScale,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color(0xFFE0F2FE).copy(alpha = (drop.alpha * 0.96f).coerceAtMost(0.95f)),
            start = tipStart,
            end = end,
            strokeWidth = drop.strokeWidth * resScale * 0.92f,
            cap = StrokeCap.Round,
          )
        }

        // Clinging storm droplets on card glass
        particles.cardDroplets.forEach { d ->
          val yNorm =
            if (d.slideSpeed > 0f) {
              ((d.yRatio + timeSec * d.slideSpeed * 1.45f) % 1.16f) - 0.08f
            } else {
              d.yRatio
            }
          val cx = d.xRatio * width
          val cy = yNorm * height
          val r = d.radius * resScale
          if (d.trailLen > 0f) {
            drawLine(
              color = Color(0xFF93C5FD).copy(alpha = d.alpha * 0.28f),
              start = Offset(cx, cy - d.trailLen * 1.15f * resScale),
              end = Offset(cx, cy - r * 0.5f),
              strokeWidth = (r * 0.72f).coerceAtLeast(1.2f),
              cap = StrokeCap.Round,
            )
          }
          drawCircle(
            color = Color(0xFF020617).copy(alpha = d.alpha * 0.42f),
            radius = r * 1.15f,
            center = Offset(cx + r * 0.14f, cy + r * 0.22f),
          )
          drawCircle(
            color = Color(0xFF93C5FD).copy(alpha = d.alpha * 0.30f),
            radius = r,
            center = Offset(cx, cy),
          )
          drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = d.alpha * 0.46f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (0.9f * resScale).coerceAtLeast(0.8f)),
          )
          drawCircle(
            color = Color.White.copy(alpha = (d.alpha * 1.05f).coerceAtMost(0.96f)),
            radius = (r * 0.26f).coerceAtLeast(0.75f),
            center = Offset(cx - r * 0.30f, cy - r * 0.30f),
          )
        }

        if (lightningFlashAlpha > 0.02f) {
          val lx = lightningX * width
          val boltAlpha = lightningFlashAlpha.coerceIn(0f, 1f)
          // Full-sky storm sheet illumination
          drawRect(
            brush =
              Brush.verticalGradient(
                0.0f to Color(0xFFE0F2FE).copy(alpha = (boltAlpha * 0.36f).coerceAtMost(0.36f)),
                0.65f to Color(0xFFBAE6FD).copy(alpha = (boltAlpha * 0.16f).coerceAtMost(0.18f)),
                1.0f to Color(0xFF38BDF8).copy(alpha = (boltAlpha * 0.08f).coerceAtMost(0.10f)),
              ),
            size = size,
          )

          val glowW = (minOf(width * 0.68f, height * 2.4f)).roundToInt().coerceAtLeast(1)
          val glowH = (minOf(height * 0.96f, width * 0.48f)).roundToInt().coerceAtLeast(1)
          drawImage(
            image = particles.flashGlowSprite,
            dstOffset = IntOffset((lx - glowW / 2f).roundToInt(), (height * 0.10f - glowH / 2f).roundToInt()),
            dstSize = IntSize(glowW, glowH),
            alpha = boltAlpha,
            filterQuality = FilterQuality.Low,
          )

          val dir = if (lightningVariant == 1) -1f else 1f
          val p0x = lx
          val p0y = -12f
          val p1x = lx - 28f * dir * resScale
          val p1y = height * 0.14f
          val p2x = lx + 38f * dir * resScale
          val p2y = height * 0.27f
          val p3x = lx - 12f * dir * resScale
          val p3y = height * 0.40f
          val p4x = lx + 44f * dir * resScale
          val p4y = height * 0.54f
          val p5x = lx - 22f * dir * resScale
          val p5y = height * 0.72f
          val p6x = lx + 16f * dir * resScale
          val p6y = height * 0.92f

          particles.mainBoltPath.reset()
          particles.mainBoltPath.moveTo(p0x, p0y)
          particles.mainBoltPath.lineTo(p1x, p1y)
          particles.mainBoltPath.lineTo(p2x, p2y)
          particles.mainBoltPath.lineTo(p3x, p3y)
          particles.mainBoltPath.lineTo(p4x, p4y)
          particles.mainBoltPath.lineTo(p5x, p5y)
          particles.mainBoltPath.lineTo(p6x, p6y)

          particles.branchBoltPath1.reset()
          particles.branchBoltPath1.moveTo(p2x, p2y)
          particles.branchBoltPath1.lineTo(p2x + 52f * dir * resScale, height * 0.36f)
          particles.branchBoltPath1.lineTo(p2x + 92f * dir * resScale, height * 0.50f)
          particles.branchBoltPath1.lineTo(p2x + 114f * dir * resScale, height * 0.62f)

          particles.branchBoltPath2.reset()
          particles.branchBoltPath2.moveTo(p4x, p4y)
          particles.branchBoltPath2.lineTo(p4x + 56f * dir * resScale, height * 0.66f)
          particles.branchBoltPath2.lineTo(p4x + 88f * dir * resScale, height * 0.80f)

          particles.branchBoltPath3.reset()
          particles.branchBoltPath3.moveTo(p3x, p3y)
          particles.branchBoltPath3.lineTo(p3x - 54f * dir * resScale, height * 0.53f)
          particles.branchBoltPath3.lineTo(p3x - 86f * dir * resScale, height * 0.69f)

          // Wide outer plasma halo
          drawPath(
            path = particles.mainBoltPath,
            color = Color(0xFF38BDF8).copy(alpha = boltAlpha * 0.34f),
            style = Stroke(width = 18f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          // Mid electric blue sheath
          drawPath(
            path = particles.mainBoltPath,
            color = Color(0xFFBAE6FD).copy(alpha = boltAlpha * 0.65f),
            style = Stroke(width = 7.5f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          // Hot white core
          drawPath(
            path = particles.mainBoltPath,
            color = Color.White.copy(alpha = boltAlpha),
            style = Stroke(width = 3.2f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath1,
            color = Color(0xFF38BDF8).copy(alpha = boltAlpha * 0.32f),
            style = Stroke(width = 8f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath1,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.88f),
            style = Stroke(width = 2.2f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath2,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.78f),
            style = Stroke(width = 1.9f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath3,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.82f),
            style = Stroke(width = 2.0f * resScale, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }
      }

      WeatherEffectType.FOG -> {
        // Soft low-altitude atmospheric mist veil
        drawRect(
          brush =
            Brush.verticalGradient(
              0.0f to Color.Transparent,
              0.42f to Color(0x16CBD5E1),
              0.78f to Color(0x2894A3B8),
              1.0f to Color(0x3664748B),
            ),
          size = size,
        )

        val steps = 16
        val amp1 = if (isBannerCard) 7f else 15f
        val amp2 = if (isBannerCard) 5f else 11f

        // Back rolling mist wave
        particles.fogPathBack.reset()
        val backY = height * 0.50f
        particles.fogPathBack.moveTo(0f, backY)
        for (i in 0..steps) {
          val u = i.toFloat() / steps
          val wave =
            sin(u * 2.4 * PI + timeSec * 0.48).toFloat() * amp1 +
              cos(u * 4.1 * PI - timeSec * 0.31).toFloat() * (amp1 * 0.42f)
          particles.fogPathBack.lineTo(u * width, backY + wave)
        }
        particles.fogPathBack.lineTo(width, height)
        particles.fogPathBack.lineTo(0f, height)
        particles.fogPathBack.close()
        drawPath(path = particles.fogPathBack, color = Color(0x22CBD5E1))

        // Front undulating mist wave + crisp mist crest line
        particles.fogPathFront.reset()
        particles.fogCrestPath.reset()
        val frontY = height * 0.68f
        particles.fogPathFront.moveTo(0f, frontY)
        for (i in 0..steps) {
          val u = i.toFloat() / steps
          val wave =
            cos(u * 2.8 * PI - timeSec * 0.56).toFloat() * amp2 +
              sin(u * 5.0 * PI + timeSec * 0.36).toFloat() * (amp2 * 0.38f)
          val px = u * width
          val py = frontY + wave
          particles.fogPathFront.lineTo(px, py)
          if (i == 0) particles.fogCrestPath.moveTo(px, py) else particles.fogCrestPath.lineTo(px, py)
        }
        particles.fogPathFront.lineTo(width, height)
        particles.fogPathFront.lineTo(0f, height)
        particles.fogPathFront.close()
        drawPath(path = particles.fogPathFront, color = Color(0x2CE2E8F0))
        drawPath(
          path = particles.fogCrestPath,
          color = Color(0x3AF8FAFC),
          style = Stroke(width = 2.4f * resScale, cap = StrokeCap.Round),
        )

        // Drifting horizontal vapor ribbons gliding slowly in opposite directions
        particles.mistStreaks.forEach { streak ->
          val span = 1.65f
          val raw = (timeSec * streak.speed * streak.direction + streak.seed)
          val norm = ((raw % span) + span) % span - 0.32f
          val cx = norm * width
          val cy =
            streak.yRatio * height +
              sin((timeSec * 0.45f + streak.seed).toDouble()).toFloat() * (if (isBannerCard) 3f else 7f)
          val dw = (width * streak.widthFactor).roundToInt().coerceAtLeast(1)
          val dh = (minOf(height * streak.heightFactor, dw * 0.24f)).roundToInt().coerceAtLeast(1)
          drawImage(
            image = particles.mistStreakSprite,
            dstOffset = IntOffset((cx - dw / 2f).roundToInt(), (cy - dh / 2f).roundToInt()),
            dstSize = IntSize(dw, dh),
            alpha = streak.alpha,
            filterQuality = FilterQuality.Low,
          )
        }
      }

      WeatherEffectType.CLOUDS -> {
        drawRect(color = Color(0x1664748B), size = size)
        particles.clouds.forEach { cloud ->
          val cx = ((timeSec * cloud.speed + cloud.seed) % 1.38f - 0.19f) * width
          val cy =
            cloud.yRatio * height +
              sin((timeSec * 0.55f + cloud.seed).toDouble()).toFloat() * (if (isBannerCard) 3.5f else 8f)
          val dw = (minOf(width * cloud.widthFactor, height * 1.45f)).roundToInt().coerceAtLeast(1)
          val dh = (dw * (116f / 240f)).roundToInt().coerceAtLeast(1)
          val sprite = if (cloud.variant == 0) particles.cumulusCloud0 else particles.cumulusCloud1
          drawImage(
            image = sprite,
            dstOffset = IntOffset((cx - dw / 2f).roundToInt(), (cy - dh / 2f).roundToInt()),
            dstSize = IntSize(dw, dh),
            alpha = cloud.alpha,
            filterQuality = FilterQuality.Low,
          )
        }
      }

      WeatherEffectType.SUNNY -> {
        val sunCenter = Offset(width * 0.88f, height * (if (isBannerCard) 0.22f else 0.16f))
        val pulse = sin((timeSec * 0.9f).toDouble()).toFloat() * 0.045f + 1f

        // Warm golden atmospheric haze washing diagonally across the card
        drawRect(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  Color(0x42FDE047),
                  Color(0x22F59E0B),
                  Color(0x0AEA580C),
                  Color.Transparent,
                ),
              center = sunCenter,
              radius = maxOf(width * 0.72f, height * 1.6f),
            ),
          size = size,
        )

        // Wide volumetric crepuscular light rays radiating slowly
        val rayLength = maxOf(width * 0.62f, height * 1.9f)
        val rayAngle = (timeSec * 1.6f) % 360f
        rotate(rayAngle, sunCenter) {
          val rayCount = 9
          for (i in 0 until rayCount) {
            val baseRad = (i * (360.0 / rayCount) * PI / 180.0)
            val spreadRad = if (i % 2 == 0) 0.095 else 0.055
            val rayAlpha =
              (if (i % 2 == 0) 0.105f else 0.055f) *
                (0.78f + 0.22f * sin((timeSec * 0.7f + i * 1.4f).toDouble()).toFloat())
            val x1 = sunCenter.x + cos(baseRad - spreadRad).toFloat() * rayLength
            val y1 = sunCenter.y + sin(baseRad - spreadRad).toFloat() * rayLength
            val x2 = sunCenter.x + cos(baseRad + spreadRad).toFloat() * rayLength
            val y2 = sunCenter.y + sin(baseRad + spreadRad).toFloat() * rayLength
            particles.sunRayPath.reset()
            particles.sunRayPath.moveTo(sunCenter.x, sunCenter.y)
            particles.sunRayPath.lineTo(x1, y1)
            particles.sunRayPath.lineTo(x2, y2)
            particles.sunRayPath.close()
            drawPath(
              path = particles.sunRayPath,
              color = Color(0xFFFEF08A).copy(alpha = rayAlpha),
            )
          }
        }

        // Rich multi-layered solar corona & bright photosphere disc
        val baseSun = minOf(width * 0.36f, height * 2.05f)
        val sunSize = (baseSun * pulse).roundToInt().coerceAtLeast(1)
        drawImage(
          image = particles.sunCoronaSprite,
          dstOffset = IntOffset((sunCenter.x - sunSize / 2f).roundToInt(), (sunCenter.y - sunSize / 2f).roundToInt()),
          dstSize = IntSize(sunSize, sunSize),
          filterQuality = FilterQuality.Medium,
        )

        // Subtle warm lens flare bokeh rings along diagonal optical axis
        val axisEnd = Offset(width * 0.22f, height * 0.90f)
        val flareFractions = listOf(0.28f to 0.036f, 0.48f to 0.054f, 0.68f to 0.026f)
        for ((t, sizeFactor) in flareFractions) {
          val fx = sunCenter.x + (axisEnd.x - sunCenter.x) * t
          val fy = sunCenter.y + (axisEnd.y - sunCenter.y) * t
          val fr = minOf(width * sizeFactor, height * 0.28f)
          val flarePulse = 0.85f + 0.15f * sin((timeSec * 0.8f + t * 5f).toDouble()).toFloat()
          drawCircle(
            color = Color(0xFFFEF9C3).copy(alpha = 0.065f * flarePulse),
            radius = fr,
            center = Offset(fx, fy),
          )
          drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.085f * flarePulse),
            radius = fr,
            center = Offset(fx, fy),
            style = Stroke(width = 1.4f * resScale),
          )
        }

        // Gently rising golden atmospheric motes
        particles.sunMotes.forEach { mote ->
          val y = (1.06f - ((timeSec * mote.speed * (if (isBannerCard) 1.6f else 1f) + mote.seed) % 1.16f)) * height
          val sway = sin((timeSec * 1.2f + mote.seed).toDouble()).toFloat() * 14f * resScale
          val x = (mote.xRatio * width + sway).coerceIn(0f, width)
          val twinkle = 0.72f + 0.28f * sin((timeSec * 2.1f + mote.seed * 2f).toDouble()).toFloat()
          drawCircle(
            color = mote.color.copy(alpha = mote.color.alpha * twinkle),
            radius = mote.radius * resScale,
            center = Offset(x, y),
          )
        }
      }
    }
  }
}
