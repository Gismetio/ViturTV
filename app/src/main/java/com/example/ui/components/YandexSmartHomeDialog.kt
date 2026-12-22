package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.data.YandexSmartHomeService
import com.example.data.YandexSmartHomeState
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun YandexSmartHomeDialog(
  state: YandexSmartHomeState,
  onSaveToken: (String) -> Unit,
  onClearToken: () -> Unit,
  onOpenTokenSetup: () -> Unit,
  onCancelTokenSetup: () -> Unit,
  onRefresh: () -> Unit,
  onSelectRoom: (String?) -> Unit,
  onToggleDevice: (YandexSmartDevice) -> Unit,
  onChangeBrightness: (YandexSmartDevice, Int) -> Unit,
  onRunScenario: (YandexScenario) -> Unit,
  showOnHomeInsteadOfCarousel: Boolean = false,
  onToggleShowOnHome: (Boolean) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val layoutTheme = LocalViturLayoutTheme.current
  val isMacOs = layoutTheme.isMacOsStyle
  val isPsStyle = layoutTheme.isPlayStationStyle

  val surfaceColor =
    when {
      isMacOs -> Color(0xEE111520)
      isPsStyle -> Color(0xF007122B)
      else -> colors.surfaceElevated
    }
  val cardColor =
    when {
      isMacOs -> Color(0x88161B2A)
      isPsStyle -> Color(0x660E2147)
      else -> colors.surfaceGlass
    }
  val borderColor =
    when {
      isMacOs || isPsStyle -> Color.White.copy(alpha = 0.16f)
      else -> colors.borderSubtle
    }
  val accentColor =
    when {
      isMacOs -> Color(0xFF8B5CF6)
      isPsStyle -> Color(0xFF60A5FA)
      else -> colors.glowAccent
    }

  val primaryFocus = remember { FocusRequester() }
  LaunchedEffect(state.showTokenSetup, state.hasToken) {
    delay(150L)
    runCatching { primaryFocus.requestFocus() }
  }

  val filteredDevices =
    remember(state.devices, state.selectedRoomId) {
      if (state.selectedRoomId == null) state.devices
      else state.devices.filter { it.roomId == state.selectedRoomId }
    }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 760.dp)
          .fillMaxWidth(0.94f)
          .heightIn(max = 620.dp)
          .testTag("yandex_smart_home_dialog"),
      shape = RoundedCornerShape(if (isMacOs) 20.dp else 24.dp),
      color = surfaceColor,
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Header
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
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(accentColor.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = "Умный дом Яндекс",
                tint = accentColor,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Умный дом Яндекс",
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val subtitle =
                when {
                  !state.hasToken || state.showTokenSetup -> "Подключение через OAuth-токен Яндекса"
                  state.isLoading -> "Обновление списка устройств…"
                  state.lastUpdatedLabel.isNotBlank() ->
                    "Устройств: ${state.devices.size} • обновлено в ${state.lastUpdatedLabel}"
                  else -> "Устройств: ${state.devices.size}"
                }
              Text(
                text = subtitle,
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Spacer(modifier = Modifier.width(12.dp))

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (state.hasToken && !state.showTokenSetup) {
              SmartHomePillButton(
                icon = Icons.Rounded.Refresh,
                label = "Обновить",
                enabled = !state.isLoading,
                accentColor = accentColor,
                isMacOs = isMacOs,
                isSecondary = true,
                onClick = onRefresh,
                modifier = Modifier.focusRequester(primaryFocus).testTag("yandex_refresh_button"),
              )
              SmartHomePillButton(
                icon = Icons.Rounded.Key,
                label = "Токен",
                enabled = true,
                accentColor = accentColor,
                isMacOs = isMacOs,
                isSecondary = true,
                onClick = onOpenTokenSetup,
                modifier = Modifier.testTag("yandex_token_button"),
              )
            }
            SmartHomePillButton(
              icon = Icons.Rounded.Close,
              label = "Закрыть",
              enabled = true,
              accentColor = accentColor,
              isMacOs = isMacOs,
              isSecondary = true,
              onClick = onDismiss,
              modifier = Modifier.testTag("yandex_close_button"),
            )
          }
        }

        // Token setup screen
        if (!state.hasToken || state.showTokenSetup) {
          YandexTokenSetupSection(
            hasExistingToken = state.hasToken,
            isLoading = state.isLoading,
            statusMessage = state.statusMessage,
            statusIsError = state.statusIsError,
            accentColor = accentColor,
            cardColor = cardColor,
            borderColor = borderColor,
            isMacOs = isMacOs,
            inputFocusRequester = primaryFocus,
            onSaveToken = onSaveToken,
            onClearToken = onClearToken,
            onCancel = if (state.hasToken) onCancelTokenSetup else onDismiss,
          )
        } else {
          // Toggle: Show Yandex panel instead of video carousel on home screen (pairs with cameras in split mode)
          YandexHomePanelToggleRow(
            checked = showOnHomeInsteadOfCarousel,
            accentColor = accentColor,
            cardColor = cardColor,
            borderColor = borderColor,
            onCheckedChange = onToggleShowOnHome,
          )

          // Collapsible scenarios spoiler
          if (state.scenarios.isNotEmpty()) {
            var scenariosExpanded by remember { mutableStateOf(false) }
            var spoilerFocused by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (scenariosExpanded) accentColor.copy(alpha = 0.14f) else cardColor,
                border =
                  BorderStroke(
                    width = if (spoilerFocused) 2.dp else 1.dp,
                    color =
                      when {
                        spoilerFocused -> Color.White
                        scenariosExpanded -> accentColor.copy(alpha = 0.5f)
                        else -> borderColor
                      },
                  ),
                modifier =
                  Modifier.fillMaxWidth()
                    .height(48.dp)
                    .onFocusChanged { spoilerFocused = it.isFocused }
                    .onPreviewKeyEvent { keyEvent ->
                      val k = keyEvent.key
                      val isSelect =
                        k == Key.DirectionCenter ||
                          k == Key.Enter ||
                          k == Key.NumPadEnter ||
                          keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
                      if (isSelect) {
                        if (
                          keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.nativeKeyEvent.repeatCount == 0
                        ) {
                          scenariosExpanded = !scenariosExpanded
                        }
                        // Consume KeyUp so clickable does not immediately toggle back.
                        true
                      } else {
                        false
                      }
                    }
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                      onClick = { scenariosExpanded = !scenariosExpanded },
                    )
                    .testTag("yandex_scenarios_toggle"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = null,
                      tint = if (scenariosExpanded || spoilerFocused) accentColor else colors.textSecondary,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = "Сценарии",
                      color = colors.textPrimary,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = accentColor.copy(alpha = 0.2f),
                    ) {
                      Text(
                        text = state.scenarios.size.toString(),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Icon(
                    imageVector =
                      if (scenariosExpanded) Icons.Rounded.KeyboardArrowUp
                      else Icons.Rounded.KeyboardArrowDown,
                    contentDescription =
                      if (scenariosExpanded) "Свернуть сценарии" else "Развернуть сценарии",
                    tint = if (spoilerFocused) Color.White else colors.textSecondary,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }

              AnimatedVisibility(
                visible = scenariosExpanded,
                enter = expandVertically(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(150)),
              ) {
                LazyRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                  items(state.scenarios, key = { it.id }) { scenario ->
                    val running = state.runningScenarioId == scenario.id
                    SmartHomePillButton(
                      icon = Icons.Rounded.PlayArrow,
                      label = if (running) "Запуск…" else scenario.name,
                      enabled = state.runningScenarioId == null,
                      accentColor = accentColor,
                      isMacOs = isMacOs,
                      onClick = { onRunScenario(scenario) },
                      modifier = Modifier.testTag("yandex_scenario_${scenario.id}"),
                    )
                  }
                }
              }
            }
          }

          // Room filter row
          if (state.rooms.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              contentPadding = PaddingValues(vertical = 2.dp),
            ) {
              item(key = "room_all") {
                RoomFilterChip(
                  label = "Все (${state.devices.size})",
                  selected = state.selectedRoomId == null,
                  accentColor = accentColor,
                  onClick = { onSelectRoom(null) },
                  modifier = Modifier.testTag("yandex_room_all"),
                )
              }
              items(state.rooms, key = { it.id }) { room ->
                RoomFilterChip(
                  label = room.name,
                  selected = state.selectedRoomId == room.id,
                  accentColor = accentColor,
                  onClick = { onSelectRoom(room.id) },
                  modifier = Modifier.testTag("yandex_room_${room.id}"),
                )
              }
            }
          }

          // Devices area
          when {
            state.isLoading && state.devices.isEmpty() -> {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(color = accentColor, modifier = Modifier.size(34.dp))
              }
            }
            filteredDevices.isEmpty() -> {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text =
                    if (state.devices.isEmpty()) {
                      "В аккаунте Яндекс пока нет устройств или не удалось загрузить список."
                    } else {
                      "В выбранной комнате нет устройств."
                    },
                  color = colors.textSecondary,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(20.dp),
                )
              }
            }
            else -> {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredDevices.chunked(2).forEach { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    pair.forEach { device ->
                      YandexDeviceCard(
                        device = device,
                        isBusy = state.busyDeviceIds.contains(device.id),
                        accentColor = accentColor,
                        cardColor = cardColor,
                        borderColor = borderColor,
                        onToggle = { onToggleDevice(device) },
                        onChangeBrightness = { next -> onChangeBrightness(device, next) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) {
                      Box(modifier = Modifier.weight(1f))
                    }
                  }
                }
              }
            }
          }
        }

        // Status / error banner (connected mode; setup mode shows it right inside setup card above the fold)
        if (state.hasToken && !state.showTokenSetup && !state.statusMessage.isNullOrBlank()) {
          val bannerColor = if (state.statusIsError) Color(0xFFF87171) else Color(0xFF4ADE80)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = bannerColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().testTag("yandex_status_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector =
                  if (state.statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = bannerColor,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = state.statusMessage,
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun YandexTokenSetupSection(
  hasExistingToken: Boolean,
  isLoading: Boolean,
  statusMessage: String?,
  statusIsError: Boolean,
  accentColor: Color,
  cardColor: Color,
  borderColor: Color,
  isMacOs: Boolean,
  inputFocusRequester: FocusRequester,
  onSaveToken: (String) -> Unit,
  onClearToken: () -> Unit,
  onCancel: () -> Unit,
) {
  val colors = ViturTheme.colors
  var tokenInput by remember { mutableStateOf("") }
  var showPlain by remember { mutableStateOf(false) }
  val cleanedInput = remember(tokenInput) { YandexSmartHomeService.sanitizeToken(tokenInput) }
  val looksLikeClientId =
    remember(cleanedInput) { YandexSmartHomeService.isLikelyClientId(cleanedInput) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = cardColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Как подключить умный дом Яндекс",
        color = colors.textPrimary,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "1. Создайте приложение на oauth.yandex.ru с правами iot:view и iot:control и скопируйте его ClientID (32 символа).\n" +
            "2. Откройте на телефоне или ПК: oauth.yandex.ru/authorize?response_type=token&client_id=<ClientID> и нажмите «Разрешить».\n" +
            "3. Вставьте ниже полученный токен y0_... (или всю адресную строку после перехода — лаунчер сам достанет токен).",
        color = colors.textSecondary,
        style = MaterialTheme.typography.bodySmall,
      )

      OutlinedTextField(
        value = tokenInput,
        onValueChange = { raw -> tokenInput = raw.replace("\n", "").replace("\r", "") },
        singleLine = true,
        label = { Text("OAuth-токен Яндекс (y0_...)") },
        placeholder = { Text("y0_AgAAAA... или вся ссылка") },
        visualTransformation =
          if (showPlain) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
          IconButton(onClick = { showPlain = !showPlain }) {
            Icon(
              imageVector = if (showPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = if (showPlain) "Скрыть токен" else "Показать токен",
              tint = colors.textSecondary,
            )
          }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions =
          KeyboardActions(
            onDone = {
              if (!isLoading) onSaveToken(tokenInput)
            }
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = borderColor,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedLabelColor = accentColor,
            unfocusedLabelColor = colors.textSecondary,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .focusRequester(inputFocusRequester)
            .testTag("yandex_token_input"),
      )

      if (isLoading) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          CircularProgressIndicator(
            color = accentColor,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Проверяем токен и загружаем устройства…",
            color = colors.textPrimary,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      } else if (looksLikeClientId && statusMessage.isNullOrBlank()) {
        val hintColor = Color(0xFFFBBF24)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = hintColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, hintColor.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("yandex_client_id_hint"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = hintColor,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                "Похоже, это ClientID (32 символа), а не OAuth-токен (y0_...). Откройте в браузере:\n${YandexSmartHomeService.oauthAuthorizeUrl(cleanedInput)}",
              color = colors.textPrimary,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      } else if (!statusMessage.isNullOrBlank()) {
        val bannerColor = if (statusIsError) Color(0xFFF87171) else Color(0xFF4ADE80)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = bannerColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().testTag("yandex_status_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector =
                if (statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = bannerColor,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = statusMessage,
              color = colors.textPrimary,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (hasExistingToken) {
          SmartHomePillButton(
            icon = Icons.Rounded.Close,
            label = "Отключить",
            enabled = !isLoading,
            accentColor = Color(0xFFEF4444),
            isMacOs = isMacOs,
            isSecondary = true,
            onClick = onClearToken,
            modifier = Modifier.testTag("yandex_disconnect_button"),
          )
        }
        SmartHomePillButton(
          icon = Icons.Rounded.Close,
          label = "Отмена",
          enabled = !isLoading,
          accentColor = accentColor,
          isMacOs = isMacOs,
          isSecondary = true,
          onClick = onCancel,
          modifier = Modifier.testTag("yandex_setup_cancel_button"),
        )
        SmartHomePillButton(
          icon = Icons.Rounded.CheckCircle,
          label = if (isLoading) "Проверка…" else "Подключить",
          enabled = !isLoading,
          accentColor = accentColor,
          isMacOs = isMacOs,
          onClick = { onSaveToken(tokenInput) },
          modifier = Modifier.testTag("yandex_connect_button"),
        )
      }
    }
  }
}

@Composable
private fun YandexDeviceCard(
  device: YandexSmartDevice,
  isBusy: Boolean,
  accentColor: Color,
  cardColor: Color,
  borderColor: Color,
  onToggle: () -> Unit,
  onChangeBrightness: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val focusProgress =
    animateFloatAsState(
      targetValue = if (isFocused) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "yandex_dev_focus",
    )

  val stateColor = if (device.isOn) Color(0xFF4ADE80) else colors.textSecondary
  val icon = remember(device.type) { iconForYandexDeviceType(device.type) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (device.isOn) accentColor.copy(alpha = 0.14f) else cardColor,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) Color.White else if (device.isOn) stateColor.copy(alpha = 0.45f) else borderColor,
      ),
    modifier =
      modifier
        .graphicsLayer {
          val s = 1f + 0.02f * focusProgress.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (device.supportsOnOff && isSelect) {
            if (!isBusy && keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              onToggle()
            }
            true
          } else {
            false
          }
        }
        .clickable(
          enabled = device.supportsOnOff,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { if (!isBusy) onToggle() },
        )
        .testTag("yandex_device_${device.id}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(
                if (device.isOn) stateColor.copy(alpha = 0.2f)
                else Color.White.copy(alpha = 0.08f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              color = accentColor,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Icon(
              imageVector = icon,
              contentDescription = device.name,
              tint = if (device.isOn) stateColor else colors.textSecondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = device.name,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = device.roomName,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (device.supportsOnOff) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color =
              if (device.isOn) Color(0xFF4ADE80).copy(alpha = 0.2f)
              else Color.White.copy(alpha = 0.08f),
          ) {
            Text(
              text = if (device.isOn) "ВКЛ" else "ВЫКЛ",
              color = if (device.isOn) Color(0xFF4ADE80) else colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (device.supportsBrightness && device.brightnessPercent != null) {
        val current = device.brightnessPercent
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Яркость: $current%",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
              onClick = { onChangeBrightness((current - 15).coerceAtLeast(device.brightnessMin)) },
              enabled = !isBusy && current > device.brightnessMin,
            ) {
              Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = "Уменьшить яркость",
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = { onChangeBrightness((current + 15).coerceAtMost(device.brightnessMax)) },
              enabled = !isBusy && current < device.brightnessMax,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Увеличить яркость",
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RoomFilterChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val bg =
    when {
      selected -> accentColor.copy(alpha = 0.85f)
      isFocused -> Color.White.copy(alpha = 0.2f)
      else -> Color.White.copy(alpha = 0.08f)
    }
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color = if (isFocused) Color.White else Color.White.copy(alpha = 0.14f),
      ),
    modifier =
      modifier
        .height(48.dp)
        .onFocusChanged { isFocused = it.isFocused }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 14.dp),
    ) {
      Text(
        text = label,
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SmartHomePillButton(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  accentColor: Color,
  isMacOs: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isSecondary: Boolean = false,
) {
  var isFocused by remember { mutableStateOf(false) }
  val active = isFocused && enabled
  val focusProgress =
    animateFloatAsState(
      targetValue = if (active) 1f else 0f,
      animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
      label = "yandex_pill_focus",
    )

  val bg =
    when {
      !enabled -> Color.White.copy(alpha = 0.08f)
      active && isMacOs -> Color(0xF2EEF2F7)
      active -> accentColor
      isSecondary -> Color.White.copy(alpha = 0.10f)
      else -> accentColor.copy(alpha = 0.85f)
    }
  val fg =
    when {
      !enabled -> Color.White.copy(alpha = 0.45f)
      active && isMacOs -> Color(0xFF0F172A)
      else -> Color.White
    }

  Surface(
    modifier =
      modifier
        .defaultMinSize(minWidth = 114.dp, minHeight = 48.dp)
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.03f * focusProgress.value
          scaleX = s
          scaleY = s
        }
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (isSelect) {
            if (enabled && keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              onClick()
            }
            // Consume KeyUp as well so Modifier.clickable does not fire a second time on remote release.
            true
          } else {
            false
          }
        }
        .clickable(
          enabled = true,
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { if (enabled) onClick() },
        ),
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border =
      BorderStroke(
        width = if (active) 2.dp else 1.2.dp,
        color = if (active) Color.White else Color.White.copy(alpha = 0.22f),
      ),
  ) {
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 114.dp).fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = fg,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = label,
          color = fg,
          style =
            MaterialTheme.typography.labelLarge.copy(
              lineHeight = 16.sp,
              platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            ),
          fontWeight = FontWeight.Bold,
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
private fun YandexHomePanelToggleRow(
  checked: Boolean,
  accentColor: Color,
  cardColor: Color,
  borderColor: Color,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = ViturTheme.colors
  var isFocused by remember { mutableStateOf(false) }
  val latestChecked by androidx.compose.runtime.rememberUpdatedState(checked)
  val latestOnCheckedChange by androidx.compose.runtime.rememberUpdatedState(onCheckedChange)
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (checked) accentColor.copy(alpha = 0.16f) else cardColor,
    border =
      BorderStroke(
        width = if (isFocused) 2.dp else 1.dp,
        color =
          when {
            isFocused -> Color.White
            checked -> accentColor.copy(alpha = 0.55f)
            else -> borderColor
          },
      ),
    modifier =
      Modifier.fillMaxWidth()
        .onFocusChanged { isFocused = it.isFocused }
        .onPreviewKeyEvent { keyEvent ->
          val k = keyEvent.key
          val isSelect =
            k == Key.DirectionCenter ||
              k == Key.Enter ||
              k == Key.NumPadEnter ||
              keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER
          if (isSelect) {
            if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
              latestOnCheckedChange(!latestChecked)
            }
            // Consume KeyUp too — otherwise KeyDown flips ON and KeyUp's clickable flips it right back OFF.
            true
          } else {
            false
          }
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = { latestOnCheckedChange(!latestChecked) },
        )
        .testTag("yandex_instead_of_carousel_switch"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Tv,
        contentDescription = null,
        tint = if (checked) accentColor else colors.textSecondary,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Панель Яндекса вместо карусели",
          color = colors.textPrimary,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            "Если включена и «Камера вместо карусели», экран разделится: камеры слева, Яндекс справа",
          color = colors.textSecondary,
          style = MaterialTheme.typography.labelSmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Switch(
        checked = checked,
        onCheckedChange = null,
        colors =
          SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = accentColor,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
          ),
      )
    }
  }
}

