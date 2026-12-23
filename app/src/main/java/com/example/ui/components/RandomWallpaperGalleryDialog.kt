package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.example.model.MacOsRandomWallpaperCategory
import com.example.model.RandomWallpaperCatalog
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val WALLPAPERS_PER_PAGE = 20

private data class GalleryWallpaperEntry(
  val category: MacOsRandomWallpaperCategory,
  val url: String,
  val indexInCategory: Int,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RandomWallpaperGalleryDialog(
  category: MacOsRandomWallpaperCategory,
  initialSelectedUrls: Set<String>?,
  selectedUrlsByCategory: Map<String, Set<String>> = emptyMap(),
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  isRefreshing: Boolean = false,
  onRefreshCategory: (String) -> Unit = {},
  onSave: (Set<String>) -> Unit,
  onSaveAutoSelections: (Map<String, Set<String>>) -> Unit = {},
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val colors = ViturTheme.colors
  val isAutoMode = category == MacOsRandomWallpaperCategory.AUTO
  val contentCategories = remember { MacOsRandomWallpaperCategory.contentCategories }

  var activeAutoCategory by
    remember(category.id) {
      mutableStateOf(
        if (isAutoMode) contentCategories.first() else category
      )
    }
  val activeCategory = if (isAutoMode) activeAutoCategory else category

  val poolsByCategory: Map<String, List<String>> =
    remember(customPoolsByCategory) {
      val map = LinkedHashMap<String, List<String>>()
      contentCategories.forEach { cat ->
        map[cat.id] = RandomWallpaperCatalog.urlsForCategory(cat, customPoolsByCategory).distinct()
      }
      map
    }

  var selectedByCategory by
    remember(category, initialSelectedUrls, selectedUrlsByCategory, customPoolsByCategory) {
      val initialMap = LinkedHashMap<String, Set<String>>()
      if (!isAutoMode) {
        val poolSet = poolsByCategory[category.id].orEmpty().toSet()
        val validInitial =
          initialSelectedUrls
            ?.filter { poolSet.contains(it) }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: poolSet
        initialMap[category.id] = validInitial
      } else {
        for (cat in contentCategories) {
          val poolSet = poolsByCategory[cat.id].orEmpty().toSet()
          val saved =
            selectedUrlsByCategory[cat.id]
              ?.filter { poolSet.contains(it) }
              ?.toSet()
              ?.takeIf { it.isNotEmpty() }
          initialMap[cat.id] = saved ?: poolSet
        }
      }
      mutableStateOf<Map<String, Set<String>>>(initialMap)
    }

  val displayedEntries: List<GalleryWallpaperEntry> =
    remember(activeCategory, poolsByCategory) {
      poolsByCategory[activeCategory.id].orEmpty().mapIndexed { idx, url ->
        GalleryWallpaperEntry(
          category = activeCategory,
          url = url,
          indexInCategory = idx,
        )
      }
    }

  val activeTotalCount = displayedEntries.size
  val activeSelectedCount =
    displayedEntries.count { entry ->
      selectedByCategory[entry.category.id]?.contains(entry.url) == true
    }

  val totalPages = ((activeTotalCount + WALLPAPERS_PER_PAGE - 1) / WALLPAPERS_PER_PAGE).coerceAtLeast(1)
  var currentPage by remember(activeCategory.id, totalPages) { mutableIntStateOf(0) }
  val safePage = currentPage.coerceIn(0, totalPages - 1)
  val pageStart = safePage * WALLPAPERS_PER_PAGE
  val pageEnd = (pageStart + WALLPAPERS_PER_PAGE).coerceAtMost(activeTotalCount)
  val pageEntries =
    remember(displayedEntries, pageStart, pageEnd) {
      if (pageStart < pageEnd) displayedEntries.subList(pageStart, pageEnd) else emptyList()
    }

  val gridState = rememberLazyGridState()
  val tileRequesters = remember { List(WALLPAPERS_PER_PAGE) { FocusRequester() } }
  val gridBridgeFocusRequester = remember { FocusRequester() }
  val categoryRequesters = remember(contentCategories.size) { List(contentCategories.size) { FocusRequester() } }
  var pendingFocusSlot by remember { mutableIntStateOf(-1) }
  var focusRequestTick by remember { mutableIntStateOf(0) }
  var allowGridBridgeFocus by remember { mutableStateOf(false) }
  var didInitialFocus by remember { mutableStateOf(false) }

  LaunchedEffect(category.id) {
    if (!didInitialFocus) {
      didInitialFocus = true
      delay(100L)
      runCatching { tileRequesters[0].requestFocus() }
    }
  }

  LaunchedEffect(safePage, activeCategory.id) {
    gridState.scrollToItem(0)
  }

  LaunchedEffect(focusRequestTick) {
    if (focusRequestTick > 0 && pendingFocusSlot >= 0) {
      val slot = pendingFocusSlot
      pendingFocusSlot = -1
      withFrameNanos {}
      withFrameNanos {}
      val maxIdx = pageEntries.lastIndex
      if (maxIdx >= 0) {
        val target = slot.coerceIn(0, maxIdx)
        val ok = runCatching { tileRequesters[target].requestFocus() }.isSuccess
        if (!ok) {
          delay(45L)
          runCatching { tileRequesters[target].requestFocus() }
        }
      }
      withFrameNanos {}
      allowGridBridgeFocus = false
    }
  }

  fun requestPageWithFocus(targetPage: Int, slotInPage: Int) {
    val clamped = targetPage.coerceIn(0, totalPages - 1)
    if (clamped == safePage) return
    allowGridBridgeFocus = true
    runCatching { gridBridgeFocusRequester.requestFocus() }
    pendingFocusSlot = slotInPage
    currentPage = clamped
    focusRequestTick++
  }

  fun toggleEntry(entry: GalleryWallpaperEntry) {
    val catId = entry.category.id
    val currentSet = selectedByCategory[catId].orEmpty()
    val isSelected = currentSet.contains(entry.url)
    val nextSet =
      if (isSelected) {
        if (currentSet.size > 1) currentSet - entry.url else currentSet
      } else {
        currentSet + entry.url
      }
    val nextMap = selectedByCategory + (catId to nextSet)
    selectedByCategory = nextMap
    if (!isAutoMode) {
      val fallback = displayedEntries.map { it.url }.toSet()
      onSave(nextMap[category.id].orEmpty().ifEmpty { fallback })
    } else {
      onSaveAutoSelections(nextMap)
    }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 1120.dp)
          .fillMaxWidth(0.95f)
          .fillMaxHeight(0.95f)
          .longPressKeyReleaseShield()
          .testTag("wallpaper_gallery_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Compact Top Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = if (isAutoMode) "${category.label} • ${activeCategory.label}" else category.label,
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = colors.glowAccent.copy(alpha = 0.18f),
              border = BorderStroke(1.dp, colors.glowAccent.copy(alpha = 0.55f)),
            ) {
              Text(
                text = "Выбрано $activeSelectedCount из $activeTotalCount",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp),
              )
            }
          }

          Spacer(modifier = Modifier.width(12.dp))

          Row(
            modifier =
              Modifier.focusGroup()
                .focusProperties { canFocus = !allowGridBridgeFocus },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isAutoMode) {
              WallpaperHoldRefreshButton(
                isRefreshing = isRefreshing,
                onRefreshConfirmed = { onRefreshCategory(activeCategory.id) },
                label = "Обновить (5с)",
                compact = true,
                modifier = Modifier.testTag("wallpaper_gallery_refresh_${activeCategory.id}"),
              )
            }
            GalleryCompactActionButton(
              icon = Icons.Rounded.DoneAll,
              label = "Все",
              onClick = {
                val allInCat = displayedEntries.map { it.url }.toSet()
                val nextMap = selectedByCategory + (activeCategory.id to allInCat)
                selectedByCategory = nextMap
                if (!isAutoMode) {
                  onSave(allInCat)
                } else {
                  onSaveAutoSelections(nextMap)
                }
              },
              modifier = Modifier.testTag("wallpaper_gallery_select_all"),
            )
            GalleryCompactActionButton(
              icon = Icons.Rounded.RemoveDone,
              label = "Снять",
              onClick = {
                val first = displayedEntries.firstOrNull()?.url
                val minimal = if (first != null) setOf(first) else emptySet()
                val nextMap = selectedByCategory + (activeCategory.id to minimal)
                selectedByCategory = nextMap
                if (!isAutoMode) {
                  val fallback = displayedEntries.map { it.url }.toSet()
                  onSave(minimal.ifEmpty { fallback })
                } else {
                  onSaveAutoSelections(nextMap)
                }
              },
              modifier = Modifier.testTag("wallpaper_gallery_clear_all"),
            )
          }
        }

        HorizontalDivider(color = colors.borderSubtle)

        // Paginated Grid (5x4 = max 20 wallpapers per page) + Right-Center Vertical Dot Indicator
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          // Invisible focus bridge holds focus during page swaps so D-pad focus never leaps to header actions.
          Box(
            modifier =
              Modifier.size(1.dp)
                .align(Alignment.TopStart)
                .focusRequester(gridBridgeFocusRequester)
                .focusProperties { canFocus = allowGridBridgeFocus }
                .focusable()
          )
          val columns = if (maxWidth < 680.dp) 4 else 5
          val rightPad = if (totalPages > 1) 44.dp else 24.dp
          val gridSpacing = 8.dp
          val topBottomPad = 8.dp
          val availWidth = (maxWidth - 24.dp - rightPad - gridSpacing * (columns - 1)).coerceAtLeast(120.dp)
          val tileWidth = availWidth / columns
          val availHeight = (maxHeight - topBottomPad * 2 - gridSpacing * 3).coerceAtLeast(120.dp)
          val targetTileHeight = availHeight / 4f
          val tileAspectRatio = (tileWidth / targetTileHeight).coerceIn(1.70f, 2.25f)
          LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 24.dp, end = rightPad, top = topBottomPad, bottom = topBottomPad),
            horizontalArrangement = Arrangement.spacedBy(gridSpacing),
            verticalArrangement = Arrangement.spacedBy(gridSpacing),
            modifier = Modifier.fillMaxSize().testTag("wallpaper_gallery_grid"),
          ) {
            itemsIndexed(
              items = pageEntries,
              key = { _, entry -> "${entry.category.id}:${entry.url}" },
            ) { localIdx, entry ->
              val isSelected = selectedByCategory[entry.category.id]?.contains(entry.url) == true
              val fallbackBrush =
                remember(entry.category) { categoryFallbackBrush(entry.category) }
              val row = localIdx / columns
              val col = localIdx % columns
              val totalRowsOnPage = ((pageEntries.size + columns - 1) / columns).coerceAtLeast(1)
              val isBottomRowInCol = localIdx + columns >= pageEntries.size

              WallpaperGalleryTile(
                index = entry.indexInCategory,
                url = entry.url,
                selected = isSelected,
                fallbackBrush = fallbackBrush,
                aspectRatio = tileAspectRatio,
                onToggle = { toggleEntry(entry) },
                modifier =
                  Modifier.testTag(
                    "wallpaper_gallery_item_${entry.category.id}_${entry.indexInCategory}"
                  )
                    .focusRequester(tileRequesters[localIdx])
                    .focusProperties {
                      up = if (row == 0 && safePage > 0) FocusRequester.Cancel else FocusRequester.Default
                    }
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                      when (keyEvent.key) {
                        Key.DirectionDown -> {
                          if (isBottomRowInCol) {
                            if (safePage < totalPages - 1) {
                              val nextStart = (safePage + 1) * WALLPAPERS_PER_PAGE
                              val nextCount = (activeTotalCount - nextStart).coerceAtLeast(1)
                              val targetSlot = col.coerceAtMost(nextCount - 1)
                              requestPageWithFocus(safePage + 1, targetSlot)
                              true
                            } else if (isAutoMode) {
                              val activeCatIdx =
                                contentCategories.indexOf(activeCategory).coerceAtLeast(0)
                              runCatching { categoryRequesters[activeCatIdx].requestFocus() }
                              true
                            } else {
                              row == totalRowsOnPage - 1
                            }
                          } else {
                            false
                          }
                        }
                        Key.DirectionUp -> {
                          if (row == 0 && safePage > 0) {
                            val prevCount = WALLPAPERS_PER_PAGE.coerceAtMost(activeTotalCount)
                            val prevLastRow = (prevCount - 1) / columns
                            val candidate = prevLastRow * columns + col
                            val targetSlot = candidate.coerceAtMost(prevCount - 1)
                            requestPageWithFocus(safePage - 1, targetSlot)
                            true
                          } else {
                            false
                          }
                        }
                        else -> false
                      }
                    },
              )
            }
          }

          if (totalPages > 1) {
            VerticalGalleryPageIndicator(
              activePage = safePage,
              pageCount = totalPages,
              onSelectPage = { p -> requestPageWithFocus(p, 0) },
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .padding(end = 10.dp)
                  .testTag("wallpaper_gallery_page_indicator"),
            )
          }
        }

        // Minimal Bottom Category Selector in Auto mode (replaces pagination buttons)
        if (isAutoMode) {
          HorizontalDivider(color = colors.borderSubtle)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            contentCategories.forEachIndexed { idx, cat ->
              val pool = poolsByCategory[cat.id].orEmpty()
              val selSet = selectedByCategory[cat.id].orEmpty()
              val selCount = pool.count { selSet.contains(it) }
              val isActiveCat = cat == activeCategory
              GalleryCategoryPill(
                label = "${cat.label} ($selCount/${pool.size})",
                accentHex = cat.previewMidHex,
                selected = isActiveCat,
                onClick = {
                  if (activeAutoCategory != cat) {
                    allowGridBridgeFocus = true
                    runCatching { gridBridgeFocusRequester.requestFocus() }
                    pendingFocusSlot = 0
                    activeAutoCategory = cat
                    currentPage = 0
                    focusRequestTick++
                  }
                },
                modifier =
                  Modifier.focusRequester(categoryRequesters[idx])
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionUp) {
                        if (pageEntries.isNotEmpty()) {
                          runCatching { tileRequesters[0].requestFocus() }
                        }
                        true
                      } else {
                        false
                      }
                    }
                    .testTag("wallpaper_gallery_cat_${cat.id}"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VerticalGalleryPageIndicator(
  activePage: Int,
  pageCount: Int,
  onSelectPage: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerShape = RoundedCornerShape(999.dp)
  Column(
    modifier =
      modifier
        .clip(containerShape)
        .background(Color.White.copy(alpha = 0.08f))
        .border(1.dp, Color.White.copy(alpha = 0.14f), containerShape)
        .padding(horizontal = 6.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    repeat(pageCount) { index ->
      val isActive = index == activePage
      val dotColor by
        animateColorAsState(
          targetValue =
            if (isActive) Color(0xFF22C55E) else Color(0xFF9CA3AF).copy(alpha = 0.45f),
          animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
          label = "wp_page_dot_color_$index",
        )
      val dotSize by
        animateDpAsState(
          targetValue = if (isActive) 10.dp else 8.dp,
          animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
          label = "wp_page_dot_size_$index",
        )
      Box(
        modifier =
          Modifier.size(dotSize)
            .clip(CircleShape)
            .background(dotColor)
            .then(
              if (isActive) {
                Modifier.border(1.dp, Color(0xFF86EFAC).copy(alpha = 0.78f), CircleShape)
              } else {
                Modifier
              }
            )
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectPage(index) }
            .testTag("wallpaper_gallery_page_dot_$index"),
      )
    }
  }
}

@Composable
private fun GalleryCategoryPill(
  label: String,
  accentHex: Long,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(999.dp) }
  val bgColor =
    when {
      active -> Color(0xFFF1F5F9)
      selected -> colors.glowAccent.copy(alpha = 0.22f)
      else -> Color.White.copy(alpha = 0.06f)
    }
  val borderColor =
    when {
      active -> Color.White
      selected -> colors.glowAccent.copy(alpha = 0.78f)
      else -> Color.White.copy(alpha = 0.14f)
    }
  val textColor =
    when {
      active -> Color(0xFF0F172A)
      selected -> Color.White
      else -> colors.textSecondary
    }
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.04f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "wp_cat_pill_scale",
    )

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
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
      modifier =
        Modifier.height(36.dp)
          .clip(shape)
          .background(bgColor, shape)
          .border(width = if (active || selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
          .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Box(
        modifier =
          Modifier.size(8.dp)
            .clip(CircleShape)
            .background(Color(accentHex))
      )
      Text(
        text = label,
        color = textColor,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
      )
    }
  }
}

private fun categoryFallbackBrush(category: MacOsRandomWallpaperCategory): Brush =
  Brush.linearGradient(
    listOf(
      Color(category.previewTopHex),
      Color(category.previewMidHex),
      Color(category.previewBottomHex),
    )
  )

@Composable
private fun GalleryCompactActionButton(
  icon: ImageVector,
  label: String,
  primary: Boolean = false,
  enabled: Boolean = true,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = (isFocused || isHovered) && enabled
  val pillShape = remember { RoundedCornerShape(10.dp) }

  val bgColor =
    when {
      !enabled -> Color.White.copy(alpha = 0.04f)
      active -> Color(0xFFF1F5F9)
      primary -> colors.glowAccent.copy(alpha = 0.24f)
      else -> Color.White.copy(alpha = 0.09f)
    }
  val borderColor =
    when {
      !enabled -> Color.White.copy(alpha = 0.08f)
      active -> Color.White
      primary -> colors.glowAccent
      else -> Color.White.copy(alpha = 0.20f)
    }
  val fgColor =
    when {
      !enabled -> Color.White.copy(alpha = 0.36f)
      active -> Color(0xFF0F172A)
      else -> Color.White
    }

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label, enabled) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> if (enabled) isHovered = true
                PointerEventType.Exit -> isHovered = false
                else -> Unit
              }
            }
          }
        }
        .clickable(
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier =
        Modifier.height(34.dp)
          .clip(pillShape)
          .background(bgColor, pillShape)
          .border(if (active || primary) 1.5.dp else 1.dp, borderColor, pillShape)
          .padding(horizontal = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = fgColor,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        color = fgColor,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (active || primary) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun WallpaperGalleryTile(
  index: Int,
  url: String,
  selected: Boolean,
  fallbackBrush: Brush,
  aspectRatio: Float = 16f / 9f,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scaleState by
    animateFloatAsState(
      targetValue = if (active) 1.04f else 1f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "wp_gallery_scale",
    )
  val shape = remember { RoundedCornerShape(14.dp) }
  val thumbUrl = remember(url) { RandomWallpaperCatalog.thumbnailUrl(url) }

  val bitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = thumbUrl) {
      value =
        withContext(Dispatchers.IO) {
          runCatching {
            val req =
              ImageRequest.Builder(context.applicationContext)
                .data(thumbUrl)
                .diskCacheKey("wp_thumb_$thumbUrl")
                .memoryCacheKey("wp_thumb_$thumbUrl")
                .size(480, 270)
                .scale(Scale.FILL)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .allowHardware(false)
                .crossfade(false)
                .build()
            val res = ViturImageLoader.get(context).execute(req)
            if (res is SuccessResult) {
              (res.drawable as? android.graphics.drawable.BitmapDrawable)
                ?.bitmap
                ?.takeIf { !it.isRecycled }
                ?.asImageBitmap()
            } else {
              null
            }
          }.getOrNull()
        }
    }

  val borderColor =
    when {
      active -> Color.White
      selected -> colors.glowAccent
      else -> Color.White.copy(alpha = 0.14f)
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .aspectRatio(aspectRatio)
        .defaultMinSize(minHeight = 48.dp)
        .graphicsLayer {
          scaleX = scaleState
          scaleY = scaleState
        }
        .clip(shape)
        .background(fallbackBrush)
        .border(
          width = if (active) 2.5.dp else if (selected) 2.dp else 1.dp,
          color = borderColor,
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(url) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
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
          onClick = onToggle,
        ),
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap!!,
        contentDescription = "Обои ${index + 1}",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().alpha(if (selected) 1f else 0.36f),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxSize().background(fallbackBrush).alpha(if (selected) 0.9f else 0.36f)
      )
    }

    // Bottom subtle index pill
    Box(
      modifier =
        Modifier.align(Alignment.BottomStart)
          .padding(7.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(Color.Black.copy(alpha = 0.62f))
          .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
      Text(
        text = "#${index + 1}",
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    // Corner checkbox indicator
    Box(
      modifier =
        Modifier.align(Alignment.TopEnd)
          .padding(7.dp)
          .size(26.dp)
          .clip(CircleShape)
          .background(
            if (selected) colors.glowAccent else Color.Black.copy(alpha = 0.56f)
          )
          .border(
            width = 1.5.dp,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = "Выбрано",
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}
