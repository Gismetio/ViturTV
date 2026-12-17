package com.example.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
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
import com.example.model.AppItem
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AppCardShape = RoundedCornerShape(14.dp)
private val AppArtShape = RoundedCornerShape(10.dp)

@Composable
fun AppsLibraryScreen(
  apps: List<AppItem>,
  homeTabFocusRequester: FocusRequester,
  onAppClick: (AppItem) -> Unit,
  onOpenAppMenu: (AppItem) -> Unit,
  onBackToHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBackToHome)

  val colors = ViturTheme.colors

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val columns = if (maxWidth < 680.dp) 3 else 6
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

    var pendingFocusIndex by remember { mutableIntStateOf(-1) }
    var allowBridgeFocus by remember { mutableStateOf(false) }
    var initialFocusDone by remember { mutableStateOf(false) }
    val bridgeFocusRequester = remember { FocusRequester() }
    val pageRequesters = remember(pageSize) { List(pageSize) { FocusRequester() } }

    LaunchedEffect(apps.isNotEmpty()) {
      if (apps.isNotEmpty() && !initialFocusDone) {
        initialFocusDone = true
        withFrameNanos {}
        runCatching { pageRequesters[0].requestFocus() }
      }
    }

    LaunchedEffect(currentPage, pendingFocusIndex) {
      if (pendingFocusIndex >= 0) {
        val currentList = pages.getOrElse(currentPage) { emptyList() }
        if (currentList.isNotEmpty()) {
          val targetIdx = pendingFocusIndex.coerceIn(0, currentList.lastIndex)
          pendingFocusIndex = -1
          withFrameNanos {}
          runCatching { pageRequesters[targetIdx].requestFocus() }
        } else {
          pendingFocusIndex = -1
        }
        allowBridgeFocus = false
      }
    }

    fun switchPage(targetPage: Int, targetSlotInPage: Int) {
      val clampedPage = targetPage.coerceIn(0, totalPages - 1)
      if (clampedPage == currentPage) return
      // Temporarily allow bridge focus ONLY during page transition so D-pad never lands on an invisible node
      allowBridgeFocus = true
      runCatching { bridgeFocusRequester.requestFocus() }
      pendingFocusIndex = targetSlotInPage
      currentPage = clampedPage
    }

    val footerHeight = if (totalPages > 1) 40.dp else 8.dp
    val colSpacing = 12.dp
    val rowSpacing = 12.dp
    val verticalPad = 12.dp
    val availableGridHeight = (maxHeight - footerHeight - verticalPad).coerceAtLeast(220.dp)
    val cardHeight = ((availableGridHeight - rowSpacing * (rows - 1)) / rows).coerceAtLeast(72.dp)

    Column(modifier = Modifier.fillMaxSize()) {
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        // Temporary 1dp focus anchor active ONLY during page transitions
        Box(
          modifier =
            Modifier.size(1.dp)
              .focusProperties { canFocus = allowBridgeFocus }
              .focusRequester(bridgeFocusRequester)
              .focusable()
        )

        AnimatedContent(
          targetState = currentPage,
          transitionSpec = {
            fadeIn(tween(75, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(45))
          },
          label = "apps_page_transition",
          modifier = Modifier.fillMaxSize().testTag("apps_library_grid"),
        ) { pageIdx ->
          val pageApps = pages.getOrElse(pageIdx) { emptyList() }
          val rowChunks = pageApps.chunked(columns)

          Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 6.dp).focusGroup(),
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
                    key(pageIdx, item.id) {
                      val isBottomRowOnPage =
                        rowIndex == (rowChunks.size - 1) ||
                          (rowIndex + 1) * columns + colIndex > pageApps.lastIndex
                      AppLibraryCard(
                        app = item,
                        onOpen = { onAppClick(item) },
                        onLongPressMenu = { onOpenAppMenu(item) },
                        modifier =
                          Modifier.weight(1f)
                            .height(cardHeight)
                            .focusRequester(pageRequesters[slotIndex])
                            .then(
                              if (rowIndex == 0 && pageIdx == 0) {
                                Modifier.focusProperties { up = homeTabFocusRequester }
                              } else {
                                Modifier
                              }
                            )
                            .onPreviewKeyEvent { keyEvent ->
                              if (keyEvent.type == KeyEventType.KeyDown) {
                                when (keyEvent.key) {
                                  Key.DirectionUp -> {
                                    if (rowIndex == 0) {
                                      if (pageIdx > 0) {
                                        val prevList = pages.getOrElse(pageIdx - 1) { emptyList() }
                                        val lastRowStart = ((prevList.size - 1) / columns) * columns
                                        val targetSlot =
                                          (lastRowStart + colIndex).coerceIn(0, (prevList.size - 1).coerceAtLeast(0))
                                        switchPage(pageIdx - 1, targetSlot)
                                      } else {
                                        runCatching { homeTabFocusRequester.requestFocus() }
                                      }
                                      true
                                    } else {
                                      false
                                    }
                                  }
                                  Key.DirectionDown -> {
                                    if (isBottomRowOnPage && pageIdx < totalPages - 1) {
                                      val nextList = pages.getOrElse(pageIdx + 1) { emptyList() }
                                      val targetSlot = colIndex.coerceIn(0, (nextList.size - 1).coerceAtLeast(0))
                                      switchPage(pageIdx + 1, targetSlot)
                                      true
                                    } else {
                                      false
                                    }
                                  }
                                  Key.DirectionLeft -> colIndex == 0
                                  Key.DirectionRight ->
                                    colIndex == columns - 1 || slotIndex == pageApps.lastIndex
                                  else -> false
                                }
                              } else {
                                false
                              }
                            },
                      )
                    }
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
                  Modifier.height(8.dp)
                    .width(if (selected) 26.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.glowAccent else colors.borderSubtle)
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
  val active = isFocused || isHovered
  val focusProgress by
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 55, easing = FastOutSlowInEasing),
      label = "app_card_focus",
    )
  val glassBg = colors.surfaceGlass
  val glassStrongBg = colors.surfaceGlassStrong
  val subtleBorder = colors.borderSubtle
  val focusBorder = colors.borderFocus

  Box(
    modifier =
      modifier
        .graphicsLayer {
          val s = 1f + 0.042f * focusProgress
          scaleX = s
          scaleY = s
        }
        .drawBehind {
          val cornerPx = 14.dp.toPx()
          drawRoundRect(
            color = lerp(glassBg, glassStrongBg, focusProgress),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
          )
        }
        .drawWithContent {
          drawContent()
          val cornerPx = 14.dp.toPx()
          val strokePx = (1.dp + 1.5.dp * focusProgress).toPx()
          drawRoundRect(
            color = lerp(subtleBorder, focusBorder, focusProgress),
            cornerRadius = CornerRadius(cornerPx, cornerPx),
            style = Stroke(width = strokePx),
          )
        }
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) {
            longPressJob?.cancel()
            longPressTriggered = false
            sawSelectKeyDown = false
          }
        }
        .pointerInput(app.id) {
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
                      onLongPressMenu()
                    }
                  }
              } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                longPressJob?.cancel()
                longPressTriggered = true
                onLongPressMenu()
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
                onOpen()
              }
              true
            }
            keyEvent.type == KeyEventType.KeyDown &&
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
              longPressJob?.cancel()
              onLongPressMenu()
              true
            }
            else -> false
          }
        }
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onOpen,
          onLongClick = onLongPressMenu,
        )
        .testTag("library_app_${app.id}"),
  ) {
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
            .graphicsLayer {
              shape = AppArtShape
              clip = true
            },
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

    NewYearSnowCap(
      seed = app.id.hashCode(),
      cornerRadius = 14.dp,
      modifier = Modifier.fillMaxWidth().height(11.dp).offset(y = (-5).dp).align(Alignment.TopCenter),
    )
  }
}
