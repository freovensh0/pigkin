package io.pigkin.ui.chat

import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.pigkin.R
import io.pigkin.agent.AgentProcess
import io.pigkin.agent.ImagePart
import io.pigkin.agent.NoticeKind
import io.pigkin.agent.StepFigure
import io.pigkin.agent.TimelineItem
import io.pigkin.agent.text
import io.pigkin.ui.components.LucideIcon
import io.pigkin.ui.components.MarkdownCache
import io.pigkin.ui.components.PigkinMarkdown
import io.pigkin.ui.components.RoundIconButton
import io.pigkin.ui.components.SimmeringPot
import io.pigkin.ui.theme.PigkinFonts
import io.pigkin.ui.theme.PigkinTokens
import io.pigkin.ui.theme.pigkinColors
import java.text.NumberFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import org.json.JSONObject

/**
 * A tool call's or thinking block's one-line row: the tool's icon, the bold title and a muted summary, in monospace for
 * a tool's arguments, then [trailing], such as a subagent's status. The icon is signal-coloured while the step runs, red once
 * it failed, and muted once it's done. [onClickLabel] says what a tap does, for TalkBack; [description], when set, is
 * what TalkBack reads for the whole row in place of its texts.
 */
@Composable
internal fun ToolRow(
  presentation: ToolPresentation,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onClickLabel: String? = null,
  description: String? = null,
  trailing: @Composable RowScope.() -> Unit = {},
) {
  val colors = pigkinColors
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = PigkinTokens.minTouchTarget)
        .clip(RoundedCornerShape(PigkinTokens.Radius.md))
        .clickable(onClickLabel = onClickLabel, onClick = onClick)
        .then(description?.let { Modifier.clearAndSetSemantics { contentDescription = it } } ?: Modifier)
        .padding(horizontal = PigkinTokens.Spacing.s4),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8),
  ) {
    StepIcon(presentation.icon, running = presentation.running, failed = presentation.isError)
    Text(
      text = presentation.title,
      color = colors.foreground,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
    Text(
      text = presentation.summary.orEmpty(),
      modifier = Modifier.weight(1f),
      color = if (presentation.isError) colors.destructive else colors.foregroundMuted,
      fontSize = if (presentation.code) 12.sp else 12.sp,
      fontFamily = if (presentation.code) PigkinFonts.mono else null,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    presentation.figure?.let { FigureText(it) }
    trailing()
  }
}

/** A step's figure: lines added and removed, or how a shell command ended. Never cut short; the summary gives way. */
@Composable
private fun FigureText(figure: StepFigure) {
  val colors = pigkinColors
  val numbers = NumberFormat.getIntegerInstance()
  val text = when (figure) {
    is StepFigure.Lines -> buildAnnotatedString {
      if (figure.added > 0) {
        withStyle(SpanStyle(color = colors.dotSuccess)) {
          append(stringResource(R.string.chat_figure_added, numbers.format(figure.added)))
        }
      }
      if (figure.added > 0 && figure.removed > 0) append(' ')
      if (figure.removed > 0) {
        withStyle(SpanStyle(color = colors.destructive)) {
          append(stringResource(R.string.chat_figure_removed, numbers.format(figure.removed)))
        }
      }
    }

    is StepFigure.Exit -> colored(
      stringResource(R.string.chat_figure_exit, numbers.format(figure.code)),
      colors.destructive,
    )

    StepFigure.TimedOut -> colored(stringResource(R.string.chat_figure_timed_out), colors.dotWarning)

    StepFigure.Stopped -> colored(stringResource(R.string.chat_figure_stopped), colors.foregroundMuted)
  }
  if (text.isEmpty()) return
  Text(text = text, fontSize = 12.sp, fontFamily = PigkinFonts.mono, maxLines = 1, softWrap = false)
}

private fun colored(text: String, color: Color) = AnnotatedString(text, SpanStyle(color = color))

/** A step's tool icon, coloured by its status. */
@Composable
private fun StepIcon(@DrawableRes icon: Int, running: Boolean, failed: Boolean) {
  val colors = pigkinColors
  LucideIcon(
    icon = icon,
    contentDescription = null,
    size = STEP_ICON_SIZE,
    tint = when {
      running -> colors.accent
      failed -> colors.destructive
      else -> colors.foregroundMuted
    },
  )
}

/** The size of a step's icon and of a fold's, so rows and the fold's line and rail line up. */
internal val STEP_ICON_SIZE = 14.dp

@Composable
internal fun ErrorRow(message: String, modifier: Modifier = Modifier) {
  val colors = pigkinColors
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = PigkinTokens.Spacing.s6),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    LucideIcon(
      icon = R.drawable.ic_lucide_circle_alert,
      contentDescription = null,
      modifier = Modifier.padding(top = 2.dp),
      tint = colors.destructive,
    )
    SelectionContainer(modifier = Modifier.weight(1f)) {
      Text(text = message, color = colors.destructive, fontSize = 14.sp, lineHeight = 19.5.sp)
    }
  }
}

/** A centred pill noting Pi's own work on the chat, such as retrying or compacting. */
@Composable
internal fun NoticeRow(kind: NoticeKind, modifier: Modifier = Modifier) {
  val colors = pigkinColors
  Box(
    modifier = modifier.fillMaxWidth().padding(vertical = PigkinTokens.Spacing.s4),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier
        .heightIn(min = 27.dp)
        .clip(CircleShape)
        .background(colors.surface1)
        .border(PigkinTokens.hairline, colors.border, CircleShape)
        .padding(horizontal = PigkinTokens.Spacing.s12, vertical = PigkinTokens.Spacing.s4),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      LucideIcon(
        icon = kind.icon,
        contentDescription = null,
        size = PigkinTokens.IconSize.sm,
        tint = colors.foregroundMuted,
      )
      Text(
        text = stringResource(kind.text),
        color = colors.foregroundMuted,
        fontSize = PigkinTokens.FontSize.sm,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@get:DrawableRes
private val NoticeKind.icon: Int
  get() = when (this) {
    NoticeKind.Retrying -> R.drawable.ic_lucide_refresh_cw
    NoticeKind.Compacting -> R.drawable.ic_lucide_archive
    NoticeKind.Compacted -> R.drawable.ic_lucide_check
  }

/**
 * What the chat's last run footer shows beyond its time: the [backgroundTasks] the chat still waits on, and what the
 * phone's model is doing for the open run when the [chat]'s [model] is a local one. The footer reads the model's
 * activity itself, so its updates, several a second while the model writes, recompose that row alone.
 */
internal data class TurnStatus(
  val backgroundTasks: Int = 0,
  val chat: AgentProcess? = null,
  val model: JSONObject? = null,
) {
  companion object {
    val None = TurnStatus()
  }
}

/**
 * Live `m:ss` while the run works or the chat waits on background tasks, then how long the run took. While the run
 * works, it says what the [status]' local model is doing and how many [subagents] it waits on, queued or running, and
 * while the chat waits on background tasks, how many.
 */
@Composable
internal fun TurnFooterRow(
  item: TimelineItem.TurnFooter,
  status: TurnStatus,
  modifier: Modifier = Modifier,
  subagents: Int = 0,
) {
  Row(
    modifier = modifier.fillMaxWidth().heightIn(min = 28.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(PigkinTokens.Spacing.s8),
  ) {
    val duration = item.durationMillis
    val backgroundTasks = status.backgroundTasks
    if (duration != null && backgroundTasks == 0) {
      FooterText(durationText(duration))
      return@Row
    }
    SimmeringPot(size = PigkinTokens.IconSize.sm)
    RunningElapsed(item.startedAt)
    val localModel = status.chat?.takeIf { duration == null }?.let { localModelActivity(it, status.model) }
    if (localModel != null) {
      FooterText(
        text = localModel,
        // Announced as it changes, since it's the chat's only sign of progress until the reply starts.
        modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
        maxLines = 1,
      )
    }
    if (subagents > 0) {
      val count = NumberFormat.getIntegerInstance().format(subagents)
      FooterText(pluralStringResource(R.plurals.chat_waiting_on_subagents, subagents, count))
    }
    if (backgroundTasks == 0) return@Row
    FooterText(pluralStringResource(R.plurals.chat_background_tasks_running, backgroundTasks, backgroundTasks))
  }
}

@Composable
private fun FooterText(text: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
  Text(
    text = text,
    modifier = modifier,
    color = pigkinColors.foregroundMuted,
    fontSize = PigkinTokens.FontSize.sm,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    style = LocalTextStyle.current.copy(fontFeatureSettings = PigkinFonts.TABULAR),
  )
}

@Composable
private fun RunningElapsed(startedAt: Long) {
  val now by produceState(System.currentTimeMillis(), startedAt) {
    while (true) {
      value = System.currentTimeMillis()
      delay(1_000L - (value - startedAt).mod(1_000L))
    }
  }
  FooterText(elapsedText(now - startedAt))
}

/** A running time as `0:42`, or `75:03` past an hour, with the locale's digits. */
internal fun elapsedText(millis: Long): String {
  val seconds = (millis / 1_000L).coerceAtLeast(0)
  return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}

@Composable
private fun durationText(millis: Long): String {
  val seconds = (millis / 1_000L).toInt()
  return if (seconds >= 60) {
    stringResource(R.string.chat_duration_minutes, seconds / 60, seconds % 60)
  } else {
    stringResource(R.string.chat_duration_seconds, seconds)
  }
}
