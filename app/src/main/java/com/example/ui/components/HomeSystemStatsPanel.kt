package com.example.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SystemMonitorService
import com.example.data.SystemMonitorSnapshot
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val BoostSuccessGreen = Color(0xFF10B981)
private val BoostSuccessGreenBright = Color(0xFF34D399)

@Composable
fun HomeSystemStatsBoostPanel(
  snapshot: SystemMonitorSnapshot,
  isBoosting: Boolean,
  boostCompleteTick: Int,
  lastFreedBytes: Long,
  isCompact: Boolean,
  enterTick: Int,
  restoreTick: Int,
  onRefresh: () -> Unit,
  onBoost: () -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  onNavigateLeft: (() -> Unit)? = null,
  onHomeBack: () -> Unit = onNavigateDown,
  onPanelFocusChanged: (Boolean) -> Unit = {},
  showPageIndicator: Boolean = false,
  activePageIndex: Int = 1,
  suppressOuterBorder: Boolean = false,
  lockNavigationInside: Boolean = false,
  isVisible: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val surfaceColor =
    when {
      isMacOs -> Color(0xC8111520)
      isPsStyle -> Color(0xB8081430)
      else -> colors.surfaceGlass
    }
  val cardColor =
    when {
      isMacOs -> Color(0x881A2236)
      isPsStyle -> Color(0x7010244E)
      else -> colors.surfaceElevated.copy(alpha = 0.72f)
    }
  val baseBorderColor =
    when {
      isMacOs || isPsStyle -> Color.White.copy(alpha = 0.16f)
      else -> colors.borderSubtle
    }
  val accentColor =
    when {
      isMacOs -> Color(0xFF8B5CF6)
      isPsStyle -> Color(0xFF60A5FA)
      else -> colors.glowAccent
    }

  val boostBtnFocusRequester = remember { FocusRequester() }
  var isButtonFocused by remember { mutableStateOf(false) }
  var panelHasFocus by remember { mutableStateOf(false) }
  var lastEnterTick by remember { mutableIntStateOf(enterTick) }
  var lastRestoreTick by remember { mutableIntStateOf(restoreTick) }
  var lastHandledBoostTick by remember { mutableIntStateOf(boostCompleteTick) }

  // Green completion flash + checkmark fade-out animation
  val flashAlpha = remember { Animatable(0f) }
  val checkScale = remember { Animatable(0.6f) }

  val latestOnRefresh by rememberUpdatedState(onRefresh)
  val latestOnBoost by rememberUpdatedState(onBoost)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUp)
  val latestOnNavigateDown by rememberUpdatedState(onNavigateDown)
  val latestOnNavigateLeft by rememberUpdatedState(onNavigateLeft)
  val latestOnHomeBack by rememberUpdatedState(onHomeBack)
  val latestIsBoosting by rememberUpdatedState(isBoosting)

  // Periodically refresh real device stats ONLY while this panel is actually visible
  LaunchedEffect(isVisible) {
    if (!isVisible) return@LaunchedEffect
    delay(if (snapshot.totalRamMb > 0L) 2_000L else 900L)
    if (!latestIsBoosting) {
      latestOnRefresh()
    }
    while (isActive) {
      delay(8_000L)
      if (!latestIsBoosting) {
        latestOnRefresh()
      }
    }
  }

  LaunchedEffect(boostCompleteTick) {
    if (boostCompleteTick > lastHandledBoostTick) {
      lastHandledBoostTick = boostCompleteTick
      flashAlpha.snapTo(0f)
      checkScale.snapTo(0.6f)
      flashAlpha.animateTo(1f, animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing))
      checkScale.animateTo(1.06f, animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
      checkScale.animateTo(1f, animationSpec = tween(durationMillis = 140))
      delay(700L)
      flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
      checkScale.snapTo(0.6f)
    }
  }

  LaunchedEffect(enterTick) {
    if (enterTick > lastEnterTick) {
      lastEnterTick = enterTick
      repeat(5) { attempt ->
        withFrameNanos {}
        if (attempt == 0) withFrameNanos {}
        val ok = runCatching { boostBtnFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(40L)
      }
    }
  }

  LaunchedEffect(restoreTick) {
    if (restoreTick > lastRestoreTick) {
      lastRestoreTick = restoreTick
      repeat(5) {
        withFrameNanos {}
        val ok = runCatching { boostBtnFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(40L)
      }
    }
  }

  BackHandler(enabled = isVisible && panelHasFocus) {
    latestOnHomeBack()
  }

  val shape = RoundedCornerShape(16.dp)
  val borderColor = if (panelHasFocus) colors.borderFocus else baseBorderColor

  val ramUsedFraction = (snapshot.usedPercent / 100f).coerceIn(0f, 1f)
  val storageUsedFraction = (snapshot.storageUsedPercent / 100f).coerceIn(0f, 1f)
  val ramFreeText =
    if (snapshot.totalRamMb > 0L) SystemMonitorService.formatMbSmart(snapshot.availRamMb)
    else "—"
  val ramTotalText =
    if (snapshot.totalRamMb > 0L) "из ${SystemMonitorService.formatMbSmart(snapshot.totalRamMb)}"
    else ""
  val storageFreeText =
    if (snapshot.storageTotalBytes > 0L) SystemMonitorService.formatBytesGb(snapshot.storageFreeBytes)
    else "—"
  val storageTotalText =
    if (snapshot.storageTotalBytes > 0L) "из ${SystemMonitorService.formatBytesGb(snapshot.storageTotalBytes)}"
    else ""
  val uptimeShort =
    if (snapshot.uptimeMillis > 0L) SystemMonitorService.formatUptime(snapshot.uptimeMillis)
    else ""

  val btnScale by animateFloatAsState(
    targetValue = if (isButtonFocused) 1.025f else 1f,
    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
    label = "boost_btn_scale",
  )

  Box(
    modifier =
      modifier
        .fillMaxHeight()
        .focusGroup()
        .onFocusChanged {
          panelHasFocus = it.hasFocus
          onPanelFocusChanged(it.hasFocus)
        }
        .then(
          if (suppressOuterBorder) Modifier
          else
            Modifier.graphicsLayer {
              clip = true
              this.shape = shape
            }
              .background(surfaceColor, shape)
              .border(
                width = if (panelHasFocus) 2.5.dp else 1.5.dp,
                color = borderColor,
                shape = shape,
              )
        )
        .testTag("home_system_stats_panel"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(horizontal = if (isCompact) 11.dp else 14.dp, vertical = if (isCompact) 9.dp else 11.dp),
      verticalArrangement = Arrangement.spacedBy(if (isCompact) 7.dp else 9.dp),
    ) {
      // Compact header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Speed,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(15.dp),
            )
          }
          Text(
            text = "Система ТВ",
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (uptimeShort.isNotEmpty()) {
            Text(
              text = uptimeShort,
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
              ),
              maxLines = 1,
            )
          }
          if (showPageIndicator) {
            HeroPageIndicatorDots(
              activePage = activePageIndex,
              pageCount = 2,
            )
          }
        }
      }

      // Unified RAM + Storage + Boost block
      val ramBarColor =
        when {
          snapshot.isLowMemory || snapshot.usedPercent >= 85 -> Color(0xFFEF4444)
          snapshot.usedPercent >= 70 -> Color(0xFFF59E0B)
          else -> accentColor
        }
      val storageBarColor =
        when {
          snapshot.storageUsedPercent >= 90 -> Color(0xFFEF4444)
          snapshot.storageUsedPercent >= 75 -> Color(0xFFF59E0B)
          else -> Color(0xFF22D3EE)
        }
      val btnBg =
        Brush.horizontalGradient(
          if (isButtonFocused) {
            listOf(BoostSuccessGreen, Color(0xFF059669))
          } else {
            listOf(accentColor.copy(alpha = 0.88f), Color(0xFF0284C7).copy(alpha = 0.78f))
          }
        )

      Column(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardColor)
            .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = if (isCompact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)) {
          CompactStatMeter(
            icon = Icons.Rounded.Memory,
            title = "ОЗУ свободно",
            value = ramFreeText,
            subtitle = ramTotalText,
            usedFraction = ramUsedFraction,
            barColor = ramBarColor,
            isCompact = isCompact,
          )
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.06f))
          )
          CompactStatMeter(
            icon = Icons.Rounded.Storage,
            title = "Память свободно",
            value = storageFreeText,
            subtitle = storageTotalText,
            usedFraction = storageUsedFraction,
            barColor = storageBarColor,
            isCompact = isCompact,
          )
        }

        Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 8.dp))

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .height(if (isCompact) 38.dp else 42.dp)
              .graphicsLayer {
                scaleX = btnScale
                scaleY = btnScale
              }
              .clip(RoundedCornerShape(11.dp))
              .background(btnBg)
              .border(
                width = if (isButtonFocused) 2.5.dp else 1.dp,
                color = if (isButtonFocused) Color.White else Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(11.dp),
              )
              .focusRequester(boostBtnFocusRequester)
              .onFocusChanged { isButtonFocused = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                val k = keyEvent.key
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                val isBackKey =
                  k == Key.Back ||
                    k == Key.Escape ||
                    nativeCode == AndroidKeyEvent.KEYCODE_BACK
                if (isBackKey) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    latestOnHomeBack()
                  }
                  return@onPreviewKeyEvent true
                }
                val isSelect =
                  k == Key.DirectionCenter ||
                    k == Key.Enter ||
                    k == Key.NumPadEnter ||
                    nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
                if (isSelect) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    if (!latestIsBoosting) latestOnBoost()
                  }
                  return@onPreviewKeyEvent true
                }
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (k) {
                    Key.DirectionLeft -> {
                      if (lockNavigationInside) {
                        true
                      } else {
                        val left = latestOnNavigateLeft
                        if (left != null) {
                          left()
                          true
                        } else {
                          false
                        }
                      }
                    }
                    Key.DirectionRight -> lockNavigationInside
                    Key.DirectionUp -> {
                      if (!lockNavigationInside) latestOnNavigateUp()
                      true
                    }
                    Key.DirectionDown -> {
                      if (!lockNavigationInside) latestOnNavigateDown()
                      true
                    }
                    else -> false
                  }
                } else {
                  false
                }
              }
              .clickable(
                enabled = true,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (!latestIsBoosting) latestOnBoost() },
              )
              .focusable()
              .testTag("home_system_boost_button"),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
          ) {
            if (isBoosting) {
              CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Оптимизация…",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Ускорить работу",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.Bold,
                  platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Green flash + centered checkmark overlay that smoothly fades out after boost finishes
    if (flashAlpha.value > 0.005f) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer { alpha = flashAlpha.value }
            .background(
              Brush.radialGradient(
                colors = listOf(
                  BoostSuccessGreenBright.copy(alpha = 0.88f),
                  BoostSuccessGreen.copy(alpha = 0.72f),
                  Color(0xFF047857).copy(alpha = 0.62f),
                )
              )
            )
            .border(3.dp, BoostSuccessGreenBright, shape),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier =
            Modifier.graphicsLayer {
              val s = checkScale.value
              scaleX = s
              scaleY = s
            },
        ) {
          Box(
            modifier =
              Modifier.size(64.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "Готово",
              tint = Color.White,
              modifier = Modifier.size(48.dp),
            )
          }
          if (lastFreedBytes > 0L) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color.Black.copy(alpha = 0.28f),
            ) {
              Text(
                text = "+${SystemMonitorService.formatBytesAsMb(lastFreedBytes)}",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CompactStatMeter(
  icon: ImageVector,
  title: String,
  value: String,
  subtitle: String,
  usedFraction: Float,
  barColor: Color,
  isCompact: Boolean,
) {
  val colors = ViturTheme.colors
  val animatedFraction by animateFloatAsState(
    targetValue = usedFraction.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
    label = "stat_bar_fraction",
  )

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f).padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Box(
          modifier =
            Modifier.size(if (isCompact) 20.dp else 23.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(barColor.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = barColor,
            modifier = Modifier.size(if (isCompact) 13.dp else 14.dp),
          )
        }
        Text(
          text = title,
          color = colors.textPrimary.copy(alpha = 0.92f),
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Medium,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = value,
          color = colors.textPrimary,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompact) 13.sp else 14.5.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
          ),
          maxLines = 1,
        )
        if (subtitle.isNotEmpty()) {
          Text(
            text = subtitle,
            color = colors.textSecondary.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = if (isCompact) 9.5.sp else 10.5.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
          )
        }
      }
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(if (isCompact) 5.dp else 6.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color.White.copy(alpha = 0.12f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(animatedFraction.coerceAtLeast(0.04f))
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(
              Brush.horizontalGradient(
                listOf(barColor.copy(alpha = 0.82f), barColor)
              )
            ),
      )
    }
  }
}
