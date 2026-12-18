package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.WeatherDayPoint
import com.example.model.WeatherHourPoint
import com.example.model.WeatherInfo
import com.example.ui.theme.ViturTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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
          Color(0xFAFFFFFF),
          Color(0xECF1F5F9),
          Color(0xCEDBEAFE),
          Color(0x55BAE6FD),
        )
    )
  }

  val frostGlowBrush = remember {
    Brush.verticalGradient(
      colors = listOf(Color(0x6693C5FD), Color(0x0093C5FD))
    )
  }

  val randomSeed = remember(seed, cornerRadius) {
    val raw = seed * 31 + (cornerRadius.value * 100).toInt()
    raw and 0x7FFFFFFF
  }

  Box(
    modifier =
      modifier
        .graphicsLayer { translationY = -1.5.dp.toPx() }
        .clip(RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius))
        .drawWithCache {
          val w = size.width
          val h = size.height
          if (w <= 0f || h <= 0f) {
            onDrawBehind {}
          } else {
            val effectiveSeed = (randomSeed xor w.toInt()) and 0x7FFFFFFF
            val rng = Random(effectiveSeed)
            val maxThick = (h * 0.72f).coerceAtMost(9.5.dp.toPx())
            val segments = (w / 28.dp.toPx()).toInt().coerceIn(6, 16)
            val segW = w / segments
            val phase = rng.nextFloat() * 6.28f
            val waveWeights = FloatArray(segments) { 0.55f + rng.nextFloat() * 0.65f }
            val endWeights = FloatArray(segments) { 0.35f + rng.nextFloat() * 0.45f }

            val shadowPath = Path().apply {
              moveTo(0f, 0f)
              lineTo(w, 0f)
              lineTo(w, maxThick * 0.72f)
              for (i in segments - 1 downTo 0) {
                val xMid = (i + 0.5f) * segW
                val xStart = i * segW
                val waveDepth =
                  maxThick * (0.76f + 0.24f * waveWeights[i] + 0.14f * sin((i * 1.45 + phase)).toFloat())
                val endDepth =
                  maxThick * (0.56f + 0.20f * endWeights[i] + 0.10f * cos((i * 1.15 + phase)).toFloat())
                quadraticTo(xMid, waveDepth, xStart, endDepth)
              }
              close()
            }

            val driftPath = Path().apply {
              moveTo(0f, 0f)
              lineTo(w, 0f)
              lineTo(w, maxThick * 0.56f)
              for (i in segments - 1 downTo 0) {
                val xMid = (i + 0.5f) * segW
                val xStart = i * segW
                val waveDepth =
                  maxThick * (0.64f + 0.24f * waveWeights[i] + 0.14f * sin((i * 1.45 + phase)).toFloat())
                val endDepth =
                  maxThick * (0.42f + 0.18f * endWeights[i] + 0.10f * cos((i * 1.15 + phase)).toFloat())
                quadraticTo(xMid, waveDepth, xStart, endDepth)
              }
              close()
            }

            val rimY = 0.8.dp.toPx()
            val rimStroke = 1.6.dp.toPx()
            val glintCount = (w / 34.dp.toPx()).toInt().coerceIn(3, 18)
            val bigRadius = 1.35.dp.toPx()
            val smallRadius = 0.95.dp.toPx()
            val glints =
              Array(glintCount) { i ->
                val gx = ((i + 0.25f + rng.nextFloat() * 0.5f) / glintCount) * w
                val gy = maxThick * (0.20f + rng.nextFloat() * 0.28f)
                Triple(gx, gy, if (i % 2 == 0) bigRadius else smallRadius)
              }

            onDrawBehind {
              drawPath(path = shadowPath, brush = frostGlowBrush)
              drawPath(path = driftPath, brush = snowTopBrush)
              drawLine(
                color = Color(0xD9FFFFFF),
                start = Offset(0f, rimY),
                end = Offset(w, rimY),
                strokeWidth = rimStroke,
              )
              for (glint in glints) {
                drawCircle(
                  color = Color(0xB8FFFFFF),
                  radius = glint.third,
                  center = Offset(glint.first, glint.second),
                )
              }
            }
          }
        }
  )
}

@Composable
fun WeatherScreen(
  weather: WeatherInfo,
  weatherDemoActive: Boolean,
  weatherDemoEffectIndex: Int,
  onThreeDaysDemoClick: () -> Unit,
  onNextDemoEffect: () -> Unit,
  onStopDemo: () -> Unit,
  onBackToHome: () -> Unit,
) {
  val colors = ViturTheme.colors
  val newYearMode = LocalNewYearMode.current
  var selectedRangeDays by remember { mutableIntStateOf(3) }
  var threeDaysClickCount by remember { mutableIntStateOf(0) }
  var lastThreeDaysClickTime by remember { mutableLongStateOf(0L) }

  val demoEffects = remember { WeatherEffectType.entries }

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
    remember(colors.heroGradientStart, colors.heroGradientMid, colors.heroGradientEnd) {
      Brush.horizontalGradient(
        listOf(colors.heroGradientStart, colors.heroGradientMid, colors.heroGradientEnd)
      )
    }

  Box(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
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

          Surface(
            shape = RoundedCornerShape(50),
            color = colors.surfaceGlass,
            border = BorderStroke(1.dp, colors.borderSubtle),
          ) {
            Row(
              modifier = Modifier.padding(4.dp).focusGroup(),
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
                modifier = Modifier.testTag("weather_range_3_days"),
              )
              WeatherRangeButton(
                label = "На 7 дней",
                icon = Icons.Rounded.CalendarMonth,
                selected = selectedRangeDays == 7,
                onClick = {
                  selectedRangeDays = 7
                  if (weatherDemoActive) onStopDemo()
                },
                modifier = Modifier.testTag("weather_range_7_days"),
              )
            }
          }
        }
      }

      // Hero Current Weather Card
      item {
        val visual = weatherConditionVisual(condition)
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = colors.surfaceElevated,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(heroGradient)
                  .padding(horizontal = 28.dp, vertical = 22.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier =
                      Modifier.clip(CircleShape)
                        .background(colors.glowAccent.copy(alpha = 0.22f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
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

                  Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                  ) {
                    Text(
                      text = formatSignedTemp(baseTemp) + "C",
                      style = MaterialTheme.typography.displayLarge,
                      color = Color.White,
                      fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                      text = condition,
                      style = MaterialTheme.typography.headlineSmall,
                      color = Color.White.copy(alpha = 0.92f),
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(bottom = 8.dp),
                    )
                  }

                  Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    Modifier.size(112.dp)
                      .clip(CircleShape)
                      .background(visual.glowColor),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = visual.icon,
                    contentDescription = condition,
                    tint = visual.tint,
                    modifier = Modifier.size(64.dp),
                  )
                }
              }
            }

            NewYearSnowCap(
              cornerRadius = 24.dp,
              modifier = Modifier.fillMaxWidth().height(16.dp).align(Alignment.TopCenter),
            )
          }
        }
      }

      // Hourly Forecast (Today)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Погода сегодня по часам",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
          )

          LazyRow(
            modifier = Modifier.fillMaxWidth().focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(hourlyList) { item ->
              val visual = weatherConditionVisual(item.condition)
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceGlass,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.width(114.dp).height(122.dp),
              ) {
                Box(modifier = Modifier.fillMaxSize()) {
                  Column(
                    modifier = Modifier.padding(12.dp).fillMaxSize(),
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
                        Modifier.size(38.dp)
                          .clip(CircleShape)
                          .background(visual.glowColor),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = visual.icon,
                        contentDescription = item.condition,
                        tint = visual.tint,
                        modifier = Modifier.size(22.dp),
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
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth().height(10.dp).align(Alignment.TopCenter),
                  )
                }
              }
            }
          }
        }
      }

      // Selected 3-day or 7-day Forecast
      item {
        AnimatedContent(
          targetState = selectedRangeDays,
          transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
          label = "weather_range_switch",
        ) { rangeDays ->
          if (rangeDays == 3) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text = "Прогноз на 3 дня",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
              )

              BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompact = maxWidth < 680.dp
                if (isCompact) {
                  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    threeDayList.forEach { day ->
                      ThreeDayForecastCard(
                        day = day,
                        weekMin = weekMin,
                        weekMax = weekMax,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                } else {
                  Row(
                    modifier = Modifier.fillMaxWidth().focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    threeDayList.forEach { day ->
                      ThreeDayForecastCard(
                        day = day,
                        weekMin = weekMin,
                        weekMax = weekMax,
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                text = "Подробный прогноз на 7 дней",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
              )

              Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surfaceGlass,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                  Column(
                    modifier = Modifier.padding(14.dp).focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    weeklyList.forEach { day ->
                      WeatherDayRow(
                        day = day,
                        weekMin = weekMin,
                        weekMax = weekMax,
                      )
                    }
                  }
                  NewYearSnowCap(
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth().height(12.dp).align(Alignment.TopCenter),
                  )
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(20.dp))
      }
    }

    if (weatherDemoActive) {
      val safeIdx = weatherDemoEffectIndex.coerceIn(0, demoEffects.lastIndex)
      val currentEffect = demoEffects[safeIdx]
      Surface(
        shape = RoundedCornerShape(50),
        color = colors.surfaceElevated,
        border = BorderStroke(1.5.dp, colors.glowAccent),
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = 8.dp)
            .clickable { onNextDemoEffect() }
            .testTag("weather_demo_indicator"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = colors.glowAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "ДЕМО: ${currentEffect.displayName}",
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "(${safeIdx + 1}/${demoEffects.size}) • Нажмите «На 3 дня» для след.",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Box(
            modifier =
              Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.15f))
                .clickable { onStopDemo() }
                .padding(4.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Выйти из демо",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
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
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "weather_range_focus",
    )
  val bgBrush =
    remember(selected, colors.pillGradientStart, colors.pillGradientEnd) {
      if (selected) {
        Brush.horizontalGradient(listOf(colors.pillGradientStart, colors.pillGradientEnd))
      } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
      }
    }
  val baseBorder = if (selected) colors.glowAccent else Color.Transparent

  Surface(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .graphicsLayer {
          val s = 1f + 0.045f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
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
    shape = RoundedCornerShape(50),
    color = Color.Transparent,
    border = BorderStroke(width = if (selected) 1.5.dp else 0.dp, color = baseBorder),
  ) {
    Box(modifier = Modifier.background(bgBrush)) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 24.dp,
        accentColor = colors.glowAccent,
        borderColor = colors.borderFocus,
        borderWidth = 2.5.dp,
        focusFillColor =
          if (selected) colors.glowAccent.copy(alpha = 0.25f)
          else colors.surfaceGlassStrong.copy(alpha = 0.80f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (selected || active) Color.White else colors.glowAccent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          color = if (selected || active) Color.White else colors.textSecondary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (selected || active) FontWeight.Bold else FontWeight.SemiBold,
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
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "three_day_focus",
    )

  Surface(
    modifier =
      modifier
        .graphicsLayer {
          val s = 1f + 0.028f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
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
    shape = RoundedCornerShape(20.dp),
    color = colors.surfaceGlass,
    border = BorderStroke(width = 1.dp, color = colors.borderSubtle),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 20.dp,
        accentColor = colors.glowAccent,
        borderColor = colors.borderFocus,
        borderWidth = 2.5.dp,
        focusFillColor = colors.surfaceGlassStrong.copy(alpha = 0.72f),
        modifier = Modifier.matchParentSize(),
      )
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = colors.glowAccent.copy(alpha = 0.16f),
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
              Modifier.size(52.dp)
                .clip(CircleShape)
                .background(visual.glowColor),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = visual.icon,
              contentDescription = day.condition,
              tint = visual.tint,
              modifier = Modifier.size(30.dp),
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
}

@Composable
private fun WeatherDayRow(
  day: WeatherDayPoint,
  weekMin: Int,
  weekMax: Int,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val visual = weatherConditionVisual(day.condition)
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "weather_day_row_focus",
    )

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .graphicsLayer {
          val s = 1f + 0.015f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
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
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceGlass.copy(alpha = 0.55f),
    border = BorderStroke(width = 1.dp, color = colors.borderSubtle),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = colors.glowAccent,
        borderColor = colors.borderFocus,
        borderWidth = 2.5.dp,
        focusFillColor = colors.surfaceGlassStrong.copy(alpha = 0.72f),
        modifier = Modifier.matchParentSize(),
      )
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
                .clip(CircleShape)
                .background(visual.glowColor),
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
  val barBrush = remember(colors.glowAccent) {
    Brush.horizontalGradient(listOf(colors.glowAccent, Color(0xFFFBBF24)))
  }

  Box(
    modifier = modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      if (startFraction > 0.001f) {
        Spacer(modifier = Modifier.weight(startFraction))
      }
      Box(
        modifier =
          Modifier.weight((endFraction - startFraction).coerceAtLeast(0.15f))
            .fillMaxHeight()
            .clip(CircleShape)
            .background(barBrush)
      )
      val tail = 1f - endFraction
      if (tail > 0.001f) {
        Spacer(modifier = Modifier.weight(tail))
      }
    }
  }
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
  val alpha: Float,
  val seed: Float,
)

private data class RainParticle(
  val xRatio: Float,
  val speed: Float,
  val length: Float,
  val alpha: Float,
  val seed: Float,
)

private data class CloudParticle(
  val initialX: Float,
  val yRatio: Float,
  val scaleX: Float,
  val scaleY: Float,
  val speed: Float,
  val alpha: Float,
  val seed: Float,
)

private data class SunMoteParticle(
  val xRatio: Float,
  val speed: Float,
  val radius: Float,
  val alpha: Float,
  val seed: Float,
)

private class WeatherOverlayParticles {
  val snowflakes = run {
    val rand = Random(42)
    List(56) { idx ->
      val isNear = idx % 5 == 0
      SnowflakeParticle(
        initialX = rand.nextFloat(),
        speed = if (isNear) 0.09f + rand.nextFloat() * 0.08f else 0.045f + rand.nextFloat() * 0.07f,
        swayFreq = 0.8f + rand.nextFloat() * 1.6f,
        swayAmp = if (isNear) 22f + rand.nextFloat() * 24f else 11f + rand.nextFloat() * 18f,
        radius = if (isNear) 4.0f + rand.nextFloat() * 2.8f else 1.8f + rand.nextFloat() * 3.0f,
        alpha = if (isNear) 0.50f + rand.nextFloat() * 0.35f else 0.28f + rand.nextFloat() * 0.45f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val raindrops = run {
    val rand = Random(101)
    List(80) {
      RainParticle(
        xRatio = rand.nextFloat(),
        speed = 0.72f + rand.nextFloat() * 0.75f,
        length = 20f + rand.nextFloat() * 26f,
        alpha = 0.24f + rand.nextFloat() * 0.44f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val clouds = run {
    val rand = Random(777)
    List(6) {
      CloudParticle(
        initialX = rand.nextFloat(),
        yRatio = 0.08f + rand.nextFloat() * 0.78f,
        scaleX = 0.9f + rand.nextFloat() * 1.15f,
        scaleY = 0.45f + rand.nextFloat() * 0.55f,
        speed = 0.010f + rand.nextFloat() * 0.018f,
        alpha = 0.14f + rand.nextFloat() * 0.14f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val fogBanks = run {
    val rand = Random(515)
    List(7) {
      CloudParticle(
        initialX = rand.nextFloat(),
        yRatio = 0.25f + rand.nextFloat() * 0.72f,
        scaleX = 1.4f + rand.nextFloat() * 1.6f,
        scaleY = 0.42f + rand.nextFloat() * 0.48f,
        speed = 0.016f + rand.nextFloat() * 0.024f,
        alpha = 0.18f + rand.nextFloat() * 0.18f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val sunMotes = run {
    val rand = Random(999)
    List(22) {
      SunMoteParticle(
        xRatio = rand.nextFloat(),
        speed = 0.03f + rand.nextFloat() * 0.06f,
        radius = 2.0f + rand.nextFloat() * 3.6f,
        alpha = 0.24f + rand.nextFloat() * 0.45f,
        seed = rand.nextFloat() * 100f,
      )
    }
  }

  val unitCloudBrush =
    Brush.radialGradient(
      colors = listOf(Color(0xFFECF4FF), Color(0x88CBD5E1), Color.Transparent),
      center = Offset.Zero,
      radius = 250f,
    )
  val unitFogBrush =
    Brush.radialGradient(
      colors = listOf(Color(0xFFE2E8F0), Color(0x99CBD5E1), Color(0x2294A3B8), Color.Transparent),
      center = Offset.Zero,
      radius = 250f,
    )
  val unitSunBrush =
    Brush.radialGradient(
      colors = listOf(Color(0x66FBBF24), Color(0x2DF59E0B), Color.Transparent),
      center = Offset.Zero,
      radius = 250f,
    )
  val unitFlashGlowBrush =
    Brush.radialGradient(
      colors = listOf(Color(0xCCBAE6FD), Color(0x557C3AED), Color.Transparent),
      center = Offset.Zero,
      radius = 250f,
    )

  val fogPath = Path()
  val mainBoltPath = Path()
  val branchBoltPath1 = Path()
  val branchBoltPath2 = Path()
}

@Composable
fun WeatherAnimatedOverlay(
  effect: WeatherEffectType,
  modifier: Modifier = Modifier,
) {
  var timeSec by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(effect) {
    var lastNanos = 0L
    var lastEmitNanos = 0L
    val minFrameStepNanos = 16_666_667L // Cap overlay animation updates strictly at 60 FPS
    while (isActive) {
      withFrameNanos { now ->
        if (lastNanos > 0L && now - lastEmitNanos >= minFrameStepNanos) {
          val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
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
        delay(rand.nextLong(2800, 5200))
        lightningX = 0.16f + rand.nextFloat() * 0.68f
        lightningVariant = rand.nextInt(3)
        lightningFlashAlpha = 0.55f
        delay(55)
        lightningFlashAlpha = 0.15f
        delay(35)
        lightningFlashAlpha = 0.85f
        delay(100)
        val steps = 10
        for (i in 1..steps) {
          lightningFlashAlpha = 0.85f * (1f - (i.toFloat() / steps))
          delay(22)
        }
        lightningFlashAlpha = 0f
      }
    } else {
      lightningFlashAlpha = 0f
    }
  }

  Canvas(modifier = modifier) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return@Canvas

    when (effect) {
      WeatherEffectType.SNOW -> {
        particles.snowflakes.forEach { flake ->
          val y = ((timeSec * flake.speed + flake.seed) % 1.15f - 0.08f) * height
          val sway = sin((timeSec * flake.swayFreq + flake.seed).toDouble()).toFloat() * flake.swayAmp
          val x = (flake.initialX * width + sway).coerceIn(0f, width)
          drawCircle(
            color = Color(0xFFF8FAFC).copy(alpha = flake.alpha),
            radius = flake.radius,
            center = Offset(x, y),
          )
        }
      }

      WeatherEffectType.RAIN -> {
        particles.raindrops.forEach { drop ->
          val y = ((timeSec * drop.speed + drop.seed) % 1.2f - 0.12f) * height
          val x = drop.xRatio * width
          drawLine(
            color = Color(0xFFA5F3FC).copy(alpha = drop.alpha),
            start = Offset(x, y),
            end = Offset(x - 8f, y + drop.length),
            strokeWidth = 1.9f,
          )
        }
      }

      WeatherEffectType.THUNDERSTORM -> {
        drawRect(
          color = Color(0xFF040814).copy(alpha = 0.24f),
          size = size,
        )

        particles.raindrops.forEach { drop ->
          val y = ((timeSec * (drop.speed * 1.45f) + drop.seed) % 1.2f - 0.12f) * height
          val x = ((drop.xRatio * width - (timeSec * 45f)) % width + width) % width
          drawLine(
            color = Color(0xFF93C5FD).copy(alpha = (drop.alpha * 1.15f).coerceAtMost(0.8f)),
            start = Offset(x, y),
            end = Offset(x - 14f, y + drop.length * 1.35f),
            strokeWidth = 2.2f,
          )
        }

        if (lightningFlashAlpha > 0.01f) {
          val lx = lightningX * width
          drawRect(
            color = Color(0xFFCFFAFE).copy(alpha = (lightningFlashAlpha * 0.28f).coerceAtMost(0.30f)),
            size = size,
          )

          withTransform({
            translate(left = lx, top = height * 0.08f)
            scale(scaleX = (width * 0.45f) / 250f, scaleY = (height * 0.35f) / 250f, pivot = Offset.Zero)
          }) {
            drawCircle(
              brush = particles.unitFlashGlowBrush,
              radius = 250f,
              center = Offset.Zero,
              alpha = lightningFlashAlpha.coerceIn(0f, 1f),
            )
          }

          val dir = if (lightningVariant == 1) -1f else 1f
          val p0 = Offset(lx, -10f)
          val p1 = Offset(lx - 34f * dir, height * 0.16f)
          val p2 = Offset(lx + 42f * dir, height * 0.31f)
          val p3 = Offset(lx - 26f * dir, height * 0.49f)
          val p4 = Offset(lx + 38f * dir, height * 0.67f)
          val p5 = Offset(lx - 14f * dir, height * 0.88f)

          particles.mainBoltPath.reset()
          particles.mainBoltPath.moveTo(p0.x, p0.y)
          particles.mainBoltPath.lineTo(p1.x, p1.y)
          particles.mainBoltPath.lineTo(p2.x, p2.y)
          particles.mainBoltPath.lineTo(p3.x, p3.y)
          particles.mainBoltPath.lineTo(p4.x, p4.y)
          particles.mainBoltPath.lineTo(p5.x, p5.y)

          particles.branchBoltPath1.reset()
          particles.branchBoltPath1.moveTo(p2.x, p2.y)
          particles.branchBoltPath1.lineTo(p2.x + 68f * dir, height * 0.42f)
          particles.branchBoltPath1.lineTo(p2.x + 108f * dir, height * 0.56f)

          particles.branchBoltPath2.reset()
          particles.branchBoltPath2.moveTo(p3.x, p3.y)
          particles.branchBoltPath2.lineTo(p3.x - 62f * dir, height * 0.61f)
          particles.branchBoltPath2.lineTo(p3.x - 94f * dir, height * 0.74f)

          val boltAlpha = lightningFlashAlpha.coerceIn(0f, 1f)
          drawPath(
            path = particles.mainBoltPath,
            color = Color(0xFF38BDF8).copy(alpha = boltAlpha * 0.45f),
            style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath1,
            color = Color(0xFF38BDF8).copy(alpha = boltAlpha * 0.35f),
            style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath2,
            color = Color(0xFF818CF8).copy(alpha = boltAlpha * 0.32f),
            style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.mainBoltPath,
            color = Color.White.copy(alpha = boltAlpha),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath1,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.88f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
          drawPath(
            path = particles.branchBoltPath2,
            color = Color(0xFFE0F2FE).copy(alpha = boltAlpha * 0.82f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }
      }

      WeatherEffectType.FOG -> {
        drawRect(
          color = Color(0xFFCBD5E1).copy(alpha = 0.08f),
          size = size,
        )

        for (layer in 0 until 4) {
          val baseY = height * (0.28f + layer * 0.19f)
          val speed = (layer + 1) * 0.35f
          val amp = 18f + layer * 8f
          val bandHeight = height * (0.22f + layer * 0.04f)
          val layerAlpha = 0.075f + layer * 0.022f

          particles.fogPath.reset()
          particles.fogPath.moveTo(0f, height)
          particles.fogPath.lineTo(0f, baseY)
          val steps = 10
          for (i in 0..steps) {
            val x = (i.toFloat() / steps) * width
            val wave = sin((i * 0.85 + timeSec * speed + layer * 1.7)).toFloat() * amp
            particles.fogPath.lineTo(x, baseY + wave)
          }
          particles.fogPath.lineTo(width, baseY + bandHeight)
          particles.fogPath.lineTo(0f, baseY + bandHeight)
          particles.fogPath.close()

          drawPath(
            path = particles.fogPath,
            color = Color(0xFFE2E8F0).copy(alpha = layerAlpha),
          )
        }

        particles.fogBanks.forEach { bank ->
          val x = ((timeSec * bank.speed + bank.seed) % 1.5f - 0.25f) * width
          val y = bank.yRatio * height + sin((timeSec * 0.35f + bank.seed).toDouble()).toFloat() * 14f
          withTransform({
            translate(left = x, top = y)
            scale(scaleX = bank.scaleX, scaleY = bank.scaleY, pivot = Offset.Zero)
          }) {
            drawCircle(
              brush = particles.unitFogBrush,
              radius = 250f,
              center = Offset.Zero,
              alpha = bank.alpha,
            )
          }
        }
      }

      WeatherEffectType.CLOUDS -> {
        particles.clouds.forEach { cloud ->
          val x = ((timeSec * cloud.speed + cloud.seed) % 1.45f - 0.22f) * width
          val y = cloud.yRatio * height + sin((timeSec * 0.4f + cloud.seed).toDouble()).toFloat() * 10f
          withTransform({
            translate(left = x, top = y)
            scale(scaleX = cloud.scaleX, scaleY = cloud.scaleY, pivot = Offset.Zero)
          }) {
            drawCircle(
              brush = particles.unitCloudBrush,
              radius = 250f,
              center = Offset.Zero,
              alpha = cloud.alpha,
            )
          }
        }
      }

      WeatherEffectType.SUNNY -> {
        val sunCenter = Offset(width * 0.86f, height * 0.16f)
        val pulse = sin((timeSec * 1.2f).toDouble()).toFloat() * 0.08f + 1f

        withTransform({
          translate(left = sunCenter.x, top = sunCenter.y)
          scale(scaleX = 1.25f * pulse, scaleY = 1.25f * pulse, pivot = Offset.Zero)
        }) {
          drawCircle(
            brush = particles.unitSunBrush,
            radius = 250f,
            center = Offset.Zero,
          )
        }

        val rayAngle = (timeSec * 3.2f) % 360f
        rotate(rayAngle, sunCenter) {
          for (i in 0 until 8) {
            val angleRad = (i * 45.0 * PI / 180.0)
            val endX = sunCenter.x + cos(angleRad).toFloat() * width * 0.65f
            val endY = sunCenter.y + sin(angleRad).toFloat() * width * 0.65f
            drawLine(
              color = Color(0xFFFEF08A).copy(alpha = 0.055f),
              start = sunCenter,
              end = Offset(endX, endY),
              strokeWidth = 30f,
            )
          }
        }

        particles.sunMotes.forEach { mote ->
          val y = (1.05f - ((timeSec * mote.speed + mote.seed) % 1.15f)) * height
          val sway = sin((timeSec * 1.5f + mote.seed).toDouble()).toFloat() * 15f
          val x = (mote.xRatio * width + sway).coerceIn(0f, width)
          drawCircle(
            color = Color(0xFFFDE047).copy(alpha = mote.alpha),
            radius = mote.radius,
            center = Offset(x, y),
          )
        }
      }
    }
  }
}
