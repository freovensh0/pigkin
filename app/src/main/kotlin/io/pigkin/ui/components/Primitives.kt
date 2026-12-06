package io.pigkin.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.pigkin.R
import io.pigkin.ui.theme.PigkinFonts
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

@Composable
fun LucideIcon(
  @DrawableRes icon: Int,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: Dp = PigkinTokens.IconSize.md,
  tint: Color = pigkinColors.foreground,
) {
  Icon(
    painter = painterResource(icon),
    contentDescription = contentDescription,
    modifier = modifier.size(size),
    tint = tint,
  )
}

/** A circular icon button, 48dp at least, however small its icon is. */
@Composable
fun RoundIconButton(
  @DrawableRes icon: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  background: Color = Color.Transparent,
  tint: Color = pigkinColors.foreground,
  iconSize: Dp = PigkinTokens.IconSize.md,
) {
  val colors = pigkinColors
  val base =
    if (background == colors.accent || background == colors.destructive) colors.buttonSignalBase else background
  Box(
    modifier = modifier.roundButton(size = 28.dp, background = base, enabled = enabled, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    LucideIcon(icon = icon, contentDescription = contentDescription, size = iconSize, tint = tint)
  }
}

/**
 * A physical button surface: an opaque [base] under a thin gloss coat. The centre reads recessed, with a dark radial
 * inset, a short specular line at the top, a fine bright rim all round and a soft outer shadow. Buttons only; panels
 * and text-heavy lists stay flat and hairline-divided.
 */
internal fun Modifier.glossButton(shape: Shape, base: Color): Modifier =
  shadow(elevation = 6.dp, shape = shape, clip = false)
    .clip(shape)
    .background(base, shape)
    .drawBehind {
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.26f,
          ),
      )
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = maxOf(size.width, size.height) * 0.72f,
          ),
      )
    }
    .border(PigkinTokens.hairline, Color.White.copy(alpha = 0.18f), shape)

/** A circle filled with [background] that calls [onClick], at least 48dp across so it stays tappable. */
internal fun Modifier.roundButton(size: Dp, background: Color, enabled: Boolean, onClick: () -> Unit): Modifier {
  val sized =
    alpha(if (enabled) 1f else 0.5f)
      .sizeIn(
        minWidth = size.coerceAtLeast(PigkinTokens.minTouchTarget),
        minHeight = size.coerceAtLeast(PigkinTokens.minTouchTarget),
      )
  val filled =
    if (background == Color.Transparent) {
      sized.clip(CircleShape)
    } else {
      sized.glossButton(CircleShape, background)
    }
  return filled.clickable(enabled = enabled, onClick = onClick)
}

/**
 * A muted one-line caption that, when it doesn't fit, pans to its end and around again every few seconds, so all of it
 * shows in turn. Text that fits stays still.
 */
@Composable
fun PanningText(text: AnnotatedString, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier.basicMarquee(
      iterations = Int.MAX_VALUE,
      initialDelayMillis = PAN_DELAY_MILLIS,
      repeatDelayMillis = PAN_DELAY_MILLIS,
    ),
    color = pigkinColors.foregroundMuted,
    fontSize = PigkinTokens.FontSize.sm,
    maxLines = 1,
    softWrap = false,
  )
}

private const val PAN_DELAY_MILLIS = 2_500

/** Paseo's bottom-sheet row: 44dp minimum, 20dp icon slot, value capped at 45% width. */
@Composable
fun SheetRow(
  label: String,
  modifier: Modifier = Modifier,
  @DrawableRes icon: Int? = null,
  value: String? = null,
  labelColor: Color = pigkinColors.foreground,
  enabled: Boolean = true,
  onClick: (() -> Unit)? = null,
  trailing: @Composable RowScope.() -> Unit = {},
) {
  val colors = pigkinColors
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val valueMaxWidth = maxWidth * 0.45f
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = PigkinTokens.minTouchTarget)
          .alpha(if (enabled) 1f else 0.5f)
          .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
          .padding(horizontal = PigkinTokens.Spacing.s16)
          .drawBehind {
            val inset = PigkinTokens.Spacing.s16.toPx()
            val y = size.height - PigkinTokens.hairline.toPx() / 2f
            drawLine(colors.border, Offset(inset, y), Offset(size.width - inset, y), PigkinTokens.hairline.toPx())
          },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s12),
    ) {
      SheetRowContent(icon, label, labelColor, value, valueMaxWidth, colors.foregroundMuted, trailing)
    }
  }
}

@Composable
private fun RowScope.SheetRowContent(
  @DrawableRes icon: Int?,
  label: String,
  labelColor: Color,
  value: String?,
  valueMaxWidth: Dp,
  valueColor: Color,
  trailing: @Composable RowScope.() -> Unit,
) {
  if (icon != null) {
    Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
      LucideIcon(icon = icon, contentDescription = null, tint = labelColor)
    }
  }
  Text(
    text = label,
    modifier = Modifier.weight(1f),
    color = labelColor,
    fontSize = PigkinTokens.FontSize.base,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
  if (value != null) {
    Text(
      text = value,
      modifier = Modifier.widthIn(max = valueMaxWidth),
      color = valueColor,
      fontSize = PigkinTokens.FontSize.base,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
  trailing()
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
  Box(modifier = modifier.size(6.dp).clip(CircleShape).background(color))
}

/**
 * A small spaced-out label in capitals, such as a card's kind. Only the drawing is in capitals: TalkBack reads [text]
 * as written, since it spells out short words in capitals letter by letter.
 */
@Composable
internal fun CapsLabel(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = PigkinTokens.FontSize.meta,
  fontWeight: FontWeight = FontWeight.Bold,
) {
  Text(
    text = text.toUpperCase(LocaleList.current),
    modifier = modifier.semantics { contentDescription = text },
    color = color,
    fontFamily = PigkinFonts.mono,
    fontSize = fontSize,
    fontWeight = if (fontWeight.weight >= FontWeight.SemiBold.weight) FontWeight.Bold else FontWeight.Normal,
    letterSpacing = 0.08.em,
    maxLines = 1,
  )
}

/**
 * Caps the height at half of what the parent offers: the room left after the composer's tray and toolbar for its
 * field, or after the header for a dialog card. Taller content scrolls instead of crowding out the chat stream.
 */
fun Modifier.atMostHalfTall(): Modifier = layout { measurable, constraints ->
  val cap = if (constraints.hasBoundedHeight) constraints.maxHeight / 2 else constraints.maxHeight
  val placeable = measurable.measure(constraints.copy(maxHeight = cap.coerceAtLeast(constraints.minHeight)))
  layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
