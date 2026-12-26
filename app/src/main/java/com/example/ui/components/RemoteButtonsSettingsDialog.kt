package com.example.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.model.AppItem
import com.example.model.HdmiInputItem
import com.example.model.RemoteButtonActionType
import com.example.model.RemoteButtonBinding
import com.example.model.RemoteButtonDefaults
import com.example.service.RemoteKeyAccessibilityService
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

private sealed interface RemoteDialogView {
  data object List : RemoteDialogView
  data class Detail(val bindingId: String) : RemoteDialogView
  data class Capture(val bindingId: String) : RemoteDialogView
  data class ActionPicker(val bindingId: String) : RemoteDialogView
  data object AddCustom : RemoteDialogView
}

private const val REMOTE_SLOTS_PER_PAGE = 8
private const val REMOTE_GRID_COLUMNS = 2
private const val REMOTE_GRID_ROWS = 4
private val REMOTE_GRID_PAGE_HEIGHT = 326.dp

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RemoteButtonsSettingsDialog(
  bindings: List<RemoteButtonBinding>,
  allApps: List<AppItem>,
  hdmiInputs: List<HdmiInputItem>,
  yandexScenarios: List<YandexScenario>,
  yandexDevices: List<YandexSmartDevice> = emptyList(),
  onBindKey: (bindingId: String, keyCode: Int, scanCode: Int) -> Boolean,
  onClearKey: (bindingId: String) -> Unit,
  onSelectAction: (
    bindingId: String,
    actionType: RemoteButtonActionType,
    targetId: String,
    targetLabel: String,
  ) -> Unit,
  onAddCustom: (label: String) -> String?,
  onRemoveCustom: (bindingId: String) -> Unit,
  onRegisterCaptureListener: (((keyCode: Int, scanCode: Int) -> Unit)?) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isServiceConnected by RemoteKeyAccessibilityService.isServiceConnected.collectAsStateWithLifecycle()
  var isServiceEnabledInSettings by remember {
    mutableStateOf(RemoteKeyAccessibilityService.isServiceEnabledInSettings(context))
  }
  var isRestrictedBlocked by remember {
    mutableStateOf(RemoteKeyAccessibilityService.isRestrictedSettingsBlocked(context))
  }
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        isServiceEnabledInSettings = RemoteKeyAccessibilityService.isServiceEnabledInSettings(context)
        isRestrictedBlocked = RemoteKeyAccessibilityService.isRestrictedSettingsBlocked(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  val isServiceActive = isServiceConnected || isServiceEnabledInSettings
  val showRestrictedHintBanner =
    !isServiceActive && (isRestrictedBlocked || Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)

  var currentView by remember { mutableStateOf<RemoteDialogView>(RemoteDialogView.List) }
  var currentPage by remember { mutableIntStateOf(0) }
  var captureHint by remember { mutableStateOf<String?>(null) }
  var lastCapturedReadout by remember { mutableStateOf<String?>(null) }
  var customName by remember { mutableStateOf("") }

  val initialFocus = remember { FocusRequester() }
  val slotRequesters = remember { List(REMOTE_SLOTS_PER_PAGE) { FocusRequester() } }
  val gridBridgeFocusRequester = remember { FocusRequester() }
  var pendingFocusSlot by remember { mutableIntStateOf(-1) }
  var focusRequestTick by remember { mutableIntStateOf(0) }
  var allowGridBridgeFocus by remember { mutableStateOf(false) }

  // Include the "Добавить свою кнопку" tile as the final slot across all pages:
  // with 7 presets everything stays on 1 clean 2x4 page; when adding an 8th button,
  // it lands directly on page 1 and "Добавить свою кнопку" moves smoothly to page 2.
  val allEntries: List<RemoteButtonBinding?> =
    remember(bindings) { bindings.map<RemoteButtonBinding, RemoteButtonBinding?> { it } + null }
  val pages =
    remember(allEntries) {
      val chunked = allEntries.chunked(REMOTE_SLOTS_PER_PAGE)
      if (chunked.isEmpty()) listOf(listOf<RemoteButtonBinding?>(null)) else chunked
    }
  val totalPages = pages.size.coerceAtLeast(1)
  if (currentPage >= totalPages) {
    currentPage = (totalPages - 1).coerceAtLeast(0)
  }
  val safePage = currentPage.coerceIn(0, totalPages - 1)
  val learnedCount = remember(bindings) { bindings.count { RemoteButtonDefaults.hasLearnedKey(it) } }

  fun requestPageWithFocus(targetPage: Int, slotInPage: Int) {
    val clamped = targetPage.coerceIn(0, totalPages - 1)
    if (clamped == safePage) return
    allowGridBridgeFocus = true
    runCatching { gridBridgeFocusRequester.requestFocus() }
    pendingFocusSlot = slotInPage
    currentPage = clamped
    focusRequestTick++
  }

  val backToList: (String?) -> Unit = { focusBindingId ->
    captureHint = null
    if (focusBindingId != null) {
      val idx = bindings.indexOfFirst { it.id == focusBindingId }
      if (idx >= 0) {
        currentPage = (idx / REMOTE_SLOTS_PER_PAGE).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        pendingFocusSlot = idx % REMOTE_SLOTS_PER_PAGE
        focusRequestTick++
      }
    }
    currentView = RemoteDialogView.List
  }

  val activeBinding: RemoteButtonBinding? =
    when (val v = currentView) {
      is RemoteDialogView.Detail -> bindings.firstOrNull { it.id == v.bindingId }
      is RemoteDialogView.Capture -> bindings.firstOrNull { it.id == v.bindingId }
      is RemoteDialogView.ActionPicker -> bindings.firstOrNull { it.id == v.bindingId }
      else -> null
    }

  val handleCapturedKey: (keyCode: Int, scanCode: Int) -> Boolean = { keyCode, scanCode ->
    val captureTarget = (currentView as? RemoteDialogView.Capture)?.bindingId
    if (captureTarget == null) {
      false
    } else {
      lastCapturedReadout = RemoteButtonDefaults.formatKeyLabel(keyCode, scanCode)
      if (RemoteButtonDefaults.isProtectedKey(keyCode, scanCode)) {
        captureHint = "Эта клавиша зарезервирована для навигации ТВ — нажмите другую кнопку."
        true
      } else {
        val ok = onBindKey(captureTarget, keyCode, scanCode)
        if (ok) {
          captureHint = null
          currentView = RemoteDialogView.Detail(captureTarget)
        } else {
          captureHint = "Не удалось сохранить код клавиши."
        }
        true
      }
    }
  }

  DisposableEffect(currentView, onBindKey) {
    val captureTarget = (currentView as? RemoteDialogView.Capture)?.bindingId
    if (captureTarget != null) {
      captureHint = null
      val listener: (Int, Int) -> Unit = { keyCode, scanCode ->
        handleCapturedKey(keyCode, scanCode)
      }
      onRegisterCaptureListener(listener)
      RemoteKeyAccessibilityService.captureListener = listener
    } else {
      onRegisterCaptureListener(null)
      RemoteKeyAccessibilityService.captureListener = null
    }
    onDispose {
      onRegisterCaptureListener(null)
      RemoteKeyAccessibilityService.captureListener = null
    }
  }

  LaunchedEffect(currentView) {
    delay(90L)
    if (currentView is RemoteDialogView.List && pendingFocusSlot >= 0) {
      return@LaunchedEffect
    }
    runCatching {
      if (currentView is RemoteDialogView.List && isServiceActive) {
        slotRequesters[0].requestFocus()
      } else {
        initialFocus.requestFocus()
      }
    }
  }

  LaunchedEffect(focusRequestTick, currentView) {
    if (currentView is RemoteDialogView.List && focusRequestTick > 0 && pendingFocusSlot >= 0) {
      val slot = pendingFocusSlot
      pendingFocusSlot = -1
      withFrameNanos {}
      withFrameNanos {}
      val pageSize = pages.getOrElse(currentPage) { emptyList() }.size
      if (pageSize > 0) {
        val target = slot.coerceIn(0, pageSize - 1)
        val ok = runCatching { slotRequesters[target].requestFocus() }.isSuccess
        if (!ok) {
          delay(45L)
          runCatching { slotRequesters[target].requestFocus() }
        }
      }
      withFrameNanos {}
      allowGridBridgeFocus = false
    }
  }

  val handleBack: () -> Unit = {
    when (val v = currentView) {
      RemoteDialogView.List -> {
        if (safePage > 0) requestPageWithFocus(safePage - 1, 0) else onDismiss()
      }
      is RemoteDialogView.Detail -> backToList(v.bindingId)
      is RemoteDialogView.Capture -> currentView = RemoteDialogView.Detail(v.bindingId)
      is RemoteDialogView.ActionPicker -> currentView = RemoteDialogView.Detail(v.bindingId)
      RemoteDialogView.AddCustom -> backToList(null)
    }
  }

  BackHandler(enabled = true, onBack = handleBack)

  val isListView = currentView is RemoteDialogView.List
  val headerGradient =
    remember(colors.glowAccent) {
      Brush.horizontalGradient(
        listOf(
          colors.glowAccent.copy(alpha = 0.22f),
          Color(0xFF1E293B).copy(alpha = 0.14f),
          Color.Transparent,
        )
      )
    }
  val dialogBgGradient =
    remember {
      Brush.verticalGradient(
        listOf(
          Color(0xFF161D2E),
          Color(0xFF0F1420),
        )
      )
    }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onRawKeyCapture =
      if (currentView is RemoteDialogView.Capture) handleCapturedKey else null,
    onBackKey = handleBack,
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = if (isListView) 860.dp else 640.dp)
          .fillMaxWidth(if (isListView) 0.92f else 0.90f)
          .heightIn(
            max =
              if (isListView) {
                if (showRestrictedHintBanner) 590.dp else 520.dp
              } else {
                560.dp
              }
          )
          .testTag("remote_buttons_settings_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = Color(0xFF111623),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(dialogBgGradient)
            .then(if (isListView) Modifier else Modifier.verticalScroll(rememberScrollState()))
            .padding(
              horizontal = if (isListView) 24.dp else 22.dp,
              vertical = if (isListView) 18.dp else 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (isListView) 12.dp else 12.dp),
      ) {
        // Header
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .then(
                if (isListView) {
                  Modifier.clip(RoundedCornerShape(16.dp))
                    .background(headerGradient)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                } else {
                  Modifier
                }
              ),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (!isListView) {
            IconButton(
              onClick = {
                when (val v = currentView) {
                  is RemoteDialogView.Capture -> currentView = RemoteDialogView.Detail(v.bindingId)
                  is RemoteDialogView.ActionPicker -> currentView = RemoteDialogView.Detail(v.bindingId)
                  is RemoteDialogView.Detail -> backToList(v.bindingId)
                  else -> backToList(null)
                }
              },
              modifier = Modifier.testTag("remote_buttons_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Назад",
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
          } else {
            Box(
              modifier =
                Modifier.size(42.dp)
                  .clip(RoundedCornerShape(13.dp))
                  .background(colors.glowAccent.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SettingsRemote,
                contentDescription = null,
                tint = colors.glowAccent,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          val headerTitle =
            when (currentView) {
              RemoteDialogView.List -> "Кнопки пульта"
              is RemoteDialogView.Detail -> activeBinding?.label ?: "Кнопка"
              is RemoteDialogView.Capture -> "Обучение: ${activeBinding?.label ?: ""}"
              is RemoteDialogView.ActionPicker -> "Действие: ${activeBinding?.label ?: ""}"
              RemoteDialogView.AddCustom -> "Новая кнопка"
            }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
              text = headerTitle,
              color = colors.textPrimary,
              style = if (isListView) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isListView) {
              val pageHint =
                if (totalPages > 1) " • Стр. ${safePage + 1} из $totalPages" else ""
              Text(
                text = "Обучено: $learnedCount из ${bindings.size}$pageHint",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (isListView) {
            Row(
              modifier =
                Modifier.focusGroup()
                  .focusProperties { canFocus = !allowGridBridgeFocus },
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AccessibilityStatusPill(
                isActive = isServiceActive,
                onClick = { RemoteKeyAccessibilityService.openAccessibilitySettings(context) },
                modifier =
                  Modifier.then(
                      if (!isServiceActive) Modifier.focusRequester(initialFocus) else Modifier
                    )
                    .testTag(
                      if (isServiceActive) "remote_accessibility_status_active"
                      else "remote_accessibility_enable_button"
                    ),
              )
            }
          }
        }

        if (isListView && showRestrictedHintBanner) {
          val bannerAccent = if (isRestrictedBlocked) Color(0xFFF59E0B) else Color(0xFF38BDF8)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(bannerAccent.copy(alpha = 0.14f))
                .border(1.dp, bannerAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .focusGroup()
                .focusProperties { canFocus = !allowGridBridgeFocus }
                .testTag("remote_restricted_settings_banner"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = bannerAccent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                "Android 13–14: если переключатель сразу гаснет — откройте «О приложении» → ⋮ → «Разрешить ограниченные настройки».",
              color = colors.textPrimary.copy(alpha = 0.92f),
              style = MaterialTheme.typography.bodySmall,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            var infoBtnFocused by remember { mutableStateOf(false) }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (infoBtnFocused) bannerAccent else Color.White.copy(alpha = 0.12f),
              border =
                BorderStroke(
                  width = if (infoBtnFocused) 1.5.dp else 1.dp,
                  color = if (infoBtnFocused) Color.White else bannerAccent.copy(alpha = 0.65f),
                ),
              modifier =
                Modifier.height(48.dp)
                  .onFocusChanged { infoBtnFocused = it.isFocused }
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { RemoteKeyAccessibilityService.openAppInfoSettings(context) },
                  )
                  .testTag("remote_open_app_info_button"),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "О приложении",
                  color = if (infoBtnFocused) Color(0xFF0B1120) else colors.textPrimary,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }
          }
        }

        when (val v = currentView) {
          RemoteDialogView.List -> {
            val pageEntries = pages.getOrElse(safePage) { emptyList() }
            val rows = remember(pageEntries) { pageEntries.chunked(REMOTE_GRID_COLUMNS) }
            val totalRowsOnPage = rows.size.coerceAtLeast(1)

            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .then(if (totalPages > 1) Modifier.height(REMOTE_GRID_PAGE_HEIGHT) else Modifier),
            ) {
              // Invisible bridge holds focus during page transitions so focus never leaps to the header.
              Box(
                modifier =
                  Modifier.size(1.dp)
                    .align(Alignment.TopStart)
                    .focusRequester(gridBridgeFocusRequester)
                    .focusProperties { canFocus = allowGridBridgeFocus }
                    .focusable()
              )

              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(end = if (totalPages > 1) 44.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rows.forEachIndexed { rowIdx, rowItems ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    rowItems.forEachIndexed { colIdx, slotBinding ->
                      val globalSlotIdx = rowIdx * REMOTE_GRID_COLUMNS + colIdx
                      val isBottomRowInCol = globalSlotIdx + REMOTE_GRID_COLUMNS >= pageEntries.size
                      val pagingModifier =
                        Modifier.focusRequester(slotRequesters[globalSlotIdx])
                          .focusProperties {
                            up =
                              if (rowIdx == 0 && safePage > 0) FocusRequester.Cancel
                              else FocusRequester.Default
                          }
                          .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) {
                              return@onPreviewKeyEvent false
                            }
                            when (keyEvent.key) {
                              Key.DirectionDown -> {
                                if (isBottomRowInCol) {
                                  if (safePage < totalPages - 1) {
                                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                                      val nextCount =
                                        pages.getOrElse(safePage + 1) { emptyList() }.size.coerceAtLeast(1)
                                      val targetSlot = colIdx.coerceAtMost(nextCount - 1)
                                      requestPageWithFocus(safePage + 1, targetSlot)
                                    }
                                    true
                                  } else {
                                    rowIdx == totalRowsOnPage - 1
                                  }
                                } else {
                                  false
                                }
                              }
                              Key.DirectionUp -> {
                                if (rowIdx == 0 && safePage > 0) {
                                  if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                                    val prevCount =
                                      pages.getOrElse(safePage - 1) { emptyList() }.size.coerceAtLeast(1)
                                    val prevLastRow = (prevCount - 1) / REMOTE_GRID_COLUMNS
                                    val candidate = prevLastRow * REMOTE_GRID_COLUMNS + colIdx
                                    val targetSlot = candidate.coerceAtMost(prevCount - 1)
                                    requestPageWithFocus(safePage - 1, targetSlot)
                                  }
                                  true
                                } else {
                                  false
                                }
                              }
                              else -> false
                            }
                          }
                      if (slotBinding != null) {
                        RemoteButtonGridCard(
                          binding = slotBinding,
                          slotNumber = safePage * REMOTE_SLOTS_PER_PAGE + globalSlotIdx,
                          onClick = { currentView = RemoteDialogView.Detail(slotBinding.id) },
                          modifier =
                            Modifier.weight(1f)
                              .then(pagingModifier)
                              .testTag("remote_button_row_${slotBinding.id}"),
                        )
                      } else {
                        AddCustomGridCard(
                          onClick = {
                            customName = ""
                            currentView = RemoteDialogView.AddCustom
                          },
                          modifier =
                            Modifier.weight(1f)
                              .then(pagingModifier)
                              .testTag("remote_button_add_custom"),
                        )
                      }
                    }
                    if (rowItems.size == 1) {
                      Spacer(modifier = Modifier.weight(1f))
                    }
                  }
                }
              }

              if (totalPages > 1) {
                VerticalRemotePageIndicator(
                  activePage = safePage,
                  pageCount = totalPages,
                  onSelectPage = { p -> requestPageWithFocus(p, 0) },
                  modifier =
                    Modifier.align(Alignment.CenterEnd)
                      .padding(end = 4.dp)
                      .testTag("remote_buttons_page_indicator"),
                )
              }
            }
          }

          is RemoteDialogView.Detail -> {
            val item = activeBinding
            if (item == null) {
              backToList(null)
            } else {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "Код клавиши: ${RemoteButtonDefaults.formatKeyLabel(item.keyCode, item.scanCode)}",
                    color =
                      if (RemoteButtonDefaults.hasLearnedKey(item)) colors.glowAccent
                      else colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "Действие: ${RemoteButtonDefaults.formatActionSummary(item)}",
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }

              RemoteOptionRow(
                title =
                  if (RemoteButtonDefaults.hasLearnedKey(item)) "Переобучить клавишу"
                  else "Обучить клавишу",
                subtitle = "Нажмите кнопку «${item.label}» на пульте, чтобы запомнить её код",
                icon = Icons.Rounded.Keyboard,
                accentTint = colors.glowAccent,
                onClick = { currentView = RemoteDialogView.Capture(item.id) },
                modifier =
                  Modifier.focusRequester(initialFocus).testTag("remote_button_learn_key"),
              )

              RemoteOptionRow(
                title = "Выбрать действие",
                subtitle = RemoteButtonDefaults.formatActionSummary(item),
                icon = Icons.Rounded.Apps,
                accentTint = colors.glowAccent,
                onClick = { currentView = RemoteDialogView.ActionPicker(item.id) },
                modifier = Modifier.testTag("remote_button_pick_action"),
              )

              if (RemoteButtonDefaults.hasLearnedKey(item)) {
                RemoteOptionRow(
                  title = "Сбросить привязку клавиши",
                  subtitle = "Очистить запомненный код кнопки",
                  icon = Icons.Rounded.RestartAlt,
                  accentTint = colors.textSecondary,
                  onClick = { onClearKey(item.id) },
                  modifier = Modifier.testTag("remote_button_clear_key"),
                )
              }

              if (!item.isPreset) {
                RemoteOptionRow(
                  title = "Удалить кнопку",
                  subtitle = "Убрать пользовательский слот из списка",
                  icon = Icons.Rounded.DeleteOutline,
                  accentTint = colors.liveRed,
                  onClick = {
                    onRemoveCustom(item.id)
                    backToList(null)
                  },
                  modifier = Modifier.testTag("remote_button_delete_custom"),
                )
              }
            }
          }

          is RemoteDialogView.Capture -> {
            val item = activeBinding
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = colors.glowAccent.copy(alpha = 0.12f),
              border = BorderStroke(1.5.dp, colors.glowAccent.copy(alpha = 0.55f)),
              modifier = Modifier.fillMaxWidth().testTag("remote_button_capture_box"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(CircleShape)
                      .background(colors.glowAccent.copy(alpha = 0.22f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SettingsRemote,
                    contentDescription = null,
                    tint = colors.glowAccent,
                    modifier = Modifier.size(26.dp),
                  )
                }
                Text(
                  text = "Нажмите кнопку «${item?.label.orEmpty()}» на пульте…",
                  color = colors.textPrimary,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (isServiceActive) {
                      "Служба перехвата активна — нажмите любую кнопку (даже Patch wall). Для отмены нажмите «Назад»."
                    } else {
                      "Служба перехвата выключена! Фирменные кнопки могут не ловиться — включите её в списке «Кнопки пульта»."
                    },
                  color = if (isServiceActive) colors.textSecondary else Color(0xFFFBBF24),
                  style = MaterialTheme.typography.bodySmall,
                )
                if (!lastCapturedReadout.isNullOrBlank()) {
                  Text(
                    text = "Последнее нажатие: $lastCapturedReadout",
                    color = colors.glowAccent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                if (!captureHint.isNullOrBlank()) {
                  Text(
                    text = captureHint.orEmpty(),
                    color = colors.liveRed,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                  )
                }
              }
            }

            RemoteOptionRow(
              title = "Отмена",
              subtitle = "Вернуться назад без сохранения",
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              accentTint = colors.textSecondary,
              onClick = { currentView = RemoteDialogView.Detail(v.bindingId) },
              modifier = Modifier.focusRequester(initialFocus).testTag("remote_button_capture_cancel"),
            )
          }

          is RemoteDialogView.ActionPicker -> {
            val item = activeBinding
            if (item == null) {
              backToList(null)
            } else {
              val choose: (RemoteButtonActionType, String, String) -> Unit = { type, id, label ->
                onSelectAction(item.id, type, id, label)
                currentView = RemoteDialogView.Detail(item.id)
              }

              val quickActions =
                listOf(
                  Triple(RemoteButtonActionType.NONE, Icons.Rounded.Block, "Отключить действие"),
                  Triple(RemoteButtonActionType.OPEN_CAMERA, Icons.Rounded.Videocam, "Развернуть камеру"),
                  Triple(RemoteButtonActionType.ADJUST_BRIGHTNESS, Icons.Rounded.Bedtime, "Программное затемнение и ползунок"),
                  Triple(RemoteButtonActionType.BOOST_TV, Icons.Rounded.Bolt, "Очистить память и кэш"),
                  Triple(RemoteButtonActionType.TOGGLE_MUTE, Icons.AutoMirrored.Rounded.VolumeOff, "Переключить звук"),
                  Triple(RemoteButtonActionType.OPEN_YANDEX_HOME, Icons.Rounded.Home, "Открыть окно Умного дома"),
                  Triple(RemoteButtonActionType.OPEN_WEATHER, Icons.Rounded.WbSunny, "Перейти на вкладку погоды"),
                  Triple(RemoteButtonActionType.START_SCREENSAVER, Icons.Rounded.Wallpaper, "Сразу включить заставку"),
                  Triple(RemoteButtonActionType.OPEN_SYSTEM_SETTINGS, Icons.Rounded.Settings, "Системные настройки ТВ"),
                )

              quickActions.forEachIndexed { idx, (type, icon, subtitle) ->
                val isSelected = item.actionType == type && item.targetId.isBlank()
                RemoteOptionRow(
                  title = type.label,
                  subtitle = subtitle,
                  icon = icon,
                  accentTint = if (isSelected) colors.glowAccent else colors.textSecondary,
                  trailingIcon = if (isSelected) Icons.Rounded.CheckCircle else null,
                  onClick = { choose(type, "", "") },
                  modifier =
                    Modifier
                      .then(if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier)
                      .testTag("remote_action_${type.name.lowercase()}"),
                )
              }

              if (hdmiInputs.isNotEmpty()) {
                SectionLabel("HDMI входы")
                hdmiInputs.forEach { hdmi ->
                  val isSelected =
                    item.actionType == RemoteButtonActionType.OPEN_HDMI && item.targetId == hdmi.id
                  RemoteOptionRow(
                    title = hdmi.title,
                    subtitle = "Переключить источник сигнала",
                    icon = Icons.Rounded.Input,
                    accentTint = if (isSelected) colors.glowAccent else colors.textSecondary,
                    trailingIcon = if (isSelected) Icons.Rounded.CheckCircle else null,
                    onClick = { choose(RemoteButtonActionType.OPEN_HDMI, hdmi.id, hdmi.title) },
                  )
                }
              }

              val switchableDevices =
                remember(yandexDevices) {
                  yandexDevices.filter { it.supportsOnOff }.sortedBy { it.name.lowercase() }
                }
              if (switchableDevices.isNotEmpty()) {
                SectionLabel("Свет и устройства Яндекс Умный дом")
                switchableDevices.forEach { device ->
                  val isSelected =
                    item.actionType == RemoteButtonActionType.TOGGLE_YANDEX_DEVICE &&
                      item.targetId == device.id
                  RemoteOptionRow(
                    title = device.name,
                    subtitle = "${device.roomName} • Включить / выключить",
                    icon = Icons.Rounded.Lightbulb,
                    accentTint = if (isSelected) colors.glowAccent else Color(0xFFFBBF24),
                    trailingIcon = if (isSelected) Icons.Rounded.CheckCircle else null,
                    onClick = {
                      choose(RemoteButtonActionType.TOGGLE_YANDEX_DEVICE, device.id, device.name)
                    },
                  )
                }
              }

              if (yandexScenarios.isNotEmpty()) {
                SectionLabel("Сценарии Яндекс Умный дом")
                yandexScenarios.forEach { scenario ->
                  val isSelected =
                    item.actionType == RemoteButtonActionType.RUN_YANDEX_SCENARIO &&
                      item.targetId == scenario.id
                  RemoteOptionRow(
                    title = scenario.name,
                    subtitle = "Запустить сценарий",
                    icon = Icons.Rounded.Home,
                    accentTint = if (isSelected) colors.glowAccent else colors.textSecondary,
                    trailingIcon = if (isSelected) Icons.Rounded.CheckCircle else null,
                    onClick = {
                      choose(RemoteButtonActionType.RUN_YANDEX_SCENARIO, scenario.id, scenario.name)
                    },
                  )
                }
              }

              val launchableApps =
                remember(allApps) {
                  allApps.filter { !it.isCamera && it.packageName != null }.sortedBy { it.title.lowercase() }
                }
              if (launchableApps.isNotEmpty()) {
                SectionLabel("Приложения")
                launchableApps.forEach { app ->
                  val isSelected =
                    item.actionType == RemoteButtonActionType.OPEN_APP && item.targetId == app.id
                  RemoteOptionRow(
                    title = app.title,
                    subtitle = app.categoryLabel,
                    icon = Icons.Rounded.Apps,
                    accentTint = if (isSelected) colors.glowAccent else colors.textSecondary,
                    trailingIcon = if (isSelected) Icons.Rounded.CheckCircle else null,
                    onClick = { choose(RemoteButtonActionType.OPEN_APP, app.id, app.title) },
                  )
                }
              }
            }
          }

          RemoteDialogView.AddCustom -> {
            val addCustomSaveFocus = remember { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current
            OutlinedTextField(
              value = customName,
              onValueChange = { if (it.length <= 24) customName = it },
              label = { Text("Название кнопки") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions =
                KeyboardActions(
                  onDone = {
                    keyboardController?.hide()
                    runCatching { addCustomSaveFocus.requestFocus() }
                  }
                ),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = colors.glowAccent,
                  unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                  focusedTextColor = colors.textPrimary,
                  unfocusedTextColor = colors.textPrimary,
                  focusedLabelColor = colors.glowAccent,
                  unfocusedLabelColor = colors.textSecondary,
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .focusRequester(initialFocus)
                  .focusProperties { down = addCustomSaveFocus }
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                      keyEvent.key == Key.DirectionDown
                    ) {
                      keyboardController?.hide()
                      runCatching { addCustomSaveFocus.requestFocus() }
                      true
                    } else {
                      false
                    }
                  }
                  .testTag("remote_button_custom_name_input"),
            )
            RemoteOptionRow(
              title = "Сохранить и перейти к обучению",
              subtitle = "Добавить кнопку в список",
              icon = Icons.Rounded.CheckCircle,
              accentTint = colors.glowAccent,
              onClick = {
                keyboardController?.hide()
                val createdId = onAddCustom(customName.trim())
                if (createdId != null) {
                  val expectedIndex = bindings.size
                  currentPage = expectedIndex / REMOTE_SLOTS_PER_PAGE
                  currentView = RemoteDialogView.Capture(createdId)
                }
              },
              modifier =
                Modifier.focusRequester(addCustomSaveFocus)
                  .focusProperties { up = initialFocus }
                  .testTag("remote_button_custom_save"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  val colors = ViturTheme.colors
  Spacer(modifier = Modifier.height(2.dp))
  Text(
    text = text,
    color = colors.textSecondary,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun AccessibilityStatusPill(
  isActive: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.04f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "remote_access_pill_scale",
    )
  val accent = if (isActive) Color(0xFF34D399) else Color(0xFFFBBF24)
  val bg =
    when {
      isFocused && isActive -> Color(0xFF10B981).copy(alpha = 0.28f)
      isFocused -> Color(0xFFF59E0B).copy(alpha = 0.30f)
      isActive -> Color(0xFF10B981).copy(alpha = 0.14f)
      else -> Color(0xFFF59E0B).copy(alpha = 0.18f)
    }
  val borderColor =
    when {
      isFocused -> Color.White
      isActive -> accent.copy(alpha = 0.45f)
      else -> accent.copy(alpha = 0.65f)
    }

  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = bg,
      border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
          contentDescription = if (isActive) "Служба перехвата активна" else "Включить службу перехвата",
          tint = accent,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isActive) "Служба активна" else "Включить службу",
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
private fun RemoteButtonGridCard(
  binding: RemoteButtonBinding,
  slotNumber: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.028f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "remote_grid_scale",
    )
  val learned = RemoteButtonDefaults.hasLearnedKey(binding)
  val isPatchWall = binding.id == "preset_patchwall"
  val slotAccent =
    when {
      isPatchWall -> Color(0xFF38BDF8)
      learned -> Color(0xFF34D399)
      else -> colors.glowAccent
    }
  val hasAction = binding.actionType != RemoteButtonActionType.NONE

  Surface(
    shape = RoundedCornerShape(16.dp),
    color =
      when {
        isFocused -> slotAccent.copy(alpha = 0.22f)
        learned -> Color.White.copy(alpha = 0.075f)
        else -> Color.White.copy(alpha = 0.045f)
      },
    border =
      BorderStroke(
        width = if (isFocused) 2.2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            isPatchWall -> slotAccent.copy(alpha = 0.36f)
            learned -> slotAccent.copy(alpha = 0.34f)
            else -> Color.White.copy(alpha = 0.12f)
          },
      ),
    modifier =
      modifier
        .height(74.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (learned || isPatchWall) slotAccent.copy(alpha = 0.18f)
              else Color.White.copy(alpha = 0.08f)
            ),
        contentAlignment = Alignment.Center,
      ) {
        when {
          isPatchWall -> {
            Icon(
              imageVector = Icons.Rounded.Tv,
              contentDescription = null,
              tint = slotAccent,
              modifier = Modifier.size(21.dp),
            )
          }
          binding.isPreset -> {
            Text(
              text = slotNumber.toString(),
              color = if (learned) slotAccent else colors.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          else -> {
            Icon(
              imageVector = if (learned) Icons.Rounded.CheckCircle else Icons.Rounded.SettingsRemote,
              contentDescription = null,
              tint = if (learned) slotAccent else colors.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = binding.label,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color =
              if (learned) slotAccent.copy(alpha = 0.18f)
              else Color.White.copy(alpha = 0.07f),
          ) {
            Text(
              text = RemoteButtonDefaults.formatBadgeLabel(binding),
              color = if (learned) slotAccent else colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = RemoteButtonDefaults.formatActionSummary(binding),
          color = if (hasAction) Color.White.copy(alpha = 0.80f) else colors.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = if (isFocused) Color.White else colors.textSecondary.copy(alpha = 0.7f),
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun AddCustomGridCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.028f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "remote_add_scale",
    )

  Surface(
    shape = RoundedCornerShape(16.dp),
    color =
      if (isFocused) colors.glowAccent.copy(alpha = 0.24f)
      else colors.glowAccent.copy(alpha = 0.08f),
    border =
      BorderStroke(
        width = if (isFocused) 2.2.dp else 1.2.dp,
        color = if (isFocused) Color.White else colors.glowAccent.copy(alpha = 0.42f),
      ),
    modifier =
      modifier
        .height(74.dp)
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.glowAccent.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Добавить свою кнопку",
          tint = colors.glowAccent,
          modifier = Modifier.size(23.dp),
        )
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Добавить свою кнопку",
          color = Color.White,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Задать имя и обучить клавишу",
          color = colors.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun VerticalRemotePageIndicator(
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
        .border(1.dp, Color.White.copy(alpha = 0.16f), containerShape)
        .padding(horizontal = 7.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    repeat(pageCount) { index ->
      val isActive = index == activePage
      val dotColor =
        if (isActive) Color(0xFF22C55E) else Color(0xFF9CA3AF).copy(alpha = 0.48f)
      val dotSize = if (isActive) 11.dp else 8.dp
      Box(
        modifier =
          Modifier.size(dotSize)
            .clip(CircleShape)
            .background(dotColor)
            .then(
              if (isActive) {
                Modifier.border(1.2.dp, Color(0xFF86EFAC).copy(alpha = 0.85f), CircleShape)
              } else {
                Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
              }
            )
            .semantics {
              contentDescription = "Страница ${index + 1} из $pageCount"
            }
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onSelectPage(index) }
            .testTag("remote_buttons_page_dot_$index"),
      )
    }
  }
}

@Composable
private fun RemoteOptionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentTint: Color,
  trailingIcon: ImageVector? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val scaleState =
    animateFloatAsState(
      targetValue = if (isFocused) 1.015f else 1f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "remote_opt_scale",
    )

  Surface(
    shape = RoundedCornerShape(14.dp),
    color =
      if (isFocused) colors.glowAccent.copy(alpha = 0.18f)
      else Color.White.copy(alpha = 0.05f),
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) colors.borderFocus else Color.White.copy(alpha = 0.12f),
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .graphicsLayer {
          val s = scaleState.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isFocused) colors.borderFocus else accentTint,
        modifier = Modifier.size(22.dp),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          color = colors.textSecondary,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (trailingIcon != null) {
        Icon(
          imageVector = trailingIcon,
          contentDescription = null,
          tint = accentTint,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
