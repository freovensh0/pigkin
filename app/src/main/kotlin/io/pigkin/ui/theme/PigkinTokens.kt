package io.pigkin.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pigkin's spacing, type, shape and motion scale: an 8dp grid with 4dp subdivisions, sharp containers. */
object PigkinTokens {
  object Spacing {
    val s2 = 2.dp
    val s4 = 4.dp
    val s6 = 6.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s24 = 24.dp
    val s32 = 32.dp
    val s48 = 48.dp
  }

  object FontSize {
    val code = 12.sp
    val content = 15.sp
    val sm = 12.sp
    val base = 15.sp
    val lg = 17.sp
    val xl = 20.sp
    val xxl = 24.sp
    val meta = 11.sp
    val title = 17.sp
  }

  object LineHeight {
    val markdown = 23.sp
    val code = 18.sp
  }

  object Radius {
    val sm = 4.dp
    val base = 4.dp
    val md = 8.dp
    val lg = 8.dp
    val xl = 8.dp
    val xxl = 8.dp
  }

  /** Motion durations for sheets, micro-interactions and the button press sink. */
  object Motion {
    const val SHEET_MILLIS = 520
    const val MICRO_MILLIS = 280
    const val PRESS_MILLIS = 150
  }

  /** The width of every hairline that carries the layout. */
  val hairline = 1.dp

  /** The smallest tappable area, per Android accessibility guidance. */
  val minTouchTarget = 48.dp

  object IconSize {
    val xs = 12.dp
    val sm = 16.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
  }

  val contentMaxWidth = 820.dp

  /**
   * The widest a note card gets, such as the chat's Starting banner or the git viewer's empty diff. About a phone's
   * width, so a phone shows it edge to edge as before, and a tablet or an unfolded phone centres it.
   */
  val noteMaxWidth = 480.dp
}
