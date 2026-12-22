package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewCarousel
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalViturLayoutTheme
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun CarouselSettingsDialog(
  autoplayVideoPreviews: Boolean,
  showTrailers: Boolean,
  randomCarouselVideos: Boolean,
  maxPreviews: Int,
  onSave: (
    autoplayPreviews: Boolean,
    showTrailers: Boolean,
    randomCarouselVideos: Boolean,
    maxPreviews: Int,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val isMacOs = LocalViturLayoutTheme.current.isMacOsStyle
  var autoplay by remember(autoplayVideoPreviews) { mutableStateOf(autoplayVideoPreviews) }
  var trailers by remember(showTrailers) { mutableStateOf(showTrailers) }
  var randomVideos by remember(randomCarouselVideos) { mutableStateOf(randomCarouselVideos) }
  var previewCount by remember(maxPreviews) { mutableIntStateOf(maxPreviews) }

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
        Modifier.widthIn(max = 580.dp)
          .fillMaxWidth(0.88f)
          .heightIn(max = 560.dp)
          .testTag("carousel_settings_dialog"),
      shape = RoundedCornerShape(if (isMacOs) 20.dp else 24.dp),
      color = if (isMacOs) Color(0xEE111520) else colors.surfaceElevated,
      border = BorderStroke(1.dp, Color.White.copy(alpha = if (isMacOs) 0.18f else 0.16f)),
    ) {
      // verticalScroll BEFORE padding ensures scaled white focus borders on Закрыть/Сохранить never clip.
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
                imageVector = Icons.Rounded.ViewCarousel,
                contentDescription = null,
                tint = colors.glowAccent,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "Карусель",
              color = colors.textPrimary,
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          IconPillButton(
            icon = Icons.Rounded.Close,
            label = "Закрыть",
            onClick = onDismiss,
            modifier = Modifier.testTag("carousel_settings_close_button"),
          )
        }

        SettingToggleRow(
          title = "Автовоспроизведение видеопросмотра",
          subtitle = "Проигрывать видео в окне «Для тебя» при наведении",
          checked = autoplay,
          onCheckedChange = { autoplay = it },
          icon = Icons.Rounded.PlayCircle,
          modifier =
            Modifier.focusRequester(initialFocus).testTag("carousel_settings_autoplay_switch"),
        )

        SettingToggleRow(
          title = "Показ трейлеров",
          subtitle = "Искать трейлеры для Lampa и КиноПоиск в карусели",
          checked = trailers,
          onCheckedChange = { trailers = it },
          icon = Icons.Rounded.Movie,
          modifier = Modifier.testTag("carousel_settings_show_trailers_switch"),
        )

        SettingToggleRow(
          title = "Случайные видео в карусели",
          subtitle = "Перемешивать и подгружать случайные видео при открытии, беря готовые из кэша",
          checked = randomVideos,
          onCheckedChange = { randomVideos = it },
          icon = Icons.Rounded.Shuffle,
          modifier = Modifier.testTag("carousel_settings_random_videos_switch"),
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isMacOs) Color(0x88131722) else colors.surfaceGlass,
          border =
            BorderStroke(
              1.dp,
              if (isMacOs) Color.White.copy(alpha = 0.14f) else colors.borderSubtle,
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Количество превью в карусели",
              color = colors.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Число карточек для листания (от 10 до 25 с шагом 5)",
              color = colors.textSecondary,
              style = MaterialTheme.typography.labelSmall,
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(10, 15, 20, 25).forEach { count ->
                PreviewCountChip(
                  count = count,
                  selected = previewCount == count,
                  onClick = { previewCount = count },
                  modifier = Modifier.weight(1f).testTag("preview_count_$count"),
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
            label = "Сохранить",
            primary = true,
            onClick = { onSave(autoplay, trailers, randomVideos, previewCount) },
            modifier = Modifier.widthIn(min = 210.dp).testTag("carousel_settings_save_button"),
          )
        }
      }
    }
  }
}
