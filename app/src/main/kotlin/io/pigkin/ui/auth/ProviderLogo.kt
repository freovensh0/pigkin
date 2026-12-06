package io.pigkin.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.pigkin.R
import io.pigkin.ui.components.LucideIcon
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors

/** Claude's brand orange; the other marks are monochrome, so they follow the theme's foreground. */
private val ClaudeOrange = Color(0xFFD97757)

/** The brand mark beside a provider Pi ships, on a flat surface1 hairline tile; nothing for other providers. */
@Composable
internal fun ProviderLogo(providerId: String, modifier: Modifier = Modifier) {
  val colors = pigkinColors
  val icon = when (providerId) {
    "anthropic" -> R.drawable.ic_brand_claude
    "openai-codex" -> R.drawable.ic_brand_openai
    "google" -> R.drawable.ic_brand_gemini
    "zai" -> R.drawable.ic_brand_zai
    "kimi-coding" -> R.drawable.ic_brand_kimi
    "openrouter" -> R.drawable.ic_brand_openrouter
    else -> return
  }
  val shape = RoundedCornerShape(PigkinTokens.Radius.md)
  Box(
    modifier = modifier
      .size(PROVIDER_LOGO_TILE_SIZE)
      .clip(shape)
      .background(colors.surface1)
      .border(PigkinTokens.hairline, colors.border, shape),
    contentAlignment = Alignment.Center,
  ) {
    LucideIcon(
      icon = icon,
      contentDescription = null,
      size = PigkinTokens.IconSize.lg,
      tint = if (providerId == "anthropic") ClaudeOrange else colors.foreground,
    )
  }
}

private val PROVIDER_LOGO_TILE_SIZE = 28.dp
