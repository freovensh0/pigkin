package io.pigkin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.pigkin.R
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** A single-line search field: a search icon and [placeholder] in an opaque pill with a hairline edge. */
@Composable
fun SearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
) {
  val colors = pigkinColors
  val interaction = remember { MutableInteractionSource() }
  val focused by interaction.collectIsFocusedAsState()
  BasicTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier.fillMaxWidth().padding(
      horizontal = PigkinTokens.Spacing.s16,
      vertical = PigkinTokens.Spacing.s4,
    ),
    textStyle = LocalTextStyle.current.merge(
      TextStyle(color = colors.foreground, fontSize = PigkinTokens.FontSize.base),
    ),
    cursorBrush = SolidColor(colors.accent),
    keyboardOptions = keyboardOptions,
    interactionSource = interaction,
    singleLine = true,
    decorationBox = { field ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = PigkinTokens.minTouchTarget)
            .background(colors.surface1, CircleShape)
            .border(PigkinTokens.hairline, if (focused) colors.accent else colors.border, CircleShape)
            .padding(horizontal = PigkinTokens.Spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LucideIcon(icon = R.drawable.ic_lucide_search, contentDescription = null, tint = colors.foregroundMuted)
        Box(modifier = Modifier.weight(1f)) {
          if (query.isEmpty()) {
            Text(text = placeholder, color = colors.foregroundMuted, fontSize = PigkinTokens.FontSize.base)
          }
          field()
        }
      }
    },
  )
}
