package com.example.ui.components

import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.AppItem
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AppCardShape = RoundedCornerShape(14.dp)
private val AppArtShape = RoundedCornerShape(10.dp)
private val MacOsAppCardShape = RoundedCornerShape(20.dp)

internal fun computeTargetSlotWhenMovingDownToNextPage(
  colIndex: Int,
  nextPageSize: Int,
): Int {
  if (nextPageSize <= 0) return 0
  return colIndex.coerceIn(0, nextPageSize - 1)
}

internal fun computeTargetSlotWhenMovingUpToPreviousPage(
  colIndex: Int,
  columns: Int,
  prevPageSize: Int,
): Int {
  if (prevPageSize <= 0 || columns <= 0) return 0
  val totalRows = (prevPageSize + columns - 1) / columns
  var targetRow = (totalRows - 1).coerceAtLeast(0)
  while (targetRow > 0 && targetRow * columns + colIndex >= prevPageSize) {
    targetRow--
  }
  return (targetRow * columns + colIndex).coerceIn(0, prevPageSize - 1)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppsLibraryScreen(
  apps: List<AppItem>,
  homeTabFocusRequester: FocusRequester,
  isOverlayOpen: Boolean = false,
  onAppClick: (AppItem) -> Unit,
  onOpenAppMenu: (AppItem) -> Unit,
  onBackToHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(enabled = !isOverlayOpen, onBack = onBackToHome)

  val colors = ViturTheme.colors
  val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val outerMaxWidth = maxWidth
    val columns = if (outerMaxWidth < 680.dp) 3 else 6
    val rows = 3
    val pageSize = columns * rows // 18 apps per page on TV (6x3), 9 on compact screens

    val pages =
      remember(apps, pageSize) {
        val chunked = apps.chunked(pageSize)
        if (chunked.isEmpty()) listOf(emptyList()) else chunked
      }
    val totalPages = pages.size.coerceAtLeast(1)

    var currentPage by remember { mutableIntStateOf(0) }
    if (currentPage >= totalPages) {
      currentPage = (totalPages - 1).coerceAtLeast(0)
    }

    // Use a monotonic tick so clearing pendingFocusIndex NEVER cancels the active focus handoff coroutine
    var pendingFocusIndex by remember { mutableIntStateOf(-1) }
    var pageTransitionTick by remember { mutableIntStateOf(0) }
    var initialFocusDone by remember { mutableStateOf(false) }

    // Transient focus bridge prevents Compose from evicting focus to AeroTopBar while pages swap
    val gridBridgeFocusRequester = remember { FocusRequester() }
    var allowGridBridgeFocus by remember { mutableStateOf(false) }

    // Fixed per-slot FocusRequesters stay mounted across page flips for instant block redraw
    val pageRequesters = remember(pageSize) { List(pageSize) { FocusRequester() } }

    val latestPages by rememberUpdatedState(pages)
    val latestPage by rememberUpdatedState(currentPage)
    val latestTotalPages by rememberUpdatedState(totalPages)
    val latestPageRequesters by rememberUpdatedState(pageRequesters)

    LaunchedEffect(isMacOs, apps.isNotEmpty()) {
      if (!isMacOs && apps.isNotEmpty() && !initialFocusDone) {
        initialFocusDone = true
        withFrameNanos {}
        runCatching { latestPageRequesters[0].requestFocus() }
      }
    }

    LaunchedEffect(pageTransitionTick) {
      if (pageTransitionTick > 0 && pendingFocusIndex >= 0) {
        val requestedSlot = pendingFocusIndex
        pendingFocusIndex = -1
        // Wait for the new page composition & layout pass to attach all FocusRequesters
        withFrameNanos {}
        val currentList = latestPages.getOrElse(latestPage) { emptyList() }
        if (currentList.isNotEmpty()) {
          val targetIdx = requestedSlot.coerceIn(0, currentList.lastIndex)
          val focused = runCatching { latestPageRequesters[targetIdx].requestFocus() }.isSuccess
          if (!focused) {
            withFrameNanos {}
            runCatching { latestPageRequesters[targetIdx].requestFocus() }
          }
        }
        allowGridBridgeFocus = false
      } else if (allowGridBridgeFocus) {
        allowGridBridgeFocus = false
      }
    }

    val coroutineScope = rememberCoroutineScope()
    var isPageRedraw by remember { mutableStateOf(false) }

    fun switchPage(targetPage: Int, targetSlotInPage: Int) {
      val clampedPage = targetPage.coerceIn(0, totalPages - 1)
      if (clampedPage == currentPage) return
      // Hold focus on the transient bridge BEFORE swapping the page so FocusOwner never flashes row 0
      isPageRedraw = true
      allowGridBridgeFocus = true
      pendingFocusIndex = targetSlotInPage
      coroutineScope.launch {
        withFrameNanos {}
        runCatching { gridBridgeFocusRequester.requestFocus() }
        currentPage = clampedPage
        pageTransitionTick++
      }
    }

    val headerHeight = 0.dp
    val footerHeight = if (totalPages > 1) 40.dp else 8.dp
    val colSpacing = if (isMacOs) 18.dp else 12.dp
    val rowSpacing = if (isMacOs) 14.dp else 12.dp
    val verticalPad = 12.dp
    val availableGridHeight = (maxHeight - headerHeight - footerHeight - verticalPad).coerceAtLeast(220.dp)
    val cardHeight = ((availableGridHeight - rowSpacing * (rows - 1)) / rows).coerceAtLeast(72.dp)

    var isFastScrolling by remember { mutableStateOf(false) }
    var fastScrollResetJob by remember { mutableStateOf<Job?>(null) }
    var lastStepTimeMs by remember { mutableStateOf(0L) }

    fun markRepeatActivity(isRepeat: Boolean) {
      if (isMacOs) return
      val nowMs = SystemClock.uptimeMillis()
      val isRapidTap = (nowMs - lastStepTimeMs) in 1L..280L
      lastStepTimeMs = nowMs
      if (isRepeat || isRapidTap) {
        if (!isFastScrolling) {
          isFastScrolling = true
        }
        fastScrollResetJob?.cancel()
        fastScrollResetJob =
          coroutineScope.launch {
            delay(180L)
            isFastScrolling = false
          }
      } else {
        fastScrollResetJob?.cancel()
        if (isFastScrolling) {
          isFastScrolling = false
        }
      }
    }

    LaunchedEffect(pageTransitionTick) {
      if (pageTransitionTick > 0) {
        isPageRedraw = true
        withFrameNanos {}
        withFrameNanos {}
        isPageRedraw = false
      }
    }

    val pageApps = pages.getOrElse(currentPage) { emptyList() }
    val rowChunks = remember(pageApps, columns) { pageApps.chunked(columns) }
    val snapFocus = isMacOs || isFastScrolling || isPageRedraw

    // Single-index MacOS Launchpad state (zero 18-node FocusOwner search on key hold!)
    var macSelectedSlot by remember { mutableIntStateOf(0) }
    var macGridFocused by remember { mutableStateOf(false) }
    var macSawSelectDown by remember { mutableStateOf(false) }
    var macLongPressTriggered by remember { mutableStateOf(false) }
    var macLongPressJob by remember { mutableStateOf<Job?>(null) }
    val macGridFocusRequester = remember { FocusRequester() }
    val latestOnAppClick by rememberUpdatedState(onAppClick)
    val latestOnOpenAppMenu by rememberUpdatedState(onOpenAppMenu)

    if (pageApps.isNotEmpty() && macSelectedSlot > pageApps.lastIndex) {
      macSelectedSlot = pageApps.lastIndex
    }

    LaunchedEffect(isMacOs, apps.isNotEmpty()) {
      if (isMacOs && apps.isNotEmpty() && !initialFocusDone) {
        initialFocusDone = true
        withFrameNanos {}
        runCatching { macGridFocusRequester.requestFocus() }
        delay(60L)
        if (!macGridFocused) {
          runCatching { macGridFocusRequester.requestFocus() }
        }
      }
    }

    Column(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (isMacOs) {
          val innerPadH = 6.dp
          val innerPadV = 6.dp
          val cellWidth = ((outerMaxWidth - innerPadH * 2 - colSpacing * (columns - 1)) / columns).coerceAtLeast(48.dp)
          val density = androidx.compose.ui.platform.LocalDensity.current
          val cellStepXPx = with(density) { (cellWidth + colSpacing).toPx() }
          val cellStepYPx = with(density) { (cardHeight + rowSpacing).toPx() }
          val selRow = (macSelectedSlot / columns).coerceIn(0, rows - 1)
          val selCol = (macSelectedSlot % columns).coerceIn(0, columns - 1)
          var snapMacPillNextFrame by remember { mutableStateOf(false) }
          var lastMacPage by remember { mutableIntStateOf(currentPage) }
          val isMacPageFlipFrame = lastMacPage != currentPage
          if (isMacPageFlipFrame) {
            snapMacPillNextFrame = true
            lastMacPage = currentPage
          }
          LaunchedEffect(currentPage, snapMacPillNextFrame) {
            if (snapMacPillNextFrame) {
              withFrameNanos {}
              snapMacPillNextFrame = false
            }
          }
          val macAnimSpec =
            if (isMacPageFlipFrame || snapMacPillNextFrame) snap<Float>()
            else tween(durationMillis = 60, easing = FastOutSlowInEasing)
          val macPillXState =
            animateFloatAsState(
              targetValue = selCol.toFloat(),
              animationSpec = macAnimSpec,
              label = "mac_lp_pill_x",
            )
          val macPillYState =
            animateFloatAsState(
              targetValue = selRow.toFloat(),
              animationSpec = macAnimSpec,
              label = "mac_lp_pill_y",
            )

          Box(
            modifier =
              Modifier.fillMaxSize()
                .padding(horizontal = innerPadH, vertical = innerPadV)
                .focusRequester(macGridFocusRequester)
                .onFocusChanged {
                  macGridFocused = it.isFocused
                  if (!it.isFocused) {
                    macLongPressJob?.cancel()
                    macSawSelectDown = false
                    macLongPressTriggered = false
                  }
                }
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                  val activePage = latestPage
                  val activePages = latestPages
                  val activeApps = activePages.getOrElse(activePage) { emptyList() }
                  if (activeApps.isEmpty()) return@onPreviewKeyEvent false
                  val activeTotal = latestTotalPages
                  val k = keyEvent.key
                  val isSelect =
                    k == Key.DirectionCenter ||
                      k == Key.Enter ||
                      k == Key.NumPadEnter ||
                      keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER

                  when {
                    isSelect && keyEvent.type == KeyEventType.KeyDown -> {
                      val item = activeApps.getOrNull(macSelectedSlot.coerceIn(0, activeApps.lastIndex))
                      if (item != null) {
                        if (!macSawSelectDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                          macSawSelectDown = true
                          macLongPressTriggered = false
                          macLongPressJob?.cancel()
                          macLongPressJob =
                            coroutineScope.launch {
                              delay(480L)
                              if (!macLongPressTriggered) {
                                macLongPressTriggered = true
                                latestOnOpenAppMenu(item)
                              }
                            }
                        } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !macLongPressTriggered) {
                          macLongPressJob?.cancel()
                          macLongPressTriggered = true
                          latestOnOpenAppMenu(item)
                        }
                      }
                      true
                    }
                    isSelect && keyEvent.type == KeyEventType.KeyUp -> {
                      macLongPressJob?.cancel()
                      val wasDown = macSawSelectDown
                      macSawSelectDown = false
                      val item = activeApps.getOrNull(macSelectedSlot.coerceIn(0, activeApps.lastIndex))
                      if (macLongPressTriggered) {
                        macLongPressTriggered = false
                      } else if (wasDown && item != null) {
                        latestOnAppClick(item)
                      }
                      true
                    }
                    keyEvent.type == KeyEventType.KeyDown &&
                      keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
                      activeApps.getOrNull(macSelectedSlot.coerceIn(0, activeApps.lastIndex))?.let {
                        latestOnOpenAppMenu(it)
                      }
                      true
                    }
                    keyEvent.type == KeyEventType.KeyDown -> {
                      val cur = macSelectedSlot.coerceIn(0, activeApps.lastIndex)
                      val curRow = cur / columns
                      val curCol = cur % columns
                      when (k) {
                        Key.DirectionLeft -> {
                          if (curCol > 0) macSelectedSlot = cur - 1
                          true
                        }
                        Key.DirectionRight -> {
                          if (curCol < columns - 1 && cur + 1 < activeApps.size) {
                            macSelectedSlot = cur + 1
                          }
                          true
                        }
                        Key.DirectionUp -> {
                          if (curRow > 0) {
                            macSelectedSlot = cur - columns
                          } else if (activePage > 0) {
                            val prevList = activePages.getOrElse(activePage - 1) { emptyList() }
                            snapMacPillNextFrame = true
                            macSelectedSlot =
                              computeTargetSlotWhenMovingUpToPreviousPage(
                                colIndex = curCol,
                                columns = columns,
                                prevPageSize = prevList.size,
                              )
                            currentPage = activePage - 1
                          } else {
                            runCatching { homeTabFocusRequester.requestFocus() }
                          }
                          true
                        }
                        Key.DirectionDown -> {
                          val below = cur + columns
                          if (below < activeApps.size) {
                            macSelectedSlot = below
                          } else if (activePage < activeTotal - 1) {
                            val nextList = activePages.getOrElse(activePage + 1) { emptyList() }
                            snapMacPillNextFrame = true
                            macSelectedSlot =
                              computeTargetSlotWhenMovingDownToNextPage(
                                colIndex = curCol,
                                nextPageSize = nextList.size,
                              )
                            currentPage = activePage + 1
                          }
                          true
                        }
                        else -> false
                      }
                    }
                    else -> false
                  }
                }
                .testTag("apps_library_grid"),
          ) {
            if (macGridFocused && pageApps.isNotEmpty()) {
              Box(
                modifier =
                  Modifier.size(width = cellWidth, height = cardHeight)
                    .graphicsLayer {
                      translationX = macPillXState.value * cellStepXPx
                      translationY = macPillYState.value * cellStepYPx
                    }
                    .background(Color(0xFFEEF2F7), MacOsAppCardShape)
              )
            }
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(rowSpacing),
            ) {
              for (rowIndex in 0 until rows) {
                val rowItems = rowChunks.getOrElse(rowIndex) { emptyList() }
                Row(
                  modifier = Modifier.fillMaxWidth().height(cardHeight),
                  horizontalArrangement = Arrangement.spacedBy(colSpacing),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  for (colIndex in 0 until columns) {
                    val item = rowItems.getOrNull(colIndex)
                    val slotIndex = rowIndex * columns + colIndex
                    if (item != null) {
                      val tileOpen = remember(item.id, slotIndex) {
                        {
                          macSelectedSlot = slotIndex
                          latestOnAppClick(item)
                        }
                      }
                      val tileMenu = remember(item.id, slotIndex) {
                        {
                          macSelectedSlot = slotIndex
                          latestOnOpenAppMenu(item)
                        }
                      }
                      MacOsLaunchpadTile(
                        app = item,
                        selected = macGridFocused && macSelectedSlot == slotIndex,
                        tileHeight = cardHeight,
                        onOpen = tileOpen,
                        onLongPressMenu = tileMenu,
                        modifier = Modifier.weight(1f).height(cardHeight),
                      )
                    } else {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
              }
            }
          }
        } else {
          // Transient 1dp bridge node active ONLY during page transitions so focus never escapes to top bar
          Box(
            modifier =
              Modifier.size(1.dp)
                .focusProperties { canFocus = allowGridBridgeFocus }
                .focusRequester(gridBridgeFocusRequester)
                .focusable()
          )

          Column(
            modifier =
              Modifier.fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .focusGroup()
                .testTag("apps_library_grid"),
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
          ) {
            for (rowIndex in 0 until rows) {
              val rowItems = rowChunks.getOrElse(rowIndex) { emptyList() }
              Row(
                modifier = Modifier.fillMaxWidth().height(cardHeight),
                horizontalArrangement = Arrangement.spacedBy(colSpacing),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                for (colIndex in 0 until columns) {
                  val item = rowItems.getOrNull(colIndex)
                  val slotIndex = rowIndex * columns + colIndex
                  if (item != null) {
                    val aboveSlotIndex = (rowIndex - 1) * columns + colIndex
                    val belowSlotIndex = (rowIndex + 1) * columns + colIndex

                    val cardOnOpen = remember(item.id, onAppClick) { { onAppClick(item) } }
                    val cardOnLongPress = remember(item.id, onOpenAppMenu) { { onOpenAppMenu(item) } }

                    AppLibraryCard(
                      app = item,
                      slotIndex = slotIndex,
                      instantFocus = snapFocus,
                      suppressFocusVisual = allowGridBridgeFocus || isPageRedraw,
                      onOpen = cardOnOpen,
                      onLongPressMenu = cardOnLongPress,
                      modifier =
                        Modifier.weight(1f)
                          .height(cardHeight)
                          .focusRequester(pageRequesters[slotIndex])
                          .focusProperties {
                            up =
                              when {
                                rowIndex > 0 -> pageRequesters[aboveSlotIndex]
                                latestPage == 0 -> homeTabFocusRequester
                                else -> FocusRequester.Cancel
                              }
                            down =
                              if (belowSlotIndex < (latestPages.getOrElse(latestPage) { emptyList() }).size) {
                                pageRequesters[belowSlotIndex]
                              } else {
                                FocusRequester.Cancel
                              }
                          }
                          .onPreviewKeyEvent { keyEvent ->
                            val k = keyEvent.key
                            val isDirectional =
                              k == Key.DirectionLeft ||
                                k == Key.DirectionRight ||
                                k == Key.DirectionUp ||
                                k == Key.DirectionDown
                            if (isDirectional && keyEvent.type == KeyEventType.KeyUp) {
                              if (isFastScrolling) {
                                fastScrollResetJob?.cancel()
                                fastScrollResetJob =
                                  coroutineScope.launch {
                                    delay(180L)
                                    isFastScrolling = false
                                  }
                              }
                              return@onPreviewKeyEvent false
                            }
                            if (keyEvent.type == KeyEventType.KeyDown) {
                              if (isDirectional) {
                                markRepeatActivity(keyEvent.nativeKeyEvent.repeatCount > 0)
                              }
                              val activePage = latestPage
                              val activePages = latestPages
                              val activePageApps = activePages.getOrElse(activePage) { emptyList() }
                              val activeTotalPages = latestTotalPages
                              val isBottomInCol = belowSlotIndex >= activePageApps.size
                              when (k) {
                                Key.DirectionUp -> {
                                  if (rowIndex == 0) {
                                    if (activePage > 0) {
                                      val prevList = activePages.getOrElse(activePage - 1) { emptyList() }
                                      val targetSlot =
                                        computeTargetSlotWhenMovingUpToPreviousPage(
                                          colIndex = colIndex,
                                          columns = columns,
                                          prevPageSize = prevList.size,
                                        )
                                      switchPage(activePage - 1, targetSlot)
                                    } else {
                                      runCatching { homeTabFocusRequester.requestFocus() }
                                    }
                                    true
                                  } else {
                                    false
                                  }
                                }
                                Key.DirectionDown -> {
                                  if (isBottomInCol) {
                                    if (activePage < activeTotalPages - 1) {
                                      val nextList = activePages.getOrElse(activePage + 1) { emptyList() }
                                      val targetSlot =
                                        computeTargetSlotWhenMovingDownToNextPage(
                                          colIndex = colIndex,
                                          nextPageSize = nextList.size,
                                        )
                                      switchPage(activePage + 1, targetSlot)
                                    }
                                    // Always consume on bottom row so focus never jumps sideways on last page
                                    true
                                  } else {
                                    false
                                  }
                                }
                                Key.DirectionLeft -> colIndex == 0
                                Key.DirectionRight ->
                                  colIndex == columns - 1 || slotIndex == activePageApps.lastIndex
                                else -> false
                              }
                            } else {
                              false
                            }
                          },
                    )
                  } else {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }

      if (totalPages > 1) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .height(footerHeight)
              .padding(horizontal = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PageNavChip(
            icon = Icons.Rounded.KeyboardArrowUp,
            enabled = currentPage > 0,
            onClick = {
              if (currentPage > 0) switchPage(currentPage - 1, 0)
            },
          )
          Spacer(modifier = Modifier.width(12.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            for (p in 0 until totalPages) {
              val selected = p == currentPage
              Box(
                modifier =
                  Modifier.height(if (isMacOs) 7.dp else 8.dp)
                    .width(if (selected) (if (isMacOs) 22.dp else 26.dp) else (if (isMacOs) 7.dp else 8.dp))
                    .clip(CircleShape)
                    .background(
                      when {
                        selected && isMacOs -> Color.White
                        isMacOs -> Color.White.copy(alpha = 0.28f)
                        selected -> colors.glowAccent
                        else -> colors.borderSubtle
                      }
                    )
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                    ) { switchPage(p, 0) }
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "${currentPage + 1} / $totalPages",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.width(12.dp))
          PageNavChip(
            icon = Icons.Rounded.KeyboardArrowDown,
            enabled = currentPage < totalPages - 1,
            onClick = {
              if (currentPage < totalPages - 1) switchPage(currentPage + 1, 0)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun PageNavChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  val colors = ViturTheme.colors
  Surface(
    shape = CircleShape,
    color = if (enabled) colors.surfaceGlassStrong else colors.surfaceGlass.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, if (enabled) colors.borderSubtle else Color.Transparent),
    modifier =
      Modifier.size(28.dp)
        .focusProperties { canFocus = false }
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (enabled) colors.textPrimary else colors.textMuted.copy(alpha = 0.4f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLibraryCard(
  app: AppItem,
  slotIndex: Int,
  instantFocus: Boolean,
  suppressFocusVisual: Boolean = false,
  onOpen: () -> Unit,
  onLongPressMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val coroutineScope = rememberCoroutineScope()
  var longPressJob by remember { mutableStateOf<Job?>(null) }
  var longPressTriggered by remember { mutableStateOf(false) }
  var sawSelectKeyDown by remember { mutableStateOf(false) }
  val latestOnOpen by rememberUpdatedState(onOpen)
  val latestOnLongPressMenu by rememberUpdatedState(onLongPressMenu)
  val active = (isFocused || isHovered) && !suppressFocusVisual
  val layoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val glassBg = colors.surfaceGlass
  val glassStrongBg = colors.surfaceGlassStrong
  val subtleBorder = colors.borderSubtle
  val focusBorder = colors.borderFocus
  val glowAccent = colors.glowAccent
  val themeCardShape = if (isMacOs) MacOsAppCardShape else layoutTheme.cardShape

  val focusProgressState =
    if (isMacOs) {
      null
    } else {
      animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = snap(),
        label = "app_card_focus",
      )
    }

  Box(
    modifier =
      modifier
        .then(
          if (isMacOs) {
            if (active) {
              Modifier.background(Color(0xFFEEF2F7), MacOsAppCardShape)
            } else {
              Modifier
            }
          } else {
            Modifier.background(glassBg, themeCardShape)
              .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) focusBorder else subtleBorder,
                shape = themeCardShape,
              )
          }
        )
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) {
            longPressJob?.cancel()
            longPressTriggered = false
            sawSelectKeyDown = false
          }
        }
        .onPreviewKeyEvent { keyEvent ->
          val key = keyEvent.key
          val isSelectKey =
            key == Key.DirectionCenter ||
              key == Key.Enter ||
              key == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          when {
            isSelectKey && keyEvent.type == KeyEventType.KeyDown -> {
              if (!sawSelectKeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                sawSelectKeyDown = true
                longPressTriggered = false
                longPressJob?.cancel()
                longPressJob =
                  coroutineScope.launch {
                    delay(480L)
                    if (!longPressTriggered) {
                      longPressTriggered = true
                      latestOnLongPressMenu()
                    }
                  }
              } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                longPressJob?.cancel()
                longPressTriggered = true
                latestOnLongPressMenu()
              }
              true
            }
            isSelectKey && keyEvent.type == KeyEventType.KeyUp -> {
              longPressJob?.cancel()
              val wasDown = sawSelectKeyDown
              sawSelectKeyDown = false
              if (longPressTriggered) {
                longPressTriggered = false
              } else if (wasDown) {
                latestOnOpen()
              }
              true
            }
            keyEvent.type == KeyEventType.KeyDown &&
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
              longPressJob?.cancel()
              latestOnLongPressMenu()
              true
            }
            else -> false
          }
        }
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { latestOnOpen() },
          onLongClick = { latestOnLongPressMenu() },
        )
        .testTag("library_app_${app.id}"),
  ) {
    if (isMacOs) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        SquareAppIconArtwork(
          app = app,
          cornerRadius = 18.dp,
          modifier = Modifier.size(72.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = app.title,
          color = if (active) Color(0xFF0F172A) else Color.White.copy(alpha = 0.92f),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        )
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        AppTileArtwork(
          app = app,
          showLabelInside = false,
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp)),
        )

        Spacer(modifier = Modifier.height(5.dp))

        Text(
          text = app.title,
          color = colors.textPrimary,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        )
      }

      val themeCardCorner = layoutTheme.cardCornerRadius
      val themeCardSmallCorner = if (layoutTheme.asymmetricShapes) 6.dp else themeCardCorner

      NewYearSnowCap(
        cornerRadius = themeCardCorner,
        seed = app.id.hashCode(),
        modifier = Modifier.fillMaxWidth().height(13.dp).align(Alignment.TopCenter),
      )

      if (active || focusProgressState!!.value > 0.001f) {
        FocusHighlightOverlay(
          focusProgressState = focusProgressState!!,
          cornerRadius = themeCardCorner,
          smallCornerRadius = themeCardSmallCorner,
          accentColor = glowAccent,
          borderColor = focusBorder,
          borderWidth = layoutTheme.focusBorderWidth,
          focusFillColor = glassStrongBg.copy(alpha = 0.28f),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MacOsLaunchpadTile(
  app: AppItem,
  selected: Boolean,
  tileHeight: androidx.compose.ui.unit.Dp,
  onOpen: () -> Unit,
  onLongPressMenu: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestOnOpen by rememberUpdatedState(onOpen)
  val latestOnLongPressMenu by rememberUpdatedState(onLongPressMenu)
  val interactionSource = remember { MutableInteractionSource() }
  val titleColor = if (selected) Color(0xFF0F172A) else Color(0xFFEBEFF5)
  val iconSize = (tileHeight - 46.dp).coerceIn(44.dp, 72.dp)
  val iconCorner = (iconSize * 0.25f).coerceIn(12.dp, 18.dp)

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier =
      modifier
        .focusProperties { canFocus = false }
        .combinedClickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = { latestOnOpen() },
          onLongClick = { latestOnLongPressMenu() },
        )
        .padding(horizontal = 6.dp, vertical = 4.dp)
        .testTag("library_app_${app.id}"),
  ) {
    SquareAppIconArtwork(
      app = app,
      cornerRadius = iconCorner,
      modifier = Modifier.size(iconSize),
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = app.title,
      color = titleColor,
      style = MaterialTheme.typography.labelLarge.copy(lineHeight = 18.sp),
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
    )
  }
}

