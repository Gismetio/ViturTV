package com.example.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.model.MacOsLiveWallpaper
import com.example.model.MacOsRandomWallpaperCategory
import com.example.model.MacOsStaticWallpaper
import com.example.model.MacOsWallpaperMode
import com.example.model.RandomWallpaperCatalog
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WallpaperDialog(
  currentModeId: String,
  currentStaticId: String,
  currentLiveId: String = "aurora",
  currentRandomCategoryId: String = "auto",
  selectedUrlsByCategory: Map<String, Set<String>> = emptyMap(),
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  isRefreshingRandomWallpapers: Boolean = false,
  onSelectMode: (String) -> Unit,
  onSelectStaticPreset: (String) -> Unit,
  onSelectLivePreset: (String) -> Unit = {},
  onSelectRandomCategory: (String) -> Unit = {},
  onSaveCategorySelection: (String, Set<String>) -> Unit = { _, _ -> },
  onSaveAutoCategorySelections: (Map<String, Set<String>>) -> Unit = {},
  onRefreshRandomWallpapers: () -> Unit = {},
  onRefreshCategory: (String) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val activeMode = remember(currentModeId) { MacOsWallpaperMode.fromId(currentModeId) }
  val activeStatic = remember(currentStaticId) { MacOsStaticWallpaper.fromId(currentStaticId) }
  val activeLive = remember(currentLiveId) { MacOsLiveWallpaper.fromId(currentLiveId) }
  val activeRandomCategory =
    remember(currentRandomCategoryId) {
      MacOsRandomWallpaperCategory.fromId(currentRandomCategoryId)
    }
  var galleryCategory by remember { mutableStateOf<MacOsRandomWallpaperCategory?>(null) }
  var pendingRestoreCategory by remember { mutableStateOf<MacOsRandomWallpaperCategory?>(null) }
  var didInitialFocus by remember { mutableStateOf(false) }
  val initialFocus = remember { FocusRequester() }
  val categoryFocusRequesters =
    remember { MacOsRandomWallpaperCategory.entries.associateWith { FocusRequester() } }
  val dialogScrollState = rememberScrollState()

  LaunchedEffect(galleryCategory) {
    if (galleryCategory != null) return@LaunchedEffect
    val restoreCat = pendingRestoreCategory
    if (restoreCat != null) {
      val requester = categoryFocusRequesters[restoreCat]
      if (requester != null) {
        repeat(8) { attempt ->
          withFrameNanos {}
          if (attempt > 0) delay(35L)
          if (runCatching { requester.requestFocus() }.isSuccess) {
            pendingRestoreCategory = null
            return@LaunchedEffect
          }
        }
      }
      pendingRestoreCategory = null
    } else if (!didInitialFocus) {
      didInitialFocus = true
      delay(80L)
      runCatching { initialFocus.requestFocus() }
    }
  }

  val activeGallery = galleryCategory
  if (activeGallery != null) {
    RandomWallpaperGalleryDialog(
      category = activeGallery,
      initialSelectedUrls = selectedUrlsByCategory[activeGallery.id],
      selectedUrlsByCategory = selectedUrlsByCategory,
      customPoolsByCategory = customPoolsByCategory,
      isRefreshing = isRefreshingRandomWallpapers,
      onRefreshCategory = onRefreshCategory,
      onSave = { selectedSet ->
        onSaveCategorySelection(activeGallery.id, selectedSet)
      },
      onSaveAutoSelections = { updatedByCat ->
        onSaveAutoCategorySelections(updatedByCat)
      },
      onDismiss = {
        pendingRestoreCategory = activeGallery
        galleryCategory = null
      },
    )
    return
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 760.dp)
          .fillMaxWidth(0.92f)
          .heightIn(max = 600.dp)
          .testTag("wallpaper_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(dialogScrollState)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.glowAccent.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Wallpaper,
                contentDescription = "Обои",
                tint = colors.glowAccent,
                modifier = Modifier.size(22.dp),
              )
            }
            Text(
              text = "Обои экрана",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          if (activeMode == MacOsWallpaperMode.AMBIENT) {
            Spacer(modifier = Modifier.width(12.dp))
            WallpaperHoldRefreshButton(
              isRefreshing = isRefreshingRandomWallpapers,
              onRefreshConfirmed = onRefreshRandomWallpapers,
              modifier = Modifier.testTag("wallpaper_refresh_button"),
            )
          }
        }

        HorizontalDivider(color = colors.borderSubtle)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          MacOsWallpaperMode.entries.forEachIndexed { idx, mode ->
            val icon =
              when (mode) {
                MacOsWallpaperMode.STATIC -> Icons.Rounded.Wallpaper
                MacOsWallpaperMode.AMBIENT -> Icons.Rounded.Collections
                MacOsWallpaperMode.LIVE -> Icons.Rounded.AutoAwesome
              }
            WallpaperModeRow(
              icon = icon,
              title = mode.label,
              description = mode.description,
              selected = mode == activeMode,
              onClick = { onSelectMode(mode.id) },
              modifier =
                Modifier.testTag("wallpaper_mode_${mode.id}")
                  .then(if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier),
            )
          }
        }

        when (activeMode) {
          MacOsWallpaperMode.STATIC -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Цвет статических обоев",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MacOsStaticWallpaper.entries.forEach { preset ->
                  StaticWallpaperPresetCard(
                    preset = preset,
                    selected = preset == activeStatic,
                    onClick = { onSelectStaticPreset(preset.id) },
                    modifier = Modifier.weight(1f).testTag("wallpaper_preset_${preset.id}"),
                  )
                }
              }
            }
          }
          MacOsWallpaperMode.LIVE -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Стиль живых обоев",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MacOsLiveWallpaper.entries.forEach { preset ->
                  LiveWallpaperPresetCard(
                    preset = preset,
                    selected = preset == activeLive,
                    onClick = { onSelectLivePreset(preset.id) },
                    modifier = Modifier.weight(1f).testTag("wallpaper_live_preset_${preset.id}"),
                  )
                }
              }
            }
          }
          MacOsWallpaperMode.AMBIENT -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Категория рандомных обоев",
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                MacOsRandomWallpaperCategory.entries.forEach { category ->
                  val isAuto = category == MacOsRandomWallpaperCategory.AUTO
                  val poolUrls =
                    RandomWallpaperCatalog.urlsForCategory(category, customPoolsByCategory)
                  val validSelectedCount =
                    if (isAuto) {
                      val hasAnyFilter =
                        MacOsRandomWallpaperCategory.contentCategories.any { c ->
                          val cPool = RandomWallpaperCatalog.urlsForCategory(c, customPoolsByCategory)
                          val cSel =
                            selectedUrlsByCategory[c.id]?.filter { cPool.contains(it) }.orEmpty()
                          cSel.isNotEmpty() && cSel.size < cPool.size
                        }
                      if (!hasAnyFilter) {
                        null
                      } else {
                        MacOsRandomWallpaperCategory.contentCategories.sumOf { c ->
                          val cPool = RandomWallpaperCatalog.urlsForCategory(c, customPoolsByCategory)
                          val cSel =
                            selectedUrlsByCategory[c.id]?.filter { cPool.contains(it) }.orEmpty()
                          if (cSel.isNotEmpty()) cSel.size else cPool.size
                        }
                      }
                    } else {
                      selectedUrlsByCategory[category.id]
                        ?.count { poolUrls.contains(it) }
                        ?.takeIf { it > 0 && it < poolUrls.size }
                    }
                  RandomWallpaperCategoryCard(
                    category = category,
                    selected = category == activeRandomCategory,
                    selectedPhotoCount = validSelectedCount,
                    totalPhotoCount = poolUrls.size.coerceAtLeast(1),
                    allowLongHoldGallery = true,
                    onClick = { onSelectRandomCategory(category.id) },
                    onLongHoldOpenGallery = { galleryCategory = category },
                    modifier =
                      Modifier.weight(1f)
                        .focusRequester(categoryFocusRequesters.getValue(category))
                        .testTag("wallpaper_random_category_${category.id}"),
                  )
                }
              }
              Text(
                text =
                  "Удерживайте OK на любой категории 5 сек. для выбора фото • Для полного обновления удерживайте «Обновить» 5 сек.",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WallpaperModeRow(
  icon: ImageVector,
  title: String,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val bgColor =
    when {
      active -> Color(0xFFEEF2F7)
      selected -> colors.glowAccent.copy(alpha = 0.16f)
      else -> Color(0xFF1A2130)
    }
  val borderColor =
    when {
      active -> Color.White
      selected -> colors.glowAccent
      else -> Color.White.copy(alpha = 0.10f)
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 58.dp)
        .background(bgColor, shape)
        .border(if (active || selected) 1.5.dp else 1.dp, borderColor, shape)
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(title) {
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
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (active) Color(0xFF0F172A) else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.85f),
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = if (active) Color(0xFF0F172A) else colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = description,
          color = if (active) Color(0xFF475569) else colors.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (selected) {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(CircleShape)
              .background(if (active) Color(0xFF0F172A) else colors.glowAccent),
          contentAlignment = Alignment.Center,
        ) {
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
}

@Composable
private fun StaticWallpaperPresetCard(
  preset: MacOsStaticWallpaper,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val previewBrush =
    remember(preset) {
      Brush.verticalGradient(
        listOf(Color(preset.topHex), Color(preset.midHex), Color(preset.glowHex), Color(preset.bottomHex))
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .background(if (active) Color(0xFFEEF2F7) else Color(0xFF1A2130), shape)
        .border(
          width = if (active || selected) 2.dp else 1.dp,
          color = if (active) Color.White else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(preset.id) {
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
        )
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(previewBrush),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = preset.label,
      color = if (active) Color(0xFF0F172A) else Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun LiveWallpaperPresetCard(
  preset: MacOsLiveWallpaper,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val previewBrush =
    remember(preset) {
      Brush.linearGradient(
        listOf(
          Color(preset.baseHex),
          Color(preset.wave1Hex),
          Color(preset.ribbonHex),
          Color(preset.wave2Hex),
        )
      )
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .background(if (active) Color(0xFFEEF2F7) else Color(0xFF1A2130), shape)
        .border(
          width = if (active || selected) 2.dp else 1.dp,
          color = if (active) Color.White else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(preset.id) {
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
        )
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(previewBrush),
      contentAlignment = Alignment.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = preset.label,
      color = if (active) Color(0xFF0F172A) else Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
internal fun WallpaperHoldRefreshButton(
  isRefreshing: Boolean,
  onRefreshConfirmed: () -> Unit,
  modifier: Modifier = Modifier,
  label: String = "Обновить (5с)",
  compact: Boolean = false,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scope = rememberCoroutineScope()
  val holdProgress = remember { Animatable(0f) }
  var holdJob by remember { mutableStateOf<Job?>(null) }
  var holding by remember { mutableStateOf(false) }

  fun cancelHold() {
    holdJob?.cancel()
    holdJob = null
    holding = false
    scope.launch { holdProgress.snapTo(0f) }
  }

  fun startHold() {
    if (isRefreshing || holding) return
    holding = true
    holdJob?.cancel()
    holdJob =
      scope.launch {
        holdProgress.snapTo(0f)
        holdProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 5_000, easing = LinearEasing),
        )
        holding = false
        holdProgress.snapTo(0f)
        onRefreshConfirmed()
      }
  }

  val shape = remember(compact) { RoundedCornerShape(if (compact) 10.dp else 14.dp) }
  val bgColor =
    when {
      active -> Color(0xFFEEF2F7)
      compact -> Color.White.copy(alpha = 0.09f)
      else -> Color(0xFF1F2736)
    }
  val borderColor =
    when {
      holding -> colors.glowAccent
      active -> Color.White
      compact -> Color.White.copy(alpha = 0.20f)
      else -> Color.White.copy(alpha = 0.18f)
    }
  val contentColor = if (active) Color(0xFF0F172A) else Color.White

  Box(
    modifier =
      modifier
        .defaultMinSize(minWidth = if (compact) 128.dp else 148.dp, minHeight = 48.dp)
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) cancelHold()
        }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          if (!isSelect) return@onPreviewKeyEvent false
          when (keyEvent.type) {
            KeyEventType.KeyDown -> {
              if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                startHold()
              }
              true
            }
            KeyEventType.KeyUp -> {
              cancelHold()
              true
            }
            else -> false
          }
        }
        .pointerInput(isRefreshing) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> {
                  isHovered = false
                  cancelHold()
                }
                PointerEventType.Press -> startHold()
                PointerEventType.Release -> cancelHold()
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { /* Requires 5-second hold */ },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .then(if (compact) Modifier.height(34.dp) else Modifier.height(48.dp))
          .clip(shape)
          .background(bgColor, shape)
          .border(if (active || holding) if (compact) 1.5.dp else 2.dp else 1.dp, borderColor, shape),
      contentAlignment = Alignment.Center,
    ) {
      if (holdProgress.value > 0f) {
        Box(modifier = Modifier.matchParentSize()) {
          Box(
            modifier =
              Modifier.fillMaxWidth(holdProgress.value.coerceIn(0f, 1f))
                .height(if (compact) 34.dp else 48.dp)
                .background(
                  if (active) colors.glowAccent.copy(alpha = 0.35f)
                  else colors.glowAccent.copy(alpha = 0.58f)
                )
          )
        }
      }
      Row(
        modifier = Modifier.padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 0.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = "Удерживайте 5 секунд для обновления обоев",
          tint = contentColor,
          modifier = Modifier.size(if (compact) 15.dp else 18.dp),
        )
        Text(
          text =
            when {
              isRefreshing -> "Обновляем..."
              holding -> "Удерж. ${(holdProgress.value * 100).toInt()}%"
              else -> label
            },
          color = contentColor,
          style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun RandomWallpaperCategoryCard(
  category: MacOsRandomWallpaperCategory,
  selected: Boolean,
  selectedPhotoCount: Int?,
  totalPhotoCount: Int = 30,
  allowLongHoldGallery: Boolean = true,
  onClick: () -> Unit,
  onLongHoldOpenGallery: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val shape = remember { RoundedCornerShape(14.dp) }
  val scope = rememberCoroutineScope()
  val holdProgress = remember { Animatable(0f) }
  var holdJob by remember { mutableStateOf<Job?>(null) }
  var holdingSelect by remember { mutableStateOf(false) }
  var longHoldFired by remember { mutableStateOf(false) }

  fun cancelHold() {
    holdJob?.cancel()
    holdJob = null
    holdingSelect = false
    scope.launch { holdProgress.snapTo(0f) }
  }

  fun startHold() {
    if (!allowLongHoldGallery || holdingSelect) return
    holdingSelect = true
    longHoldFired = false
    holdJob?.cancel()
    holdJob =
      scope.launch {
        holdProgress.snapTo(0f)
        holdProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 5_000, easing = LinearEasing),
        )
        longHoldFired = true
        holdingSelect = false
        holdProgress.snapTo(0f)
        onLongHoldOpenGallery()
      }
  }

  val previewBrush =
    remember(category) {
      Brush.linearGradient(
        listOf(
          Color(category.previewTopHex),
          Color(category.previewMidHex),
          Color(category.previewBottomHex),
        )
      )
    }
  val icon =
    when (category) {
      MacOsRandomWallpaperCategory.NATURE -> Icons.Rounded.Terrain
      MacOsRandomWallpaperCategory.SPACE -> Icons.Rounded.RocketLaunch
      MacOsRandomWallpaperCategory.ABSTRACT -> Icons.Rounded.BlurOn
      MacOsRandomWallpaperCategory.CARS -> Icons.Rounded.DirectionsCar
      MacOsRandomWallpaperCategory.AUTO -> Icons.Rounded.Shuffle
    }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .background(if (active) Color(0xFFEEF2F7) else Color(0xFF1A2130), shape)
        .border(
          width = if (active || selected) 2.dp else 1.dp,
          color = if (active) Color.White else if (selected) colors.glowAccent else Color.White.copy(alpha = 0.12f),
          shape = shape,
        )
        .onFocusChanged {
          isFocused = it.isFocused
          if (!it.isFocused) cancelHold()
        }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          if (!isSelect) return@onPreviewKeyEvent false
          when (keyEvent.type) {
            KeyEventType.KeyDown -> {
              if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                startHold()
              }
              true
            }
            KeyEventType.KeyUp -> {
              val fired = longHoldFired
              cancelHold()
              longHoldFired = false
              if (!fired) onClick()
              true
            }
            else -> false
          }
        }
        .pointerInput(category.id) {
          awaitPointerEventScope {
            while (true) {
              when (awaitPointerEvent().type) {
                PointerEventType.Enter -> isHovered = true
                PointerEventType.Exit -> {
                  isHovered = false
                  cancelHold()
                }
                PointerEventType.Press -> startHold()
                PointerEventType.Release -> {
                  val fired = longHoldFired
                  cancelHold()
                  if (fired) {
                    // Already opened gallery; reset flag after click consumes
                    scope.launch {
                      delay(120L)
                      longHoldFired = false
                    }
                  }
                }
                else -> Unit
              }
            }
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {
            if (!longHoldFired) onClick()
            longHoldFired = false
          },
        )
        .padding(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(42.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(previewBrush),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (selected) Icons.Rounded.Check else icon,
        contentDescription = category.label,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
      if (selectedPhotoCount != null) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(3.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(Color.Black.copy(alpha = 0.65f))
              .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
          Text(
            text = "$selectedPhotoCount/$totalPhotoCount",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      if (holdProgress.value > 0f) {
        Box(
          modifier =
            Modifier.align(Alignment.BottomStart)
              .fillMaxWidth()
              .height(4.dp)
              .background(Color.Black.copy(alpha = 0.55f))
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(holdProgress.value.coerceIn(0f, 1f))
                .height(4.dp)
                .background(colors.glowAccent)
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (holdProgress.value > 0.05f) "${(holdProgress.value * 100).toInt()}%" else category.label,
      color = if (active) Color(0xFF0F172A) else Color.White,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
