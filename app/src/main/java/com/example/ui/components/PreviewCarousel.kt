package com.example.ui.components

import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.PreviewItem
import com.example.model.StreamKind
import com.example.model.StreamResolution
import com.example.model.VideoStreamTelemetry
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val PreviewMediaShape = RoundedCornerShape(14.dp)

@Composable
fun PreviewSkeletonRow(
  isCompact: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors

  BoxWithConstraints(modifier = modifier.fillMaxSize().testTag("preview_skeleton_row")) {
    val horizontalPad = if (isCompact) 8.dp else 12.dp
    val verticalPad = 8.dp
    val spacing = if (isCompact) 12.dp else 16.dp
    val visibleCount = if (isCompact) 2 else 3
    val cardWidth =
      ((maxWidth - horizontalPad * 2f - spacing * (visibleCount - 1f)) / visibleCount.toFloat())
        .coerceAtLeast(180.dp)
    val textBlockHeight = 46.dp
    val availableMediaHeight =
      (maxHeight - textBlockHeight - verticalPad * 2f).coerceAtLeast(96.dp)
    val mediaHeight = minOf(availableMediaHeight, cardWidth * 9f / 16f)

    val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
    val skeletonShape = layoutTheme.previewShape
    Row(
      modifier =
        Modifier.fillMaxSize().padding(horizontal = horizontalPad, vertical = verticalPad),
      horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
      repeat(visibleCount) {
        Column(modifier = Modifier.width(cardWidth).fillMaxHeight()) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(mediaHeight)
                .background(colors.surfaceGlass, skeletonShape)
                .border(1.dp, colors.borderSubtle, skeletonShape)
          )
          Spacer(modifier = Modifier.height(7.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth(0.72f)
                .height(14.dp)
                .background(colors.surfaceGlassStrong, RoundedCornerShape(6.dp))
          )
          Spacer(modifier = Modifier.height(5.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth(0.46f)
                .height(11.dp)
                .background(colors.surfaceGlass, RoundedCornerShape(5.dp))
          )
        }
      }
    }
  }
}

internal data class CarouselWindowState(
  val windowStart: Int,
  val focusedIndex: Int,
)

internal fun stepCarouselWindow(
  currentWindowStart: Int,
  currentFocusedIndex: Int,
  delta: Int,
  totalCount: Int,
  visibleCount: Int,
): CarouselWindowState {
  if (totalCount <= 0) return CarouselWindowState(0, 0)
  val safeVisible = visibleCount.coerceAtLeast(1)
  val maxWindowStart = (totalCount - safeVisible).coerceAtLeast(0)
  val targetIndex = (currentFocusedIndex + delta).coerceIn(0, totalCount - 1)
  val nextWindowStart =
    when {
      targetIndex < currentWindowStart -> targetIndex
      targetIndex >= currentWindowStart + safeVisible -> targetIndex - safeVisible + 1
      else -> currentWindowStart
    }.coerceIn(0, maxWindowStart)
  return CarouselWindowState(windowStart = nextWindowStart, focusedIndex = targetIndex)
}

@Composable
fun AppVideoPreviewRow(
  previews: List<PreviewItem>,
  focusedPreviewId: String?,
  autoplayEnabled: Boolean,
  enterCarouselTick: Int,
  restoreCarouselTick: Int,
  homeResetTick: Int = 0,
  onPreviewFocused: (String?) -> Unit,
  onPreviewActivated: (PreviewItem) -> Unit,
  onNavigateUpToTopBar: () -> Unit,
  onReturnToDock: () -> Unit,
  onHomeBack: () -> Unit = onReturnToDock,
  onCarouselFocusChanged: (Boolean) -> Unit = {},
  isCompact: Boolean,
) {
  if (previews.isEmpty()) return

  val context = LocalContext.current
  val visibleCount = if (isCompact) 2 else 3
  var isFastScrolling by remember { mutableStateOf(false) }
  val lastStepTimeMsRef = remember { longArrayOf(0L) }

  LaunchedEffect(isFastScrolling) {
    if (!isFastScrolling) return@LaunchedEffect
    while (true) {
      delay(80L)
      if (SystemClock.uptimeMillis() - lastStepTimeMsRef[0] >= 220L) {
        isFastScrolling = false
        break
      }
    }
  }
  var carouselHasFocus by remember { mutableStateOf(false) }
  var hoveredPreviewId by remember(previews) { mutableStateOf<String?>(null) }
  var lastActivePreviewId by remember(previews.firstOrNull()?.appId) { mutableStateOf<String?>(null) }
  var windowStart by remember(previews.firstOrNull()?.appId, previews.firstOrNull()?.id) { mutableIntStateOf(0) }
  var localFocusedIndex by remember(previews.firstOrNull()?.appId, previews.firstOrNull()?.id) { mutableIntStateOf(0) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterCarouselTick) }
  var lastHandledRestoreTick by remember { mutableIntStateOf(restoreCarouselTick) }
  var lastHandledResetTick by remember { mutableIntStateOf(homeResetTick) }

  // Fixed 3-slot (or 2 on compact) FocusRequesters never unmount during sliding window shifts
  val slotFocusRequesters = remember(visibleCount) { List(visibleCount) { FocusRequester() } }

  val maxWindowStart = (previews.size - visibleCount).coerceAtLeast(0)
  if (windowStart > maxWindowStart) {
    windowStart = maxWindowStart
  }
  if (localFocusedIndex > previews.lastIndex) {
    localFocusedIndex = previews.lastIndex.coerceAtLeast(0)
  }

  val latestPreviews by rememberUpdatedState(previews)

  BackHandler(enabled = carouselHasFocus) {
    onHomeBack()
  }

  var isBlockRedraw by remember { mutableStateOf(false) }
  var prevWindowStart by remember(previews.firstOrNull()?.appId, previews.firstOrNull()?.id) { mutableIntStateOf(0) }

  LaunchedEffect(windowStart) {
    if (windowStart != prevWindowStart) {
      prevWindowStart = windowStart
      if (!isBlockRedraw) isBlockRedraw = true
      withFrameNanos {}
      withFrameNanos {}
      if (isBlockRedraw) isBlockRedraw = false
    }
  }

  LaunchedEffect(homeResetTick) {
    if (homeResetTick > lastHandledResetTick) {
      lastHandledResetTick = homeResetTick
      isFastScrolling = false
      isBlockRedraw = false
      prevWindowStart = 0
      windowStart = 0
      localFocusedIndex = 0
      lastActivePreviewId = null
      onPreviewFocused(null)
    }
  }

  // Focus the leftmost currently visible slot whenever user presses UP from the dock
  LaunchedEffect(enterCarouselTick) {
    if (enterCarouselTick > lastHandledEnterTick && previews.isNotEmpty()) {
      lastHandledEnterTick = enterCarouselTick
      val targetIndex = windowStart.coerceIn(0, previews.lastIndex)
      localFocusedIndex = targetIndex
      lastActivePreviewId = previews[targetIndex].id
      runCatching { slotFocusRequesters[0].requestFocus() }
    }
  }

  // Restore focus to the exact item from which the user left to TopBar or Fullscreen Preview
  LaunchedEffect(restoreCarouselTick) {
    if (restoreCarouselTick > lastHandledRestoreTick && previews.isNotEmpty()) {
      lastHandledRestoreTick = restoreCarouselTick
      val savedIndex =
        lastActivePreviewId?.let { savedId -> previews.indexOfFirst { it.id == savedId } }
          ?.takeIf { it >= 0 }
          ?: windowStart.coerceIn(0, previews.lastIndex)
      val adjusted =
        stepCarouselWindow(
          currentWindowStart = windowStart,
          currentFocusedIndex = savedIndex,
          delta = 0,
          totalCount = previews.size,
          visibleCount = visibleCount,
        )
      windowStart = adjusted.windowStart
      localFocusedIndex = adjusted.focusedIndex
      val targetSlot = (adjusted.focusedIndex - adjusted.windowStart).coerceIn(0, visibleCount - 1)
      withFrameNanos {}
      runCatching { slotFocusRequesters[targetSlot].requestFocus() }
      delay(70L)
      if (!carouselHasFocus) {
        runCatching { slotFocusRequesters[targetSlot].requestFocus() }
      }
    }
  }

  // If the carousel swaps to a different app's previews or shrinks while already focused,
  // re-seat focus onto an active visible card so Compose never evicts focus up to TopBar.
  val currentAppKey = previews.firstOrNull()?.appId
  var prevAppKey by remember { mutableStateOf(currentAppKey) }
  LaunchedEffect(currentAppKey, previews.size) {
    val appSwitched = prevAppKey != null && currentAppKey != prevAppKey
    prevAppKey = currentAppKey
    if (carouselHasFocus && previews.isNotEmpty()) {
      if (appSwitched) {
        windowStart = 0
        localFocusedIndex = 0
        lastActivePreviewId = previews.first().id
        withFrameNanos {}
        runCatching { slotFocusRequesters[0].requestFocus() }
      } else {
        val visibleLimit = minOf(visibleCount, previews.size)
        val slot = (localFocusedIndex - windowStart)
        if (slot !in 0 until visibleLimit) {
          val clampedSlot = slot.coerceIn(0, visibleLimit - 1)
          localFocusedIndex = (windowStart + clampedSlot).coerceIn(0, previews.lastIndex)
          lastActivePreviewId = previews[localFocusedIndex].id
          withFrameNanos {}
          runCatching { slotFocusRequesters[clampedSlot].requestFocus() }
        }
      }
    }
  }

  // Gently warm immediate neighbors first, then remaining carousel covers (up to 15 x ~115 KB = ~1.7 MB)
  // on a single IO decoder thread so flipping forward/back never hits a missing thumbnail or drops FPS.
  LaunchedEffect(windowStart, previews, isFastScrolling) {
    if (isFastScrolling || previews.size <= visibleCount) return@LaunchedEffect
    delay(260L)
    val orderedCandidates =
      buildList {
        previews.getOrNull(windowStart + visibleCount)?.let { add(it) }
        previews.getOrNull(windowStart - 1)?.let { add(it) }
        previews.getOrNull(windowStart + visibleCount + 1)?.let { add(it) }
        previews.take(15).forEach { add(it) }
      }.distinctBy { it.id }
    for (candidate in orderedCandidates) {
      if (isFastScrolling) break
      val url = candidate.imageUrl?.takeIf { it.isNotBlank() } ?: continue
      if (ViturImageLoader.getCachedPreviewImageBitmap(context, url) != null) continue
      ViturImageLoader.preloadSinglePreviewImage(context, candidate)
      delay(90L)
    }
  }

  // Autoplay video preview only after sitting still on a card (never during navigation)
  var activeVideoPreviewId by remember(previews) { mutableStateOf<String?>(null) }
  LaunchedEffect(autoplayEnabled, previews) {
    activeVideoPreviewId = null
    if (!autoplayEnabled || previews.isEmpty()) return@LaunchedEffect
    snapshotFlow {
      Triple(carouselHasFocus, localFocusedIndex, hoveredPreviewId) to isFastScrolling
    }.collectLatest { (focusState, fastScrolling) ->
      val (hasFocus, idx, hoveredId) = focusState
      activeVideoPreviewId = null
      val targetId =
        when {
          hasFocus -> previews.getOrNull(idx.coerceIn(0, previews.lastIndex))?.id
          hoveredId != null -> hoveredId
          else -> null
        }
      if (!fastScrolling && targetId != null) {
        delay(900L)
        if (!isFastScrolling) {
          activeVideoPreviewId = targetId
        }
      }
    }
  }

  fun stepDirection(delta: Int, isRepeat: Boolean) {
    val list = latestPreviews
    if (list.isEmpty()) return
    val next =
      stepCarouselWindow(
        currentWindowStart = windowStart,
        currentFocusedIndex = localFocusedIndex,
        delta = delta,
        totalCount = list.size,
        visibleCount = visibleCount,
      )
    if (next.focusedIndex == localFocusedIndex && next.windowStart == windowStart) return

    val nowMs = SystemClock.uptimeMillis()
    val isRapidTap = (nowMs - lastStepTimeMsRef[0]) in 1L..160L
    lastStepTimeMsRef[0] = nowMs

    if (isRepeat || isRapidTap) {
      if (!isFastScrolling) {
        isFastScrolling = true
      }
    } else if (isFastScrolling) {
      isFastScrolling = false
    }

    val prevSlot = (localFocusedIndex - windowStart).coerceIn(0, visibleCount - 1)
    windowStart = next.windowStart
    localFocusedIndex = next.focusedIndex
    lastActivePreviewId = list[next.focusedIndex].id

    val targetSlot = (next.focusedIndex - next.windowStart).coerceIn(0, visibleCount - 1)
    if (targetSlot != prevSlot) {
      runCatching { slotFocusRequesters[targetSlot].requestFocus() }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val horizontalPad = if (isCompact) 8.dp else 12.dp
    val verticalPad = 8.dp
    val spacing = if (isCompact) 12.dp else 16.dp
    val cardWidth =
      ((maxWidth - horizontalPad * 2f - spacing * (visibleCount - 1f)) / visibleCount.toFloat())
        .coerceAtLeast(180.dp)
    val textBlockHeight = 46.dp
    val availableMediaHeight =
      (maxHeight - textBlockHeight - verticalPad * 2f).coerceAtLeast(96.dp)
    val mediaHeight = minOf(availableMediaHeight, cardWidth * 9f / 16f)

    Box(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier =
          Modifier.fillMaxSize()
            .padding(horizontal = horizontalPad, vertical = verticalPad)
            .focusGroup()
            .onFocusChanged {
              carouselHasFocus = it.hasFocus
              onCarouselFocusChanged(it.hasFocus)
              if (!it.hasFocus) {
                if (isFastScrolling) isFastScrolling = false
              }
            }
            .pointerInput(previews.size, visibleCount) {
              var dragAccumulatorPx = 0f
              detectHorizontalDragGestures(
                onDragStart = { dragAccumulatorPx = 0f },
                onHorizontalDrag = { _, dragAmount ->
                  dragAccumulatorPx += dragAmount
                  val threshold = 110f
                  if (dragAccumulatorPx <= -threshold) {
                    dragAccumulatorPx = 0f
                    stepDirection(delta = 1, isRepeat = false)
                  } else if (dragAccumulatorPx >= threshold) {
                    dragAccumulatorPx = 0f
                    stepDirection(delta = -1, isRepeat = false)
                  }
                },
              )
            }
            .onPreviewKeyEvent { keyEvent ->
              val key = keyEvent.key
              if (key == Key.DirectionLeft || key == Key.DirectionRight) {
                if (keyEvent.type == KeyEventType.KeyUp) {
                  return@onPreviewKeyEvent carouselHasFocus
                }
                if (keyEvent.type == KeyEventType.KeyDown && carouselHasFocus) {
                  val delta = if (key == Key.DirectionLeft) -1 else 1
                  val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
                  stepDirection(delta = delta, isRepeat = isRepeat)
                  return@onPreviewKeyEvent true
                }
              }

              if (key == Key.Back || key == Key.Escape || keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BACK) {
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                  if (isFastScrolling) isFastScrolling = false
                  onPreviewFocused(null)
                  onHomeBack()
                }
                return@onPreviewKeyEvent true
              }
              if (keyEvent.type == KeyEventType.KeyDown) {
                when (key) {
                  Key.DirectionUp -> {
                    if (isFastScrolling) isFastScrolling = false
                    onNavigateUpToTopBar()
                    true
                  }
                  Key.DirectionDown -> {
                    if (isFastScrolling) isFastScrolling = false
                    onPreviewFocused(null)
                    onReturnToDock()
                    true
                  }
                  else -> false
                }
              } else {
                false
              }
            }
            .testTag("preview_carousel"),
        horizontalArrangement = Arrangement.spacedBy(spacing),
      ) {
        // Strictly render ONLY visibleCount slots (3 on TV, 2 on compact) — zero 4th card peeking or offscreen composition
        for (slot in 0 until visibleCount) {
          val itemIndex = windowStart + slot
          val item = previews.getOrNull(itemIndex)
          if (item != null) {
            val isExcludedAutoplay =
              remember(item.id) {
                item.appId.contains("smarttube", true) ||
                  item.appId.contains("lazymedia", true) ||
                  item.targetPackage?.contains("smarttube", true) == true ||
                  item.targetPackage?.contains("liskovsoft", true) == true ||
                  item.targetPackage?.contains("lazymedia", true) == true ||
                  item.targetPackage?.contains(".lmd", true) == true
              }
            val canAutoplay = !isExcludedAutoplay && !item.videoUrl.isNullOrBlank()
            val isCardVideoActive = (item.id == activeVideoPreviewId) && canAutoplay
            val cardOnFocused =
              remember(item.id, itemIndex) {
                {
                  localFocusedIndex = itemIndex
                  lastActivePreviewId = item.id
                }
              }
            val cardOnHoverChanged =
              remember(item.id, itemIndex) {
                { hovered: Boolean ->
                  if (hovered) {
                    hoveredPreviewId = item.id
                    localFocusedIndex = itemIndex
                    lastActivePreviewId = item.id
                  } else if (hoveredPreviewId == item.id) {
                    hoveredPreviewId = null
                  }
                }
              }
            val cardOnClick = remember(item) { { onPreviewActivated(item) } }

            PreviewVideoCard(
              item = item,
              slotIndex = slot,
              mediaHeight = mediaHeight,
              isVideoActive = isCardVideoActive,
              canAutoplay = canAutoplay,
              deferNetworkLoad = isFastScrolling,
              instantFocus = isFastScrolling || isBlockRedraw,
              focusRequester = slotFocusRequesters[slot],
              onFocused = cardOnFocused,
              onHoverChanged = cardOnHoverChanged,
              onClick = cardOnClick,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
          } else {
            Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
          }
        }
      }

      if (previews.size > visibleCount) {
        CarouselCounterBadge(
          indexProvider = { localFocusedIndex },
          total = previews.size,
          modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp),
        )
      }
    }
  }
}

@Composable
private fun CarouselCounterBadge(
  indexProvider: () -> Int,
  total: Int,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val safeIdx = indexProvider().coerceIn(0, (total - 1).coerceAtLeast(0))
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = colors.surfaceElevated.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = modifier,
  ) {
    Text(
      text = "${safeIdx + 1} / $total",
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PreviewVideoCard(
  item: PreviewItem,
  slotIndex: Int,
  mediaHeight: androidx.compose.ui.unit.Dp,
  isVideoActive: Boolean,
  canAutoplay: Boolean,
  deferNetworkLoad: Boolean,
  instantFocus: Boolean,
  focusRequester: FocusRequester,
  onFocused: () -> Unit,
  onHoverChanged: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  var videoReady by remember(item.id, isVideoActive, item.videoUrl) { mutableStateOf(false) }
  var videoFailed by remember(item.id, isVideoActive, item.videoUrl) { mutableStateOf(false) }
  val latestOnFocused by rememberUpdatedState(onFocused)
  val latestOnHoverChanged by rememberUpdatedState(onHoverChanged)
  val latestOnClick by rememberUpdatedState(onClick)
  val active = isFocused || isHovered

  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec =
        if (instantFocus) snap() else tween(durationMillis = 55, easing = FastOutSlowInEasing),
      label = "preview_card_focus",
    )
  val subtleBorder = colors.borderSubtle
  val focusBorder = colors.borderFocus
  val glowAccent = colors.glowAccent

  val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val cardShape = layoutTheme.previewShape
  val cardCorner = layoutTheme.previewCornerRadius
  val cardSmallCorner = if (layoutTheme.asymmetricShapes) 8.dp else cardCorner
  val showVideo = isVideoActive && canAutoplay && !item.videoUrl.isNullOrBlank() && !videoFailed

  Column(modifier = modifier.zIndex(if (active) 1f else 0f)) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(mediaHeight)
          .graphicsLayer {
            val p = focusProgressState.value
            val s = 1f + 0.026f * p
            scaleX = s
            scaleY = s
            translationY = -1.5.dp.toPx() * p
          }
          .border(width = 1.dp, color = subtleBorder, shape = cardShape)
          .focusRequester(focusRequester)
          .focusProperties {
            left = FocusRequester.Cancel
            right = FocusRequester.Cancel
            up = FocusRequester.Cancel
            down = FocusRequester.Cancel
          }
          .onFocusChanged {
            isFocused = it.isFocused
            if (it.isFocused) latestOnFocused()
          }
          .onPreviewKeyEvent { keyEvent ->
            val key = keyEvent.key
            val isSelect =
              key == Key.DirectionCenter ||
                key == Key.Enter ||
                key == Key.NumPadEnter ||
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            if (isSelect && keyEvent.type == KeyEventType.KeyUp) {
              latestOnClick()
              true
            } else {
              false
            }
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { latestOnClick() },
          )
          .testTag("preview_card_${item.id}")
    ) {
      Box(modifier = Modifier.fillMaxSize().clip(cardShape)) {
        if (showVideo) {
          Media3VideoBox(
            videoUrl = item.videoUrl!!,
            forceHlsMimeType = item.videoUrl.contains(".m3u8", ignoreCase = true),
            muted = true,
            autoPlay = true,
            loop = true,
            useTextureView = true,
            modifier = Modifier.fillMaxSize(),
            onPlaybackReady = { videoReady = true },
            onPlaybackError = {
              videoFailed = true
              videoReady = false
            },
          )
        }

        if (!showVideo || !videoReady) {
          PreviewCardBackdrop(
            preview = item,
            deferNetworkLoad = deferNetworkLoad,
            forcePlaceholder = deferNetworkLoad,
            modifier = Modifier.fillMaxSize(),
          )
        }

        if (!deferNetworkLoad) {
          NewYearSnowCap(
            cornerRadius = cardCorner,
            modifier = Modifier.fillMaxWidth().height(13.dp).align(Alignment.TopCenter),
          )
        }

        if (!item.badge.isNullOrBlank()) {
          val isLive = item.badge.contains("LIVE", ignoreCase = true)
          Box(
            modifier =
              Modifier.align(Alignment.TopEnd)
                .padding(8.dp)
                .background(
                  color = if (isLive) colors.liveRed else colors.surfaceElevated.copy(alpha = 0.86f),
                  shape = RoundedCornerShape(6.dp),
                )
                .padding(horizontal = 7.dp, vertical = 2.dp)
          ) {
            Text(
              text = item.badge,
              color = Color.White,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        val hasPlayablePreview = canAutoplay && !item.videoUrl.isNullOrBlank()
        if (!videoReady && hasPlayablePreview) {
          Box(
            modifier =
              Modifier.align(Alignment.BottomStart)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.58f), CircleShape)
                .padding(5.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = item.title,
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = cardCorner,
        smallCornerRadius = cardSmallCorner,
        accentColor = if (layoutTheme.isPlayStationStyle) Color(0xFFDBEAFE) else glowAccent,
        borderColor = if (layoutTheme.isPlayStationStyle) Color.White else focusBorder,
        borderWidth = layoutTheme.focusBorderWidth.coerceAtLeast(2.5.dp),
        outerHaloColor = if (layoutTheme.isPlayStationStyle) Color(0x6693C5FD) else null,
      )
    }

    Spacer(modifier = Modifier.height(5.dp))

    Text(
      text = if (deferNetworkLoad) "Загрузка описания" else item.title,
      color = colors.textPrimary,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = if (deferNetworkLoad) "" else item.subtitle,
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun CameraPreviewHero(
  cameraResolution: StreamResolution,
  activeCameraTitle: String = "",
  activeCameraIndex: Int = 0,
  selectedCameraCount: Int = 0,
  hasCustomCameraSelection: Boolean = false,
  suppressStream: Boolean = false,
  enterCarouselTick: Int,
  restoreCarouselTick: Int,
  onOpenFullscreen: () -> Unit,
  onRetry: () -> Unit,
  onPrevCamera: () -> Unit = {},
  onNextCamera: () -> Unit = {},
  onNavigateUpToTopBar: () -> Unit,
  onReturnToDock: () -> Unit,
  onHomeBack: () -> Unit = onReturnToDock,
  onCarouselFocusChanged: (Boolean) -> Unit = {},
  isCompact: Boolean,
  isSplitCompact: Boolean = false,
  onNavigateRight: (() -> Unit)? = null,
  isCameraFocused: Boolean = false,
  isInnerControlActive: Boolean = false,
  onEnterInnerControl: () -> Unit = {},
  onExitInnerControl: () -> Unit = {},
  onExitCameraFocus: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  var heroHasFocus by remember { mutableStateOf(false) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterCarouselTick) }
  var lastHandledRestoreTick by remember { mutableIntStateOf(restoreCarouselTick) }
  var telemetry by remember(cameraResolution.url) { mutableStateOf(VideoStreamTelemetry()) }
  val cameraCardFocusRequester = remember { FocusRequester() }
  val prevFocusRequester = remember { FocusRequester() }
  val nextFocusRequester = remember { FocusRequester() }
  val fullscreenFocusRequester = remember { FocusRequester() }
  var isPrevFocused by remember { mutableStateOf(false) }
  var isNextFocused by remember { mutableStateOf(false) }
  var isFullscreenFocused by remember { mutableStateOf(false) }
  var cameraFocusGainedTimestamp by remember { mutableLongStateOf(0L) }
  val active = isCameraFocused || isFocused || isHovered
  val noCamerasSelected = hasCustomCameraSelection && selectedCameraCount == 0
  val displayCameraTitle = activeCameraTitle.ifBlank { "Камера наблюдения" }
  val canSwitchCameras = selectedCameraCount > 1

  BackHandler(enabled = heroHasFocus || isInnerControlActive || isCameraFocused, onBack = {
    if (isInnerControlActive) {
      onExitInnerControl()
    } else if (isCameraFocused) {
      onExitCameraFocus()
    } else {
      onHomeBack()
    }
  })

  LaunchedEffect(isCameraFocused) {
    if (isCameraFocused) {
      cameraFocusGainedTimestamp = SystemClock.uptimeMillis()
    }
  }

  LaunchedEffect(enterCarouselTick, isCameraFocused, isInnerControlActive) {
    if (!isInnerControlActive && (enterCarouselTick > lastHandledEnterTick || isCameraFocused)) {
      if (enterCarouselTick > lastHandledEnterTick) lastHandledEnterTick = enterCarouselTick
      repeat(5) { attempt ->
        withFrameNanos {}
        if (attempt == 0) withFrameNanos {}
        val ok = runCatching { cameraCardFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(40L)
      }
    }
  }

  LaunchedEffect(restoreCarouselTick, isInnerControlActive) {
    if (!isInnerControlActive && restoreCarouselTick > lastHandledRestoreTick) {
      lastHandledRestoreTick = restoreCarouselTick
      repeat(5) { attempt ->
        withFrameNanos {}
        val ok = runCatching { cameraCardFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(50L)
      }
    }
  }

  LaunchedEffect(isInnerControlActive) {
    if (isInnerControlActive) {
      repeat(5) { attempt ->
        withFrameNanos {}
        if (attempt == 0) withFrameNanos {}
        val ok = runCatching { fullscreenFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(40L)
      }
    }
  }

  val scaleState =
    animateFloatAsState(
      targetValue = if (active) 1.016f else 1f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "camera_preview_scale",
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .focusGroup()
        .onFocusChanged {
          heroHasFocus = it.hasFocus
          onCarouselFocusChanged(it.hasFocus)
        }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val nativeCode = keyEvent.nativeKeyEvent.keyCode
          val isBackKey =
            k == Key.Back ||
              k == Key.Escape ||
              nativeCode == AndroidKeyEvent.KEYCODE_BACK
          if (isBackKey) {
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              if (isInnerControlActive) {
                onExitInnerControl()
              } else if (isCameraFocused) {
                onExitCameraFocus()
              } else {
                onHomeBack()
              }
            }
            true
          } else {
            false
          }
        },
  ) {
    // 2. Full-height stretched camera video surface
    Box(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
          }
          .clip(RoundedCornerShape(16.dp))
          .border(
            width = if (isCameraFocused || active) 3.dp else 1.5.dp,
            color = if (isCameraFocused || active) colors.borderFocus else colors.cameraAccent.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
          )
          .focusRequester(cameraCardFocusRequester)
          .focusProperties {
            canFocus = !isInnerControlActive
          }
          .onFocusChanged { isFocused = it.isFocused }
          .onPreviewKeyEvent { keyEvent ->
            if (isInnerControlActive) return@onPreviewKeyEvent false
            val k = keyEvent.key
            val nativeCode = keyEvent.nativeKeyEvent.keyCode
            val isSelect =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            if (isSelect) {
              if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                val elapsed = SystemClock.uptimeMillis() - cameraFocusGainedTimestamp
                if (elapsed >= 350L && isCameraFocused) {
                  onEnterInnerControl()
                }
              }
              return@onPreviewKeyEvent true
            }
            if (keyEvent.type == KeyEventType.KeyDown) {
              when {
                k == Key.DirectionUp -> {
                  onNavigateUpToTopBar()
                  true
                }
                k == Key.DirectionDown -> {
                  onReturnToDock()
                  true
                }
                k == Key.DirectionLeft -> {
                  false
                }
                k == Key.DirectionRight -> {
                  if (onNavigateRight != null) {
                    onNavigateRight()
                    true
                  } else {
                    false
                  }
                }
                else -> false
              }
            } else {
              false
            }
          }
          .pointerInput(isInnerControlActive, isCameraFocused) {
            detectTapGestures(
              onTap = {
                if (!isInnerControlActive && isCameraFocused) {
                  onEnterInnerControl()
                }
              }
            )
          }
          .testTag("camera_preview_card"),
    ) {
      if (noCamerasSelected) {
        Box(
          modifier = Modifier.fillMaxSize().background(colors.backgroundDeep.copy(alpha = 0.92f)),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(20.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = null,
              tint = colors.cameraAccent,
              modifier = Modifier.size(38.dp),
            )
            Text(
              text = "Камеры не выбраны",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Выберите камеры в меню Настройки → Камера → Выбор камер",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      } else if (suppressStream) {
        Box(
          modifier = Modifier.fillMaxSize().background(colors.backgroundDeep.copy(alpha = 0.92f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = null,
            tint = colors.cameraAccent.copy(alpha = 0.5f),
            modifier = Modifier.size(40.dp),
          )
        }
      } else {
        CameraStreamSurface(
          resolution = cameraResolution,
          isMuted = true,
          reloadNonce = 0,
          useTextureView = true,
          onTokenRefreshNeeded = onRetry,
          onTelemetryUpdated = { telemetry = it },
          modifier = Modifier.fillMaxSize(),
        )
      }

      NewYearSnowCap(
        cornerRadius = 16.dp,
        seed = 701,
        modifier = Modifier.fillMaxWidth().height(14.dp).align(Alignment.TopCenter),
      )

      // Live title badge top-left
      Row(
        modifier =
          Modifier.align(Alignment.TopStart)
            .padding(10.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.backgroundDeep.copy(alpha = 0.80f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.RadioButtonChecked,
          contentDescription = null,
          tint = colors.liveRed,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        val countSuffix = if (selectedCameraCount > 1) " (${activeCameraIndex + 1}/$selectedCameraCount)" else ""
        Text(
          text = "LIVE • $displayCameraTitle$countSuffix",
          color = colors.textPrimary,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Center-edge arrows and center fullscreen square when inner controls active
      if (!noCamerasSelected && isInnerControlActive) {
        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

        // Left arrow at center-left edge
        Box(
          modifier =
            Modifier.align(Alignment.CenterStart)
              .padding(start = 20.dp)
              .zIndex(3f)
              .size(48.dp)
              .focusRequester(prevFocusRequester)
              .onFocusChanged { isPrevFocused = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                val k = keyEvent.key
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                val isSelect =
                  k == Key.DirectionCenter ||
                    k == Key.Enter ||
                    k == Key.NumPadEnter ||
                    nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
                if (isSelect) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onPrevCamera()
                  }
                  return@onPreviewKeyEvent true
                }
                val isBackKey =
                  k == Key.Back ||
                    k == Key.Escape ||
                    nativeCode == AndroidKeyEvent.KEYCODE_BACK
                if (isBackKey) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onExitInnerControl()
                  }
                  return@onPreviewKeyEvent true
                }
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (k) {
                    Key.DirectionRight -> {
                      fullscreenFocusRequester.requestFocus()
                      true
                    }
                    Key.DirectionLeft -> {
                      onPrevCamera()
                      true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                      onExitInnerControl()
                      true
                    }
                    else -> false
                  }
                } else {
                  false
                }
              }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPrevCamera,
              )
              .focusable()
              .graphicsLayer {
                val scale = if (isPrevFocused) 1.15f else 1.0f
                scaleX = scale
                scaleY = scale
              }
              .border(
                width = if (isPrevFocused) 2.5.dp else 1.dp,
                color = if (isPrevFocused) colors.borderFocus else Color.White.copy(alpha = 0.35f),
                shape = CircleShape,
              )
              .testTag("camera_prev_arrow"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.ChevronLeft,
            contentDescription = "Предыдущая камера",
            tint = if (isPrevFocused) Color.White else Color.White.copy(alpha = 0.75f),
            modifier = Modifier.size(30.dp),
          )
        }

        // Center minimalist dashed square fullscreen button (no text, transparent background)
        Box(
          modifier =
            Modifier.align(Alignment.Center)
              .zIndex(3f)
              .size(48.dp)
              .focusRequester(fullscreenFocusRequester)
              .onFocusChanged { isFullscreenFocused = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                val k = keyEvent.key
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                val isSelect =
                  k == Key.DirectionCenter ||
                    k == Key.Enter ||
                    k == Key.NumPadEnter ||
                    nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
                if (isSelect) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onOpenFullscreen()
                  }
                  return@onPreviewKeyEvent true
                }
                val isBackKey =
                  k == Key.Back ||
                    k == Key.Escape ||
                    nativeCode == AndroidKeyEvent.KEYCODE_BACK
                if (isBackKey) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onExitInnerControl()
                  }
                  return@onPreviewKeyEvent true
                }
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (k) {
                    Key.DirectionLeft -> {
                      prevFocusRequester.requestFocus()
                      true
                    }
                    Key.DirectionRight -> {
                      nextFocusRequester.requestFocus()
                      true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                      onExitInnerControl()
                      true
                    }
                    else -> false
                  }
                } else {
                  false
                }
              }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenFullscreen,
              )
              .focusable()
              .graphicsLayer {
                val scale = if (isFullscreenFocused) 1.15f else 1.0f
                scaleX = scale
                scaleY = scale
              }
              .drawBehind {
                drawRoundRect(
                  color = if (isFullscreenFocused) colors.borderFocus else Color.White.copy(alpha = 0.50f),
                  style = Stroke(
                    width = if (isFullscreenFocused) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    pathEffect = dashEffect,
                  ),
                  cornerRadius = CornerRadius(10.dp.toPx()),
                )
              }
              .testTag("camera_fullscreen_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Fullscreen,
            contentDescription = "Во весь экран",
            tint = if (isFullscreenFocused) Color.White else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(26.dp),
          )
        }

        // Right arrow at center-right edge
        Box(
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .padding(end = 20.dp)
              .zIndex(3f)
              .size(48.dp)
              .focusRequester(nextFocusRequester)
              .onFocusChanged { isNextFocused = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                val k = keyEvent.key
                val nativeCode = keyEvent.nativeKeyEvent.keyCode
                val isSelect =
                  k == Key.DirectionCenter ||
                    k == Key.Enter ||
                    k == Key.NumPadEnter ||
                    nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
                if (isSelect) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onNextCamera()
                  }
                  return@onPreviewKeyEvent true
                }
                val isBackKey =
                  k == Key.Back ||
                    k == Key.Escape ||
                    nativeCode == AndroidKeyEvent.KEYCODE_BACK
                if (isBackKey) {
                  if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                    onExitInnerControl()
                  }
                  return@onPreviewKeyEvent true
                }
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (k) {
                    Key.DirectionLeft -> {
                      fullscreenFocusRequester.requestFocus()
                      true
                    }
                    Key.DirectionRight -> {
                      onNextCamera()
                      true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                      onExitInnerControl()
                      true
                    }
                    else -> false
                  }
                } else {
                  false
                }
              }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onNextCamera,
              )
              .focusable()
              .graphicsLayer {
                val scale = if (isNextFocused) 1.15f else 1.0f
                scaleX = scale
                scaleY = scale
              }
              .border(
                width = if (isNextFocused) 2.5.dp else 1.dp,
                color = if (isNextFocused) colors.borderFocus else Color.White.copy(alpha = 0.35f),
                shape = CircleShape,
              )
              .testTag("camera_next_arrow"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Следующая камера",
            tint = if (isNextFocused) Color.White else Color.White.copy(alpha = 0.75f),
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun CameraStatChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = colors.surfaceElevated.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, colors.borderSubtle),
  ) {
    Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.cameraAccent,
          modifier = Modifier.size(12.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = label,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        color = colors.textPrimary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CameraActionPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  highlighted: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = enabled && isFocused
  val scaleState =
    animateFloatAsState(
      targetValue = if (active) 1.03f else 1f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "camera_btn_scale",
    )
  Surface(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
          alpha = if (enabled) 1f else 0.45f
        }
        .focusProperties { canFocus = enabled }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(10.dp),
    color = if (highlighted) colors.activePill else colors.surfaceGlassStrong,
    border =
      BorderStroke(
        width = if (active) 2.5.dp else 1.dp,
        color = if (active) colors.borderFocus else colors.borderSubtle,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        color = colors.textPrimary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun SplitCameraMicroPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  iconAfterText: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  contentAlignment: Alignment = Alignment.BottomCenter,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val latestOnClick by rememberUpdatedState(onClick)
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.06f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "split_cam_micro_scale",
    )

  // Keep a full 48.dp touch target while displaying a slim 22.dp pill flush at the bottom edge.
  Box(
    modifier =
      modifier
        .height(48.dp)
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          if (isSelect) {
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              latestOnClick()
            }
            true
          } else {
            false
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { latestOnClick() },
        ),
    contentAlignment = contentAlignment,
  ) {
    Surface(
      shape = RoundedCornerShape(999.dp),
      color =
        if (isFocused) colors.activePill.copy(alpha = 0.96f)
        else colors.surfaceGlassStrong.copy(alpha = 0.88f),
      border =
        BorderStroke(
          width = if (isFocused) 1.8.dp else 1.dp,
          color = if (isFocused) colors.borderFocus else Color.White.copy(alpha = 0.22f),
        ),
      modifier =
        Modifier.height(22.dp).graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        },
    ) {
      Row(
        modifier = Modifier.fillMaxHeight().padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
      ) {
        if (!iconAfterText) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.White else colors.textPrimary,
            modifier = Modifier.size(13.dp),
          )
        }
        Text(
          text = label,
          color = if (isFocused) Color.White else colors.textPrimary,
          style =
            MaterialTheme.typography.labelSmall.copy(
              lineHeight = 13.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
        if (iconAfterText) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.White else colors.textPrimary,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}

