package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.ui.theme.LayoutThemeId
import com.example.ui.theme.ViturLayoutTheme
import com.example.ui.theme.ViturLayoutThemes
import com.example.ui.theme.ViturTheme
import kotlinx.coroutines.delay

@Composable
fun LayoutThemesDialog(
  currentLayoutThemeId: String,
  onSelectLayoutTheme: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = ViturTheme.colors
  val activeFocusRequester = remember { FocusRequester() }
  val activeIndex =
    remember(currentLayoutThemeId) {
      ViturLayoutThemes.indexOfFirst { it.id == currentLayoutThemeId }.coerceAtLeast(0)
    }

  LaunchedEffect(Unit) {
    delay(60L)
    runCatching { activeFocusRequester.requestFocus() }
  }

  ViturDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth(0.92f)
          .widthIn(max = 780.dp)
          .testTag("themes_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = colors.surfaceElevated,
      border = BorderStroke(1.dp, colors.borderSubtle),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.glowAccent.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.DashboardCustomize,
                contentDescription = "Темы",
                tint = colors.glowAccent,
                modifier = Modifier.size(22.dp),
              )
            }
            Column {
              Text(
                text = "Темы экрана",
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Расположение блоков, форма кнопок и стиль плиток на главном экране",
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val twoColumns = maxWidth >= 520.dp
          if (twoColumns) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                ViturLayoutThemes.take(2).forEachIndexed { idx, theme ->
                  LayoutThemeCard(
                    theme = theme,
                    isSelected = theme.id == currentLayoutThemeId,
                    onClick = { onSelectLayoutTheme(theme.id) },
                    modifier =
                      Modifier.weight(1f)
                        .then(
                          if (idx == activeIndex) Modifier.focusRequester(activeFocusRequester)
                          else Modifier
                        ),
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                ViturLayoutThemes.drop(2).forEachIndexed { offset, theme ->
                  val idx = offset + 2
                  LayoutThemeCard(
                    theme = theme,
                    isSelected = theme.id == currentLayoutThemeId,
                    onClick = { onSelectLayoutTheme(theme.id) },
                    modifier =
                      Modifier.weight(1f)
                        .then(
                          if (idx == activeIndex) Modifier.focusRequester(activeFocusRequester)
                          else Modifier
                        ),
                  )
                }
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              ViturLayoutThemes.forEachIndexed { idx, theme ->
                LayoutThemeCard(
                  theme = theme,
                  isSelected = theme.id == currentLayoutThemeId,
                  onClick = { onSelectLayoutTheme(theme.id) },
                  modifier =
                    Modifier.fillMaxWidth()
                      .then(
                        if (idx == activeIndex) Modifier.focusRequester(activeFocusRequester)
                        else Modifier
                      ),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Цветовые палитры меняются отдельно в пункте «Оформление»",
            color = colors.textMuted,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
          )
          ThemeClosePillButton(
            label = "Закрыть",
            onClick = onDismiss,
            modifier = Modifier.testTag("themes_close_button"),
          )
        }
      }
    }
  }
}

@Composable
private fun LayoutThemeCard(
  theme: ViturLayoutTheme,
  isSelected: Boolean,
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
      label = "layout_theme_card_focus",
    )
  val cardShape = RoundedCornerShape(16.dp)
  val baseBg =
    if (isSelected) colors.glowAccent.copy(alpha = 0.14f) else colors.surfaceGlass.copy(alpha = 0.7f)
  val baseBorder =
    if (isSelected) colors.glowAccent.copy(alpha = 0.65f) else colors.borderSubtle

  Box(
    modifier =
      modifier
        .zIndex(if (active) 1f else 0f)
        .graphicsLayer {
          val p = focusProgressState.value
          val s = 1f + 0.025f * p
          scaleX = s
          scaleY = s
        }
        .background(baseBg, cardShape)
        .border(width = if (isSelected) 1.5.dp else 1.dp, color = baseBorder, shape = cardShape)
        .onFocusChanged { isFocused = it.isFocused }
        .pointerInput(theme.id) {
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
        .testTag("layout_theme_option_${theme.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
      ThemeMiniPreview(
        theme = theme,
        modifier = Modifier.fillMaxWidth().height(106.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = theme.displayName,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Box(
            modifier =
              Modifier.background(
                  color =
                    if (isSelected) colors.glowAccent.copy(alpha = 0.25f)
                    else Color.White.copy(alpha = 0.08f),
                  shape = RoundedCornerShape(6.dp),
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = if (isSelected) "Активна" else theme.badgeLabel,
              color = if (isSelected) colors.glowAccent else colors.textSecondary,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        }
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Активная тема",
            tint = colors.glowAccent,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Text(
        text = theme.description,
        color = colors.textSecondary,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 14.sp,
      )
    }

    FocusHighlightOverlay(
      focusProgressState = focusProgressState,
      cornerRadius = 16.dp,
      accentColor = colors.glowAccent,
      borderColor = colors.borderFocus,
      borderWidth = 2.5.dp,
      focusFillColor = colors.glowAccent.copy(alpha = 0.08f),
      modifier = Modifier.matchParentSize(),
    )
  }
}

@Composable
private fun ThemeMiniPreview(
  theme: ViturLayoutTheme,
  modifier: Modifier = Modifier,
) {
  val colors = ViturTheme.colors
  val screenShape = RoundedCornerShape(10.dp)
  val miniTabShape = miniShape(theme, large = 6.dp, small = 2.dp, capsule = true)
  val miniTileShape = miniShape(theme, large = 6.dp, small = 1.5.dp, capsule = false)
  val miniPillShape = miniShape(theme, large = 8.dp, small = 1.5.dp, capsule = true)
  val miniCardShape = miniShape(theme, large = 7.dp, small = 2.dp, capsule = false)

  val bgBrush =
    remember(colors.backgroundDeep, colors.backgroundMid, colors.glowAccent, theme.layoutId) {
      when (theme.layoutId) {
        LayoutThemeId.PRISM ->
          Brush.horizontalGradient(
            0f to Color(0xFF0A0D16),
            0.45f to Color(0xFF10192B),
            1f to Color(0xFF1F2F4C),
          )
        LayoutThemeId.STANDARD ->
          Brush.verticalGradient(listOf(colors.backgroundDeep, colors.backgroundGlow.copy(alpha = 0.45f), colors.backgroundMid))
        LayoutThemeId.CINEMA ->
          Brush.horizontalGradient(
            listOf(
              Color(0xFF0B0D14),
              Color(0xFF20132C),
              Color(0xFF102438),
              Color(0xFF28191B),
              Color(0xFF0B0D14),
            )
          )
        LayoutThemeId.HORIZON ->
          Brush.verticalGradient(listOf(colors.backgroundDeep, colors.pillGradientStart.copy(alpha = 0.30f), colors.backgroundMid))
      }
    }

  Box(
    modifier =
      modifier
        .clip(screenShape)
        .background(bgBrush)
        .border(1.dp, colors.borderSubtle.copy(alpha = 0.9f), screenShape)
        .padding(7.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Mini Top Bar
      Row(
        modifier = Modifier.fillMaxWidth().height(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Box(
            modifier =
              Modifier.width(16.dp).height(4.dp).background(colors.textPrimary.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
          )
          Box(modifier = Modifier.size(3.5.dp).background(colors.glowAccent, CircleShape))
        }
        Box(
          modifier =
            Modifier.height(9.dp)
              .background(colors.surfaceGlassStrong.copy(alpha = 0.85f), miniTabShape)
              .padding(horizontal = 3.dp),
          contentAlignment = Alignment.Center,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Box(Modifier.width(14.dp).height(5.dp).background(colors.glowAccent.copy(alpha = 0.85f), miniTabShape))
            Box(Modifier.width(14.dp).height(5.dp).background(Color.White.copy(alpha = 0.20f), miniTabShape))
            Box(Modifier.width(12.dp).height(5.dp).background(Color.White.copy(alpha = 0.14f), miniTabShape))
          }
        }
        Box(
          Modifier.width(14.dp).height(4.dp).background(colors.textSecondary.copy(alpha = 0.55f), RoundedCornerShape(2.dp))
        )
      }

      when (theme.layoutId) {
        LayoutThemeId.STANDARD -> {
          MiniHeaderStrip(colors.textPrimary, colors.glowAccent)
          MiniCarouselRow(
            shape = miniCardShape,
            accent = colors.glowAccent,
            surface = colors.surfaceGlassStrong,
            modifier = Modifier.fillMaxWidth().weight(1f),
          )
          MiniDockRow(
            showContainer = true,
            tileShape = miniTileShape,
            containerShape = RoundedCornerShape(7.dp),
            accent = colors.glowAccent,
            surface = colors.surfaceGlass,
          )
          MiniQuickInputsRow(pillShape = miniPillShape, accent = colors.glowAccent)
        }
        LayoutThemeId.CINEMA -> {
          // Big centered MacOS clock
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(Modifier.width(24.dp).height(2.5.dp).background(Color.White.copy(alpha = 0.55f), RoundedCornerShape(2.dp)))
            Spacer(modifier = Modifier.height(2.dp))
            Box(Modifier.width(42.dp).height(13.dp).background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(3.dp)))
            Spacer(modifier = Modifier.height(2.dp))
            Box(Modifier.width(28.dp).height(2.dp).background(Color.White.copy(alpha = 0.42f), RoundedCornerShape(2.dp)))
          }
          // 3 compact spotlight cards with middle one inverted to bright frosted white
          Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            repeat(3) { idx ->
              val isWhite = idx == 1
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxHeight()
                    .background(
                      if (isWhite) Color(0xFFF1F5F9) else Color(0xA6141926),
                      RoundedCornerShape(4.dp),
                    )
                    .border(
                      width = if (isWhite) 1.dp else 0.5.dp,
                      color = if (isWhite) Color.White else Color.White.copy(alpha = 0.16f),
                      shape = RoundedCornerShape(4.dp),
                    )
                    .padding(2.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxSize(),
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    Modifier.width(14.dp)
                      .fillMaxHeight()
                      .background(
                        if (idx == 0) Color(0xFF334155) else if (idx == 1) Color(0xFF1D4ED8) else Color(0xFF047857),
                        RoundedCornerShape(2.dp),
                      )
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                      Modifier.width(16.dp).height(2.5.dp)
                        .background(if (isWhite) Color(0xFF0F172A) else Color.White.copy(alpha = 0.8f), RoundedCornerShape(1.dp))
                    )
                    Box(
                      Modifier.width(11.dp).height(2.dp)
                        .background(if (isWhite) Color(0xFF64748B) else Color.White.copy(alpha = 0.45f), RoundedCornerShape(1.dp))
                    )
                  }
                }
              }
            }
          }
          // Centered floating glass dock capsule
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              modifier =
                Modifier.background(Color(0x9E141926), RoundedCornerShape(7.dp))
                  .border(0.6.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(7.dp))
                  .padding(horizontal = 4.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              listOf(Color(0xFFEF4444), Color.White.copy(alpha = 0.9f), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFF3B82F6)).forEachIndexed { idx, tint ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Box(
                    Modifier.size(if (idx == 2) 11.dp else 9.dp)
                      .background(tint, RoundedCornerShape(3.dp))
                      .then(
                        if (idx == 2) Modifier.border(0.9.dp, Color.White, RoundedCornerShape(3.dp))
                        else Modifier
                      )
                  )
                  if (idx == 2) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Box(Modifier.size(2.dp).background(Color.White, CircleShape))
                  }
                }
              }
            }
          }
          MiniQuickInputsRow(pillShape = RoundedCornerShape(3.dp), accent = Color.White.copy(alpha = 0.4f))
        }
        LayoutThemeId.PRISM -> {
          // Top-left square app icons strip + right clock
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
              listOf(Color(0xFFEF4444), Color.White.copy(alpha = 0.9f), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFF3B82F6)).forEachIndexed { idx, tint ->
                Box(
                  Modifier.size(if (idx == 1) 12.dp else 10.dp)
                    .background(tint, RoundedCornerShape(3.dp))
                    .then(
                      if (idx == 1) Modifier.border(1.dp, Color.White, RoundedCornerShape(3.dp))
                      else Modifier
                    )
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Box(Modifier.width(14.dp).height(4.dp).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(1.5.dp)))
              Spacer(modifier = Modifier.height(1.dp))
              Box(Modifier.width(10.dp).height(2.dp).background(Color.White.copy(alpha = 0.45f), RoundedCornerShape(1.dp)))
            }
          }
          // Left hero title + pill CTA over faded right artwork backdrop
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Box(Modifier.width(24.dp).height(2.dp).background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(1.dp)))
            Box(Modifier.width(56.dp).height(6.dp).background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(2.dp)))
            Box(Modifier.width(40.dp).height(2.5.dp).background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(1.dp)))
            Box(
              Modifier.width(26.dp).height(7.dp)
                .background(Color(0x55141824), RoundedCornerShape(50))
                .border(0.6.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(50))
            )
          }
          // 3 wide full-bleed cards with white focus border
          Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            listOf(Color(0xFF1E3A8A), Color(0xFF7C2D12), Color(0xFF134E4A)).forEachIndexed { idx, tint ->
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxSize()
                    .background(tint, RoundedCornerShape(4.dp))
                    .border(
                      width = if (idx == 1) 1.2.dp else 0.5.dp,
                      color = if (idx == 1) Color.White else Color.White.copy(alpha = 0.16f),
                      shape = RoundedCornerShape(4.dp),
                    )
              )
            }
          }
          MiniQuickInputsRow(pillShape = RoundedCornerShape(50), accent = Color(0xFF93C5FD))
        }
        LayoutThemeId.HORIZON -> {
          MiniHeaderStrip(colors.textPrimary, colors.glowAccent, compact = true)
          MiniDockRow(
            showContainer = true,
            tileShape = miniTileShape,
            containerShape = miniShape(theme, large = 7.dp, small = 2.dp, capsule = false),
            accent = colors.glowAccent,
            surface = colors.surfaceGlass,
          )
          MiniQuickInputsRow(pillShape = miniPillShape, accent = colors.glowAccent)
          MiniCarouselRow(
            shape = miniCardShape,
            accent = colors.glowAccent,
            surface = colors.surfaceGlassStrong,
            modifier = Modifier.fillMaxWidth().weight(1.15f),
          )
        }
      }
    }
  }
}

private fun miniShape(
  theme: ViturLayoutTheme,
  large: Dp,
  small: Dp,
  capsule: Boolean,
): Shape =
  when (theme.layoutId) {
    LayoutThemeId.STANDARD -> RoundedCornerShape(4.dp)
    LayoutThemeId.CINEMA -> RoundedCornerShape(if (capsule) 50 else 30)
    LayoutThemeId.PRISM -> RoundedCornerShape(if (capsule) 50 else 28)
    LayoutThemeId.HORIZON ->
      RoundedCornerShape(topStart = large, topEnd = small, bottomEnd = large, bottomStart = small)
  }

@Composable
private fun MiniHeaderStrip(
  textColor: Color,
  accent: Color,
  compact: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 1.dp else 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      Modifier.width(if (compact) 34.dp else 46.dp)
        .height(if (compact) 4.dp else 6.dp)
        .background(textColor.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
    )
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.width(12.dp).height(4.dp).background(accent.copy(alpha = 0.75f), RoundedCornerShape(2.dp)))
      Box(Modifier.width(18.dp).height(5.dp).background(textColor.copy(alpha = 0.6f), RoundedCornerShape(2.dp)))
    }
  }
}

@Composable
private fun MiniCarouselRow(
  shape: Shape,
  accent: Color,
  surface: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    repeat(3) { idx ->
      val highlight = idx == 0
      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxSize()
            .background(
              if (highlight) accent.copy(alpha = 0.34f) else surface.copy(alpha = 0.72f),
              shape,
            )
            .border(
              width = if (highlight) 1.2.dp else 0.5.dp,
              color = if (highlight) accent else Color.White.copy(alpha = 0.14f),
              shape = shape,
            )
      )
    }
  }
}

@Composable
private fun MiniDockRow(
  showContainer: Boolean,
  tileShape: Shape,
  containerShape: Shape,
  accent: Color,
  surface: Color,
) {
  val content: @Composable () -> Unit = {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = if (showContainer) 3.dp else 0.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      val palette =
        listOf(
          accent.copy(alpha = 0.85f),
          Color(0xFF4F8CFF).copy(alpha = 0.72f),
          Color(0xFF10B981).copy(alpha = 0.70f),
          Color(0xFFF59E0B).copy(alpha = 0.70f),
          Color(0xFFEC4899).copy(alpha = 0.65f),
          Color.White.copy(alpha = 0.25f),
        )
      palette.forEachIndexed { idx, tint ->
        Box(
          modifier =
            Modifier.weight(1f)
              .height(13.dp)
              .background(tint, tileShape)
              .then(
                if (idx == 0) Modifier.border(1.dp, Color.White.copy(alpha = 0.9f), tileShape)
                else Modifier
              )
        )
      }
    }
  }
  if (showContainer) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(surface.copy(alpha = 0.72f), containerShape)
          .border(0.6.dp, Color.White.copy(alpha = 0.14f), containerShape)
          .padding(vertical = 1.dp)
    ) {
      content()
    }
  } else {
    content()
  }
}

@Composable
private fun MiniQuickInputsRow(
  pillShape: Shape,
  accent: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    repeat(5) { idx ->
      Box(
        modifier =
          Modifier.weight(1f)
            .height(8.dp)
            .background(
              if (idx == 3) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f),
              pillShape,
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.16f), pillShape)
      )
    }
  }
}

@Composable
private fun ThemeClosePillButton(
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
      label = "themes_close_focus",
    )
  val pillShape = RoundedCornerShape(12.dp)

  Box(
    modifier =
      modifier
        .height(48.dp)
        .graphicsLayer {
          val s = 1f + 0.035f * focusProgressState.value
          scaleX = s
          scaleY = s
        }
        .background(colors.surfaceGlass, pillShape)
        .border(1.dp, colors.borderSubtle, pillShape)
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
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (active) Color.White else colors.textPrimary,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 20.dp),
    )
    FocusHighlightOverlay(
      focusProgressState = focusProgressState,
      cornerRadius = 12.dp,
      accentColor = colors.glowAccent,
      borderColor = colors.borderFocus,
      borderWidth = 2.5.dp,
      focusFillColor = colors.glowAccent.copy(alpha = 0.25f),
      modifier = Modifier.matchParentSize(),
    )
  }
}
