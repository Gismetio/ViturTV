package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.BuildConfig
import com.example.audio.NavSoundEvent
import com.example.data.LauncherSettings
import com.example.lockRefreshRateTo60Fps
import com.example.model.AppItem
import com.example.model.AppUpdatePhase
import com.example.model.CameraEntry
import com.example.model.HdmiInputItem
import com.example.model.InputIconType
import com.example.model.PreviewItem
import com.example.model.PreviewSourceOption
import com.example.model.StreamKind
import com.example.model.StreamResolution
import com.example.model.VideoStreamTelemetry
import com.example.ui.theme.ViturTheme
import com.example.ui.theme.ViturThemes
import kotlinx.coroutines.delay

val LocalOnHomeKey = compositionLocalOf<(() -> Unit)?> { null }
val LocalOnNavSound = compositionLocalOf<((NavSoundEvent) -> Unit)?> { null }

@Composable
internal fun ViturDialog(
  onDismissRequest: () -> Unit,
  properties: DialogProperties = DialogProperties(),
  onRawKeyCapture: ((keyCode: Int, scanCode: Int) -> Boolean)? = null,
  onBackKey: (() -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  val onHomeKey = LocalOnHomeKey.current
  val onNavSound = LocalOnNavSound.current
  val latestCapture = androidx.compose.runtime.rememberUpdatedState(onRawKeyCapture)
  val latestOnBackKey = androidx.compose.runtime.rememberUpdatedState(onBackKey)
  val latestOnNavSound = androidx.compose.runtime.rememberUpdatedState(onNavSound)
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = properties,
  ) {
    val view = LocalView.current
    LaunchedEffect(view) {
      (view.parent as? DialogWindowProvider)?.window?.lockRefreshRateTo60Fps(view.context)
    }
    androidx.compose.runtime.DisposableEffect(view) {
      val dialogWindow = (view.parent as? DialogWindowProvider)?.window
      val originalCallback = dialogWindow?.callback
      var consumedUpKeyCode: Int? = null
      if (dialogWindow != null && originalCallback != null) {
        val wrapper =
          object : android.view.Window.Callback by originalCallback {
            override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
              val capture = latestCapture.value
              if (event.action == AndroidKeyEvent.ACTION_UP && consumedUpKeyCode == event.keyCode) {
                consumedUpKeyCode = null
                return true
              }
              val isCancelKey =
                event.keyCode == AndroidKeyEvent.KEYCODE_BACK ||
                  event.keyCode == AndroidKeyEvent.KEYCODE_ESCAPE
              if (isCancelKey) {
                val backHandler = latestOnBackKey.value
                if (backHandler != null) {
                  if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    consumedUpKeyCode = event.keyCode
                    latestOnNavSound.value?.invoke(NavSoundEvent.BACK)
                    backHandler()
                  }
                  return true
                }
              }
              if (capture != null && !isCancelKey) {
                if (event.action == AndroidKeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                  val handled = capture(event.keyCode, event.scanCode)
                  if (handled) {
                    consumedUpKeyCode = event.keyCode
                  }
                }
                return true
              }
              return originalCallback.dispatchKeyEvent(event)
            }
          }
        dialogWindow.callback = wrapper
      }
      onDispose {
        if (dialogWindow != null && originalCallback != null) {
          dialogWindow.callback = originalCallback
        }
      }
    }
    Box(
      modifier =
        Modifier.onPreviewKeyEvent { keyEvent ->
          val native = keyEvent.nativeKeyEvent
          val code = native.keyCode
          val capture = latestCapture.value
          if (capture != null) {
            val isCancelKey =
              code == AndroidKeyEvent.KEYCODE_BACK || code == AndroidKeyEvent.KEYCODE_ESCAPE
            if (!isCancelKey) {
              if (keyEvent.type == KeyEventType.KeyDown && native.repeatCount == 0) {
                capture(code, native.scanCode)
              }
              return@onPreviewKeyEvent true
            }
          }
          if (keyEvent.type == KeyEventType.KeyDown) {
            val soundEvent =
              when (code) {
                AndroidKeyEvent.KEYCODE_DPAD_LEFT,
                AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
                AndroidKeyEvent.KEYCODE_DPAD_UP,
                AndroidKeyEvent.KEYCODE_DPAD_DOWN -> NavSoundEvent.MOVE
                AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                AndroidKeyEvent.KEYCODE_ENTER,
                AndroidKeyEvent.KEYCODE_NUMPAD_ENTER ->
                  if (native.repeatCount == 0) NavSoundEvent.CONFIRM else null
                AndroidKeyEvent.KEYCODE_BACK ->
                  if (native.repeatCount == 0) NavSoundEvent.BACK else null
                else -> null
              }
            if (soundEvent != null) {
              onNavSound?.invoke(soundEvent)
            }
          }
          val isHome = code == AndroidKeyEvent.KEYCODE_HOME
          if (isHome) {
            if (keyEvent.type == KeyEventType.KeyDown && native.repeatCount == 0) {
              onHomeKey?.invoke()
            }
            onHomeKey != null
          } else {
            false
          }
        }
    ) {
      content()
    }
  }
}

@Composable
internal fun Modifier.longPressKeyReleaseShield(): Modifier {
  val openedAtMs = remember { SystemClock.uptimeMillis() }
  var sawFreshKeyDown by remember { mutableStateOf(false) }

  return this.onPreviewKeyEvent { keyEvent ->
    val key = keyEvent.key
    val isSelectKey =
      key == Key.DirectionCenter ||
        key == Key.Enter ||
        key == Key.NumPadEnter ||
        keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
    if (!isSelectKey) return@onPreviewKeyEvent false

    when (keyEvent.type) {
      KeyEventType.KeyDown -> {
        val elapsed = SystemClock.uptimeMillis() - openedAtMs
        if (elapsed < 350L || keyEvent.nativeKeyEvent.repeatCount > 0) {
          true
        } else {
          sawFreshKeyDown = true
          false
        }
      }
      KeyEventType.KeyUp -> {
        if (!sawFreshKeyDown) {
          true
        } else {
          sawFreshKeyDown = false
          false
        }
      }
      else -> false
    }
  }
}

@Composable
fun TileConfigDialog(
  tileApp: AppItem,
  favoriteIds: List<String>,
  availableSources: List<PreviewSourceOption>,
  currentSourceId: String,
  onSelectSource: (PreviewSourceOption) -> Unit,
  onMoveLeft: () -> Unit,
  onMoveRight: () -> Unit,
  onRemove: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val idx = favoriteIds.indexOf(tileApp.id)
  val canMoveLeft = idx > 0
  val canMoveRight = idx in 0 until (favoriteIds.size - 1)
  val canRemove = favoriteIds.size > 1
  val initialFocus = remember { FocusRequester() }

  LaunchedEffect(tileApp.id) {
    delay(260L)
    runCatching { initialFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth(0.88f)
          .longPressKeyReleaseShield()
          .testTag("tile_config_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(width = 76.dp, height = 44.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(1.dp, colors.glowAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            ) {
              AppTileArtwork(app = tileApp, showLabelInside = false, modifier = Modifier.fillMaxSize())
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = tileApp.title,
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (idx >= 0) {
                Text(
                  text = "Позиция ${idx + 1} из ${favoriteIds.size}  •  ${tileApp.categoryLabel}",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.65f))
        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "Расположение на панели",
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TileActionChip(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            label = "Влево",
            enabled = canMoveLeft,
            onClick = onMoveLeft,
            modifier =
              Modifier.weight(1f)
                .then(if (canMoveLeft) Modifier.focusRequester(initialFocus) else Modifier)
                .testTag("tile_move_left"),
          )
          TileActionChip(
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            label = "Вправо",
            enabled = canMoveRight,
            onClick = onMoveRight,
            modifier =
              Modifier.weight(1f)
                .then(if (!canMoveLeft && canMoveRight) Modifier.focusRequester(initialFocus) else Modifier)
                .testTag("tile_move_right"),
          )
          TileActionChip(
            icon = Icons.Rounded.DeleteOutline,
            label = "Убрать",
            enabled = canRemove,
            destructive = true,
            onClick = onRemove,
            modifier =
              Modifier.weight(1f)
                .then(
                  if (!canMoveLeft && !canMoveRight && canRemove) Modifier.focusRequester(initialFocus)
                  else Modifier
                )
                .testTag("tile_remove_button"),
          )
        }

        if (!tileApp.isCamera && availableSources.isNotEmpty()) {
          Spacer(modifier = Modifier.height(18.dp))
          HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.65f))
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = "Источник ленты предпросмотра",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(10.dp))
          val sourceRows = remember(availableSources) { availableSources.chunked(2) }
          Column(
            modifier = Modifier.fillMaxWidth().testTag("tile_feed_modes_row"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            sourceRows.forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowItems.forEach { source ->
                  FeedModeChip(
                    label = source.label,
                    selected = source.id == currentSourceId,
                    onClick = { onSelectSource(source) },
                    modifier = Modifier.weight(1f).testTag("feed_source_${source.id}"),
                  )
                }
                if (rowItems.size == 1 && sourceRows.size > 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FeedModeChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusScale by
    animateFloatAsState(
      targetValue = if (active) 1.03f else 1f,
      animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
      label = "feed_chip_scale",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          active -> Color.White
          selected -> colors.glowAccent.copy(alpha = 0.9f)
          else -> colors.borderSubtle.copy(alpha = 0.85f)
        },
      animationSpec = tween(durationMillis = 100),
      label = "feed_chip_border",
    )
  val bgColor by
    animateColorAsState(
      targetValue =
        when {
          active && selected -> colors.glowAccent.copy(alpha = 0.42f)
          active -> Color.White.copy(alpha = 0.16f)
          selected -> colors.glowAccent.copy(alpha = 0.22f)
          else -> colors.surfaceGlass.copy(alpha = 0.65f)
        },
      animationSpec = tween(durationMillis = 100),
      label = "feed_chip_bg",
    )

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          scaleX = focusScale
          scaleY = focusScale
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
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border =
      BorderStroke(
        width =
          when {
            active -> 2.2.dp
            selected -> 1.6.dp
            else -> 1.dp
          },
        color = borderColor,
      ),
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        color =
          when {
            active || selected -> Color.White
            else -> colors.textSecondary
          },
        style =
          MaterialTheme.typography.labelLarge.copy(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
          ),
        fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(horizontal = if (selected) 32.dp else 14.dp),
      )
      if (selected) {
        Box(
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .padding(end = 10.dp)
              .size(18.dp)
              .clip(CircleShape)
              .background(if (active) Color.White else colors.glowAccent),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Выбрано",
            tint = if (active) Color(0xFF0F172A) else Color.White,
            modifier = Modifier.size(12.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AppContextMenuDialog(
  app: AppItem,
  isFavorite: Boolean,
  availableSources: List<PreviewSourceOption>,
  currentSourceId: String,
  onLaunch: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSelectSource: (PreviewSourceOption) -> Unit,
  onOpenSystemInfo: () -> Unit,
  onUninstall: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val primaryFocus = remember { FocusRequester() }
  LaunchedEffect(app.id) {
    delay(260L)
    runCatching { primaryFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxWidth(0.86f)
          .longPressKeyReleaseShield()
          .testTag("app_context_menu_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(width = 76.dp, height = 44.dp).clip(RoundedCornerShape(10.dp))
            ) {
              AppTileArtwork(app = app, showLabelInside = false, modifier = Modifier.fillMaxSize())
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = app.title,
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = app.categoryLabel,
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(2.dp))

        ContextMenuActionRow(
          icon = Icons.Rounded.PlayArrow,
          label = if (app.isCamera) "Открыть во весь экран" else "Открыть приложение",
          highlighted = true,
          onClick = onLaunch,
          modifier = Modifier.focusRequester(primaryFocus).testTag("ctx_menu_launch"),
        )

        ContextMenuActionRow(
          icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          label = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
          onClick = {
            onToggleFavorite()
            onDismiss()
          },
          modifier = Modifier.testTag("ctx_menu_favorite"),
        )

        if (!app.isCamera && availableSources.isNotEmpty()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Источник ленты предпросмотра:",
            color = colors.textSecondary,
            style = MaterialTheme.typography.titleMedium,
          )
          LazyRow(
            modifier = Modifier.fillMaxWidth().testTag("ctx_menu_sources_row"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(availableSources, key = { it.id }) { source ->
              FeedModeChip(
                label = source.label,
                selected = source.id == currentSourceId,
                onClick = { onSelectSource(source) },
                modifier = Modifier.testTag("ctx_source_${source.id}"),
              )
            }
          }
        }

        if (!app.isCamera) {
          ContextMenuActionRow(
            icon = Icons.Rounded.Info,
            label = "Сведения о приложении",
            onClick = onOpenSystemInfo,
            modifier = Modifier.testTag("ctx_menu_info"),
          )
        }

        if (!app.isCamera && !app.isSystemApp) {
          ContextMenuActionRow(
            icon = Icons.Rounded.DeleteOutline,
            label = "Удалить приложение",
            destructive = true,
            onClick = onUninstall,
            modifier = Modifier.testTag("ctx_menu_uninstall"),
          )
        }
      }
    }
  }
}

@Composable
private fun ContextMenuActionRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  destructive: Boolean = false,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.028f else 1f,
      animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
      label = "ctx_action_scale",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          active && destructive -> Color(0xFFFCA5A5)
          active -> colors.borderFocus
          highlighted -> colors.glowAccent.copy(alpha = 0.65f)
          else -> colors.borderSubtle
        },
      label = "ctx_action_border",
    )
  val accentColor =
    when {
      destructive -> colors.liveRed
      active || highlighted -> colors.glowAccent
      else -> colors.textSecondary
    }
  val bgBrush =
    when {
      active && destructive ->
        Brush.horizontalGradient(listOf(Color(0xFF991B1B), Color(0xFFDC2626)))
      active ->
        Brush.horizontalGradient(listOf(colors.pillGradientStart, colors.pillGradientEnd))
      highlighted ->
        Brush.horizontalGradient(
          listOf(colors.pillGradientStart.copy(alpha = 0.22f), colors.pillGradientEnd.copy(alpha = 0.16f))
        )
      else ->
        Brush.horizontalGradient(listOf(colors.surfaceGlass, colors.surfaceGlass))
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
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
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border = BorderStroke(width = if (active) 2.5.dp else 1.dp, color = borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().background(bgBrush).padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (active || highlighted) {
        Box(
          modifier =
            Modifier.width(4.dp)
              .height(24.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(if (active) Color.White else accentColor)
        )
        Spacer(modifier = Modifier.width(10.dp))
      }
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(
              if (active) Color.White.copy(alpha = 0.20f)
              else accentColor.copy(alpha = 0.14f)
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (active) Color.White else accentColor,
          modifier = Modifier.size(19.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = label,
        color =
          when {
            active -> Color.White
            destructive -> colors.liveRed
            else -> colors.textPrimary
          },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (active || highlighted) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
fun AddFavoriteDialog(
  allApps: List<AppItem>,
  favoriteIds: List<String>,
  onAddApp: (AppItem) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val candidates = remember(allApps, favoriteIds) { allApps.filter { !favoriteIds.contains(it.id) } }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.86f).testTag("add_favorite_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(modifier = Modifier.padding(22.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Добавить в избранное",
            color = colors.textPrimary,
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (candidates.isEmpty()) {
          Text(
            text = "Все доступные приложения и Camera уже добавлены в избранное.",
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodyLarge,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(candidates, key = { it.id }) { candidate ->
              AppPickerRow(
                app = candidate,
                isAlreadyFavorite = false,
                onClick = {
                  onAddApp(candidate)
                  onDismiss()
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppPickerRow(
  app: AppItem,
  isAlreadyFavorite: Boolean,
  onClick: () -> Unit,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.024f else 1f,
      animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
      label = "picker_row_scale",
    )
  val bgBrush =
    if (active) {
      Brush.horizontalGradient(listOf(colors.cardGradientStart, colors.cardGradientEnd))
    } else {
      Brush.horizontalGradient(listOf(colors.surfaceGlass, colors.surfaceGlass))
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .defaultMinSize(minHeight = 56.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused }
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
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .testTag("picker_app_${app.id}"),
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = if (active) 2.5.dp else 1.dp,
        color = if (active) colors.borderFocus else colors.borderSubtle,
      ),
  ) {
    Row(
      modifier = Modifier.background(bgBrush).padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(width = 74.dp, height = 42.dp).clip(RoundedCornerShape(8.dp))
      ) {
        AppTileArtwork(app = app, modifier = Modifier.fillMaxSize())
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = app.title,
          color = if (active) Color.White else colors.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (isAlreadyFavorite) "Уже в избранном (поменять местами)" else app.categoryLabel,
          color = if (active) colors.glowAccent else colors.textMuted,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
        )
      }
      Box(
        modifier =
          Modifier.size(32.dp)
            .clip(CircleShape)
            .background(if (active) colors.activePill else colors.glowAccent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Выбрать",
          tint = if (active) Color.White else colors.glowAccent,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun TileActionChip(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  destructive: Boolean = false,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = (isFocused || isHovered) && enabled
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.03f else 1f,
      animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
      label = "tile_action_scale",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          !enabled -> colors.borderSubtle.copy(alpha = 0.28f)
          active && destructive -> Color(0xFFFCA5A5)
          active -> Color.White
          destructive -> colors.liveRed.copy(alpha = 0.45f)
          else -> colors.borderSubtle.copy(alpha = 0.85f)
        },
      animationSpec = tween(durationMillis = 100),
      label = "tile_action_border",
    )
  val bgColor by
    animateColorAsState(
      targetValue =
        when {
          !enabled -> colors.surfaceGlass.copy(alpha = 0.28f)
          active && destructive -> Color(0xFFDC2626)
          active -> colors.glowAccent.copy(alpha = 0.34f)
          destructive -> Color(0x2AEF4444)
          else -> colors.surfaceGlass.copy(alpha = 0.72f)
        },
      animationSpec = tween(durationMillis = 100),
      label = "tile_action_bg",
    )
  val contentTint =
    when {
      !enabled -> colors.textMuted.copy(alpha = 0.45f)
      active -> Color.White
      destructive -> Color(0xFFF87171)
      else -> colors.textPrimary
    }

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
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
          enabled = enabled,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border =
      BorderStroke(
        width = if (active) 2.2.dp else 1.dp,
        color = borderColor,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (!enabled || active || destructive) contentTint else colors.glowAccent,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        color = contentTint,
        style =
          MaterialTheme.typography.labelLarge.copy(
            platformStyle = PlatformTextStyle(includeFontPadding = false),
          ),
        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SettingsDialog(
  settings: LauncherSettings,
  hasTvListingsPermission: Boolean,
  isDefaultHome: Boolean,
  onRequestTvPermission: () -> Unit,
  onOpenHomeSettings: () -> Unit,
  onPreviewNavSound: (Int) -> Unit = {},
  onSave: (
    showFpsCounter: Boolean,
    muteNavSound: Boolean,
    navSoundVolume: Int,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val activeLayoutTheme = com.example.ui.theme.LocalViturLayoutTheme.current
  val isMacOs = activeLayoutTheme.isMacOsStyle
  var showFpsCounter by remember(settings.showFpsCounter) { mutableStateOf(settings.showFpsCounter) }
  var muteNavSound by remember(settings.muteNavSound) { mutableStateOf(settings.muteNavSound) }
  var navSoundVolume by remember(settings.navSoundVolume) { mutableIntStateOf(settings.navSoundVolume) }

  val initialFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { initialFocus.requestFocus() }
  }
  val cardColor = if (isMacOs) Color(0x88131722) else colors.surfaceGlass
  val cardBorderColor = if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle
  val allPermissionsGranted = isDefaultHome && hasTvListingsPermission
  val statusAccent = if (allPermissionsGranted) Color(0xFF34D399) else colors.glowAccent

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth(0.88f)
          .heightIn(max = 560.dp)
          .testTag("settings_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(colors.glowAccent.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = colors.glowAccent,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "Настройка Vitur",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        SettingToggleRow(
          title = "Счётчик кадров",
          subtitle = "Показывать счётчик FPS в верхнем левом углу экрана",
          checked = showFpsCounter,
          onCheckedChange = {
            showFpsCounter = it
            onSave(it, muteNavSound, navSoundVolume)
          },
          icon = Icons.Rounded.Speed,
          modifier = Modifier.focusRequester(initialFocus).testTag("settings_fps_counter_switch"),
        )

        SettingToggleRow(
          title = "Отключать звук при нажатии",
          subtitle = "Звуковой профиль темы: «${activeLayoutTheme.displayName}»",
          checked = muteNavSound,
          onCheckedChange = {
            muteNavSound = it
            onSave(showFpsCounter, it, navSoundVolume)
          },
          icon = Icons.AutoMirrored.Rounded.VolumeOff,
          modifier = Modifier.testTag("settings_mute_nav_sound_switch"),
        )

        if (!muteNavSound) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = cardColor,
            border = BorderStroke(1.dp, cardBorderColor),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .clip(CircleShape)
                        .background(colors.glowAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                      contentDescription = "Громкость звуков навигации",
                      tint = colors.glowAccent,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  Text(
                    text = "Громкость навигации",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(999.dp),
                  color = colors.glowAccent.copy(alpha = 0.16f),
                  border = BorderStroke(1.dp, colors.glowAccent.copy(alpha = 0.36f)),
                ) {
                  Text(
                    text = "$navSoundVolume%",
                    color = colors.glowAccent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(25, 50, 75, 100).forEach { vol ->
                  PreviewCountChip(
                    count = vol,
                    labelOverride = "$vol%",
                    selected = navSoundVolume == vol,
                    onClick = {
                      navSoundVolume = vol
                      onSave(showFpsCounter, muteNavSound, vol)
                      onPreviewNavSound(vol)
                    },
                    modifier = Modifier.weight(1f).testTag("nav_sound_vol_$vol"),
                  )
                }
              }
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cardColor,
          border = BorderStroke(1.dp, cardBorderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(CircleShape)
                    .background(statusAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Tv,
                  contentDescription = null,
                  tint = statusAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Главный экран и ТВ-каналы",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    when {
                      isDefaultHome && hasTvListingsPermission ->
                        "Доступ к ТВ-каналам активен • Vitur TV выбран главным экраном"
                      hasTvListingsPermission ->
                        "Доступ к ТВ-каналам выдан • Назначьте Vitur TV главным экраном"
                      else ->
                        "Нужен доступ к ТВ-листам SmartTube / LazyMedia и главный экран"
                    },
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (!hasTvListingsPermission) {
                DialogPillButton(
                  label = "Доступ к ТВ-каналам",
                  accentOutline = true,
                  onClick = onRequestTvPermission,
                  modifier = Modifier.weight(1f),
                )
              }
              PermissionStatusPillButton(
                label = "Главный экран Vitur TV",
                allGranted = allPermissionsGranted,
                onClick = {
                  if (isDefaultHome && !hasTvListingsPermission) {
                    onRequestTvPermission()
                  } else {
                    onOpenHomeSettings()
                  }
                },
                modifier = Modifier.weight(1f).testTag("settings_home_status_button"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun WeatherSettingsDialog(
  weatherCity: String,
  showWeatherTab: Boolean,
  animatedWeather: Boolean,
  newYearMode: Boolean,
  onSave: (
    weatherCity: String,
    showWeatherTab: Boolean,
    animatedWeather: Boolean,
    newYearMode: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  var city by remember(weatherCity) { mutableStateOf(weatherCity) }
  var showWeather by remember(showWeatherTab) { mutableStateOf(showWeatherTab) }
  var animated by remember(animatedWeather) { mutableStateOf(animatedWeather) }
  var newYear by remember(newYearMode) { mutableStateOf(newYearMode) }
  var editingCity by remember { mutableStateOf(false) }

  val initialFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { initialFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth(0.88f)
          .heightIn(max = 520.dp)
          .testTag("weather_settings_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(colors.glowAccent.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = colors.glowAccent,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "Прогноз погоды",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        SettingToggleRow(
          title = "Включить прогноз погоды (вкладку)",
          subtitle = "Отображать вкладку «Погода» в верхнем меню (виджет на главном экране остаётся)",
          checked = showWeather,
          onCheckedChange = {
            showWeather = it
            onSave(city, it, animated, newYear)
          },
          icon = Icons.Rounded.Cloud,
          modifier = Modifier.focusRequester(initialFocus).testTag("weather_settings_show_tab_switch"),
        )

        SettingClickableItem(
          title = "Город для погоды",
          value = city,
          hint = "Нажмите OK для ввода города",
          icon = Icons.Rounded.WbSunny,
          onClick = { editingCity = true },
          modifier = Modifier.testTag("weather_settings_city_row"),
        )

        SettingToggleRow(
          title = "Анимированная погода",
          subtitle = "Полноэкранные эффекты дождя, грозы, снега, тумана, облаков и солнца",
          checked = animated,
          onCheckedChange = {
            animated = it
            onSave(city, showWeather, it, newYear)
          },
          icon = Icons.Rounded.AutoAwesome,
          modifier = Modifier.testTag("weather_settings_animated_switch"),
        )

        SettingToggleRow(
          title = "Новогодний режим",
          subtitle = "Снегопад на всех экранах лаунчера, лёгкий снег на блоках и зимняя погода",
          checked = newYear,
          onCheckedChange = {
            newYear = it
            onSave(city, showWeather, animated, it)
          },
          icon = Icons.Rounded.AcUnit,
          modifier = Modifier.testTag("weather_settings_new_year_switch"),
        )
      }
    }
  }

  if (editingCity) {
    TextInputDialog(
      title = "Город для погоды",
      initialValue = city,
      onConfirm = {
        city = it
        editingCity = false
        onSave(it, showWeather, animated, newYear)
      },
      onDismiss = { editingCity = false },
    )
  }
}

@Composable
fun CameraSettingsDialog(
  disableCamera: Boolean,
  cameraInsteadOfCarousel: Boolean,
  selectedCameraCount: Int,
  totalCameraCount: Int,
  hasCustomCameraSelection: Boolean,
  onOpenCameraSelection: () -> Unit,
  onOpenCameraReorder: () -> Unit = {},
  onSave: (disableCamera: Boolean, cameraInsteadOfCarousel: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  var disable by remember(disableCamera) { mutableStateOf(disableCamera) }
  var replaceCarousel by remember(cameraInsteadOfCarousel) { mutableStateOf(cameraInsteadOfCarousel) }
  val initialFocus = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { initialFocus.requestFocus() }
  }

  val selectionSummary =
    when {
      totalCameraCount <= 0 -> "Загрузить список камер"
      !hasCustomCameraSelection -> "Все доступные ($totalCameraCount)"
      selectedCameraCount == 0 -> "Не выбрано (0 из $totalCameraCount)"
      else -> "Выбрано $selectedCameraCount из $totalCameraCount"
    }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxWidth(0.88f)
          .heightIn(max = 520.dp)
          .testTag("camera_settings_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(38.dp)
                  .clip(CircleShape)
                  .background(colors.cameraAccent.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = colors.cameraAccent,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "Настройки камеры",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        SettingClickableItem(
          title = "Выбор камер",
          value = selectionSummary,
          hint = "Сетка 2×2 с перелистыванием страниц и выбором камер для вывода",
          icon = Icons.Rounded.Videocam,
          onClick = onOpenCameraSelection,
          modifier =
            Modifier.focusRequester(initialFocus).testTag("camera_settings_select_cameras_row"),
        )

        SettingClickableItem(
          title = "Порядок камер",
          value =
            if (selectedCameraCount <= 1) "Нужно от 2 камер"
            else "$selectedCameraCount камер • изменить",
          hint = "Перестановка выбранных камер с превью-скриншотами",
          icon = Icons.Rounded.SwapVert,
          onClick = onOpenCameraReorder,
          modifier = Modifier.testTag("camera_settings_reorder_cameras_row"),
        )

        SettingToggleRow(
          title = "Отключить камеру",
          subtitle = "Скрыть виджет и видеопоток камер на главном экране",
          checked = disable,
          onCheckedChange = {
            disable = it
            onSave(it, replaceCarousel)
          },
          icon = Icons.Rounded.Videocam,
          modifier = Modifier.testTag("camera_settings_disable_switch"),
        )

        SettingToggleRow(
          title = "Камера вместо карусели",
          subtitle = "Всегда выводить выбранные камеры на главном экране вместо карусели превью",
          checked = replaceCarousel,
          onCheckedChange = {
            replaceCarousel = it
            onSave(disable, it)
          },
          icon = Icons.Rounded.Tv,
          modifier = Modifier.testTag("camera_settings_replace_carousel_switch"),
        )
      }
    }
  }
}

@Composable
fun CameraSelectionDialog(
  cameras: List<CameraEntry>,
  selectedIds: List<String>,
  isLoading: Boolean,
  errorMessage: String?,
  onToggleCamera: (String) -> Unit,
  onRefresh: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val columns = 2
  val rowsPerPage = 2
  val pageSize = columns * rowsPerPage // 4 cameras per page (2x2 large format)
  val totalPages = ((cameras.size - 1).coerceAtLeast(0) / pageSize) + 1
  var currentPage by remember { mutableIntStateOf(0) }
  if (currentPage >= totalPages) {
    currentPage = (totalPages - 1).coerceAtLeast(0)
  }

  val startIdx = currentPage * pageSize
  val pageCameras = remember(cameras, startIdx) { cameras.drop(startIdx).take(pageSize) }
  val selectedSet = remember(selectedIds) { selectedIds.toSet() }
  val firstTileFocusRequester = remember(currentPage) { FocusRequester() }
  val doneFocusRequester = remember { FocusRequester() }

  var refreshEpoch by remember { mutableIntStateOf(0) }
  val snapshots = remember(refreshEpoch) { mutableStateMapOf<String, ImageBitmap>() }
  val failedCameras = remember(refreshEpoch) { mutableStateMapOf<String, String>() }
  var activeProbeCameraId by remember(currentPage, refreshEpoch) { mutableStateOf<String?>(null) }

  // Seed page cameras from in-memory snapshot cache immediately so revisiting a page is instant
  LaunchedEffect(pageCameras, refreshEpoch) {
    pageCameras.forEach { cam ->
      if (snapshots[cam.id] == null) {
        CameraSnapshotCache.get(cam.streamUrl)?.let { cached ->
          snapshots[cam.id] = cached
        }
      }
    }
  }

  val nextPendingCamera =
    pageCameras.firstOrNull { cam ->
      snapshots[cam.id] == null &&
        CameraSnapshotCache.get(cam.streamUrl) == null &&
        failedCameras[cam.id] == null
    }

  // Probe cameras strictly 1-by-1 with a short teardown gap so low-decoder TV hardware never chokes
  LaunchedEffect(nextPendingCamera?.id, currentPage, refreshEpoch) {
    val targetId = nextPendingCamera?.id
    activeProbeCameraId = null
    if (targetId != null) {
      delay(120L)
      activeProbeCameraId = targetId
    }
  }

  val handleRefresh = remember(onRefresh) {
    {
      CameraSnapshotCache.clear()
      refreshEpoch++
      onRefresh()
    }
  }

  LaunchedEffect(cameras.isEmpty(), isLoading, currentPage) {
    delay(90L)
    if (pageCameras.isNotEmpty()) {
      runCatching { firstTileFocusRequester.requestFocus() }
    } else if (!isLoading) {
      runCatching { doneFocusRequester.requestFocus() }
    }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 960.dp)
          .fillMaxWidth(0.95f)
          .fillMaxHeight(0.92f)
          .heightIn(max = 660.dp)
          .testTag("camera_selection_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Выбор камер",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (cameras.isEmpty()) "Загрузка списка камер из плейлиста"
                else "Выбрано: ${selectedIds.size} из ${cameras.size} • Нажмите OK на камере",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconPillButton(
              icon = Icons.Rounded.Refresh,
              label = "Обновить",
              onClick = handleRefresh,
              modifier = Modifier.testTag("camera_selection_refresh"),
            )
            IconPillButton(
              icon = Icons.Rounded.Check,
              label = "Готово",
              onClick = onDismiss,
              modifier = Modifier.focusRequester(doneFocusRequester).testTag("camera_selection_done"),
            )
          }
        }

        when {
          isLoading && cameras.isEmpty() -> {
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LinearProgressIndicator(
                  color = colors.cameraAccent,
                  trackColor = colors.surfaceGlass,
                  modifier = Modifier.width(240.dp).clip(RoundedCornerShape(4.dp)),
                )
                Text(
                  text = "Загружаем список камер…",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
          cameras.isEmpty() -> {
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = errorMessage ?: "Не удалось загрузить список камер",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.titleMedium,
                )
                DialogPillButton(
                  label = "Повторить",
                  icon = Icons.Rounded.Refresh,
                  primary = true,
                  onClick = handleRefresh,
                  modifier = Modifier.testTag("camera_selection_retry"),
                )
              }
            }
          }
          else -> {
            key(currentPage, refreshEpoch) {
              Column(
                modifier = Modifier.weight(1f).fillMaxWidth().focusGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                for (rowIdx in 0 until rowsPerPage) {
                  Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    for (colIdx in 0 until columns) {
                      val localIndex = rowIdx * columns + colIdx
                      val camera = pageCameras.getOrNull(localIndex)
                      if (camera != null) {
                        val globalIndex = startIdx + localIndex
                        val isFirstOnPage = localIndex == 0
                        val cachedSnapshot =
                          snapshots[camera.id] ?: CameraSnapshotCache.get(camera.streamUrl)
                        CameraSelectionTile(
                          camera = camera,
                          displayIndex = globalIndex + 1,
                          isSelected = camera.id in selectedSet,
                          snapshot = cachedSnapshot,
                          isProbingNow = activeProbeCameraId == camera.id && cachedSnapshot == null,
                          probeError = failedCameras[camera.id],
                          onSnapshotCaptured = { bmp ->
                            CameraSnapshotCache.put(camera.streamUrl, bmp)
                            snapshots[camera.id] = bmp
                            if (activeProbeCameraId == camera.id) {
                              activeProbeCameraId = null
                            }
                          },
                          onProbeFailed = { msg ->
                            failedCameras[camera.id] = msg
                            if (activeProbeCameraId == camera.id) {
                              activeProbeCameraId = null
                            }
                          },
                          onClick = { onToggleCamera(camera.id) },
                          modifier =
                            Modifier.weight(1f)
                              .fillMaxHeight()
                              .then(
                                if (isFirstOnPage) Modifier.focusRequester(firstTileFocusRequester)
                                else Modifier
                              ),
                        )
                      } else {
                        Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                      }
                    }
                  }
                }
              }
            }

            if (totalPages > 1) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                DialogPillButton(
                  label = "Пред. стр.",
                  icon = Icons.Rounded.ChevronLeft,
                  enabled = currentPage > 0,
                  onClick = { if (currentPage > 0) currentPage-- },
                  modifier = Modifier.testTag("camera_selection_prev_page"),
                )
                Text(
                  text = "Страница ${currentPage + 1} из $totalPages",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                DialogPillButton(
                  label = "След. стр.",
                  icon = Icons.Rounded.ChevronRight,
                  enabled = currentPage < totalPages - 1,
                  onClick = { if (currentPage < totalPages - 1) currentPage++ },
                  modifier = Modifier.testTag("camera_selection_next_page"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraSelectionTile(
  camera: CameraEntry,
  displayIndex: Int,
  isSelected: Boolean,
  snapshot: ImageBitmap?,
  isProbingNow: Boolean,
  probeError: String?,
  onSnapshotCaptured: (ImageBitmap) -> Unit,
  onProbeFailed: (String) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.022f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "cam_select_tile_scale",
    )
  val borderColor =
    when {
      active -> colors.borderFocus
      isSelected -> Color(0xFF22C55E).copy(alpha = 0.88f)
      else -> colors.borderSubtle
    }

  Surface(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(camera.id) {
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
        )
        .testTag("camera_select_item_${camera.id}"),
    shape = RoundedCornerShape(16.dp),
    color =
      when {
        active -> colors.surfaceGlassStrong
        isSelected -> colors.surfaceGlassStrong.copy(alpha = 0.88f)
        else -> colors.surfaceGlass
      },
    border =
      BorderStroke(
        width = if (active) 3.dp else if (isSelected) 1.8.dp else 1.dp,
        color = borderColor,
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Text(
        text = "Камера №$displayIndex",
        color = if (isSelected) Color(0xFF4ADE80) else colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.backgroundDeep.copy(alpha = 0.85f))
            .border(
              width = if (isSelected) 1.8.dp else 1.dp,
              color = if (isSelected) Color(0xFF22C55E) else colors.borderSubtle,
              shape = RoundedCornerShape(12.dp),
            ),
      ) {
        when {
          snapshot != null -> {
            Image(
              bitmap = snapshot,
              contentDescription = camera.title,
              contentScale = ContentScale.Crop,
              filterQuality = FilterQuality.Low,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(8.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color.Black.copy(alpha = 0.62f))
                  .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
              Text(
                text = "Снимок",
                color = Color(0xFFCBD5E1),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          isProbingNow -> {
            CameraSnapshotProbePlayer(
              streamUrl = camera.streamUrl,
              onSnapshotCaptured = onSnapshotCaptured,
              onProbeFailed = onProbeFailed,
              modifier = Modifier.fillMaxSize(),
            )
          }
          probeError != null -> {
            Column(
              modifier = Modifier.fillMaxSize().padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = colors.cameraAccent,
                modifier = Modifier.size(26.dp),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = probeError,
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
          else -> {
            Column(
              modifier = Modifier.fillMaxSize().padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(26.dp),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Ожидание кадра…",
                color = colors.textMuted,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }

        if (isSelected) {
          Box(
            modifier =
              Modifier.align(Alignment.TopStart)
                .padding(8.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFF22C55E)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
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
fun CameraReorderDialog(
  cameras: List<CameraEntry>,
  isLoading: Boolean,
  onMoveCamera: (cameraId: String, delta: Int) -> Unit,
  onRefresh: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val listState = rememberLazyListState()
  val doneFocusRequester = remember { FocusRequester() }
  var movingCameraId by remember { mutableStateOf<String?>(null) }
  var focusedCameraId by remember { mutableStateOf<String?>(null) }
  var refreshEpoch by remember { mutableIntStateOf(0) }
  val snapshots = remember(refreshEpoch) { mutableStateMapOf<String, ImageBitmap>() }
  val failedCameras = remember(refreshEpoch) { mutableStateMapOf<String, String>() }
  var activeProbeCameraId by remember(refreshEpoch) { mutableStateOf<String?>(null) }
  val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
  var displayCameras by remember { mutableStateOf(cameras) }
  var pendingExpectedIds by remember { mutableStateOf<List<String>?>(null) }
  val latestDisplayCameras by rememberUpdatedState(displayCameras)

  LaunchedEffect(cameras, refreshEpoch) {
    cameras.forEach { cam ->
      if (snapshots[cam.id] == null) {
        CameraSnapshotCache.get(cam.streamUrl)?.let { cached ->
          snapshots[cam.id] = cached
        }
      }
    }
    val upstreamIds = cameras.map { it.id }
    val expected = pendingExpectedIds
    when {
      expected == null -> displayCameras = cameras
      expected == upstreamIds -> {
        pendingExpectedIds = null
        displayCameras = cameras
      }
      expected.size != upstreamIds.size || !upstreamIds.containsAll(expected) -> {
        pendingExpectedIds = null
        displayCameras = cameras
      }
    }
    if (movingCameraId != null && cameras.none { it.id == movingCameraId }) {
      movingCameraId = null
    }
  }

  val nextPendingCamera =
    if (movingCameraId != null) {
      null
    } else {
      displayCameras.firstOrNull { cam ->
        snapshots[cam.id] == null &&
          CameraSnapshotCache.get(cam.streamUrl) == null &&
          failedCameras[cam.id] == null
      }
    }

  // Pause live ExoPlayer probing while actively reordering so the list stays butter-smooth.
  LaunchedEffect(nextPendingCamera?.id, movingCameraId, refreshEpoch) {
    val targetId = if (movingCameraId != null) null else nextPendingCamera?.id
    activeProbeCameraId = null
    if (targetId != null) {
      delay(220L)
      if (movingCameraId == null) {
        activeProbeCameraId = targetId
      }
    }
  }

  LaunchedEffect(displayCameras.isEmpty(), isLoading) {
    delay(90L)
    val firstId = displayCameras.firstOrNull()?.id
    if (firstId != null && movingCameraId == null && focusedCameraId == null) {
      val req = rowFocusRequesters.getOrPut(firstId) { FocusRequester() }
      runCatching { req.requestFocus() }
    } else if (firstId == null && !isLoading) {
      runCatching { doneFocusRequester.requestFocus() }
    }
  }

  var pendingScrollLock by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
  var pendingScrollDelta by remember { mutableIntStateOf(0) }
  var moveFocusTick by remember { mutableIntStateOf(0) }

  val movingIndex = remember(movingCameraId, displayCameras) {
    movingCameraId?.let { id -> displayCameras.indexOfFirst { it.id == id } } ?: -1
  }

  // Always keep 1 camera visible above when moving UP (and 1 below when moving DOWN where possible),
  // and keep focus pinned strictly on the moving row so it never jumps to another camera.
  LaunchedEffect(movingCameraId, movingIndex, moveFocusTick) {
    val id = movingCameraId ?: return@LaunchedEffect
    if (movingIndex < 0) return@LaunchedEffect
    val lock = pendingScrollLock
    val delta = pendingScrollDelta
    pendingScrollLock = null
    pendingScrollDelta = 0

    if (lock != null) {
      val (savedFirst, savedOffset, lastFullVisibleIdx) = lock
      val lastIdx = displayCameras.lastIndex.coerceAtLeast(0)
      val minAllowedFirstForUp = (movingIndex - 1).coerceAtLeast(0)
      val mustScrollUp =
        delta < 0 &&
          (savedFirst > minAllowedFirstForUp || (savedFirst == minAllowedFirstForUp && savedOffset > 0))
      val mustScrollDown = delta > 0 && movingIndex >= lastFullVisibleIdx && movingIndex < lastIdx
      val mustRevealBottom = delta > 0 && movingIndex > lastFullVisibleIdx
      val (targetFirst, targetOffset) =
        when {
          mustScrollUp -> minAllowedFirstForUp to 0
          mustScrollDown || mustRevealBottom -> (savedFirst + 1).coerceAtMost(lastIdx) to 0
          else -> savedFirst to savedOffset
        }
      runCatching { listState.scrollToItem(targetFirst, targetOffset) }
    }

    withFrameNanos { }
    withFrameNanos { }
    val req = rowFocusRequesters.getOrPut(id) { FocusRequester() }
    runCatching { req.requestFocus() }
    delay(35L)
    if (movingCameraId == id && focusedCameraId != id) {
      runCatching { req.requestFocus() }
    }
  }

  val handleRefresh = remember(onRefresh) {
    {
      movingCameraId = null
      pendingExpectedIds = null
      CameraSnapshotCache.clear()
      refreshEpoch++
      onRefresh()
    }
  }

  BackHandler(enabled = movingCameraId != null) {
    val lastId = movingCameraId
    movingCameraId = null
    if (lastId != null) {
      rowFocusRequesters[lastId]?.let { runCatching { it.requestFocus() } }
    }
  }

  ViturDialog(
    onDismissRequest = {
      if (movingCameraId != null) {
        movingCameraId = null
      } else {
        onDismiss()
      }
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 900.dp)
          .fillMaxWidth(0.94f)
          .fillMaxHeight(0.90f)
          .heightIn(max = 640.dp)
          .testTag("camera_reorder_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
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
                Modifier.size(38.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (movingCameraId != null) Color(0xFF22C55E).copy(alpha = 0.24f)
                    else colors.cameraAccent.copy(alpha = 0.20f)
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = "Порядок камер",
                tint = if (movingCameraId != null) Color(0xFF4ADE80) else colors.cameraAccent,
                modifier = Modifier.size(22.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Порядок камер",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (movingCameraId != null) {
                    "Режим перемещения: ▲ / ▼ меняют место • OK — закрепить"
                  } else {
                    "Нажмите OK на камере, чтобы взять её и перенести ▲ / ▼"
                  },
                color = if (movingCameraId != null) Color(0xFF4ADE80) else colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconPillButton(
              icon = Icons.Rounded.Refresh,
              label = "Обновить",
              onClick = handleRefresh,
              modifier =
                Modifier.focusProperties { canFocus = movingCameraId == null }
                  .testTag("camera_reorder_refresh"),
            )
            IconPillButton(
              icon = Icons.Rounded.Check,
              label = "Готово",
              onClick = onDismiss,
              modifier =
                Modifier.focusRequester(doneFocusRequester)
                  .focusProperties { canFocus = movingCameraId == null }
                  .testTag("camera_reorder_done"),
            )
          }
        }

        when {
          isLoading && displayCameras.isEmpty() -> {
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LinearProgressIndicator(
                  color = colors.cameraAccent,
                  trackColor = colors.surfaceGlass,
                  modifier = Modifier.width(240.dp).clip(RoundedCornerShape(4.dp)),
                )
                Text(
                  text = "Загружаем список камер…",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
          displayCameras.isEmpty() -> {
            Box(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Videocam,
                  contentDescription = null,
                  tint = colors.cameraAccent,
                  modifier = Modifier.size(36.dp),
                )
                Text(
                  text = "Нет выбранных камер",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Сначала выберите камеры в разделе «Выбор камер».",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
          else -> {
            val scope = rememberCoroutineScope()
            LazyColumn(
              state = listState,
              modifier = Modifier.weight(1f).fillMaxWidth().focusGroup(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              contentPadding = PaddingValues(vertical = 4.dp),
            ) {
              itemsIndexed(displayCameras, key = { _, cam -> cam.id }) { index, camera ->
                val isMoving = movingCameraId == camera.id
                val req = rowFocusRequesters.getOrPut(camera.id) { FocusRequester() }
                val cachedSnapshot =
                  snapshots[camera.id] ?: CameraSnapshotCache.get(camera.streamUrl)
                val canMoveUp = index > 0
                val canMoveDown = index < displayCameras.lastIndex

                val performMove = { delta: Int ->
                  val curList = latestDisplayCameras
                  val curIdx = curList.indexOfFirst { it.id == camera.id }
                  val newIdx = curIdx + delta
                  if (curIdx in curList.indices && newIdx in curList.indices) {
                    val info = listState.layoutInfo
                    val lastFull =
                      info.visibleItemsInfo
                        .lastOrNull { it.offset >= 0 && it.offset + it.size <= info.viewportEndOffset }
                        ?.index ?: listState.firstVisibleItemIndex
                    pendingScrollLock =
                      Triple(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, lastFull)
                    pendingScrollDelta = delta
                    val updated = curList.toMutableList()
                    val moved = updated.removeAt(curIdx)
                    updated.add(newIdx, moved)
                    displayCameras = updated
                    pendingExpectedIds = updated.map { it.id }
                    onMoveCamera(camera.id, delta)
                  }
                }

                CameraReorderRow(
                  camera = camera,
                  position = index + 1,
                  totalCount = displayCameras.size,
                  isMoving = isMoving,
                  anyMoving = movingCameraId != null,
                  canMoveUp = canMoveUp,
                  canMoveDown = canMoveDown,
                  snapshot = cachedSnapshot,
                  isProbingNow =
                    movingCameraId == null &&
                      activeProbeCameraId == camera.id &&
                      cachedSnapshot == null,
                  probeError = failedCameras[camera.id],
                  onRowFocusChanged = { focused ->
                    if (focused) focusedCameraId = camera.id
                    else if (focusedCameraId == camera.id) focusedCameraId = null
                  },
                  onSnapshotCaptured = { bmp ->
                    CameraSnapshotCache.put(camera.streamUrl, bmp)
                    snapshots[camera.id] = bmp
                    if (activeProbeCameraId == camera.id) {
                      activeProbeCameraId = null
                    }
                  },
                  onProbeFailed = { msg ->
                    failedCameras[camera.id] = msg
                    if (activeProbeCameraId == camera.id) {
                      activeProbeCameraId = null
                    }
                  },
                  onToggleMoveMode = {
                    if (movingCameraId == camera.id) {
                      movingCameraId = null
                      scope.launch {
                        withFrameNanos { }
                        runCatching { req.requestFocus() }
                      }
                    } else {
                      movingCameraId = camera.id
                      moveFocusTick++
                    }
                  },
                  onMoveUp = { performMove(-1) },
                  onMoveDown = { performMove(1) },
                  modifier =
                    Modifier.fillMaxWidth()
                      .focusRequester(req)
                      .focusProperties { canFocus = movingCameraId == null || isMoving },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraReorderRow(
  camera: CameraEntry,
  position: Int,
  totalCount: Int,
  isMoving: Boolean,
  anyMoving: Boolean,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  snapshot: ImageBitmap?,
  isProbingNow: Boolean,
  probeError: String?,
  onRowFocusChanged: (Boolean) -> Unit,
  onSnapshotCaptured: (ImageBitmap) -> Unit,
  onProbeFailed: (String) -> Unit,
  onToggleMoveMode: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val latestIsMoving by rememberUpdatedState(isMoving)
  val latestAnyMoving by rememberUpdatedState(anyMoving)
  val latestOnToggleMoveMode by rememberUpdatedState(onToggleMoveMode)
  val latestOnMoveUp by rememberUpdatedState(onMoveUp)
  val latestOnMoveDown by rememberUpdatedState(onMoveDown)

  val active = isFocused || isHovered
  val scale by
    animateFloatAsState(
      targetValue = if (isMoving) 1.015f else if (active) 1.008f else 1f,
      animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
      label = "cam_reorder_row_scale",
    )
  val borderColor =
    when {
      isMoving -> Color(0xFF4ADE80)
      active -> colors.borderFocus
      else -> colors.borderSubtle
    }
  val containerColor =
    when {
      isMoving -> Color(0xFF12261C)
      active -> colors.surfaceGlassStrong.copy(alpha = 0.92f)
      else -> colors.surfaceGlass
    }

  Surface(
    modifier =
      modifier
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          alpha = if (anyMoving && !isMoving) 0.58f else 1f
        }
        .onFocusChanged {
          isFocused = it.isFocused
          onRowFocusChanged(it.isFocused)
        }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
          val isCancel = k == Key.Back || k == Key.Escape
          when {
            isSelect -> {
              if (!latestAnyMoving || latestIsMoving) {
                if (keyEvent.type == KeyEventType.KeyDown &&
                  keyEvent.nativeKeyEvent.repeatCount == 0
                ) {
                  latestOnToggleMoveMode()
                }
              }
              true
            }
            latestIsMoving && isCancel -> {
              if (keyEvent.type == KeyEventType.KeyDown &&
                keyEvent.nativeKeyEvent.repeatCount == 0
              ) {
                latestOnToggleMoveMode()
              }
              true
            }
            latestIsMoving && k == Key.DirectionUp -> {
              if (keyEvent.type == KeyEventType.KeyDown) latestOnMoveUp()
              true
            }
            latestIsMoving && k == Key.DirectionDown -> {
              if (keyEvent.type == KeyEventType.KeyDown) latestOnMoveDown()
              true
            }
            latestIsMoving && (k == Key.DirectionLeft || k == Key.DirectionRight) -> true
            else -> false
          }
        }
        .clickable(
          enabled = !anyMoving || isMoving,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { latestOnToggleMoveMode() },
        )
        .testTag("camera_reorder_item_${camera.id}"),
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    border =
      BorderStroke(
        width = if (isMoving) 2.5.dp else if (active) 2.dp else 1.dp,
        color = borderColor,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(
              if (isMoving) Color(0xFF22C55E).copy(alpha = 0.28f)
              else colors.cameraAccent.copy(alpha = 0.16f)
            )
            .border(
              width = 1.dp,
              color = if (isMoving) Color(0xFF4ADE80) else colors.cameraAccent.copy(alpha = 0.48f),
              shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#$position",
          color = if (isMoving) Color(0xFF4ADE80) else colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      Box(
        modifier =
          Modifier.width(128.dp)
            .height(72.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.backgroundDeep.copy(alpha = 0.85f))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
      ) {
        when {
          snapshot != null -> {
            Image(
              bitmap = snapshot,
              contentDescription = camera.title,
              contentScale = ContentScale.Crop,
              filterQuality = FilterQuality.Low,
              modifier = Modifier.fillMaxSize(),
            )
          }
          isProbingNow -> {
            CameraSnapshotProbePlayer(
              streamUrl = camera.streamUrl,
              onSnapshotCaptured = onSnapshotCaptured,
              onProbeFailed = onProbeFailed,
              modifier = Modifier.fillMaxSize(),
            )
          }
          probeError != null -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = colors.cameraAccent,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = probeError,
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
              )
            }
          }
          else -> {
            Icon(
              imageVector = Icons.Rounded.Videocam,
              contentDescription = null,
              tint = colors.textMuted,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = camera.title.ifBlank { "Камера #$position" },
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (isMoving) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF22C55E).copy(alpha = 0.22f),
            border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.55f)),
          ) {
            Text(
              text = "▲ / ▼ двигать  •  OK закрепить",
              color = Color(0xFF86EFAC),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        } else {
          Text(
            text =
              when {
                snapshot != null -> "Позиция $position из $totalCount • ОК — переместить"
                probeError != null -> "Позиция $position из $totalCount • $probeError"
                isProbingNow -> "Позиция $position из $totalCount • Загрузка кадра…"
                else -> "Позиция $position из $totalCount • ОК — переместить"
              },
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Arrows stay non-focusable for D-pad so focus only lands cleanly on camera rows.
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ReorderArrowButton(
          icon = Icons.Rounded.KeyboardArrowUp,
          contentDescription = "Выше",
          enabled = canMoveUp,
          highlighted = isMoving && canMoveUp,
          canFocus = false,
          onClick = onMoveUp,
          modifier = Modifier.testTag("camera_reorder_up_${camera.id}"),
        )
        ReorderArrowButton(
          icon = Icons.Rounded.KeyboardArrowDown,
          contentDescription = "Ниже",
          enabled = canMoveDown,
          highlighted = isMoving && canMoveDown,
          canFocus = false,
          onClick = onMoveDown,
          modifier = Modifier.testTag("camera_reorder_down_${camera.id}"),
        )
      }
    }
  }
}

@Composable
private fun ReorderArrowButton(
  icon: ImageVector,
  contentDescription: String,
  enabled: Boolean,
  highlighted: Boolean = false,
  canFocus: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  Surface(
    shape = CircleShape,
    color =
      when {
        !enabled -> colors.surfaceGlass.copy(alpha = 0.28f)
        highlighted -> Color(0xFF22C55E).copy(alpha = 0.24f)
        isFocused -> colors.glowAccent.copy(alpha = 0.32f)
        else -> colors.surfaceGlassStrong
      },
    border =
      BorderStroke(
        width = if ((isFocused || highlighted) && enabled) 1.5.dp else 1.dp,
        color =
          when {
            !enabled -> colors.borderSubtle.copy(alpha = 0.22f)
            highlighted -> Color(0xFF4ADE80)
            isFocused -> colors.borderFocus
            else -> colors.borderSubtle
          },
      ),
    modifier =
      modifier
        .size(48.dp)
        .focusProperties { this.canFocus = canFocus && enabled }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint =
          when {
            !enabled -> colors.textMuted.copy(alpha = 0.35f)
            highlighted -> Color(0xFF86EFAC)
            else -> colors.textPrimary
          },
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

private data class HdmiPresetSpec(
  val label: String,
  val iconType: InputIconType,
  val icon: ImageVector,
)

@Composable
fun HdmiInputConfigDialog(
  input: HdmiInputItem,
  onSave: (customTitle: String, iconType: InputIconType) -> Unit,
  onReset: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  var customTitle by remember(input.id) { mutableStateOf(input.title) }
  var selectedIconType by remember(input.id) { mutableStateOf(input.iconType) }
  var editingName by remember { mutableStateOf(false) }

  val presets = remember {
    listOf(
      HdmiPresetSpec("PlayStation", InputIconType.PLAYSTATION, Icons.Rounded.SportsEsports),
      HdmiPresetSpec("PC", InputIconType.PC, Icons.Rounded.Computer),
      HdmiPresetSpec("SoundBar", InputIconType.SOUNDBAR, Icons.Rounded.Speaker),
      HdmiPresetSpec("HDMI", InputIconType.HDMI, Icons.Rounded.Input),
    )
  }

  val initialFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { initialFocus.requestFocus() }
  }

  if (editingName) {
    TextInputDialog(
      title = "Название входа",
      initialValue = customTitle,
      onConfirm = {
        val nextTitle = it.trim().ifBlank { input.title }
        customTitle = nextTitle
        editingName = false
        onSave(nextTitle, selectedIconType)
      },
      onDismiss = { editingName = false },
    )
  } else {
    ViturDialog(
      onDismissRequest = onDismiss,
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier =
          Modifier.widthIn(max = 560.dp)
            .fillMaxWidth(0.88f)
            .longPressKeyReleaseShield()
            .testTag("hdmi_config_dialog"),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF121722),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 24.dp, vertical = 22.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Настройка входа",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineMedium,
              )
              Text(
                text = "Переименуйте порт или выберите устройство с иконкой",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }

          SettingClickableItem(
            title = "Название входа",
            value = customTitle,
            hint = "Нажмите OK для ввода названия",
            icon =
              when (selectedIconType) {
                InputIconType.PLAYSTATION -> Icons.Rounded.SportsEsports
                InputIconType.PC -> Icons.Rounded.Computer
                InputIconType.SOUNDBAR -> Icons.Rounded.Speaker
                else -> Icons.Rounded.Input
              },
            onClick = { editingName = true },
            modifier = Modifier.focusRequester(initialFocus).testTag("hdmi_custom_name_row"),
          )

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceGlass,
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "Быстрый выбор устройства",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                presets.forEach { preset ->
                  HdmiPresetChip(
                    preset = preset,
                    selected = selectedIconType == preset.iconType,
                    onClick = {
                      selectedIconType = preset.iconType
                      customTitle = preset.label
                      onSave(preset.label, preset.iconType)
                    },
                    modifier = Modifier.weight(1f).testTag("hdmi_preset_${preset.iconType.name.lowercase()}"),
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
          ) {
            DialogPillButton(
              label = "Сбросить",
              icon = Icons.Rounded.RestartAlt,
              onClick = onReset,
              modifier = Modifier.widthIn(min = 210.dp).testTag("hdmi_reset_button"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HdmiPresetChip(
  preset: HdmiPresetSpec,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val scale by
    animateFloatAsState(
      targetValue = if (active) 1.05f else if (selected) 1.02f else 1f,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
      label = "hdmi_preset_scale",
    )
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          active -> colors.borderFocus
          selected -> colors.glowAccent
          else -> colors.borderSubtle
        },
      label = "hdmi_preset_border",
    )
  val bgBrush =
    remember(selected, active, colors) {
      when {
        selected && active ->
          Brush.horizontalGradient(listOf(colors.glowAccent, colors.pillGradientEnd))
        selected ->
          Brush.horizontalGradient(listOf(colors.pillGradientStart, colors.pillGradientEnd))
        active ->
          Brush.horizontalGradient(listOf(colors.surfaceGlassStrong, colors.cardGradientStart))
        else ->
          Brush.horizontalGradient(listOf(colors.surfaceGlass, colors.surfaceGlass))
      }
    }

  Surface(
    modifier =
      modifier
        .defaultMinSize(minHeight = 58.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(preset.label) {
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
    shape = RoundedCornerShape(12.dp),
    color = Color.Transparent,
    border =
      BorderStroke(
        width = if (active) 2.5.dp else if (selected) 1.6.dp else 1.dp,
        color = borderColor,
      ),
  ) {
    Column(
      modifier = Modifier.background(bgBrush).padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = preset.icon,
        contentDescription = preset.label,
        tint = if (selected || active) Color.White else colors.glowAccent,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = preset.label,
        color = if (selected || active) Color.White else colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AboutAppDialog(
  githubBuildNumber: Int? = null,
  isCheckingGithubBuild: Boolean = false,
  onForceUpdate: () -> Unit = {},
  onOpenNetworkDiagnostics: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val updateFocusRequester = remember { FocusRequester() }
  val headerGradient =
    remember(colors) {
      Brush.horizontalGradient(
        listOf(colors.cardGradientEnd, colors.cardGradientStart, colors.backgroundDeep)
      )
    }
  val logoGradient =
    remember(colors) {
      Brush.linearGradient(listOf(colors.pillGradientStart, colors.pillGradientEnd))
    }

  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { updateFocusRequester.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxWidth(0.88f)
          .testTag("about_app_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, colors.glowAccent.copy(alpha = 0.34f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.background(headerGradient)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(54.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(logoGradient),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Tv,
                  contentDescription = "Vitur TV",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
                )
              }
              Column {
                Text(
                  text = "Vitur TV",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Интеллектуальный лаунчер для Android TV",
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(50),
              color = colors.glowAccent.copy(alpha = 0.20f),
              border = BorderStroke(1.dp, colors.glowAccent.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "Версия ${BuildConfig.VERSION_NAME}",
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          AboutFeatureTile(
            icon = Icons.Rounded.PlayArrow,
            title = "Живые ленты и трейлеры",
            description = "Прямой запуск видео SmartTube, предпросмотр трейлеров LAMPA и КиноПоиск, быстрый поиск карточек",
          )
          AboutFeatureTile(
            icon = Icons.Rounded.Videocam,
            title = "Видеонаблюдение в реальном времени",
            description = "Встроенный HLS-плеер для камеры с автообновлением токена и полноэкранным режимом",
          )
          AboutFeatureTile(
            icon = Icons.Rounded.WbSunny,
            title = "Погода и быстрые входы HDMI / Wi-Fi",
            description = "Прогноз на сегодня, 3 дня и неделю, быстрый статус Wi-Fi и переключение ТВ-источников",
          )
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = colors.surfaceGlass,
          border = BorderStroke(1.dp, colors.borderSubtle),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AboutMetaStat(label = "Версия", value = BuildConfig.VERSION_NAME)
            AboutMetaStat(label = "Сборка", value = "#${BuildConfig.VERSION_CODE}")
            AboutMetaStat(
              label = "Сборка с GitHub",
              value =
                when {
                  isCheckingGithubBuild -> "Проверка…"
                  githubBuildNumber != null -> "#$githubBuildNumber"
                  else -> "—"
                },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DialogPillButton(
            label = "Обновление",
            icon = Icons.Rounded.CloudDownload,
            accentOutline = true,
            onClick = onForceUpdate,
            modifier =
              Modifier.weight(1f)
                .focusRequester(updateFocusRequester)
                .testTag("about_force_update_button"),
          )
          DialogPillButton(
            label = "Тест сети",
            icon = Icons.Rounded.NetworkCheck,
            accentOutline = true,
            onClick = onOpenNetworkDiagnostics,
            modifier = Modifier.weight(1f).testTag("about_network_test_button"),
          )
        }
      }
    }
  }
}

@Composable
fun AppUpdateDialog(
  phase: AppUpdatePhase,
  onRetryDownload: () -> Unit,
  onDownloadUpdate: () -> Unit = onRetryDownload,
  onRetryVersionCheck: () -> Unit = onRetryDownload,
  onPostponeUpdate: () -> Unit = {},
  onOpenInstallPermission: () -> Unit,
  onInstallPendingApk: () -> Unit,
  onCancelDownload: () -> Unit,
  onDismiss: () -> Unit,
) {
  if (phase is AppUpdatePhase.Idle) return
  val colors = ViturTheme.colors
  val actionFocusRequester = remember { FocusRequester() }

  LaunchedEffect(phase::class) {
    delay(100L)
    runCatching { actionFocusRequester.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = {
      when (phase) {
        is AppUpdatePhase.Downloading -> onCancelDownload()
        is AppUpdatePhase.Checking -> onCancelDownload()
        is AppUpdatePhase.UpdateAvailablePrompt -> onPostponeUpdate()
        else -> onDismiss()
      }
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxWidth(0.86f)
          .longPressKeyReleaseShield()
          .testTag("app_update_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .background(colors.glowAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.CloudDownload,
              contentDescription = null,
              tint = colors.glowAccent,
              modifier = Modifier.size(22.dp),
            )
          }
          Text(
            text = "Обновление Vitur TV",
            color = colors.textPrimary,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
        }

        when (phase) {
          is AppUpdatePhase.Checking -> {
            Text(
              text = "Проверка актуальной сборки на GitHub…",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(
              color = colors.glowAccent,
              trackColor = colors.surfaceGlass,
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )
            DialogPillButton(
              label = "Отмена",
              onClick = onCancelDownload,
              modifier =
                Modifier.fillMaxWidth()
                  .focusRequester(actionFocusRequester)
                  .testTag("update_check_cancel_button"),
            )
          }
          is AppUpdatePhase.UpdateAvailablePrompt -> {
            Text(
              text =
                "Доступна новая сборка на GitHub: #${phase.remoteBuild} (установлена сборка #${phase.currentBuild}). Скачать и установить обновление?",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              DialogPillButton(
                label = "Скачать",
                icon = Icons.Rounded.CloudDownload,
                primary = true,
                onClick = onDownloadUpdate,
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(actionFocusRequester)
                    .testTag("update_download_now_button"),
              )
              DialogPillButton(
                label = "Позже",
                onClick = onPostponeUpdate,
                modifier =
                  Modifier.weight(1f)
                    .testTag("update_later_button"),
              )
            }
          }
          is AppUpdatePhase.UpToDate -> {
            Text(
              text =
                "Установлена актуальная сборка #${phase.currentBuild} (на GitHub: #${phase.remoteBuild}). Обновление не требуется.",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              DialogPillButton(
                label = "Проверить ещё раз",
                icon = Icons.Rounded.Refresh,
                accentOutline = true,
                onClick = onRetryVersionCheck,
                modifier =
                  Modifier.weight(1f)
                    .testTag("update_recheck_button"),
              )
              DialogPillButton(
                label = "Закрыть",
                primary = true,
                onClick = onDismiss,
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(actionFocusRequester)
                    .testTag("update_uptodate_close_button"),
              )
            }
          }
          is AppUpdatePhase.Downloading -> {
            val mbDown = phase.downloadedBytes / (1024f * 1024f)
            val mbTotal = phase.totalBytes / (1024f * 1024f)
            val downStr = "%.1f".format(java.util.Locale.US, mbDown)
            val totalStr = "%.1f".format(java.util.Locale.US, mbTotal)
            Text(
              text =
                if (phase.totalBytes > 0L) {
                  "Загрузка обновления: ${phase.progressPercent}% ($downStr / $totalStr МБ)"
                } else {
                  "Загрузка обновления: $downStr МБ"
                },
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            if (phase.totalBytes > 0L) {
              val progressFraction = (phase.progressPercent / 100f).coerceIn(0f, 1f)
              LinearProgressIndicator(
                progress = progressFraction,
                color = colors.glowAccent,
                trackColor = colors.surfaceGlass,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
              )
            } else {
              LinearProgressIndicator(
                color = colors.glowAccent,
                trackColor = colors.surfaceGlass,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
              )
            }
            DialogPillButton(
              label = "Отмена",
              onClick = onCancelDownload,
              modifier =
                Modifier.fillMaxWidth()
                  .focusRequester(actionFocusRequester)
                  .testTag("update_cancel_button"),
            )
          }
          is AppUpdatePhase.NeedsInstallPermission -> {
            Text(
              text = "Разрешите установку приложений из этого источника в настройках Android TV, затем установка продолжится автоматически.",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              DialogPillButton(
                label = "Разрешить",
                primary = true,
                onClick = onOpenInstallPermission,
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(actionFocusRequester)
                    .testTag("update_permission_button"),
              )
              DialogPillButton(
                label = "Закрыть",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
              )
            }
          }
          is AppUpdatePhase.ReadyToInstall -> {
            Text(
              text = "Файл обновления загружен. Если окно установщика Android не открылось автоматически, нажмите «Установить».",
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              DialogPillButton(
                label = "Установить",
                primary = true,
                onClick = onInstallPendingApk,
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(actionFocusRequester)
                    .testTag("update_install_button"),
              )
              DialogPillButton(
                label = "Закрыть",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
              )
            }
          }
          is AppUpdatePhase.Error -> {
            Text(
              text = phase.message,
              color = colors.liveRed,
              style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              DialogPillButton(
                label = "Повторить",
                icon = Icons.Rounded.Refresh,
                primary = true,
                onClick = {
                  if (phase.fromVersionCheck) onRetryVersionCheck() else onRetryDownload()
                },
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(actionFocusRequester)
                    .testTag("update_retry_button"),
              )
              DialogPillButton(
                label = "Закрыть",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
              )
            }
          }
          AppUpdatePhase.Idle -> Unit
        }
      }
    }
  }
}

@Composable
private fun AboutFeatureTile(
  icon: ImageVector,
  title: String,
  description: String,
) {
  val colors = ViturTheme.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceGlass,
    border = BorderStroke(1.dp, colors.borderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(colors.glowAccent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.glowAccent,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = description,
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun AboutMetaStat(label: String, value: String) {
  val colors = ViturTheme.colors
  Column {
    Text(
      text = label,
      color = colors.textMuted,
      style = MaterialTheme.typography.labelSmall,
    )
    Text(
      text = value,
      color = colors.textPrimary,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun SettingClickableItem(
  title: String,
  value: String,
  hint: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  actionLabel: String = "Изменить (OK)",
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "setting_click_focus",
    )

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer {
          val s = 1f + 0.022f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(title) {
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
    shape = RoundedCornerShape(14.dp),
    color = if (isMacOs) Color(0x88131722) else colors.surfaceGlass,
    border = BorderStroke(width = 1.dp, color = if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = if (isMacOs) Color.White else colors.glowAccent,
        borderColor = if (isMacOs) Color.White else colors.borderFocus,
        borderWidth = if (isMacOs) 1.5.dp else 2.5.dp,
        focusFillColor = if (isMacOs) Color(0xF0EEF2F7) else colors.surfaceGlassStrong.copy(alpha = 0.72f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isMacOs && active -> Color(0x220F172A)
                    active -> colors.activePill
                    isMacOs -> Color(0x330A84FF)
                    else -> colors.glowAccent.copy(alpha = 0.14f)
                  }
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint =
                when {
                  isMacOs && active -> Color(0xFF0F172A)
                  active -> Color.White
                  isMacOs -> Color(0xFF60A5FA)
                  else -> colors.glowAccent
                },
              modifier = Modifier.size(20.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              color =
                when {
                  isMacOs && active -> Color(0xFF0F172A)
                  active -> Color.White
                  else -> colors.textPrimary
                },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            )
            Text(
              text = value.ifBlank { hint },
              color =
                when {
                  isMacOs && active -> Color(0xFF475569)
                  value.isNotBlank() -> colors.textSecondary
                  else -> colors.textMuted
                },
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color =
            when {
              isMacOs && active -> Color(0xFF0F172A)
              active -> colors.activePill
              else -> Color.White.copy(alpha = 0.08f)
            },
          modifier = Modifier.padding(start = 8.dp),
        ) {
          Text(
            text = actionLabel,
            color =
              when {
                isMacOs && active -> Color.White
                active -> Color.White
                isMacOs -> Color(0xFF60A5FA)
                else -> colors.glowAccent
              },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
internal fun PreviewCountChip(
  count: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  labelOverride: String? = null,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "count_chip_focus",
    )
  val baseScale = if (selected) 1.015f else 1f
  val bgBrush =
    remember(selected, isMacOs, colors) {
      when {
        selected && isMacOs -> Brush.horizontalGradient(listOf(Color(0xFF0A84FF), Color(0xFF2563EB)))
        selected -> Brush.horizontalGradient(listOf(colors.pillGradientStart, colors.pillGradientEnd))
        else -> Brush.horizontalGradient(listOf(colors.surfaceGlass, colors.surfaceGlass))
      }
    }
  val baseBorder =
    when {
      selected && isMacOs -> Color(0xFF60A5FA)
      selected -> colors.glowAccent
      else -> colors.borderSubtle
    }

  Surface(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .graphicsLayer {
          val s = baseScale + (1.05f - baseScale) * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(count) {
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
    shape = RoundedCornerShape(12.dp),
    color = Color.Transparent,
    border = BorderStroke(width = if (selected) 1.5.dp else 1.dp, color = baseBorder),
  ) {
    Box(
      modifier = Modifier.background(bgBrush),
      contentAlignment = Alignment.Center,
    ) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 12.dp,
        accentColor = if (isMacOs) Color.White else colors.glowAccent,
        borderColor = if (isMacOs) Color.White else colors.borderFocus,
        borderWidth = if (isMacOs) 1.5.dp else 2.5.dp,
        focusFillColor =
          when {
            isMacOs && active -> Color(0xF0EEF2F7)
            selected -> colors.glowAccent.copy(alpha = 0.28f)
            else -> colors.surfaceGlassStrong.copy(alpha = 0.72f)
          },
        modifier = Modifier.matchParentSize(),
      )
      Text(
        text = labelOverride ?: count.toString(),
        color =
          when {
            isMacOs && active -> Color(0xFF0F172A)
            selected || active -> Color.White
            else -> colors.textSecondary
          },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (selected || active) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier.padding(vertical = 10.dp),
      )
    }
  }
}

@Composable
private fun TextInputDialog(
  title: String,
  initialValue: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val keyboardController = LocalSoftwareKeyboardController.current
  var textValue by
    remember(initialValue) {
      mutableStateOf(
        TextFieldValue(text = initialValue, selection = TextRange(initialValue.length))
      )
    }
  val focusRequester = remember { FocusRequester() }
  val confirmFocusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    delay(120L)
    runCatching { focusRequester.requestFocus() }
    delay(60L)
    keyboardController?.show()
  }

  ViturDialog(
    onDismissRequest = {
      keyboardController?.hide()
      onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.86f),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = title,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
          value = textValue,
          onValueChange = { textValue = it },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions =
            KeyboardActions(
              onDone = {
                keyboardController?.hide()
                onConfirm(textValue.text)
              }
            ),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = colors.glowAccent,
              unfocusedBorderColor = colors.borderSubtle,
              focusedTextColor = colors.textPrimary,
              unfocusedTextColor = colors.textPrimary,
              focusedLabelColor = colors.glowAccent,
              unfocusedLabelColor = colors.textSecondary,
            ),
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.fillMaxWidth()
              .focusRequester(focusRequester)
              .onPreviewKeyEvent { keyEvent ->
                if (
                  keyEvent.type == KeyEventType.KeyDown &&
                    keyEvent.key == Key.DirectionDown
                ) {
                  runCatching { confirmFocusRequester.requestFocus() }
                  true
                } else {
                  false
                }
              }
              .testTag("text_input_field"),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DialogPillButton(
            label = "Отмена",
            onClick = {
              keyboardController?.hide()
              onDismiss()
            },
            modifier = Modifier.weight(1f),
          )
          DialogPillButton(
            label = "Готово",
            primary = true,
            onClick = {
              keyboardController?.hide()
              onConfirm(textValue.text)
            },
            modifier =
              Modifier.weight(1f)
                .focusRequester(confirmFocusRequester)
                .testTag("text_input_confirm_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun PermissionStatusPillButton(
  label: String,
  allGranted: Boolean,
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
      label = "perm_pill_focus",
    )
  val accentColor = if (allGranted) Color(0xFF34D399) else Color(0xFFF87171)
  val bgColor =
    if (allGranted) Color(0xFF10B981).copy(alpha = 0.16f)
    else Color(0xFFEF4444).copy(alpha = 0.16f)
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle

  Surface(
    modifier =
      modifier
        .defaultMinSize(minWidth = 128.dp, minHeight = 48.dp)
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.03f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label, allGranted) {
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
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border = BorderStroke(width = 1.dp, color = accentColor.copy(alpha = 0.55f)),
  ) {
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 128.dp).fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = if (isMacOs) Color.White else accentColor,
        borderColor = if (isMacOs) Color.White else colors.borderFocus,
        borderWidth = if (isMacOs) 1.5.dp else 2.5.dp,
        focusFillColor =
          if (isMacOs) Color(0xF0EEF2F7) else accentColor.copy(alpha = 0.24f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (allGranted) Icons.Rounded.Check else Icons.Rounded.WarningAmber,
          contentDescription = null,
          tint = if (isMacOs && active) Color(0xFF0F172A) else accentColor,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          color = if (isMacOs && active) Color(0xFF0F172A) else Color.White,
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
internal fun DialogPillButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  primary: Boolean = false,
  accentOutline: Boolean = false,
  enabled: Boolean = true,
  icon: ImageVector? = null,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = enabled && (isFocused || isHovered)
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
      label = "dialog_pill_focus",
    )
  val baseBorder =
    when {
      primary -> colors.glowAccent.copy(alpha = 0.65f)
      accentOutline -> colors.glowAccent.copy(alpha = 0.55f)
      else -> colors.borderSubtle
    }
  val bgBrush =
    remember(primary, colors) {
      if (primary) {
        Brush.horizontalGradient(listOf(colors.surfaceGlassStrong, colors.cardGradientEnd))
      } else {
        Brush.horizontalGradient(listOf(colors.surfaceGlassStrong, colors.surfaceGlass))
      }
    }

  Surface(
    modifier =
      modifier
        .defaultMinSize(minWidth = 128.dp, minHeight = 48.dp)
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.04f * focusProgressState.value
          scaleX = s
          scaleY = s
          alpha = if (enabled) 1f else 0.45f
        }
        .focusProperties { canFocus = enabled }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(label, enabled) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              when (event.type) {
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
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border = BorderStroke(width = 1.2.dp, color = baseBorder),
  ) {
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 128.dp).fillMaxHeight().background(bgBrush),
      contentAlignment = Alignment.Center,
    ) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = colors.glowAccent,
        borderColor = colors.borderFocus,
        borderWidth = 3.dp,
        focusFillColor =
          if (primary) colors.glowAccent.copy(alpha = 0.34f)
          else colors.pillGradientStart.copy(alpha = 0.44f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val resolvedIcon = icon ?: if (primary) Icons.Rounded.Check else null
        if (resolvedIcon != null) {
          Icon(
            imageVector = resolvedIcon,
            contentDescription = null,
            tint = if (active) Color.White else colors.glowAccent,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = label,
          color =
            when {
              active -> Color.White
              primary -> colors.textPrimary
              accentOutline -> colors.glowAccent
              else -> colors.textPrimary
            },
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = if (active || primary) FontWeight.Bold else FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

private enum class FullscreenCameraControl {
  PREV,
  NEXT,
  INFO,
  RELOAD,
  CLOSE,
}

@Composable
fun FullscreenCameraOverlay(
  resolution: StreamResolution,
  cameraTitle: String = "",
  activeCameraIndex: Int = 0,
  selectedCameraCount: Int = 0,
  onPrevCamera: () -> Unit = {},
  onNextCamera: () -> Unit = {},
  onRetry: () -> Unit,
  onClose: () -> Unit,
) {
  val colors = ViturTheme.colors
  var showControls by remember { mutableStateOf(true) }
  var showInfoDialog by remember { mutableStateOf(false) }
  var reloadNonce by remember { mutableIntStateOf(0) }
  var telemetry by remember(resolution.url) { mutableStateOf(VideoStreamTelemetry()) }
  var controlsInteractionTick by remember { mutableIntStateOf(0) }

  val idleFocusRequester = remember { FocusRequester() }
  val prevFocusRequester = remember { FocusRequester() }
  val nextFocusRequester = remember { FocusRequester() }
  val infoFocusRequester = remember { FocusRequester() }
  val reloadFocusRequester = remember { FocusRequester() }
  val closeFocusRequester = remember { FocusRequester() }
  val infoCloseFocusRequester = remember { FocusRequester() }
  // Remember last focused control so auto-hiding and re-showing controls keeps the cursor where the user left it.
  var lastFocusedControl by remember { mutableStateOf(FullscreenCameraControl.CLOSE) }
  // Guard against the opening OK/Enter press leaking its KeyUp/repeat into the newly created dialog window
  // and against Compose auto-focusing the first control ("Пред.") before target focus is applied.
  val openedAtUptimeMs = remember { SystemClock.uptimeMillis() }
  var allowNextSelectKeyUp by remember { mutableStateOf(false) }
  var allowControlFocusTracking by remember { mutableStateOf(false) }
  val resolvedTargetControl =
    when (lastFocusedControl) {
      FullscreenCameraControl.PREV ->
        if (selectedCameraCount > 1) FullscreenCameraControl.PREV else FullscreenCameraControl.CLOSE
      FullscreenCameraControl.NEXT ->
        if (selectedCameraCount > 1) FullscreenCameraControl.NEXT else FullscreenCameraControl.CLOSE
      else -> lastFocusedControl
    }

  LaunchedEffect(showControls, controlsInteractionTick, showInfoDialog) {
    if (showControls && !showInfoDialog) {
      delay(6500L)
      showControls = false
    }
  }

  LaunchedEffect(showControls, showInfoDialog) {
    if (showInfoDialog) {
      allowNextSelectKeyUp = false
      repeat(6) {
        withFrameNanos {}
        if (runCatching { infoCloseFocusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
        delay(20L)
      }
    } else if (showControls) {
      allowControlFocusTracking = false
      allowNextSelectKeyUp = false
      val target =
        when (resolvedTargetControl) {
          FullscreenCameraControl.PREV -> prevFocusRequester
          FullscreenCameraControl.NEXT -> nextFocusRequester
          FullscreenCameraControl.INFO -> infoFocusRequester
          FullscreenCameraControl.RELOAD -> reloadFocusRequester
          FullscreenCameraControl.CLOSE -> closeFocusRequester
        }
      repeat(6) {
        withFrameNanos {}
        if (runCatching { target.requestFocus() }.isSuccess) {
          allowControlFocusTracking = true
          return@LaunchedEffect
        }
        delay(20L)
      }
      allowControlFocusTracking = true
    } else {
      allowControlFocusTracking = false
      allowNextSelectKeyUp = false
      runCatching { idleFocusRequester.requestFocus() }
    }
  }

  ViturDialog(
    onDismissRequest = {
      if (showInfoDialog) showInfoDialog = false else onClose()
    },
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    DisposableEffect(dialogWindow) {
      dialogWindow?.apply {
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        setDimAmount(0f)
        decorView.setPadding(0, 0, 0, 0)
      }
      onDispose {}
    }

    BackHandler {
      if (showInfoDialog) {
        showInfoDialog = false
        controlsInteractionTick++
      } else {
        onClose()
      }
    }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(colors.backgroundDeep)
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val nativeCode = keyEvent.nativeKeyEvent.keyCode
            val isBackKey =
              k == Key.Back ||
                k == Key.Escape ||
                nativeCode == AndroidKeyEvent.KEYCODE_BACK
            val isSelectKey =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                nativeCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                nativeCode == AndroidKeyEvent.KEYCODE_ENTER ||
                nativeCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
            val isArrowKey =
              k == Key.DirectionUp ||
                k == Key.DirectionDown ||
                k == Key.DirectionLeft ||
                k == Key.DirectionRight

            if (isBackKey) {
              if (keyEvent.type == KeyEventType.KeyDown) {
                if (showInfoDialog) {
                  showInfoDialog = false
                  controlsInteractionTick++
                } else {
                  onClose()
                }
                true
              } else {
                false
              }
            } else if (showInfoDialog) {
              false
            } else if (isSelectKey) {
              val now = SystemClock.uptimeMillis()
              if (keyEvent.type == KeyEventType.KeyDown) {
                controlsInteractionTick++
                if (!showControls) {
                  allowNextSelectKeyUp = false
                  showControls = true
                  true
                } else if (now - openedAtUptimeMs < 240L) {
                  allowNextSelectKeyUp = false
                  true
                } else if (keyEvent.nativeKeyEvent.repeatCount > 0) {
                  true
                } else {
                  allowNextSelectKeyUp = true
                  false
                }
              } else if (keyEvent.type == KeyEventType.KeyUp) {
                if (!allowNextSelectKeyUp || !showControls) {
                  allowNextSelectKeyUp = false
                  true
                } else {
                  allowNextSelectKeyUp = false
                  false
                }
              } else {
                false
              }
            } else if (isArrowKey && keyEvent.type == KeyEventType.KeyDown) {
              controlsInteractionTick++
              if (!showControls) {
                showControls = true
                true
              } else {
                false
              }
            } else {
              false
            }
          }
          .testTag("fullscreen_camera_overlay")
    ) {
      Box(
        modifier =
          Modifier.size(1.dp)
            .focusProperties { canFocus = !showControls && !showInfoDialog }
            .focusRequester(idleFocusRequester)
            .focusable()
      )

      Box(
        modifier =
          Modifier.fillMaxSize()
            .focusProperties { canFocus = false }
            .pointerInput(Unit) {
              detectTapGestures {
                if (!showInfoDialog) {
                  showControls = !showControls
                  if (showControls) controlsInteractionTick++
                }
              }
            }
      ) {
        CameraStreamSurface(
          resolution = resolution,
          isMuted = false,
          reloadNonce = reloadNonce,
          onTokenRefreshNeeded = onRetry,
          onTelemetryUpdated = { telemetry = it },
          modifier = Modifier.fillMaxSize(),
        )
      }

      AnimatedVisibility(
        visible = showControls && !showInfoDialog,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
      ) {
        val topGradient =
          remember(colors) {
            Brush.verticalGradient(listOf(colors.backgroundDeep.copy(alpha = 0.88f), Color.Transparent))
          }
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(topGradient)
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(38.dp)
                    .clip(CircleShape)
                    .background(colors.cameraAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Videocam,
                  contentDescription = null,
                  tint = colors.cameraAccent,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.RadioButtonChecked,
                    contentDescription = null,
                    tint = colors.liveRed,
                    modifier = Modifier.size(12.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  val headerTitle = cameraTitle.ifBlank { "Камера наблюдения" }
                  val counterSuffix =
                    if (selectedCameraCount > 1) " (${activeCameraIndex + 1}/$selectedCameraCount)" else ""
                  Text(
                    text = "LIVE • $headerTitle$counterSuffix",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                  )
                }
                val streamInfoSubtitle =
                  buildString {
                    append(
                      if (resolution.kind == StreamKind.EXOPLAYER_HLS) "HLS M3U8"
                      else telemetry.protocolLabel
                    )
                    if (telemetry.width > 0) {
                      append(" • ")
                      append(telemetry.resolutionLabel)
                    }
                    if (telemetry.codecLabel.isNotBlank()) {
                      append(" • ")
                      append(telemetry.codecLabel)
                    }
                    if (telemetry.frameRate > 0f) {
                      append(" • ${telemetry.frameRate.toInt()} fps")
                    }
                  }
                Text(
                  text = streamInfoSubtitle,
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.focusGroup(),
            ) {
              if (selectedCameraCount > 1) {
                IconPillButton(
                  icon = Icons.Rounded.ChevronLeft,
                  label = "Пред.",
                  onClick = {
                    controlsInteractionTick++
                    onPrevCamera()
                  },
                  modifier =
                    Modifier.focusProperties {
                        canFocus =
                          allowControlFocusTracking ||
                            resolvedTargetControl == FullscreenCameraControl.PREV
                      }
                      .focusRequester(prevFocusRequester)
                      .onFocusChanged {
                        if (it.isFocused && allowControlFocusTracking) {
                          lastFocusedControl = FullscreenCameraControl.PREV
                        }
                      }
                      .testTag("camera_fullscreen_prev"),
                )
                IconPillButton(
                  icon = Icons.Rounded.ChevronRight,
                  label = "След.",
                  onClick = {
                    controlsInteractionTick++
                    onNextCamera()
                  },
                  modifier =
                    Modifier.focusProperties {
                        canFocus =
                          allowControlFocusTracking ||
                            resolvedTargetControl == FullscreenCameraControl.NEXT
                      }
                      .focusRequester(nextFocusRequester)
                      .onFocusChanged {
                        if (it.isFocused && allowControlFocusTracking) {
                          lastFocusedControl = FullscreenCameraControl.NEXT
                        }
                      }
                      .testTag("camera_fullscreen_next"),
                )
              }
              IconPillButton(
                icon = Icons.Rounded.Info,
                label = "Инфо",
                onClick = {
                  lastFocusedControl = FullscreenCameraControl.INFO
                  controlsInteractionTick++
                  showInfoDialog = true
                },
                modifier =
                  Modifier.focusProperties {
                      canFocus =
                        allowControlFocusTracking ||
                          resolvedTargetControl == FullscreenCameraControl.INFO
                    }
                    .focusRequester(infoFocusRequester)
                    .onFocusChanged {
                      if (it.isFocused && allowControlFocusTracking) {
                        lastFocusedControl = FullscreenCameraControl.INFO
                      }
                    }
                    .testTag("camera_fullscreen_info"),
              )
              IconPillButton(
                icon = Icons.Rounded.Refresh,
                label = "Обновить",
                onClick = {
                  lastFocusedControl = FullscreenCameraControl.RELOAD
                  controlsInteractionTick++
                  reloadNonce++
                  onRetry()
                },
                modifier =
                  Modifier.focusProperties {
                      canFocus =
                        allowControlFocusTracking ||
                          resolvedTargetControl == FullscreenCameraControl.RELOAD
                    }
                    .focusRequester(reloadFocusRequester)
                    .onFocusChanged {
                      if (it.isFocused && allowControlFocusTracking) {
                        lastFocusedControl = FullscreenCameraControl.RELOAD
                      }
                    }
                    .testTag("camera_fullscreen_reload"),
              )
              IconPillButton(
                icon = Icons.Rounded.Close,
                label = "Закрыть",
                onClick = onClose,
                modifier =
                  Modifier.focusProperties {
                      canFocus =
                        allowControlFocusTracking ||
                          resolvedTargetControl == FullscreenCameraControl.CLOSE
                    }
                    .focusRequester(closeFocusRequester)
                    .onFocusChanged {
                      if (it.isFocused && allowControlFocusTracking) {
                        lastFocusedControl = FullscreenCameraControl.CLOSE
                      }
                    }
                    .testTag("camera_fullscreen_close"),
              )
            }
          }
        }
      }

      AnimatedVisibility(
        visible = showInfoDialog,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.62f))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { showInfoDialog = false },
              )
              .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          val headerTitle = cameraTitle.ifBlank { "Камера наблюдения" }
          val counterSuffix =
            if (selectedCameraCount > 1) " (${activeCameraIndex + 1}/$selectedCameraCount)" else ""
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.backgroundDeep.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, colors.cameraAccent.copy(alpha = 0.45f)),
            modifier =
              Modifier.widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = {},
                )
                .testTag("camera_info_dialog"),
          ) {
            Column(
              modifier = Modifier.padding(22.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(38.dp)
                      .clip(CircleShape)
                      .background(colors.cameraAccent.copy(alpha = 0.2f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.cameraAccent,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Характеристики камеры",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "$headerTitle$counterSuffix",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              HorizontalDivider(color = colors.borderSubtle)

              val fpsLabel =
                if (telemetry.frameRate > 0f) String.format(java.util.Locale.US, "%.1f к/с", telemetry.frameRate)
                else "Автоопределение"
              val bufferSecLabel =
                if (telemetry.bufferedDurationMs > 0L) {
                  String.format(java.util.Locale.US, "%d%% (%.1f с)", telemetry.bufferPercent, telemetry.bufferedDurationMs / 1000f)
                } else {
                  "${telemetry.bufferPercent}%"
                }
              val protocolDisplay =
                when (resolution.kind) {
                  StreamKind.PROBING -> "Определение…"
                  StreamKind.EXOPLAYER_HLS -> "HLS (M3U8)"
                  StreamKind.EXOPLAYER_MEDIA -> "Прямой видеопоток"
                  StreamKind.WEB_PLAYER -> "WebView поток"
                  StreamKind.ERROR -> "Ошибка потока"
                }

              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  CameraInfoSpecCell(
                    label = "Разрешение",
                    value = telemetry.resolutionLabel,
                    modifier = Modifier.weight(1f),
                  )
                  CameraInfoSpecCell(
                    label = "Битрейт",
                    value = telemetry.bitrateLabel,
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  CameraInfoSpecCell(
                    label = "Частота кадров",
                    value = fpsLabel,
                    modifier = Modifier.weight(1f),
                  )
                  CameraInfoSpecCell(
                    label = "Видеокодек",
                    value = telemetry.codecLabel.ifBlank { "Авто" },
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  CameraInfoSpecCell(
                    label = "Протокол",
                    value = protocolDisplay,
                    modifier = Modifier.weight(1f),
                  )
                  CameraInfoSpecCell(
                    label = "Буферизация",
                    value = bufferSecLabel,
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  CameraInfoSpecCell(
                    label = "Аудиопоток",
                    value = telemetry.audioSummaryLabel,
                    modifier = Modifier.weight(1f),
                  )
                  CameraInfoSpecCell(
                    label = "Состояние / потери",
                    value = "${telemetry.playbackStateLabel} • ${telemetry.droppedFrames} кадр.",
                    modifier = Modifier.weight(1f),
                  )
                }
                if (resolution.url.isNotBlank()) {
                  CameraInfoSpecCell(
                    label = "Источник потока",
                    value = resolution.url,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }

              Spacer(modifier = Modifier.height(2.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
              ) {
                IconPillButton(
                  icon = Icons.Rounded.Close,
                  label = "Закрыть",
                  onClick = {
                    showInfoDialog = false
                    controlsInteractionTick++
                  },
                  modifier =
                    Modifier.focusRequester(infoCloseFocusRequester)
                      .testTag("camera_info_close_button"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CameraInfoSpecCell(
  label: String,
  value: String,
  maxLines: Int = 1,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(10.dp))
        .background(colors.surfaceGlass)
        .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = label,
      color = colors.textSecondary,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = value,
      color = colors.textPrimary,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(UnstableApi::class)
@Composable
fun FullscreenPreviewOverlay(
  preview: PreviewItem,
  app: AppItem?,
  onLaunchPreviewInApp: (PreviewItem, AppItem?) -> Unit,
  onClose: () -> Unit,
) {
  val colors = ViturTheme.colors
  var showControls by remember { mutableStateOf(true) }
  var isMuted by remember { mutableStateOf(false) }
  var controlsInteractionTick by remember { mutableIntStateOf(0) }
  val canOpenInApp = app != null && app.isInstalled && !app.isCamera
  val idleFocusRequester = remember { FocusRequester() }
  val openAppFocusRequester = remember { FocusRequester() }
  val closeFocusRequester = remember { FocusRequester() }

  LaunchedEffect(showControls, controlsInteractionTick) {
    if (showControls) {
      delay(6500L)
      showControls = false
    }
  }

  LaunchedEffect(showControls) {
    delay(80L)
    val target =
      when {
        !showControls -> idleFocusRequester
        canOpenInApp -> openAppFocusRequester
        else -> closeFocusRequester
      }
    runCatching { target.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onClose,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    DisposableEffect(dialogWindow) {
      dialogWindow?.apply {
        setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        setDimAmount(0f)
        decorView.setPadding(0, 0, 0, 0)
      }
      onDispose {}
    }

    BackHandler(onBack = onClose)

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black)
          .onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown) {
              when (keyEvent.key) {
                Key.Back, Key.Escape -> {
                  onClose()
                  true
                }
                Key.DirectionUp,
                Key.DirectionDown,
                Key.DirectionLeft,
                Key.DirectionRight,
                Key.DirectionCenter,
                Key.Enter,
                Key.NumPadEnter -> {
                  controlsInteractionTick++
                  if (!showControls) {
                    showControls = true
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
          .testTag("fullscreen_preview_overlay")
    ) {
      Box(
        modifier =
          Modifier.size(1.dp)
            .focusProperties { canFocus = !showControls }
            .focusRequester(idleFocusRequester)
            .focusable()
      )

      var isDecoderReady by remember(preview.id, preview.videoUrl, preview.youtubeVideoId) {
        mutableStateOf(false)
      }
      LaunchedEffect(preview.id, preview.videoUrl, preview.youtubeVideoId) {
        // Give any suppressed background camera/carousel MediaCodec time to release cleanly
        // before spawning the fullscreen trailer decoder on Android TV SoCs.
        delay(220L)
        isDecoderReady = true
      }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .focusProperties { canFocus = false }
            .pointerInput(Unit) {
              detectTapGestures {
                showControls = !showControls
                if (showControls) controlsInteractionTick++
              }
            }
      ) {
        if (!isDecoderReady) {
          PreviewCardBackdrop(preview = preview, modifier = Modifier.fillMaxSize())
        } else if (!preview.videoUrl.isNullOrBlank()) {
          Media3VideoBox(
            videoUrl = preview.videoUrl,
            forceHlsMimeType = preview.videoUrl.contains(".m3u8", ignoreCase = true),
            muted = isMuted,
            autoPlay = true,
            loop = true,
            useTextureView = false,
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT,
            modifier = Modifier.fillMaxSize(),
          )
        } else if (!preview.youtubeVideoId.isNullOrBlank()) {
          YouTubePreviewBox(
            videoId = preview.youtubeVideoId,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          PreviewCardBackdrop(preview = preview, modifier = Modifier.fillMaxSize())
        }
      }

      AnimatedVisibility(
        visible = showControls,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.BottomCenter),
      ) {
        val bottomGradient =
          remember(colors) {
            Brush.verticalGradient(
              listOf(
                Color.Transparent,
                colors.backgroundDeep.copy(alpha = 0.86f),
                colors.backgroundDeep.copy(alpha = 0.96f),
              )
            )
          }
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(bottomGradient)
              .windowInsetsPadding(WindowInsets.safeDrawing)
              .padding(24.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = preview.title,
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = preview.subtitle,
              color = colors.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.focusGroup(),
          ) {
            IconPillButton(
              icon =
                if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                else Icons.AutoMirrored.Rounded.VolumeUp,
              label = if (isMuted) "Звук выкл" else "Звук",
              onClick = {
                controlsInteractionTick++
                isMuted = !isMuted
              },
              modifier = Modifier.testTag("preview_fullscreen_mute"),
            )
            if (canOpenInApp) {
              IconPillButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                label = "Открыть ${app!!.title}",
                onClick = {
                  onLaunchPreviewInApp(preview, app)
                },
                modifier =
                  Modifier.focusRequester(openAppFocusRequester)
                    .testTag("preview_fullscreen_open_app"),
              )
            }
            IconPillButton(
              icon = Icons.Rounded.Close,
              label = "Закрыть",
              onClick = onClose,
              modifier =
                Modifier.then(if (!canOpenInApp) Modifier.focusRequester(closeFocusRequester) else Modifier)
                  .testTag("preview_fullscreen_close"),
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun IconPillButton(
  icon: ImageVector,
  label: String,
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
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "icon_pill_focus",
    )
  val bgBrush =
    remember(colors) {
      Brush.horizontalGradient(
        listOf(
          colors.surfaceGlassStrong.copy(alpha = 0.94f),
          colors.surfaceGlass.copy(alpha = 0.88f),
        )
      )
    }

  Surface(
    modifier =
      modifier
        .defaultMinSize(minWidth = 128.dp, minHeight = 48.dp)
        .height(48.dp)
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
    shape = RoundedCornerShape(14.dp),
    color = Color.Transparent,
    border = BorderStroke(width = 1.2.dp, color = Color.White.copy(alpha = 0.22f)),
  ) {
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 128.dp).fillMaxHeight().background(bgBrush),
      contentAlignment = Alignment.Center,
    ) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = colors.glowAccent,
        borderColor = colors.borderFocus,
        borderWidth = 2.8.dp,
        focusFillColor = colors.pillGradientStart.copy(alpha = 0.48f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (active) Color.White else colors.textPrimary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          color = if (active) Color.White else colors.textPrimary,
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
internal fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  val colors = ViturTheme.colors
  val isMacOs = com.example.ui.theme.LocalViturLayoutTheme.current.isMacOsStyle
  var isFocused by remember { mutableStateOf(false) }
  var isHovered by remember { mutableStateOf(false) }
  val active = isFocused || isHovered
  val focusProgressState =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "setting_toggle_focus",
    )

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer {
          val s = 1f + 0.022f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(title) {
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
          onClick = { onCheckedChange(!checked) },
        ),
    shape = RoundedCornerShape(14.dp),
    color = if (isMacOs) Color(0x88131722) else colors.surfaceGlass,
    border = BorderStroke(width = 1.dp, color = if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 14.dp,
        accentColor = if (isMacOs) Color.White else colors.glowAccent,
        borderColor = if (isMacOs) Color.White else colors.borderFocus,
        borderWidth = if (isMacOs) 1.5.dp else 2.5.dp,
        focusFillColor = if (isMacOs) Color(0xF0EEF2F7) else colors.surfaceGlassStrong.copy(alpha = 0.72f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (icon != null) {
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(
                    when {
                      isMacOs && active -> Color(0x220F172A)
                      checked && isMacOs -> Color(0xFF0A84FF)
                      checked -> colors.activePill
                      isMacOs -> Color.White.copy(alpha = 0.12f)
                      else -> colors.glowAccent.copy(alpha = 0.14f)
                    }
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint =
                  when {
                    isMacOs && active -> Color(0xFF0F172A)
                    checked || isMacOs -> Color.White
                    else -> colors.glowAccent
                  },
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = title,
              color =
                when {
                  isMacOs && active -> Color(0xFF0F172A)
                  active -> Color.White
                  else -> colors.textPrimary
                },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            )
            Text(
              text = subtitle,
              color =
                when {
                  isMacOs && active -> Color(0xFF475569)
                  active -> colors.glowAccent
                  else -> colors.textSecondary
                },
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
          checked = checked,
          onCheckedChange = onCheckedChange,
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = if (isMacOs) Color(0xFF30D158) else colors.activePill,
            ),
        )
      }
    }
  }
}

@Composable
fun AppearanceDialog(
  currentThemeId: String,
  onSelectTheme: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val initialFocus = remember { FocusRequester() }
  LaunchedEffect(Unit) {
    delay(200L)
    runCatching { initialFocus.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 640.dp)
          .fillMaxWidth(0.9f)
          .heightIn(max = 580.dp)
          .testTag("appearance_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF121722),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Оформление интерфейса",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        HorizontalDivider(color = colors.borderSubtle)

        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ViturThemes.forEachIndexed { index, theme ->
            val selected = theme.id == currentThemeId
            AppearanceThemeRow(
              themeInfo = theme,
              selected = selected,
              onClick = {
                onSelectTheme(theme.id)
                onDismiss()
              },
              modifier = if (index == 0) Modifier.focusRequester(initialFocus) else Modifier,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AppearanceThemeRow(
  themeInfo: com.example.ui.theme.ViturThemeInfo,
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
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "theme_row_focus",
    )
  val baseBorder = if (selected) colors.glowAccent else colors.borderSubtle
  val bgBrush =
    remember(selected, themeInfo, colors) {
      if (selected) {
        Brush.horizontalGradient(listOf(themeInfo.surfaceColor.copy(alpha = 0.9f), themeInfo.backgroundDeep))
      } else {
        Brush.horizontalGradient(listOf(colors.surfaceGlass, colors.surfaceGlass))
      }
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 64.dp)
        .graphicsLayer {
          val s = 1f + 0.02f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(themeInfo.id) {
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
        )
        .testTag("theme_option_${themeInfo.id}"),
    shape = RoundedCornerShape(16.dp),
    color = Color.Transparent,
    border = BorderStroke(width = if (selected) 1.8.dp else 1.dp, color = baseBorder),
  ) {
    Box(modifier = Modifier.fillMaxWidth().background(bgBrush)) {
      FocusHighlightOverlay(
        focusProgressState = focusProgressState,
        cornerRadius = 16.dp,
        accentColor = themeInfo.accentColor,
        borderColor = colors.borderFocus,
        borderWidth = 2.5.dp,
        focusFillColor = themeInfo.surfaceColor.copy(alpha = 0.55f),
        modifier = Modifier.matchParentSize(),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(themeInfo.backgroundDeep))
          Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(themeInfo.primaryGlow))
          Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(themeInfo.accentColor))
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = themeInfo.name,
              color = if (selected || active) Color.White else colors.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (selected || active) FontWeight.Bold else FontWeight.SemiBold,
            )
            if (selected) {
              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(6.dp))
                    .background(colors.glowAccent.copy(alpha = 0.26f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "Активна",
                  color = colors.glowAccent,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = themeInfo.description,
            color = colors.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (selected) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .background(colors.glowAccent),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}
