package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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

private const val WALLPAPERS_PER_PAGE = 15

private data class GalleryWallpaperEntry(
  val category: MacOsRandomWallpaperCategory,
  val url: String,
  val indexInCategory: Int,
)

private data class AutoPageSection(
  val category: MacOsRandomWallpaperCategory,
  val entries: List<GalleryWallpaperEntry>,
)

@Composable
fun RandomWallpaperGalleryDialog(
  category: MacOsRandomWallpaperCategory,
  initialSelectedUrls: Set<String>?,
  selectedUrlsByCategory: Map<String, Set<String>> = emptyMap(),
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  onSave: (Set<String>) -> Unit,
  onSaveAutoSelections: (Map<String, Set<String>>) -> Unit = {},
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val colors = ViturTheme.colors
  val isAutoMode = category == MacOsRandomWallpaperCategory.AUTO

  val displayedEntries: List<GalleryWallpaperEntry> =
    remember(category, selectedUrlsByCategory, customPoolsByCategory) {
      if (!isAutoMode) {
        RandomWallpaperCatalog.urlsForCategory(category, customPoolsByCategory)
          .distinct()
          .mapIndexed { idx, url ->
            GalleryWallpaperEntry(
              category = category,
              url = url,
              indexInCategory = idx,
            )
          }
      } else {
        val globallySeen = LinkedHashSet<String>()
        MacOsRandomWallpaperCategory.contentCategories.flatMap { cat ->
          val pool = RandomWallpaperCatalog.urlsForCategory(cat, customPoolsByCategory)
          val savedSet = selectedUrlsByCategory[cat.id]?.filter { pool.contains(it) }?.toSet()
          val activeUrls = if (!savedSet.isNullOrEmpty()) pool.filter { savedSet.contains(it) } else pool
          activeUrls.mapNotNull { url ->
            if (!globallySeen.add(url)) return@mapNotNull null
            GalleryWallpaperEntry(
              category = cat,
              url = url,
              indexInCategory = pool.indexOf(url).coerceAtLeast(0),
            )
          }
        }
      }
    }

  var selectedByCategory by
    remember(category, initialSelectedUrls, selectedUrlsByCategory, customPoolsByCategory) {
      val initialMap = LinkedHashMap<String, Set<String>>()
      if (!isAutoMode) {
        val allSet = displayedEntries.map { it.url }.toSet()
        val validInitial =
          initialSelectedUrls
            ?.filter { allSet.contains(it) }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: allSet
        initialMap[category.id] = validInitial
      } else {
        for (cat in MacOsRandomWallpaperCategory.contentCategories) {
          val catEntries = displayedEntries.filter { it.category == cat }.map { it.url }.toSet()
          if (catEntries.isNotEmpty()) {
            initialMap[cat.id] = catEntries
          }
        }
      }
      mutableStateOf<Map<String, Set<String>>>(initialMap)
    }

  val totalCount = displayedEntries.size
  val totalSelectedCount =
    displayedEntries.count { entry ->
      selectedByCategory[entry.category.id]?.contains(entry.url) == true
    }

  val totalPages = ((totalCount + WALLPAPERS_PER_PAGE - 1) / WALLPAPERS_PER_PAGE).coerceAtLeast(1)
  var currentPage by remember(category.id, totalPages) { mutableIntStateOf(0) }
  val safePage = currentPage.coerceIn(0, totalPages - 1)
  val pageStart = safePage * WALLPAPERS_PER_PAGE
  val pageEnd = (pageStart + WALLPAPERS_PER_PAGE).coerceAtMost(totalCount)
  val pageEntries =
    remember(displayedEntries, pageStart, pageEnd) {
      if (pageStart < pageEnd) displayedEntries.subList(pageStart, pageEnd) else emptyList()
    }

  val autoPageSections =
    remember(isAutoMode, pageEntries) {
      if (!isAutoMode || pageEntries.isEmpty()) {
        emptyList()
      } else {
        val sections = ArrayList<AutoPageSection>()
        var currentCat: MacOsRandomWallpaperCategory? = null
        var currentList = ArrayList<GalleryWallpaperEntry>()
        for (entry in pageEntries) {
          if (entry.category != currentCat) {
            if (currentCat != null && currentList.isNotEmpty()) {
              sections.add(AutoPageSection(currentCat, currentList))
            }
            currentCat = entry.category
            currentList = ArrayList()
          }
          currentList.add(entry)
        }
        if (currentCat != null && currentList.isNotEmpty()) {
          sections.add(AutoPageSection(currentCat, currentList))
        }
        sections
      }
    }

  val gridState = rememberLazyGridState()
  val firstItemFocus = remember { FocusRequester() }

  LaunchedEffect(category.id) {
    delay(100L)
    runCatching { firstItemFocus.requestFocus() }
  }

  LaunchedEffect(safePage) {
    gridState.scrollToItem(0)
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
    selectedByCategory = selectedByCategory + (catId to nextSet)
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 1120.dp)
          .fillMaxWidth(0.95f)
          .fillMaxHeight(0.92f)
          .longPressKeyReleaseShield()
          .testTag("wallpaper_gallery_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF101520),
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
              text = category.label,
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
                text = "Выбрано $totalSelectedCount из $totalCount",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp),
              )
            }
            if (totalPages > 1) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
              ) {
                Text(
                  text = "Стр. ${safePage + 1}/$totalPages",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.width(12.dp))

          Row(
            modifier = Modifier.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GalleryCompactActionButton(
              icon = Icons.Rounded.DoneAll,
              label = "Все",
              onClick = {
                val restored = LinkedHashMap<String, Set<String>>()
                displayedEntries.groupBy { it.category.id }.forEach { (catId, list) ->
                  restored[catId] = list.map { it.url }.toSet()
                }
                selectedByCategory = restored
              },
              modifier = Modifier.testTag("wallpaper_gallery_select_all"),
            )
            GalleryCompactActionButton(
              icon = Icons.Rounded.RemoveDone,
              label = "Снять",
              onClick = {
                val minimal = LinkedHashMap<String, Set<String>>()
                displayedEntries.groupBy { it.category.id }.forEach { (catId, list) ->
                  val first = list.firstOrNull()?.url
                  if (first != null) minimal[catId] = setOf(first)
                }
                selectedByCategory = minimal
              },
              modifier = Modifier.testTag("wallpaper_gallery_clear_all"),
            )
            GalleryCompactActionButton(
              icon = Icons.Rounded.Close,
              label = "Закрыть",
              onClick = onDismiss,
              modifier = Modifier.testTag("wallpaper_gallery_close"),
            )
            GalleryCompactActionButton(
              icon = Icons.Rounded.Save,
              label = "Сохранить",
              primary = true,
              onClick = {
                if (!isAutoMode) {
                  val fallback = displayedEntries.map { it.url }.toSet()
                  val toSave = selectedByCategory[category.id].orEmpty().ifEmpty { fallback }
                  onSave(toSave)
                } else {
                  onSaveAutoSelections(selectedByCategory)
                }
              },
              modifier = Modifier.testTag("wallpaper_gallery_save"),
            )
          }
        }

        HorizontalDivider(color = colors.borderSubtle)

        // Paginated Grid (Strictly max 15 wallpapers per page)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          val columns = if (maxWidth < 680.dp) 3 else 5
          LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().testTag("wallpaper_gallery_grid"),
          ) {
            if (!isAutoMode) {
              itemsIndexed(items = pageEntries, key = { _, entry -> entry.url }) { localIdx, entry ->
                val isSelected = selectedByCategory[entry.category.id]?.contains(entry.url) == true
                val fallbackBrush =
                  remember(entry.category) { categoryFallbackBrush(entry.category) }
                WallpaperGalleryTile(
                  index = entry.indexInCategory,
                  url = entry.url,
                  selected = isSelected,
                  fallbackBrush = fallbackBrush,
                  onToggle = { toggleEntry(entry) },
                  modifier =
                    Modifier.testTag("wallpaper_gallery_item_${entry.indexInCategory}")
                      .then(if (localIdx == 0) Modifier.focusRequester(firstItemFocus) else Modifier),
                )
              }
            } else {
              var emittedFirstOnPage = false
              autoPageSections.forEach { section ->
                val sectionCat = section.category
                val allInCat = displayedEntries.filter { it.category == sectionCat }
                val activeInCat =
                  allInCat.count { selectedByCategory[sectionCat.id]?.contains(it.url) == true }
                item(
                  key = "cat_header_${safePage}_${sectionCat.id}",
                  span = { GridItemSpan(maxLineSpan) },
                ) {
                  GalleryCategorySectionHeader(
                    category = sectionCat,
                    activeCount = activeInCat,
                    totalCount = allInCat.size,
                  )
                }

                itemsIndexed(
                  items = section.entries,
                  key = { _, entry -> "${entry.category.id}:${entry.url}" },
                ) { _, entry ->
                  val isFirstTile = !emittedFirstOnPage
                  if (isFirstTile) emittedFirstOnPage = true
                  val isSelected =
                    selectedByCategory[entry.category.id]?.contains(entry.url) == true
                  val fallbackBrush =
                    remember(entry.category) { categoryFallbackBrush(entry.category) }
                  WallpaperGalleryTile(
                    index = entry.indexInCategory,
                    url = entry.url,
                    selected = isSelected,
                    fallbackBrush = fallbackBrush,
                    onToggle = { toggleEntry(entry) },
                    modifier =
                      Modifier.testTag(
                        "wallpaper_gallery_item_${entry.category.id}_${entry.indexInCategory}"
                      )
                        .then(if (isFirstTile) Modifier.focusRequester(firstItemFocus) else Modifier),
                  )
                }
              }
            }
          }
        }

        // Bottom Pagination Bar
        if (totalPages > 1) {
          HorizontalDivider(color = colors.borderSubtle)
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GalleryCompactActionButton(
              icon = Icons.AutoMirrored.Rounded.NavigateBefore,
              label = "Предыдущая",
              enabled = safePage > 0,
              onClick = { if (safePage > 0) currentPage = safePage - 1 },
              modifier = Modifier.testTag("wallpaper_gallery_prev_page"),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              for (p in 0 until totalPages) {
                val activePage = p == safePage
                Box(
                  modifier =
                    Modifier.minimumInteractiveComponentSize()
                      .clickable { currentPage = p },
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier =
                      Modifier.height(28.dp)
                        .widthIn(min = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                          if (activePage) colors.glowAccent else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                          width = 1.dp,
                          color =
                            if (activePage) Color.White else Color.White.copy(alpha = 0.16f),
                          shape = RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "${p + 1}",
                      color = Color.White,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (activePage) FontWeight.Bold else FontWeight.Medium,
                    )
                  }
                }
              }
            }
            Spacer(modifier = Modifier.width(14.dp))
            GalleryCompactActionButton(
              icon = Icons.AutoMirrored.Rounded.NavigateNext,
              label = "Следующая",
              enabled = safePage < totalPages - 1,
              onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
              modifier = Modifier.testTag("wallpaper_gallery_next_page"),
            )
          }
        }
      }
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
private fun GalleryCategorySectionHeader(
  category: MacOsRandomWallpaperCategory,
  activeCount: Int,
  totalCount: Int,
) {
  val colors = ViturTheme.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(Color.White.copy(alpha = 0.06f))
        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(10.dp)
            .clip(CircleShape)
            .background(Color(category.previewMidHex))
            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
      )
      Text(
        text = category.label,
        color = colors.textPrimary,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }
    Text(
      text = "$activeCount / $totalCount",
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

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
        .aspectRatio(16f / 9f)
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
