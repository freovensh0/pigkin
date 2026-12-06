package io.pigkin.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.pigkin.R
import io.pigkin.ui.components.CapsLabel
import io.pigkin.ui.components.RoundIconButton
import io.pigkin.ui.components.SimmeringPot
import io.pigkin.ui.components.glossButton
import io.pigkin.ui.theme.PigkinFonts
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** The label over a settings card or list: a mono micro-label in the muted colour. */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
  CapsLabel(
    text = text,
    color = pigkinColors.foregroundMuted,
    modifier = modifier.padding(horizontal = PigkinTokens.Spacing.s12),
  )
}

/**
 * A settings switch. Its row is the toggleable target, so the switch only shows the state. The unchecked thumb takes
 * the muted text colour, since Material's outline-coloured one all but vanishes on the surface3 track.
 */
@Composable
internal fun SettingsSwitch(checked: Boolean) {
  val colors = pigkinColors
  Switch(
    checked = checked,
    onCheckedChange = null,
    colors = SwitchDefaults.colors(
      checkedThumbColor = colors.accentForeground,
      checkedTrackColor = colors.accent,
      checkedBorderColor = Color.Transparent,
      uncheckedThumbColor = colors.foregroundMuted,
      uncheckedTrackColor = colors.surface3,
      uncheckedBorderColor = Color.Transparent,
    ),
  )
}

/** A number between minus and plus buttons labelled [fewer] and [more], kept within [range]. */
@Composable
internal fun Stepper(value: Int, range: IntRange, onChange: (Int) -> Unit, fewer: String, more: String) {
  val colors = pigkinColors
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8),
  ) {
    RoundIconButton(
      icon = R.drawable.ic_lucide_minus,
      contentDescription = fewer,
      onClick = { onChange(value - 1) },
      modifier = Modifier.size(32.dp),
      enabled = value > range.first,
      background = colors.surface2,
      tint = colors.foreground,
    )
    Text(
      text = value.toString(),
      // Announced as it changes, since the buttons on either side only say which way they go.
      modifier = Modifier.widthIn(min = 24.dp).semantics { liveRegion = LiveRegionMode.Polite },
      color = colors.foreground,
      fontSize = PigkinTokens.FontSize.base,
      fontWeight = FontWeight.Bold,
      style = LocalTextStyle.current.merge(TextStyle(fontFeatureSettings = PigkinFonts.TABULAR)),
      textAlign = TextAlign.Center,
    )
    RoundIconButton(
      icon = R.drawable.ic_lucide_plus,
      contentDescription = more,
      onClick = { onChange(value + 1) },
      modifier = Modifier.size(32.dp),
      enabled = value < range.last,
      background = colors.surface2,
      tint = colors.foreground,
    )
  }
}

/**
 * The latest line of a command's output under the [SettingsRow] running it, kept to one line so the row doesn't jump
 * as the output changes.
 */
@Composable
internal fun SettingsProgressLine(text: String) {
  Text(
    text = text,
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(start = PigkinTokens.Spacing.s16, end = PigkinTokens.Spacing.s16, bottom = PigkinTokens.Spacing.s12),
    color = pigkinColors.foregroundMuted,
    fontFamily = PigkinFonts.mono,
    fontSize = PigkinTokens.FontSize.code,
    lineHeight = PigkinTokens.LineHeight.code,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

/** The shape of a settings form field: the same rounded well as a dialog's field. */
internal val SettingsFieldShape = RoundedCornerShape(4.dp)

/** A settings form field's colours: a raised well with a hairline that turns signal crimson while focused. */
@Composable
internal fun settingsFieldColors(): TextFieldColors {
  val colors = pigkinColors
  return OutlinedTextFieldDefaults.colors(
    focusedContainerColor = colors.surface1,
    unfocusedContainerColor = colors.surface1,
    disabledContainerColor = colors.surface1,
    errorContainerColor = colors.surface1,
    focusedBorderColor = colors.accent,
    unfocusedBorderColor = colors.border,
    cursorColor = colors.accent,
  )
}

/**
 * A page's full-width Save: a signal gloss pill like [io.pigkin.ui.components.PillButton], which shows the
 * simmering pot in place of its label while [saving].
 */
@Composable
internal fun SettingsSaveButton(label: String, saving: Boolean, enabled: Boolean, onClick: () -> Unit) {
  val colors = pigkinColors
  val base = colors.buttonSignalBase
  val ink = colors.buttonInkSignal
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.97f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
    label = "SettingsSaveButtonPress",
  )
  val sinkPx = with(LocalDensity.current) { 2.dp.toPx() }
  Box(
    modifier = Modifier
      .fillMaxWidth()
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
    if (saving) {
      SimmeringPot(tint = if (enabled) ink else ink.copy(alpha = DISABLED_ALPHA))
    } else {
      Text(
        text = label,
        color = if (enabled) ink else ink.copy(alpha = DISABLED_ALPHA),
        fontSize = PigkinTokens.FontSize.base,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private const val DISABLED_ALPHA = 0.4f
