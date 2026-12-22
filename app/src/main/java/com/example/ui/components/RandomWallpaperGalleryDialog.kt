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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

@Composable
fun RandomWallpaperGalleryDialog(
  category: MacOsRandomWallpaperCategory,
  initialSelectedUrls: Set<String>?,
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  onSave: (Set<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler(onBack = onDismiss)
  val colors = ViturTheme.colors
  val allUrls =
    remember(category, customPoolsByCategory) {
      RandomWallpaperCatalog.urlsForCategory(category, customPoolsByCategory)
    }
  var selectedUrls by remember(category, initialSelectedUrls) {
    val validInitial =
      initialSelectedUrls
        ?.filter { allUrls.contains(it) }
        ?.toSet()
        ?.takeIf { it.isNotEmpty() }
        ?: allUrls.toSet()
    mutableStateOf(validInitial)
  }
  val firstItemFocus = remember { FocusRequester() }
  val fallbackBrush =
    remember(category) {
      Brush.linearGradient(
        listOf(
          Color(category.previewTopHex),
          Color(category.previewMidHex),
          Color(category.previewBottomHex),
        )
      )
    }

  LaunchedEffect(category.id) {
    delay(100L)
    runCatching { firstItemFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 1120.dp)
          .fillMaxWidth(0.95f)
          .fillMaxHeight(0.90f)
          .longPressKeyReleaseShield()
          .testTag("wallpaper_gallery_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF101520),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Обои: ${category.label}",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = colors.glowAccent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, colors.glowAccent.copy(alpha = 0.6f)),
              ) {
                Text(
                  text = "Выбрано ${selectedUrls.size} из ${allUrls.size}",
                  color = Color.White,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
              }
            }
            Text(
              text = "Нажмите OK на фото, чтобы включить или исключить его из случайного показа",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconPillButton(
              icon = Icons.Rounded.DoneAll,
              label = "Все",
              onClick = { selectedUrls = allUrls.toSet() },
              modifier = Modifier.testTag("wallpaper_gallery_select_all"),
            )
            IconPillButton(
              icon = Icons.Rounded.RemoveDone,
              label = "Снять",
              onClick = {
                selectedUrls = if (selectedUrls.size > 1) setOf(allUrls.first()) else selectedUrls
              },
              modifier = Modifier.testTag("wallpaper_gallery_clear_all"),
            )
            IconPillButton(
              icon = Icons.Rounded.Close,
              label = "Закрыть",
              onClick = onDismiss,
              modifier = Modifier.testTag("wallpaper_gallery_close"),
            )
            DialogPillButton(
              label = "Сохранить",
              icon = Icons.Rounded.Save,
              primary = true,
              onClick = {
                val toSave = selectedUrls.ifEmpty { allUrls.toSet() }
                onSave(toSave)
              },
              modifier = Modifier.testTag("wallpaper_gallery_save"),
            )
          }
        }

        HorizontalDivider(color = colors.borderSubtle)

        // 20-Photo Grid (5x4 on TV, 3 cols on compact)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          val columns = if (maxWidth < 680.dp) 3 else 5
          LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().testTag("wallpaper_gallery_grid"),
          ) {
            itemsIndexed(items = allUrls, key = { _, url -> url }) { idx, url ->
              val isSelected = selectedUrls.contains(url)
              WallpaperGalleryTile(
                index = idx,
                url = url,
                selected = isSelected,
                fallbackBrush = fallbackBrush,
                onToggle = {
                  selectedUrls =
                    if (isSelected) {
                      if (selectedUrls.size > 1) selectedUrls - url else selectedUrls
                    } else {
                      selectedUrls + url
                    }
                },
                modifier =
                  Modifier.testTag("wallpaper_gallery_item_$idx")
                    .then(if (idx == 0) Modifier.focusRequester(firstItemFocus) else Modifier),
              )
            }
          }
        }
      }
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
      targetValue = if (active) 1.05f else 1f,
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
        modifier = Modifier.fillMaxSize().alpha(if (selected) 1f else 0.38f),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxSize().background(fallbackBrush).alpha(if (selected) 0.9f else 0.4f)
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
