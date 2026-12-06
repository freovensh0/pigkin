package io.pigkin.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.pigkin.R
import io.pigkin.ui.components.LucideIcon
import io.pigkin.ui.components.glossButton
import io.pigkin.ui.theme.PigkinFonts
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** A settings section: an optional mono micro-label over a flat surface1 card with a hairline border. */
@Composable
internal fun SettingsSection(
  title: String?,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = pigkinColors
  val shape = RoundedCornerShape(PigkinTokens.Radius.md)
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8)) {
    if (title != null) SectionLabel(title)
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(shape)
          .background(colors.surface1)
          .border(PigkinTokens.hairline, colors.border, shape),
      content = content,
    )
  }
}

@Composable
internal fun SettingsDivider() {
  HorizontalDivider(thickness = 1.dp, color = pigkinColors.border)
}

/** A 56dp settings card row: optional leading icon, title, optional muted subtitle that wraps in full, trailing control. */
@Composable
internal fun SettingsRow(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  titleColor: Color = pigkinColors.foreground,
  enabled: Boolean = true,
  onClick: (() -> Unit)? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: @Composable RowScope.() -> Unit = {},
) {
  val colors = pigkinColors
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .alpha(if (enabled) 1f else 0.5f)
        .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
        .padding(horizontal = PigkinTokens.Spacing.s16, vertical = PigkinTokens.Spacing.s8),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s12),
  ) {
    if (leading != null) {
      Box(
        modifier = Modifier.sizeIn(minWidth = 20.dp, minHeight = 20.dp),
        contentAlignment = Alignment.Center,
      ) { leading() }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, color = titleColor, fontSize = PigkinTokens.FontSize.base, fontWeight = FontWeight.Medium)
      if (subtitle != null) {
        Text(
          text = subtitle,
          color = colors.foregroundMuted,
          fontSize = PigkinTokens.FontSize.sm,
        )
      }
    }
    trailing()
  }
}

/** Muted trailing value of a [SettingsRow]; tabular figures keep counts and versions from jittering. */
@Composable
internal fun SettingsValue(text: String) {
  Text(
    text = text,
    color = pigkinColors.foregroundMuted,
    fontSize = PigkinTokens.FontSize.base,
    style = LocalTextStyle.current.merge(TextStyle(fontFeatureSettings = PigkinFonts.TABULAR)),
    textAlign = TextAlign.End,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

/** A 12sp line under a section or field; destructive for errors. */
@Composable
internal fun SettingsCaption(text: String, modifier: Modifier = Modifier, color: Color = pigkinColors.foregroundMuted) {
  Text(
    text = text,
    modifier = modifier.padding(horizontal = PigkinTokens.Spacing.s4),
    color = color,
    fontSize = PigkinTokens.FontSize.sm,
  )
}

/**
 * An error on a settings page: an optional bold [title], what to do in [message], and the raw [detail] (a server's
 * own words) in a selectable code font. [standalone], it is a flat surface1 card with a hairline border and an alert
 * icon; otherwise it fills the bottom of a settings card, its text lined up with the row titles above it, whose
 * status icon already marks the error.
 */
@Composable
internal fun ErrorPanel(
  title: String?,
  message: String,
  modifier: Modifier = Modifier,
  detail: String? = null,
  standalone: Boolean = true,
) {
  val colors = pigkinColors
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .then(
          if (standalone) {
            Modifier
              .clip(RoundedCornerShape(PANEL_RADIUS))
              .background(colors.surface1)
              .border(PigkinTokens.hairline, colors.border, RoundedCornerShape(PANEL_RADIUS))
          } else {
            Modifier
          },
        )
        .padding(
          start = if (standalone) PigkinTokens.Spacing.s12 else CARD_TEXT_START,
          top = PigkinTokens.Spacing.s12,
          end = if (standalone) PigkinTokens.Spacing.s12 else PigkinTokens.Spacing.s16,
          bottom = PigkinTokens.Spacing.s12,
        ),
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8),
  ) {
    if (standalone) {
      LucideIcon(
        icon = R.drawable.ic_lucide_circle_alert,
        contentDescription = null,
        modifier = Modifier.padding(top = PigkinTokens.Spacing.s2),
        tint = colors.destructive,
      )
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s4)) {
      if (title != null) {
        Text(
          text = title,
          color = colors.foreground,
          fontSize = PigkinTokens.FontSize.base,
          fontWeight = FontWeight.SemiBold,
        )
      }
      // Without a title the message is the headline.
      Text(
        text = message,
        color = if (title == null) colors.foreground else colors.foregroundMuted,
        fontSize = if (title == null) PigkinTokens.FontSize.base else PigkinTokens.FontSize.sm,
        lineHeight = if (title == null) 20.sp else 17.sp,
      )
      if (detail != null) ErrorDetail(detail)
    }
  }
}

/** A server's own words, on an inset in the code font, selectable for copying into a bug report or search. */
@Composable
private fun ErrorDetail(detail: String) {
  val colors = pigkinColors
  SelectionContainer(modifier = Modifier.padding(top = PigkinTokens.Spacing.s4)) {
    Text(
      text = detail,
      modifier =
        Modifier
          .fillMaxWidth()
          .background(colors.surface0, RoundedCornerShape(PigkinTokens.Radius.md))
          .border(PigkinTokens.hairline, colors.border, RoundedCornerShape(PigkinTokens.Radius.md))
          .padding(horizontal = PigkinTokens.Spacing.s8, vertical = PigkinTokens.Spacing.s6),
      color = colors.foreground,
      fontFamily = PigkinFonts.mono,
      fontSize = PigkinTokens.FontSize.code,
      lineHeight = PigkinTokens.LineHeight.code,
    )
  }
}

private val PANEL_RADIUS = PigkinTokens.Radius.md

/** Where a [SettingsRow]'s text starts after its leading icon: the row's padding, the 20dp icon box and the gap. */
private val CARD_TEXT_START = PigkinTokens.Spacing.s16 + 20.dp + PigkinTokens.Spacing.s12

/** A segmented control: a surface0 hairline track with the selected segment on surface2 with its hairline. */
@Composable
internal fun <T> SegmentedControl(
  options: List<T>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  segment: @Composable (option: T, isSelected: Boolean) -> Unit,
) {
  val colors = pigkinColors
  val trackShape = RoundedCornerShape(PigkinTokens.Radius.md)
  Row(
    modifier =
      modifier
        .clip(trackShape)
        .background(colors.surface0)
        .border(PigkinTokens.hairline, colors.border, trackShape)
        .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s2),
  ) {
    options.forEach { option ->
      val isSelected = option == selected
      val segmentShape = RoundedCornerShape(PigkinTokens.Radius.sm)
      Box(
        modifier =
          Modifier
            .heightIn(min = PigkinTokens.minTouchTarget)
            .clip(segmentShape)
            .background(if (isSelected) colors.surface2 else Color.Transparent, segmentShape)
            .border(
              PigkinTokens.hairline,
              if (isSelected) colors.border else Color.Transparent,
              segmentShape,
            )
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
            .padding(horizontal = PigkinTokens.Spacing.s12),
        contentAlignment = Alignment.Center,
      ) {
        segment(option, isSelected)
      }
    }
  }
}

/** A dashed "add" row below a card. */
@Composable
internal fun DashedActionRow(
  label: String,
  @DrawableRes icon: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = pigkinColors
  val radius = PANEL_RADIUS
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .drawBehind {
          val stroke = PigkinTokens.hairline.toPx()
          val dash = 5.dp.toPx()
          drawRoundRect(
            color = colors.borderAccent,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(radius.toPx()),
            style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
          )
        }
        .clip(RoundedCornerShape(radius))
        .clickable(onClick = onClick)
        .padding(horizontal = PigkinTokens.Spacing.s16),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s12),
  ) {
    LucideIcon(icon = icon, contentDescription = null, tint = colors.foregroundMuted)
    Text(
      text = label,
      color = colors.foregroundMuted,
      fontSize = PigkinTokens.FontSize.base,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

/** A small tonal gloss pill for row actions. */
@Composable
internal fun SmallButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
  val colors = pigkinColors
  val base = colors.buttonBase
  val ink = colors.buttonInk
  Box(
    modifier =
      modifier
        .heightIn(min = PigkinTokens.minTouchTarget)
        .glossButton(
          CircleShape,
          if (enabled) base else base.copy(alpha = SMALL_BUTTON_DISABLED_ALPHA),
        )
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = PigkinTokens.Spacing.s12),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      color = if (enabled) ink else ink.copy(alpha = SMALL_BUTTON_DISABLED_ALPHA),
      fontSize = PigkinTokens.FontSize.meta,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

private const val SMALL_BUTTON_DISABLED_ALPHA = 0.5f

internal fun copyToClipboard(context: Context, label: String, text: String) {
  context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
}
