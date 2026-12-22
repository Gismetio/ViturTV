package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
  )
}

@Composable
fun WeatherScreen(
  weather: WeatherInfo,
  animatedWeather: Boolean = true,
  weatherDemoActive: Boolean,
  weatherDemoEffectIndex: Int,
  onThreeDaysDemoClick: () -> Unit,
  onNextDemoEffect: () -> Unit,
  onStopDemo: () -> Unit,
  onBackToHome: () -> Unit,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  val newYearMode = LocalNewYearMode.current
  var selectedRangeDays by remember { mutableIntStateOf(3) }
  var threeDaysClickCount by remember { mutableIntStateOf(0) }
  var lastThreeDaysClickTime by remember { mutableLongStateOf(0L) }

  val demoEffects = remember { WeatherEffectType.entries }
  val listState = rememberLazyListState()
  val scrollScope = rememberCoroutineScope()
  val range3FocusRequester = remember { FocusRequester() }
  val range7FocusRequester = remember { FocusRequester() }
  val firstForecastFocusRequester = remember { FocusRequester() }

  BackHandler(onBack = {
    if (weatherDemoActive) {
      onStopDemo()
    } else {
      onBackToHome()
    }
  })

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
          WeatherHourPoint(label, baseTemp + delta, cond)
        }
      }
    }

  val weeklyList =
    remember(weather.daily, baseTemp, condition, ruLocale) {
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
          WeatherDayPoint(
            dayName = name,
            date = dateFmt.format(dayCal.time).trimEnd('.'),
            tempMax = baseTemp + (2 - (i % 3)),
            tempMin = baseTemp - (3 + (i % 2)),
            condition = cond,
            pop = pop,
          )
        }
      }
    }

  val threeDayList = remember(weeklyList) { weeklyList.take(3) }
  val weekMin = remember(weeklyList) { weeklyList.minOfOrNull { it.tempMin } ?: (baseTemp - 5) }
  val weekMax = remember(weeklyList) { weeklyList.maxOfOrNull { it.tempMax } ?: (baseTemp + 5) }

  val heroGradient =
    remember(colors.heroGradientStart, colors.heroGradientMid, colors.heroGradientEnd, isMacOs) {
      if (isMacOs) {
        Brush.verticalGradient(listOf(Color(0x6E151924), Color(0x520F131C)))
      } else {
        Brush.horizontalGradient(
          listOf(
            colors.heroGradientStart.copy(alpha = 0.44f),
            colors.heroGradientMid.copy(alpha = 0.30f),
            colors.heroGradientEnd.copy(alpha = 0.44f),
          )
        )
      }
    }

  val navigateUpToToggle = {
    scrollScope.launch { listState.scrollToItem(0) }
    val targetReq = if (selectedRangeDays == 3) range3FocusRequester else range7FocusRequester
    runCatching { targetReq.requestFocus() }
    Unit
  }

  val navigateDownToForecast = {
    scrollScope.launch {
      listState.scrollToItem(2)
      withFrameNanos {}
      runCatching { firstForecastFocusRequester.requestFocus() }
    }
    Unit
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
  ) {
    val isCompact = maxWidth < 680.dp

    Column(
      modifier = Modifier.fillMaxSize().graphicsLayer {},
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Pinned Header & Range Toggle: always composed & visible so Up/Down focus never fights LazyColumn recycling
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Погода • ${weather.city}",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              when {
                newYearMode -> "Новогодний режим • Праздничный снегопад"
                selectedRangeDays == 3 -> "Почасовой обзор и карточки на 3 дня"
                else -> "Расширенный прогноз погоды на 7 дней"
              },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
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
                      navigateDownToForecast()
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
                      navigateDownToForecast()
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

      LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().weight(1f).graphicsLayer {},
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 0: Hero Current Weather Card
        item(key = "hero") {
          val visual = weatherConditionVisual(condition)
          val heroRadius = if (isMacOs) 24.dp else 22.dp
          val heroShape = RoundedCornerShape(heroRadius)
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
          Box(
            modifier =
              Modifier.fillMaxWidth()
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
                modifier = Modifier.matchParentSize(),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.background(colors.glowAccent.copy(alpha = 0.24f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                  ) {
                    Text(
                      text =
                        if (weather.isLive) "СЕЙЧАС • В РЕАЛЬНОМ ВРЕМЕНИ"
                        else "СЕЙЧАС • АКТУАЛЬНО",
                      color = colors.glowAccent,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }

                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  Text(
                    text = formatSignedTemp(baseTemp) + "C",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    fontWeight = if (isMacOs) FontWeight.Light else FontWeight.ExtraBold,
                  )
                  Text(
                    text = condition,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                  )
                }

                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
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
                }
              }

              Box(
                modifier =
                  Modifier.size(88.dp)
                    .background(visual.glowColor, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = visual.icon,
                  contentDescription = condition,
                  tint = visual.tint,
                  modifier = Modifier.size(52.dp),
                )
              }
            }

            NewYearSnowCap(
              cornerRadius = heroRadius,
              modifier = Modifier.fillMaxWidth().height(14.dp).align(Alignment.TopCenter),
            )
          }
        }

        // 1: Hourly Forecast (Today)
        item(key = "hourly") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Погода сегодня по часам",
              style = MaterialTheme.typography.titleMedium,
              color = colors.textPrimary,
              fontWeight = FontWeight.Bold,
            )

            LazyRow(
              modifier = Modifier.fillMaxWidth().graphicsLayer {},
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(hourlyList, key = { it.time }) { item ->
                val visual = weatherConditionVisual(item.condition)
                val hourRadius = if (isMacOs) 18.dp else 16.dp
                val hourShape = RoundedCornerShape(hourRadius)
                Box(
                  modifier =
                    Modifier.width(108.dp)
                      .height(104.dp)
                      .background(
                        color = if (isMacOs) Color(0x88121622) else colors.surfaceGlass,
                        shape = hourShape,
                      )
                      .border(
                        width = 1.dp,
                        color = if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle,
                        shape = hourShape,
                      )
                ) {
                  Column(
                    modifier = Modifier.padding(10.dp).fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = item.time,
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.textSecondary,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Box(
                      modifier =
                        Modifier.size(34.dp)
                          .background(visual.glowColor, CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = visual.icon,
                        contentDescription = item.condition,
                        tint = visual.tint,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    Text(
                      text = formatSignedTemp(item.temp),
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.textPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  NewYearSnowCap(
                    cornerRadius = hourRadius,
                    modifier = Modifier.fillMaxWidth().height(9.dp).align(Alignment.TopCenter),
                  )
                }
              }
            }
          }
        }

        // 2+: Selected 3-day or 7-day Forecast
        if (selectedRangeDays == 3) {
          item(key = "forecast_3_days") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Прогноз на 3 дня",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
              )

              if (isCompact) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  threeDayList.forEachIndexed { idx, day ->
                    ThreeDayForecastCard(
                      day = day,
                      weekMin = weekMin,
                      weekMax = weekMax,
                      onNavigateUp = if (idx == 0) navigateUpToToggle else null,
                      modifier =
                        Modifier.fillMaxWidth()
                          .then(if (idx == 0) Modifier.focusRequester(firstForecastFocusRequester) else Modifier),
                    )
                  }
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth().focusGroup(),
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  threeDayList.forEachIndexed { idx, day ->
                    ThreeDayForecastCard(
                      day = day,
                      weekMin = weekMin,
                      weekMax = weekMax,
                      onNavigateUp = navigateUpToToggle,
                      modifier =
                        Modifier.weight(1f)
                          .then(if (idx == 0) Modifier.focusRequester(firstForecastFocusRequester) else Modifier),
                    )
                  }
                }
              }
            }
          }
        } else {
          item(key = "forecast_7_header") {
            Text(
              text = "Подробный прогноз на 7 дней",
              style = MaterialTheme.typography.titleMedium,
              color = colors.textPrimary,
              fontWeight = FontWeight.Bold,
            )
          }

          itemsIndexed(weeklyList, key = { idx, day -> "day_${idx}_${day.dayName}" }) { idx, day ->
            WeatherDayRow(
              day = day,
              weekMin = weekMin,
              weekMax = weekMax,
              onNavigateUp = if (idx == 0) navigateUpToToggle else null,
              modifier = if (idx == 0) Modifier.focusRequester(firstForecastFocusRequester) else Modifier,
            )
          }
        }

        item(key = "bottom_spacer") {
          Spacer(modifier = Modifier.height(14.dp))
        }
      }
    }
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
  weekMin: Int,
  weekMax: Int,
  onNavigateUp: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val focusScale by
    animateFloatAsState(
      targetValue = if (active) 1.025f else 1f,
      animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
      label = "three_day_scale",
    )
  val cardShape = remember { RoundedCornerShape(20.dp) }
  val bgColor =
    when {
      active && isMacOs -> Color(0xCC1E293B)
      active -> colors.surfaceGlassStrong.copy(alpha = 0.92f)
      isMacOs -> Color(0x88121622)
      else -> colors.surfaceGlass
    }
  val borderColor =
    when {
      active && isMacOs -> Color.White
      active -> colors.borderFocus
      isMacOs -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }

  Box(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = focusScale
          scaleY = focusScale
        }
        .background(color = bgColor, shape = cardShape)
        .border(width = if (active) 2.5.dp else 1.dp, color = borderColor, shape = cardShape)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type == KeyEventType.KeyDown &&
            keyEvent.key == Key.DirectionUp &&
            latestOnNavigateUp != null
          ) {
            latestOnNavigateUp?.invoke()
            true
          } else {
            false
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
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = day.dayName,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = day.date,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
          )
        }
        if (day.pop > 0) {
          Box(
            modifier =
              Modifier.background(colors.glowAccent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WaterDrop,
                contentDescription = "Вероятность осадков",
                tint = colors.glowAccent,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "${day.pop}%",
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(46.dp)
              .background(visual.glowColor, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = visual.icon,
            contentDescription = day.condition,
            tint = visual.tint,
            modifier = Modifier.size(28.dp),
          )
        }
        Text(
          text = day.condition,
          color = colors.textPrimary,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Ночь ${formatSignedTemp(day.tempMin)}",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
          )
          Text(
            text = "Днём ${formatSignedTemp(day.tempMax)}",
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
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
    }
    NewYearSnowCap(
      cornerRadius = 20.dp,
      modifier = Modifier.fillMaxWidth().height(12.dp).align(Alignment.TopCenter),
    )
  }
}

@Composable
private fun WeatherDayRow(
  day: WeatherDayPoint,
  weekMin: Int,
  weekMax: Int,
  onNavigateUp: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val focusScale by
    animateFloatAsState(
      targetValue = if (active) 1.015f else 1f,
      animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
      label = "weather_day_row_scale",
    )
  val rowShape = remember { RoundedCornerShape(14.dp) }
  val bgColor =
    when {
      active && isMacOs -> Color(0xCC1E293B)
      active -> colors.surfaceGlassStrong.copy(alpha = 0.90f)
      isMacOs -> Color(0x88121622)
      else -> colors.surfaceGlass.copy(alpha = 0.68f)
    }
  val borderColor =
    when {
      active && isMacOs -> Color.White
      active -> colors.borderFocus
      isMacOs -> Color.White.copy(alpha = 0.14f)
      else -> colors.borderSubtle
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer {
          scaleX = focusScale
          scaleY = focusScale
        }
        .background(color = bgColor, shape = rowShape)
        .border(width = if (active) 2.5.dp else 1.dp, color = borderColor, shape = rowShape)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          if (keyEvent.type == KeyEventType.KeyDown &&
            keyEvent.key == Key.DirectionUp &&
            latestOnNavigateUp != null
          ) {
            latestOnNavigateUp?.invoke()
            true
          } else {
            false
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
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(modifier = Modifier.width(126.dp)) {
          Text(
            text = day.dayName,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = day.date,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier =
              Modifier.size(34.dp)
                .background(visual.glowColor, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = visual.icon,
              contentDescription = day.condition,
              tint = visual.tint,
              modifier = Modifier.size(20.dp),
            )
          }
          Text(
            text = day.condition,
            color = colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (day.pop > 15) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WaterDrop,
              contentDescription = "Осадки",
              tint = colors.glowAccent,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${day.pop}%",
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = formatSignedTemp(day.tempMin),
            color = colors.textSecondary,
            style = MaterialTheme.typography.titleSmall,
          )
          TemperatureRangeBar(
            dayMin = day.tempMin,
            dayMax = day.tempMax,
            weekMin = weekMin,
            weekMax = weekMax,
            modifier = Modifier.width(84.dp).height(6.dp),
          )
          Text(
            text = formatSignedTemp(day.tempMax),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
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
  val glowAccent = colors.glowAccent
  val trackColor = Color.White.copy(alpha = 0.12f)

  Spacer(
    modifier =
      modifier.drawWithCache {
        val barBrush = Brush.horizontalGradient(listOf(glowAccent, Color(0xFFFBBF24)))
        val r = size.height * 0.5f
        val corner = CornerRadius(r, r)
        val startX = size.width * startFraction
        val barW = (size.width * (endFraction - startFraction)).coerceAtLeast(size.height)
        onDrawBehind {
          drawRoundRect(color = trackColor, cornerRadius = corner)
          drawRoundRect(
            brush = barBrush,
            topLeft = Offset(startX, 0f),
            size = androidx.compose.ui.geometry.Size(barW.coerceAtMost(size.width - startX), size.height),
            cornerRadius = corner,
          )
        }
      }
  )
}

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
  val radius: Float,
  val color: Color,
  val seed: Float,
)

private data class RainParticle(
  val xRatio: Float,
  val speed: Float,
  val length: Float,
  val color: Color,
  val stormColor: Color,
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

private class WeatherOverlayParticles {
  val snowflakes = run {
    val rand = Random(42)
    List(24) { idx ->
      val isNear = idx % 5 == 0
      val alpha = if (isNear) 0.50f + rand.nextFloat() * 0.34f else 0.28f + rand.nextFloat() * 0.42f
      SnowflakeParticle(
        initialX = rand.nextFloat(),
        speed = if (isNear) 0.09f + rand.nextFloat() * 0.08f else 0.045f + rand.nextFloat() * 0.07f,
        swayFreq = 0.8f + rand.nextFloat() * 1.5f,
        swayAmp = if (isNear) 20f + rand.nextFloat() * 22f else 10f + rand.nextFloat() * 16f,
        radius = if (isNear) 3.8f + rand.nextFloat() * 2.6f else 1.8f + rand.nextFloat() * 2.8f,
        color = Color(0xFFF8FAFC).copy(alpha = alpha),
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val raindrops = run {
    val rand = Random(101)
    List(30) {
      val alpha = 0.26f + rand.nextFloat() * 0.42f
      RainParticle(
        xRatio = rand.nextFloat(),
        speed = 0.72f + rand.nextFloat() * 0.72f,
        length = 22f + rand.nextFloat() * 26f,
        color = Color(0xFFA5F3FC).copy(alpha = alpha),
        stormColor = Color(0xFF93C5FD).copy(alpha = (alpha * 1.15f).coerceAtMost(0.8f)),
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
    List(10) {
      val alpha = 0.25f + rand.nextFloat() * 0.42f
      SunMoteParticle(
        xRatio = rand.nextFloat(),
        speed = 0.03f + rand.nextFloat() * 0.06f,
        radius = 2.0f + rand.nextFloat() * 3.2f,
        color = Color(0xFFFDE047).copy(alpha = alpha),
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  // Sculpted volumetric cumulus clouds replace indistinct radial ovals
  val cumulusCloud0: ImageBitmap = createCumulusCloudSprite(variant = 0)
  val cumulusCloud1: ImageBitmap = createCumulusCloudSprite(variant = 1)
  val mistStreakSprite: ImageBitmap = createHorizontalMistSprite()
  val sunSprite: ImageBitmap =
    createSoftRadialSprite(
      colors = intArrayOf(0x66FBBF24, 0x2DF59E0B, 0x00F59E0B),
      stops = floatArrayOf(0f, 0.5f, 1f),
    )
  val flashGlowSprite: ImageBitmap =
    createSoftRadialSprite(
      colors = intArrayOf(0xCCBAE6FD.toInt(), 0x557C3AED, 0x007C3AED),
      stops = floatArrayOf(0f, 0.5f, 1f),
    )

  val fogPathBack = Path()
  val fogPathFront = Path()
  val fogCrestPath = Path()
  val mainBoltPath = Path()
  val branchBoltPath1 = Path()
  val branchBoltPath2 = Path()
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
  modifier: Modifier = Modifier,
) {
  var timeSec by remember { mutableFloatStateOf(0f) }

  val context = LocalContext.current
  val isHighRes4K =
    remember(context) {
      val dm = context.resources.displayMetrics
      dm.widthPixels >= 2560 || dm.heightPixels >= 1440
    }

  LaunchedEffect(effect, isHighRes4K) {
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
        if (lastNanos > 0L && now - lastEmitNanos >= minFrameStepNanos) {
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

  LaunchedEffect(effect) {
    if (effect == WeatherEffectType.THUNDERSTORM) {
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
        particles.snowflakes.forEach { flake ->
          val y = ((timeSec * flake.speed * verticalSpeedMult + flake.seed) % 1.15f - 0.08f) * height
          val sway = sin((timeSec * flake.swayFreq + flake.seed).toDouble()).toFloat() * flake.swayAmp * resScale
          val x = (flake.initialX * width + sway).coerceIn(0f, width)
          drawCircle(
            color = flake.color,
            radius = flake.radius * resScale,
            center = Offset(x, y),
          )
        }
      }

      WeatherEffectType.RAIN -> {
        val dropStroke = 1.9f * resScale
        val slantX = 8f * resScale
        particles.raindrops.forEach { drop ->
          val y = ((timeSec * drop.speed * verticalSpeedMult + drop.seed) % 1.2f - 0.12f) * height
          val x = drop.xRatio * width
          drawLine(
            color = drop.color,
            start = Offset(x, y),
            end = Offset(x - slantX * rainLengthMult, y + drop.length * rainLengthMult * resScale),
            strokeWidth = dropStroke,
          )
        }
      }

      WeatherEffectType.THUNDERSTORM -> {
        drawRect(
          color = Color(0x2E040814),
          size = size,
        )

        val stormStroke = 2.1f * resScale
        val stormSlant = 14f * resScale * rainLengthMult
        particles.raindrops.forEach { drop ->
          val y = ((timeSec * (drop.speed * 1.45f * verticalSpeedMult) + drop.seed) % 1.2f - 0.12f) * height
          val x = ((drop.xRatio * width - (timeSec * 45f * resScale)) % width + width) % width
          drawLine(
            color = drop.stormColor,
            start = Offset(x, y),
            end = Offset(x - stormSlant, y + drop.length * 1.35f * rainLengthMult * resScale),
            strokeWidth = stormStroke,
          )
        }

        if (lightningFlashAlpha > 0.02f) {
          val lx = lightningX * width
          val boltAlpha = lightningFlashAlpha.coerceIn(0f, 1f)
          drawRect(
            color = Color(0xFFCFFAFE).copy(alpha = (boltAlpha * 0.22f).coerceAtMost(0.24f)),
            size = size,
          )

          val glowW = (minOf(width * 0.62f, height * 2.1f)).roundToInt().coerceAtLeast(1)
          val glowH = (minOf(height * 0.90f, width * 0.45f)).roundToInt().coerceAtLeast(1)
          drawImage(
            image = particles.flashGlowSprite,
            dstOffset = IntOffset((lx - glowW / 2f).roundToInt(), (height * 0.12f - glowH / 2f).roundToInt()),
            dstSize = IntSize(glowW, glowH),
            alpha = boltAlpha,
            filterQuality = FilterQuality.Low,
          )

          val dir = if (lightningVariant == 1) -1f else 1f
          val p0x = lx
          val p0y = -10f
          val p1x = lx - 34f * dir
          val p1y = height * 0.16f
          val p2x = lx + 42f * dir
          val p2y = height * 0.31f
          val p3x = lx - 26f * dir
          val p3y = height * 0.49f
          val p4x = lx + 38f * dir
          val p4y = height * 0.67f
          val p5x = lx - 14f * dir
          val p5y = height * 0.88f

          particles.mainBoltPath.reset()
          particles.mainBoltPath.moveTo(p0x, p0y)
          particles.mainBoltPath.lineTo(p1x, p1y)
          particles.mainBoltPath.lineTo(p2x, p2y)
          particles.mainBoltPath.lineTo(p3x, p3y)
          particles.mainBoltPath.lineTo(p4x, p4y)
          particles.mainBoltPath.lineTo(p5x, p5y)

          particles.branchBoltPath1.reset()
          particles.branchBoltPath1.moveTo(p2x, p2y)
          particles.branchBoltPath1.lineTo(p2x + 68f * dir, height * 0.42f)
          particles.branchBoltPath1.lineTo(p2x + 108f * dir, height * 0.56f)

          particles.branchBoltPath2.reset()
          particles.branchBoltPath2.moveTo(p3x, p3y)
          particles.branchBoltPath2.lineTo(p3x - 62f * dir, height * 0.61f)
          particles.branchBoltPath2.lineTo(p3x - 94f * dir, height * 0.74f)

          drawPath(
            path = particles.mainBoltPath,
            color = Color(0xFF38BDF8).copy(alpha = boltAlpha * 0.42f),
            style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.mainBoltPath,
            color = Color.White.copy(alpha = boltAlpha),
            style = Stroke(width = 4.0f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath1,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.84f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath2,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.78f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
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
        val sunCenter = Offset(width * 0.86f, height * (if (isBannerCard) 0.26f else 0.16f))
        val pulse = sin((timeSec * 1.1f).toDouble()).toFloat() * 0.06f + 1f
        val baseSun = minOf(width * 0.30f, height * 1.75f)
        val sunSize = (baseSun * pulse).roundToInt().coerceAtLeast(1)

        drawImage(
          image = particles.sunSprite,
          dstOffset = IntOffset((sunCenter.x - sunSize / 2f).roundToInt(), (sunCenter.y - sunSize / 2f).roundToInt()),
          dstSize = IntSize(sunSize, sunSize),
          filterQuality = FilterQuality.Low,
        )

        val rayLength = minOf(width * 0.30f, height * 1.45f)
        val rayAngle = (timeSec * 3.0f) % 360f
        rotate(rayAngle, sunCenter) {
          for (i in 0 until 6) {
            val angleRad = (i * 60.0 * PI / 180.0)
            val endX = sunCenter.x + cos(angleRad).toFloat() * rayLength
            val endY = sunCenter.y + sin(angleRad).toFloat() * rayLength
            drawLine(
              color = Color(0x0EFEF08A),
              start = sunCenter,
              end = Offset(endX, endY),
              strokeWidth = 10f,
            )
          }
        }

        particles.sunMotes.forEach { mote ->
          val y = (1.05f - ((timeSec * mote.speed * (if (isBannerCard) 1.8f else 1f) + mote.seed) % 1.15f)) * height
          val sway = sin((timeSec * 1.5f + mote.seed).toDouble()).toFloat() * 14f
          val x = (mote.xRatio * width + sway).coerceIn(0f, width)
          drawCircle(
            color = mote.color,
            radius = mote.radius,
            center = Offset(x, y),
          )
        }
      }
    }
  }
}
