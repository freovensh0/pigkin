package io.pigkin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import io.pigkin.R
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** A selected row's filled signal check, or an empty ring while it isn't selected. */
@Composable
internal fun SelectionCircle(selected: Boolean) {
  val colors = pigkinColors
  if (selected) {
    Box(
      modifier = Modifier.size(PigkinTokens.IconSize.lg).clip(CircleShape).background(colors.buttonSignalBase),
      contentAlignment = Alignment.Center,
    ) {
      LucideIcon(
        icon = R.drawable.ic_lucide_check,
        contentDescription = null,
        size = PigkinTokens.IconSize.xs,
        tint = colors.buttonInkSignal,
      )
    }
  } else {
    LucideIcon(
      icon = R.drawable.ic_lucide_circle,
      contentDescription = null,
      size = PigkinTokens.IconSize.lg,
      tint = colors.foregroundExtraMuted,
    )
  }
}
