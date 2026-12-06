package io.pigkin.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** A dialog's confirm button: its [label], enabled while [enabled], and signal-coloured either way. */
class DialogConfirm(
  val label: String,
  val onClick: () -> Unit,
  val enabled: Boolean = true,
  val destructive: Boolean = false,
)

/**
 * Pigkin's dialog: an optional [icon] tile naming the kind of action, a bold [title] that wraps, the [text], any
 * [content] such as a field, and a row of two pill buttons, the tonal [dismissLabel] first, then [confirm]. The tile
 * takes the confirm button's colour. Back and a tap outside call [onDismiss] too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PigkinDialog(
  title: String,
  confirm: DialogConfirm,
  dismissLabel: String,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  text: String? = null,
  @DrawableRes icon: Int? = null,
  content: @Composable ColumnScope.() -> Unit = {},
) {
  val colors = pigkinColors
  // Wider than Material's default, 24dp in from the screen's edges, so two-word buttons fit on one line.
  BasicAlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier.padding(horizontal = PigkinTokens.Spacing.s24),
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(DIALOG_SHAPE)
        .background(colors.surface1)
        .border(PigkinTokens.hairline, colors.border, DIALOG_SHAPE)
        .padding(
          start = PigkinTokens.Spacing.s16,
          top = PigkinTokens.Spacing.s24,
          end = PigkinTokens.Spacing.s16,
          bottom = PigkinTokens.Spacing.s16,
        ),
    ) {
      if (icon != null) DialogIconTile(icon, confirm.destructive)
      Text(
        text = title,
        color = colors.foreground,
        fontSize = PigkinTokens.FontSize.xl,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 24.sp,
      )
      if (text != null) {
        Text(
          text = text,
          modifier = Modifier.padding(top = PigkinTokens.Spacing.s8),
          color = colors.foregroundMuted,
          fontSize = PigkinTokens.FontSize.base,
          lineHeight = 21.sp,
        )
      }
      content()
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8),
      ) {
        PillButton(label = dismissLabel, onClick = onDismiss, modifier = Modifier.weight(1f), tone = PillTone.Tonal)
        PillButton(
          label = confirm.label,
          onClick = confirm.onClick,
          modifier = Modifier.weight(1f),
          tone = if (confirm.destructive) PillTone.Destructive else PillTone.Primary,
          enabled = confirm.enabled,
        )
      }
    }
  }
}

/** The tile naming a dialog's kind of action, edged in the signal colour for a [destructive] one and neutral otherwise. */
@Composable
private fun DialogIconTile(@DrawableRes icon: Int, destructive: Boolean) {
  val colors = pigkinColors
  Box(
    modifier = Modifier
      .padding(bottom = PigkinTokens.Spacing.s12)
      .size(40.dp)
      .clip(RoundedCornerShape(PigkinTokens.Radius.md))
      .background(colors.surface2)
      .border(
        PigkinTokens.hairline,
        if (destructive) colors.destructive else colors.border,
        RoundedCornerShape(PigkinTokens.Radius.md),
      ),
    contentAlignment = Alignment.Center,
  ) {
    LucideIcon(
      icon = icon,
      contentDescription = null,
      size = PigkinTokens.IconSize.lg,
      tint = if (destructive) colors.destructive else colors.foregroundMuted,
    )
  }
}

private val DIALOG_SHAPE = RoundedCornerShape(PigkinTokens.Radius.md)

/** The colours of a [PillButton]. */
enum class PillTone { Primary, Destructive, Tonal }

/** A gloss-coated pill button, at least 48dp tall, whose [label] wraps onto a second line rather than cutting off. */
@Composable
fun PillButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tone: PillTone = PillTone.Primary,
  enabled: Boolean = true,
  @DrawableRes icon: Int? = null,
) {
  val colors = pigkinColors
  val (base, ink) =
    when (tone) {
      PillTone.Primary -> colors.buttonSignalBase to colors.buttonInkSignal
      PillTone.Destructive -> colors.buttonSignalBase to colors.buttonInkSignal
      PillTone.Tonal -> colors.buttonBase to colors.buttonInk
    }
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.97f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "PillButtonPress",
  )
  val sinkPx = with(LocalDensity.current) { 2.dp.toPx() }
  Box(
    modifier = modifier
      .heightIn(min = PigkinTokens.minTouchTarget)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationY = if (pressed) sinkPx else 0f
      }
      .glossButton(
        CircleShape,
        if (enabled) base else base.copy(alpha = DISABLED_ALPHA),
      )
      .clickable(
        enabled = enabled,
        interactionSource = interaction,
        indication = null,
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = PigkinTokens.Spacing.s16, vertical = PigkinTokens.Spacing.s8),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
      if (icon != null) {
        LucideIcon(
          icon = icon,
          contentDescription = null,
          size = 15.dp,
          tint = if (enabled) ink else ink.copy(alpha = DISABLED_ALPHA),
        )
        Box(Modifier.size(PigkinTokens.Spacing.s8))
      }
      Text(
        text = label,
        color = if (enabled) ink else ink.copy(alpha = DISABLED_ALPHA),
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private const val DISABLED_ALPHA = 0.4f

/**
 * A dialog's one-line field: an inset well under a signal ring while focused, with the [placeholder] while it's empty
 * and any [trailing] control, such as a password's Show, at its end.
 */
@Composable
fun DialogTextField(
  value: TextFieldValue,
  onValueChange: (TextFieldValue) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  trailing: (@Composable () -> Unit)? = null,
) {
  val colors = pigkinColors
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  val shape = RoundedCornerShape(PigkinTokens.Radius.md)
  val style = LocalTextStyle.current.merge(
    TextStyle(color = colors.foreground, fontSize = PigkinTokens.FontSize.content),
  )
  BasicTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth().padding(top = 14.dp),
    textStyle = style,
    singleLine = true,
    cursorBrush = SolidColor(colors.accent),
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    interactionSource = interaction,
    decorationBox = { field ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(shape)
          .background(colors.surface0)
          .border(PigkinTokens.hairline, if (focused) colors.accent else colors.border, shape)
          .heightIn(min = PigkinTokens.minTouchTarget)
          .padding(start = 14.dp, end = if (trailing == null) 14.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
          if (value.text.isEmpty() && placeholder != null) {
            Text(text = placeholder, style = style, color = colors.foregroundMuted, maxLines = 1)
          }
          field()
        }
        trailing?.invoke()
      }
    },
  )
}
