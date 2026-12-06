package io.pigkin.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Pigkin's palette: a monochrome instrument ramp, one crimson signal colour for action and state, plus the content
 * colours code needs. Git status, diffs and terminal ANSI output are content rather than chrome, so they keep their
 * own hues in both themes.
 */
@Immutable
data class PigkinColors(
  val isDark: Boolean,
  /** The page. */
  val surface0: Color,
  /** A raised card or sheet. */
  val surface1: Color,
  /** One step above [surface1]: menus, pressed rows, code wells. */
  val surface2: Color,
  /** The top layer, such as a popup over a raised card. */
  val surface3: Color,
  val sidebar: Color,
  val foreground: Color,
  /** Secondary text. */
  val foregroundMuted: Color,
  /** Hints and disabled text. */
  val foregroundExtraMuted: Color,
  /** Hairline dividers and inactive field borders. */
  val border: Color,
  /** Stronger panel edges and status dots. */
  val borderAccent: Color,
  val accent: Color,
  val accentForeground: Color,
  /** [accent] at a low alpha: a selection wash behind accent text. */
  val accentSoft: Color,
  /** The accent on an inverse surface, such as a snackbar's action. */
  val accentInverse: Color,
  val destructive: Color,
  val destructiveForeground: Color,
  /** Git's "added", and the terminal's green: content, never chrome. */
  val dotSuccess: Color,
  val dotDanger: Color,
  val dotWarning: Color,
  /** Informational notices and the cyan ANSI colour. */
  val info: Color,
  /** Extension messages and the magenta ANSI colour. */
  val extension: Color,
  /** Code comments: quieter than code and still readable at 4.5:1. */
  val codeComment: Color,
) {
  val successSoft: Color get() = dotSuccess.copy(alpha = if (isDark) 0.13f else 0.10f)
  val warningSoft: Color get() = dotWarning.copy(alpha = if (isDark) 0.14f else 0.12f)
  val dangerSoft: Color get() = dotDanger.copy(alpha = if (isDark) 0.14f else 0.10f)
  val infoSoft: Color get() = info.copy(alpha = 0.12f)

  /** The opaque base under a neutral gloss-coated button. */
  val buttonBase: Color get() = ButtonBase

  /** The opaque base under the signal button. */
  val buttonSignalBase: Color get() = ButtonSignalBase

  /** Button labels and icons on [buttonBase]: muted, so they sit inside the surface. */
  val buttonInk: Color get() = ButtonInk

  /** Button labels and icons on [buttonSignalBase]. */
  val buttonInkSignal: Color get() = ButtonInkSignal
}

private val ButtonBase = Color(0xFF181818)
private val ButtonSignalBase = Color(0xFF8F1218)
private val ButtonInk = Color(0xFFC2C2BE)
private val ButtonInkSignal = Color(0xFFD6C8C9)

private val Signal = Color(0xFFD81F26)

/**
 * Porcelain: the light theme. It is a token flip of [StoneColors], with the same components and layout.
 */
val PorcelainColors =
  PigkinColors(
    isDark = false,
    surface0 = Color(0xFFF5F5F5),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEEEEEE),
    surface3 = Color(0xFFE2E2E2),
    sidebar = Color(0xFFF5F5F5),
    foreground = Color(0xFF0A0A0A),
    foregroundMuted = Color(0xFF666666),
    foregroundExtraMuted = Color(0xFF767670),
    border = Color(0xFFD6D6D6),
    borderAccent = Color(0xFFBFBFBF),
    accent = Signal,
    accentForeground = ButtonInkSignal,
    accentSoft = Signal.copy(alpha = 0.08f),
    accentInverse = Signal,
    destructive = Color(0xFFB3121A),
    destructiveForeground = Color(0xFFFFF1F1),
    dotSuccess = Color(0xFF187046),
    dotDanger = Color(0xFFB3121A),
    dotWarning = Color(0xFF8A5A00),
    info = Color(0xFF25676A),
    extension = Color(0xFF7A4789),
    codeComment = Color(0xFF6A6A71),
  )

/** Stone: the dark theme, and the one Pigkin is designed on. */
val StoneColors =
  PigkinColors(
    isDark = true,
    surface0 = Color(0xFF080808),
    surface1 = Color(0xFF111111),
    surface2 = Color(0xFF1A1A1A),
    surface3 = Color(0xFF242424),
    sidebar = Color(0xFF080808),
    foreground = Color(0xFFF4F4F2),
    foregroundMuted = Color(0xFF8A8A86),
    foregroundExtraMuted = Color(0xFF666660),
    border = Color(0xFF2E2E2E),
    borderAccent = Color(0xFF3D3D3D),
    accent = Signal,
    accentForeground = ButtonInkSignal,
    accentSoft = Signal.copy(alpha = 0.12f),
    accentInverse = Signal,
    destructive = Color(0xFFE5484D),
    destructiveForeground = Color(0xFFFFF1F1),
    dotSuccess = Color(0xFF5FD49A),
    dotDanger = Color(0xFFE5484D),
    dotWarning = Color(0xFFF0A22E),
    info = Color(0xFF5CCFE0),
    extension = Color(0xFFC9A0FF),
    codeComment = Color(0xFF8C8C94),
  )
