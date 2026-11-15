package ge.yet.game.uikit.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Pressed Paper spacing on a 4 dp grid. Read it with `LocalSpacing.current`. */
@Immutable
data class Spacing(
    val s1: Dp = 4.dp,   // hairline gaps
    val s2: Dp = 8.dp,   // max grid gap, icon to label
    val s3: Dp = 12.dp,  // chip padding
    val s4: Dp = 16.dp,  // compact gutter
    val s5: Dp = 20.dp,  // card padding
    val s6: Dp = 24.dp,  // pane gap
    val s8: Dp = 32.dp,  // expanded gutter
    val s10: Dp = 40.dp, // section
    val s12: Dp = 48.dp, // minimum touch target
    val s16: Dp = 64.dp, // hero rhythm
)

val LocalSpacing = staticCompositionLocalOf { Spacing() }
