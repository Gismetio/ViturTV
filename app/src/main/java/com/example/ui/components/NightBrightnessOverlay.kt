package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.NightBrightnessDefaults
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

/**
 * Compact, zero-overhead floating HUD for software night-mode screen dimming.
 * Auto-hides after 4.5s of inactivity and stays visually crisp above the dim scrim.
 */
@Composable
fun NightBrightnessOverlay(
  brightnessPercent: Int,
  onAdjust: (deltaPercent: Int) -> Unit,
  onSetBrightness: (percent: Int) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val clamped = NightBrightnessDefaults.clampBrightnessPercent(brightnessPercent)
  val isDimmed = clamped < NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT
  val accentColor = if (isDimmed) Color(0xFFFBBF24) else colors.glowAccent
  val range =
    (NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT - NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT)
      .toFloat()
  val fraction =
    ((clamped - NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT) / range).coerceIn(0f, 1f)

  LaunchedEffect(clamped) {
    delay(4500L)
    onDismiss()
  }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color(0xF0111622),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
    shadowElevation = 10.dp,
    modifier =
      modifier
        .widthIn(min = 320.dp, max = 460.dp)
        .fillMaxWidth(0.62f)
        .focusProperties { canFocus = false }
        .testTag("night_brightness_overlay"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isDimmed) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isDimmed) "Ночной режим" else "Яркость экрана",
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
          )
          Text(
            text = "← / → яркость  •  OK / Назад скрыть",
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = accentColor.copy(alpha = 0.16f),
        ) {
          Text(
            text = "$clamped%",
            color = accentColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier =
              Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("night_brightness_value"),
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("night_brightness_close"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Закрыть регулировку яркости",
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(
          onClick = { onAdjust(-NightBrightnessDefaults.STEP_PERCENT) },
          enabled = clamped > NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT,
          modifier = Modifier.testTag("night_brightness_minus"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "Уменьшить яркость",
            tint =
              if (clamped > NightBrightnessDefaults.MIN_BRIGHTNESS_PERCENT) colors.textPrimary
              else colors.textSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp),
          )
        }

        // Sleek flat progress track with preset tap stops (no blur / no continuous animation).
        Box(
          modifier =
            Modifier.weight(1f)
              .height(48.dp)
              .testTag("night_brightness_slider_track"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.14f)),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(fraction.coerceAtLeast(0.02f))
                  .fillMaxHeight()
                  .clip(RoundedCornerShape(4.dp))
                  .background(accentColor),
            )
          }
          // Clickable preset segments (20, 40, 60, 80, 100%) for touch/mouse convenience
          Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            val steps = listOf(20, 40, 60, 80, 100)
            steps.forEach { preset ->
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxHeight()
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                      onClick = { onSetBrightness(preset) },
                    ),
              )
            }
          }
        }

        IconButton(
          onClick = { onAdjust(NightBrightnessDefaults.STEP_PERCENT) },
          enabled = clamped < NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT,
          modifier = Modifier.testTag("night_brightness_plus"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Увеличить яркость",
            tint =
              if (clamped < NightBrightnessDefaults.MAX_BRIGHTNESS_PERCENT) colors.textPrimary
              else colors.textSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
