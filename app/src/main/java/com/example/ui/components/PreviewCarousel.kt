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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.Brush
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
import com.example.model.AppItem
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
internal const val CAROUSEL_REPEAT_STEP_MIN_INTERVAL_MS = 95L
internal const val CAROUSEL_FAST_SCROLL_IDLE_MS = 240L

@Composable
fun PreviewSkeletonRow(
  isCompact: Boolean,
  alignBottom: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors

  BoxWithConstraints(modifier = modifier.fillMaxSize().testTag("preview_skeleton_row")) {
    val horizontalPad = if (isCompact) 8.dp else 12.dp
    val verticalPad = if (alignBottom) 2.dp else 8.dp
    val spacing = if (isCompact) 12.dp else 16.dp
    val visibleCount = if (isCompact) 2 else 3
    val cardWidth =
      ((maxWidth - horizontalPad * 2f - spacing * (visibleCount - 1f)) / visibleCount.toFloat())
        .coerceAtLeast(180.dp)
    val textBlockHeight = 46.dp
    val availableMediaHeight =
      (maxHeight - textBlockHeight - verticalPad * 2f).coerceAtLeast(96.dp)
    val mediaHeight = minOf(availableMediaHeight, cardWidth * 9f / 16f)
    val rowHeight = minOf(maxHeight, mediaHeight + textBlockHeight + verticalPad * 2f)

    val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
    val skeletonShape = layoutTheme.previewShape
    Box(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(rowHeight)
            .align(if (alignBottom) Alignment.BottomCenter else Alignment.TopCenter)
            .padding(horizontal = horizontalPad, vertical = verticalPad),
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
}

internal fun shouldShowDockBrowsingPlaceholder(
  showSpecialHeroNow: Boolean,
  isDockZoneActive: Boolean,
  browsingApp: AppItem?,
  settledApp: AppItem?,
  isCarouselLoading: Boolean,
  forceCameraHero: Boolean,
  forceYandexHero: Boolean,
  activePreviews: List<PreviewItem>,
): Boolean =
  !showSpecialHeroNow &&
    isDockZoneActive &&
    browsingApp != null &&
    (browsingApp.id != settledApp?.id ||
      isCarouselLoading ||
      (!browsingApp.isCamera &&
        !forceCameraHero &&
        !forceYandexHero &&
        activePreviews.isNotEmpty() &&
        activePreviews.firstOrNull()?.appId != browsingApp.id))

@Composable
internal fun DockBrowsingCompactPlaceholder(
  app: AppItem,
  isCompact: Boolean,
  alignBottom: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val cardShape = layoutTheme.previewShape
  val cardBg =
    when {
      layoutTheme.isMacOsStyle -> Color(0xCC131722)
      layoutTheme.isPlayStationStyle -> Color(0xCC0D1730)
      else -> colors.surfaceGlassStrong.copy(alpha = 0.88f)
    }
  val borderColor =
    if (layoutTheme.isMacOsStyle || layoutTheme.isPlayStationStyle) Color.White.copy(alpha = 0.16f)
    else colors.borderSubtle
  val icon =
    when {
      app.isCamera -> Icons.Rounded.Videocam
      app.presetKey == "tv_bro" -> Icons.Rounded.Public
      app.presetKey == "live_tv" -> Icons.Rounded.Tv
      else -> Icons.Rounded.Movie
    }
  val statusText =
    when {
      app.isCamera -> "Камера  •  Подготовка трансляции..."
      app.categoryLabel.isNotBlank() -> "${app.categoryLabel}  •  Подготовка превью..."
      else -> "Подготовка превью..."
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = if (alignBottom) 6.dp else 4.dp)
        .testTag("dock_browsing_placeholder"),
    contentAlignment = if (alignBottom) Alignment.BottomStart else Alignment.CenterStart,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth(if (isCompact) 1f else 0.62f)
          .widthIn(min = 260.dp, max = 560.dp)
          .background(cardBg, cardShape)
          .border(1.dp, borderColor, cardShape)
          .padding(horizontal = if (isCompact) 14.dp else 18.dp, vertical = if (isCompact) 10.dp else 13.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(if (isCompact) 34.dp else 40.dp)
            .background(colors.glowAccent.copy(alpha = 0.16f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = app.title,
          tint = colors.glowAccent,
          modifier = Modifier.size(if (isCompact) 18.dp else 22.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = app.title,
          color = Color.White,
          style = if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = statusText,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Rounded.HourglassEmpty,
        contentDescription = null,
        tint = colors.glowAccent.copy(alpha = 0.82f),
        modifier = Modifier.size(if (isCompact) 16.dp else 18.dp),
      )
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
  canOpenSourceMenu: Boolean = false,
  onOpenSourceMenu: () -> Unit = {},
  alignBottom: Boolean = false,
  deferInitialNetworkLoad: Boolean = false,
  isLoading: Boolean = false,
  isCompact: Boolean,
) {
  if (previews.isEmpty()) return

  val singleFallbackItem =
    if (previews.size == 1 && previews[0].isEmptyFallback) previews[0] else null
  if (singleFallbackItem != null) {
    SingleAppFallbackHeroCard(
      item = singleFallbackItem,
      enterCarouselTick = enterCarouselTick,
      restoreCarouselTick = restoreCarouselTick,
      onActivated = { onPreviewActivated(singleFallbackItem) },
      onNavigateUp = onNavigateUpToTopBar,
      onNavigateDown = onReturnToDock,
      onHomeBack = onHomeBack,
      onFocusChanged = onCarouselFocusChanged,
      canOpenSourceMenu = canOpenSourceMenu,
      onOpenSourceMenu = onOpenSourceMenu,
      isLoading = isLoading,
      alignBottom = alignBottom,
      isCompact = isCompact,
    )
    return
  }

  val context = LocalContext.current
  val visibleCount = if (isCompact) 2 else 3
  var isFastScrolling by remember { mutableStateOf(false) }
  val lastStepTimeMsRef = remember { longArrayOf(0L) }

  LaunchedEffect(isFastScrolling) {
    if (!isFastScrolling) return@LaunchedEffect
    while (true) {
      delay(70L)
      if (SystemClock.uptimeMillis() - lastStepTimeMsRef[0] >= CAROUSEL_FAST_SCROLL_IDLE_MS) {
        isFastScrolling = false
        break
      }
    }
  }
  var carouselHasFocus by remember { mutableStateOf(false) }
  var hoveredPreviewId by remember { mutableStateOf<String?>(null) }
  var lastActivePreviewId by remember { mutableStateOf<String?>(null) }
  var windowStart by remember { mutableIntStateOf(0) }
  var localFocusedIndex by remember { mutableIntStateOf(0) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterCarouselTick) }
  var lastHandledRestoreTick by remember { mutableIntStateOf(restoreCarouselTick) }
  var lastHandledResetTick by remember { mutableIntStateOf(homeResetTick) }

  // Fixed 3-slot (or 2 on compact) FocusRequesters never unmount during sliding window or app switches
  val slotFocusRequesters = remember(visibleCount) { List(visibleCount) { FocusRequester() } }

  val maxWindowStart = (previews.size - visibleCount).coerceAtLeast(0)
  if (windowStart > maxWindowStart) {
    windowStart = maxWindowStart
  }
  if (localFocusedIndex > previews.lastIndex) {
    localFocusedIndex = previews.lastIndex.coerceAtLeast(0)
  }

  val latestPreviews by rememberUpdatedState(previews)
  val latestCanOpenSourceMenu by rememberUpdatedState(canOpenSourceMenu)
  val latestOnOpenSourceMenu by rememberUpdatedState(onOpenSourceMenu)

  BackHandler(enabled = carouselHasFocus) {
    onHomeBack()
  }

  LaunchedEffect(homeResetTick) {
    if (homeResetTick > lastHandledResetTick) {
      lastHandledResetTick = homeResetTick
      isFastScrolling = false
      windowStart = 0
      localFocusedIndex = 0
      lastActivePreviewId = null
      onPreviewFocused(null)
    }
  }

  // Focus the leftmost currently visible slot whenever user presses UP from the dock or reloads source
  LaunchedEffect(enterCarouselTick) {
    if (enterCarouselTick > lastHandledEnterTick && previews.isNotEmpty()) {
      lastHandledEnterTick = enterCarouselTick
      val targetIndex = windowStart.coerceIn(0, previews.lastIndex)
      localFocusedIndex = targetIndex
      lastActivePreviewId = previews[targetIndex].id
      repeat(3) { attempt ->
        withFrameNanos {}
        val ok = runCatching { slotFocusRequesters[0].requestFocus() }.isSuccess
        if (ok && carouselHasFocus) return@LaunchedEffect
        if (attempt < 2) delay(35L)
      }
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

  // Keep slot rectangles mounted when swapping apps or sources; gate uncached loads synchronously on Frame 0
  val currentAppKey = previews.firstOrNull()?.appId
  val currentFirstId = previews.firstOrNull()?.id
  var prevAppKey by remember { mutableStateOf(currentAppKey) }
  var prevFirstId by remember { mutableStateOf(currentFirstId) }
  var settledAppKey by remember { mutableStateOf<String?>(null) }
  val isAppSwitchSettling = settledAppKey != currentAppKey

  LaunchedEffect(currentAppKey) {
    if (settledAppKey != currentAppKey) {
      delay(160L)
      settledAppKey = currentAppKey
    }
  }

  LaunchedEffect(currentAppKey, currentFirstId, previews.size) {
    val contentReset =
      (prevAppKey != null && currentAppKey != prevAppKey) ||
        (prevFirstId != null && currentFirstId != prevFirstId)
    prevAppKey = currentAppKey
    prevFirstId = currentFirstId
    if (contentReset) {
      hoveredPreviewId = null
      windowStart = 0
      localFocusedIndex = 0
      lastActivePreviewId = previews.firstOrNull()?.id
      if (carouselHasFocus && previews.isNotEmpty()) {
        withFrameNanos {}
        runCatching { slotFocusRequesters[0].requestFocus() }
      }
    } else if (carouselHasFocus && previews.isNotEmpty()) {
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

  // Gently warm immediate off-screen neighbors on IO after settle completes,
  // avoiding competition with visible slots 0..2 while keeping scroll transitions 100% RAM-cached.
  LaunchedEffect(windowStart, previews, isFastScrolling, isAppSwitchSettling) {
    if (isFastScrolling || isAppSwitchSettling || previews.size <= visibleCount) return@LaunchedEffect
    delay(450L)
    val orderedCandidates =
      buildList {
        previews.getOrNull(windowStart + visibleCount)?.let { add(it) }
        previews.getOrNull(windowStart - 1)?.let { add(it) }
        previews.getOrNull(windowStart + visibleCount + 1)?.let { add(it) }
        previews.drop(visibleCount).forEach { add(it) }
      }.distinctBy { it.id }
    for (candidate in orderedCandidates) {
      if (isFastScrolling || isAppSwitchSettling) break
      val rawUrl = candidate.imageUrl?.takeIf { it.isNotBlank() }
        ?: candidate.fallbackImageUrl?.takeIf { it.isNotBlank() }
        ?: continue
      val url = normalizePreviewImageUrl(rawUrl) ?: continue
      if (ViturImageLoader.getCachedPreviewImageBitmap(context, url) != null) continue
      ViturImageLoader.loadPreviewImageBitmap(context, url)
      delay(120L)
    }
  }

  // Autoplay video preview only after sitting still on a card (never during navigation)
  var activeVideoPreviewId by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(autoplayEnabled) {
    activeVideoPreviewId = null
    if (!autoplayEnabled) return@LaunchedEffect
    snapshotFlow {
      Triple(carouselHasFocus, localFocusedIndex, hoveredPreviewId) to Pair(isFastScrolling, latestPreviews)
    }.collectLatest { (focusState, scrollAndList) ->
      val (hasFocus, idx, hoveredId) = focusState
      val (fastScrolling, list) = scrollAndList
      activeVideoPreviewId = null
      if (list.isEmpty()) return@collectLatest
      val targetId =
        when {
          hasFocus -> list.getOrNull(idx.coerceIn(0, list.lastIndex))?.id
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

    val nowMs = SystemClock.uptimeMillis()
    if (isRepeat && (nowMs - lastStepTimeMsRef[0]) in 0L until CAROUSEL_REPEAT_STEP_MIN_INTERVAL_MS) {
      if (!isFastScrolling) isFastScrolling = true
      return
    }

    val next =
      stepCarouselWindow(
        currentWindowStart = windowStart,
        currentFocusedIndex = localFocusedIndex,
        delta = delta,
        totalCount = list.size,
        visibleCount = visibleCount,
      )
    if (next.focusedIndex == localFocusedIndex && next.windowStart == windowStart) return

    val isRapidTap = (nowMs - lastStepTimeMsRef[0]) in 1L..230L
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
    val verticalPad = if (alignBottom) 2.dp else 4.dp
    val spacing = if (isCompact) 12.dp else 16.dp
    val cardWidth =
      ((maxWidth - horizontalPad * 2f - spacing * (visibleCount - 1f)) / visibleCount.toFloat())
        .coerceAtLeast(180.dp)
    val textBlockHeight = 46.dp
    val availableMediaHeight =
      (maxHeight - textBlockHeight - verticalPad * 2f - if (alignBottom) 6.dp else 0.dp)
        .coerceAtLeast(96.dp)
    val mediaHeight = minOf(availableMediaHeight, cardWidth * 9f / 16f)
    val totalRowHeight = minOf(maxHeight, mediaHeight + textBlockHeight + verticalPad * 2f)

    Box(modifier = Modifier.fillMaxSize()) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(totalRowHeight)
            .align(if (alignBottom) Alignment.BottomCenter else Alignment.TopCenter),
      ) {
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
                  val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
                  if (key == Key.DirectionLeft && !isRepeat && localFocusedIndex == 0 && latestCanOpenSourceMenu) {
                    if (isFastScrolling) isFastScrolling = false
                    latestOnOpenSourceMenu()
                    return@onPreviewKeyEvent true
                  }
                  val delta = if (key == Key.DirectionLeft) -1 else 1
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
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                      if (isFastScrolling) isFastScrolling = false
                      onNavigateUpToTopBar()
                    }
                    true
                  }
                  Key.DirectionDown -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                      if (isFastScrolling) isFastScrolling = false
                      onPreviewFocused(null)
                      onReturnToDock()
                    }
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
        // Strictly render ONLY visibleCount fixed keyed slots (3 on TV, 2 on compact) so rectangles stay anchored
        for (slot in 0 until visibleCount) {
          key(slot) {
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
              val canAutoplay = !isExcludedAutoplay && !item.videoUrl.isNullOrBlank() && !isLoading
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
                loadDelayMs = if (windowStart == 0) slot * 90L else 0L,
                mediaHeight = mediaHeight,
                isVideoActive = isCardVideoActive,
                canAutoplay = canAutoplay,
                deferNetworkLoad = isFastScrolling || deferInitialNetworkLoad || isAppSwitchSettling || isLoading,
                forcePlaceholder = isFastScrolling,
                instantFocus = isFastScrolling || isLoading,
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
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun SingleAppFallbackHeroCard(
  item: PreviewItem,
  enterCarouselTick: Int,
  restoreCarouselTick: Int,
  onActivated: () -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  onHomeBack: () -> Unit,
  onFocusChanged: (Boolean) -> Unit,
  canOpenSourceMenu: Boolean,
  onOpenSourceMenu: () -> Unit,
  isLoading: Boolean = false,
  alignBottom: Boolean = false,
  isCinemaStyle: Boolean = false,
  isCompact: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val focusRequester = remember { FocusRequester() }
  var isFocused by remember { mutableStateOf(false) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterCarouselTick) }
  var lastHandledRestoreTick by remember { mutableIntStateOf(restoreCarouselTick) }
  val latestOnActivated by rememberUpdatedState(onActivated)
  val latestOnUp by rememberUpdatedState(onNavigateUp)
  val latestOnDown by rememberUpdatedState(onNavigateDown)
  val latestOnHomeBack by rememberUpdatedState(onHomeBack)
  val latestCanOpenSourceMenu by rememberUpdatedState(canOpenSourceMenu)
  val latestOnOpenSourceMenu by rememberUpdatedState(onOpenSourceMenu)

  val focusProgress =
    animateFloatAsState(
      targetValue = if (isFocused) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "single_fallback_focus",
    )

  BackHandler(enabled = isFocused) { latestOnHomeBack() }

  LaunchedEffect(enterCarouselTick) {
    if (enterCarouselTick > lastHandledEnterTick) {
      lastHandledEnterTick = enterCarouselTick
      repeat(3) { attempt ->
        withFrameNanos {}
        val ok = runCatching { focusRequester.requestFocus() }.isSuccess
        if (ok && isFocused) return@LaunchedEffect
        if (attempt < 2) delay(35L)
      }
    }
  }

  LaunchedEffect(restoreCarouselTick) {
    if (restoreCarouselTick > lastHandledRestoreTick) {
      lastHandledRestoreTick = restoreCarouselTick
      withFrameNanos {}
      runCatching { focusRequester.requestFocus() }
    }
  }

  val isAccessAction = item.intentUri == "vitur://request_tv_access"
  val ctaLabel = if (isAccessAction) "Разрешить доступ" else "Открыть"
  val cardShape = remember(isCinemaStyle) { RoundedCornerShape(if (isCinemaStyle) 20.dp else 18.dp) }
  val cardBrush =
    remember(item.accentStartHex, item.accentEndHex, isCinemaStyle) {
      Brush.linearGradient(
        listOf(
          Color(item.accentStartHex).copy(alpha = if (isCinemaStyle) 0.92f else 0.88f),
          Color(item.accentEndHex).copy(alpha = if (isCinemaStyle) 0.56f else 0.44f),
          Color(0xFF0E1524).copy(alpha = 0.95f),
        )
      )
    }

  BoxWithConstraints(
    modifier = modifier.fillMaxWidth().let { if (alignBottom || !isCinemaStyle) it.fillMaxSize() else it },
  ) {
    val horizPad = if (isCompact) 8.dp else 12.dp
    val cardHeight =
      if (isCinemaStyle) {
        if (isCompact) 96.dp else 118.dp
      } else {
        (maxHeight - 8.dp).coerceIn(if (isCompact) 112.dp else 138.dp, 220.dp)
      }
    val cardWidth = if (isCompact) maxWidth else minOf(maxWidth, 1080.dp)

    Box(
      modifier =
        Modifier.width(cardWidth)
          .height(cardHeight)
          .align(if (alignBottom) Alignment.BottomStart else Alignment.CenterStart)
          .padding(horizontal = horizPad, vertical = 4.dp)
          .graphicsLayer {
            val p = focusProgress.value
            val s = 1f + 0.014f * p
            scaleX = s
            scaleY = s
          }
          .clip(cardShape)
          .background(cardBrush, cardShape)
          .border(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.16f),
            shape = cardShape,
          )
          .focusRequester(focusRequester)
          .focusProperties {
            left = FocusRequester.Cancel
            right = FocusRequester.Cancel
            up = FocusRequester.Cancel
            down = FocusRequester.Cancel
          }
          .onFocusChanged {
            isFocused = it.isFocused
            onFocusChanged(it.isFocused)
          }
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val isSelect =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            when {
              isSelect && keyEvent.type == KeyEventType.KeyDown -> true
              isSelect && keyEvent.type == KeyEventType.KeyUp -> {
                latestOnActivated()
                true
              }
              k == Key.DirectionLeft && keyEvent.type == KeyEventType.KeyDown -> {
                if (latestCanOpenSourceMenu && keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnOpenSourceMenu()
                }
                true
              }
              k == Key.DirectionRight && keyEvent.type == KeyEventType.KeyDown -> true
              k == Key.DirectionUp && keyEvent.type == KeyEventType.KeyDown -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnUp()
                }
                true
              }
              k == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown -> {
                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnDown()
                }
                true
              }
              (k == Key.Back || k == Key.Escape || keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BACK) -> {
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                  latestOnHomeBack()
                }
                true
              }
              else -> false
            }
          }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { latestOnActivated() },
          )
          .testTag("single_fallback_hero_card"),
    ) {
      Row(
        modifier =
          Modifier.fillMaxSize()
            .padding(horizontal = if (isCompact) 18.dp else 28.dp, vertical = if (isCompact) 12.dp else 18.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(if (isCompact) 48.dp else if (isCinemaStyle) 56.dp else 66.dp)
              .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
              .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isAccessAction) Icons.Rounded.Lock else Icons.Rounded.PlayArrow,
            contentDescription = item.title,
            tint = Color.White,
            modifier = Modifier.size(if (isCompact) 26.dp else 34.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp),
        ) {
          if (!item.badge.isNullOrBlank()) {
            Box(
              modifier =
                Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
              Text(
                text = item.badge,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Text(
            text = item.title,
            color = Color.White,
            style = if (isCompact || isCinemaStyle) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = item.subtitle,
            color = Color.White.copy(alpha = 0.82f),
            style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = if (isFocused) Color.White else Color.White.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.3f)),
          modifier = Modifier.height(48.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = if (isCompact) 16.dp else 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (isAccessAction) Icons.Rounded.Lock else Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = if (isFocused) Color(0xFF0F172A) else Color.White,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = ctaLabel,
              color = if (isFocused) Color(0xFF0F172A) else Color.White,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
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
  loadDelayMs: Long = slotIndex * 90L,
  mediaHeight: androidx.compose.ui.unit.Dp,
  isVideoActive: Boolean,
  canAutoplay: Boolean,
  deferNetworkLoad: Boolean,
  forcePlaceholder: Boolean = deferNetworkLoad,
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
        if (instantFocus || forcePlaceholder) snap()
        else tween(durationMillis = 55, easing = FastOutSlowInEasing),
      label = "preview_card_focus",
    )
  val subtleBorder = colors.borderSubtle
  val focusBorder = colors.borderFocus
  val glowAccent = colors.glowAccent

  val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val cardShape = layoutTheme.previewShape
  val cardCorner = layoutTheme.previewCornerRadius
  val cardSmallCorner = if (layoutTheme.asymmetricShapes) 8.dp else cardCorner
  val showVideo = !forcePlaceholder && isVideoActive && canAutoplay && !item.videoUrl.isNullOrBlank() && !videoFailed

  Column(modifier = modifier.zIndex(if (active) 1f else 0f)) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(mediaHeight)
          .graphicsLayer {
            if (!forcePlaceholder) {
              val p = focusProgressState.value
              val s = 1f + 0.026f * p
              scaleX = s
              scaleY = s
              translationY = -1.5.dp.toPx() * p
            }
          }
          .border(
            width = if (forcePlaceholder && active) 2.dp else 1.dp,
            color = if (forcePlaceholder && active) focusBorder else subtleBorder,
            shape = cardShape,
          )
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
      if (forcePlaceholder) {
        // Ultra-fast placeholder mode: zero bitmaps, zero clip layers, zero FocusHighlightOverlay, constant cached string
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                color = if (active) colors.surfaceGlassStrong else colors.surfaceGlass,
                shape = cardShape,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier =
              Modifier.background(
                color = colors.surfaceElevated.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
              )
                .border(1.dp, subtleBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.HourglassEmpty,
              contentDescription = "Загрузка",
              tint = glowAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Загрузка...",
              color = Color.White.copy(alpha = 0.92f),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        }
      } else {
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
              forcePlaceholder = false,
              loadDelayMs = loadDelayMs,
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
                  .padding(start = 8.dp, bottom = 8.dp)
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

        // Keep FocusHighlightOverlay mounted so focusProgressState.value is read ONLY inside RenderThread graphicsLayer (0 recompositions/frame)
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
    }

    Spacer(modifier = Modifier.height(5.dp))

    if (forcePlaceholder) {
      // Static skeleton bars during rapid hold-scroll: zero CPU text shaping per step
      Box(
        modifier =
          Modifier.fillMaxWidth(0.72f)
            .height(14.dp)
            .background(colors.surfaceGlassStrong, RoundedCornerShape(5.dp)),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Box(
        modifier =
          Modifier.fillMaxWidth(0.45f)
            .height(11.dp)
            .background(colors.surfaceGlass, RoundedCornerShape(4.dp)),
      )
    } else {
      Text(
        text = item.title,
        color = colors.textPrimary,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = item.subtitle,
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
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
  pauseStream: Boolean = false,
  isStreamDeferred: Boolean = false,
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
  onEnterInnerControl: (() -> Unit)? = null,
  onExitInnerControl: (() -> Unit)? = null,
  onExitCameraFocus: (() -> Unit)? = null,
  focusRequester: FocusRequester? = null,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val usesExternalControlState = onEnterInnerControl != null && onExitInnerControl != null
  var localInnerControlActive by remember { mutableStateOf(false) }
  val innerActive = if (usesExternalControlState) isInnerControlActive else localInnerControlActive

  var isFocused by remember { mutableStateOf(false) }
  var heroHasFocus by remember { mutableStateOf(false) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterCarouselTick) }
  var lastHandledRestoreTick by remember { mutableIntStateOf(restoreCarouselTick) }
  val localFocusRequester = remember { FocusRequester() }
  val cameraCardFocusRequester = focusRequester ?: localFocusRequester
  var cameraFocusGainedTimestamp by remember { mutableLongStateOf(0L) }
  var innerEnteredTimestamp by remember { mutableLongStateOf(0L) }
  val noCamerasSelected = hasCustomCameraSelection && selectedCameraCount == 0
  val displayCameraTitle = activeCameraTitle.ifBlank { "Камера наблюдения" }
  val canSwitchCameras = selectedCameraCount > 1

  val latestInnerActive by rememberUpdatedState(innerActive)
  val latestIsCameraFocused by rememberUpdatedState(isCameraFocused)
  val latestOnEnterInner by rememberUpdatedState(onEnterInnerControl)
  val latestOnExitInner by rememberUpdatedState(onExitInnerControl)
  val latestOnExitCameraFocus by rememberUpdatedState(onExitCameraFocus)
  val latestOnHomeBack by rememberUpdatedState(onHomeBack)
  val latestOnOpenFullscreen by rememberUpdatedState(onOpenFullscreen)
  val latestOnPrevCamera by rememberUpdatedState(onPrevCamera)
  val latestOnNextCamera by rememberUpdatedState(onNextCamera)
  val latestOnNavigateRight by rememberUpdatedState(onNavigateRight)
  val latestOnNavigateUp by rememberUpdatedState(onNavigateUpToTopBar)
  val latestOnReturnToDock by rememberUpdatedState(onReturnToDock)
  val latestCanSwitchCameras by rememberUpdatedState(canSwitchCameras)

  val enterInnerMode = remember(usesExternalControlState) {
    {
      innerEnteredTimestamp = SystemClock.uptimeMillis()
      if (usesExternalControlState) {
        latestOnEnterInner?.invoke()
      } else {
        localInnerControlActive = true
      }
      Unit
    }
  }

  val exitInnerMode = remember(usesExternalControlState) {
    {
      cameraFocusGainedTimestamp = SystemClock.uptimeMillis()
      if (usesExternalControlState) {
        latestOnExitInner?.invoke()
      } else {
        localInnerControlActive = false
      }
      runCatching { cameraCardFocusRequester.requestFocus() }
      Unit
    }
  }

  val handleBackAction = remember(usesExternalControlState) {
    {
      when {
        latestInnerActive -> exitInnerMode()
        latestOnExitCameraFocus != null -> latestOnExitCameraFocus?.invoke()
        else -> latestOnHomeBack()
      }
      Unit
    }
  }

  BackHandler(enabled = !pauseStream && (heroHasFocus || innerActive || isFocused)) {
    handleBackAction()
  }

  LaunchedEffect(isCameraFocused, isFocused) {
    if (isCameraFocused || isFocused) {
      cameraFocusGainedTimestamp = SystemClock.uptimeMillis()
    }
  }

  LaunchedEffect(innerActive) {
    if (innerActive) {
      innerEnteredTimestamp = SystemClock.uptimeMillis()
      // Ensure focus remains locked right on the camera card during remote control mode
      if (!isFocused) {
        withFrameNanos {}
        runCatching { cameraCardFocusRequester.requestFocus() }
      }
    }
  }

  LaunchedEffect(enterCarouselTick, isCameraFocused, pauseStream) {
    if (pauseStream) {
      if (enterCarouselTick > lastHandledEnterTick) lastHandledEnterTick = enterCarouselTick
      return@LaunchedEffect
    }
    if (enterCarouselTick > lastHandledEnterTick || (isCameraFocused && !innerActive)) {
      if (enterCarouselTick > lastHandledEnterTick) lastHandledEnterTick = enterCarouselTick
      if (runCatching { cameraCardFocusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
      repeat(5) {
        withFrameNanos {}
        val ok = runCatching { cameraCardFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(40L)
      }
    }
  }

  LaunchedEffect(restoreCarouselTick, pauseStream) {
    if (pauseStream) {
      if (restoreCarouselTick > lastHandledRestoreTick) lastHandledRestoreTick = restoreCarouselTick
      return@LaunchedEffect
    }
    if (restoreCarouselTick > lastHandledRestoreTick) {
      lastHandledRestoreTick = restoreCarouselTick
      repeat(5) {
        withFrameNanos {}
        val ok = runCatching { cameraCardFocusRequester.requestFocus() }.isSuccess
        if (ok) return@LaunchedEffect
        delay(50L)
      }
    }
  }

  // If camera focus drops completely while using local inner mode, exit inner mode cleanly
  LaunchedEffect(heroHasFocus) {
    if (!heroHasFocus && !usesExternalControlState && localInnerControlActive) {
      localInnerControlActive = false
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .focusGroup()
        .onFocusChanged {
          heroHasFocus = it.hasFocus
          onCarouselFocusChanged(it.hasFocus)
        },
  ) {
    val heroShape = remember { RoundedCornerShape(16.dp) }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(heroShape)
          .border(
            width = if (innerActive || isFocused) 3.dp else 1.5.dp,
            color =
              when {
                innerActive -> colors.cameraAccent
                isFocused -> colors.borderFocus
                else -> colors.cameraAccent.copy(alpha = 0.65f)
              },
            shape = heroShape,
          )
          .focusProperties { canFocus = !pauseStream }
          .focusRequester(cameraCardFocusRequester)
          .onFocusChanged {
            val gained = !isFocused && it.isFocused
            isFocused = it.isFocused
            if (gained) {
              cameraFocusGainedTimestamp = SystemClock.uptimeMillis()
            }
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
                handleBackAction()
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
                val now = SystemClock.uptimeMillis()
                if (latestInnerActive) {
                  if (now - innerEnteredTimestamp >= 220L) {
                    latestOnOpenFullscreen()
                  }
                } else {
                  if (now - cameraFocusGainedTimestamp >= 240L) {
                    enterInnerMode()
                  }
                }
              }
              return@onPreviewKeyEvent true
            }

            if (keyEvent.type == KeyEventType.KeyDown) {
              if (latestInnerActive) {
                when (k) {
                  Key.DirectionLeft -> {
                    if (latestCanSwitchCameras || selectedCameraCount != 1) {
                      latestOnPrevCamera()
                    }
                    true
                  }
                  Key.DirectionRight -> {
                    if (latestCanSwitchCameras || selectedCameraCount != 1) {
                      latestOnNextCamera()
                    }
                    true
                  }
                  Key.DirectionUp, Key.DirectionDown -> {
                    // Stay locked inside camera remote control until Back is pressed
                    true
                  }
                  else -> false
                }
              } else {
                when (k) {
                  Key.DirectionUp -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                      latestOnNavigateUp()
                    }
                    true
                  }
                  Key.DirectionDown -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                      latestOnReturnToDock()
                    }
                    true
                  }
                  Key.DirectionLeft -> false
                  Key.DirectionRight -> {
                    val right = latestOnNavigateRight
                    if (right != null) {
                      right()
                      true
                    } else {
                      false
                    }
                  }
                  else -> false
                }
              }
            } else {
              false
            }
          }
          .focusable(enabled = !pauseStream)
          .pointerInput(usesExternalControlState) {
            detectTapGestures(
              onTap = {
                if (!latestInnerActive) {
                  enterInnerMode()
                } else {
                  latestOnOpenFullscreen()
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
      } else if (isStreamDeferred) {
        Box(
          modifier = Modifier.fillMaxSize().background(colors.backgroundDeep.copy(alpha = 0.94f)),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = null,
              tint = colors.cameraAccent.copy(alpha = 0.72f),
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = displayCameraTitle,
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Подключение после загрузки…",
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        CameraStreamSurface(
          resolution = cameraResolution,
          isMuted = true,
          reloadNonce = 0,
          useTextureView = true,
          isPaused = pauseStream,
          enableTelemetry = false,
          switchDebounceMs = 110L,
          onTokenRefreshNeeded = onRetry,
          modifier = Modifier.fillMaxSize(),
        )
      }

      if (!pauseStream) {
        NewYearSnowCap(
          cornerRadius = 16.dp,
          seed = 701,
          modifier = Modifier.fillMaxWidth().height(14.dp).align(Alignment.TopCenter),
        )
      }

      // Live badge top-left
      Row(
        modifier =
          Modifier.align(Alignment.TopStart)
            .padding(10.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.backgroundDeep.copy(alpha = 0.80f))
            .border(1.dp, Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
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
        Text(
          text = "LIVE",
          color = colors.textPrimary,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (!noCamerasSelected && selectedCameraCount > 1) {
        HeroPageIndicatorDots(
          activePage = activeCameraIndex.coerceIn(0, selectedCameraCount - 1),
          pageCount = selectedCameraCount,
          containerShape = RoundedCornerShape(8.dp),
          containerColor = colors.backgroundDeep.copy(alpha = 0.80f),
          containerBorderColor = Color.Black.copy(alpha = 0.72f),
          modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
        )
      }

      // Bottom remote-control hint shown only in active camera control mode (replaces arrow/fullscreen overlay icons)
      if (!noCamerasSelected && innerActive) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF4B5563).copy(alpha = 0.58f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .zIndex(2f)
              .testTag("camera_remote_hint"),
        ) {
          Text(
            text = "Управление с пульта",
            color = Color.White.copy(alpha = 0.94f),
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = if (isSplitCompact) 10.5.sp else 11.5.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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

