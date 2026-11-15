package ge.yet.game.blockblast.ui.game.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.RewardCurve

/**
 * The reward tier of a line clear, from the Block Blast reward ladder: S for
 * one line, M for two, L for three, XL for four or more, for a chain of four
 * or more, or for clearing the whole board.
 */
internal fun clearRewardTier(linesCleared: Int, comboLevel: Int, boardCleared: Boolean): PopupTier = when {
    boardCleared || linesCleared >= 4 || comboLevel >= 4 -> PopupTier.XL
    linesCleared == 3 -> PopupTier.L
    linesCleared == 2 -> PopupTier.M
    else -> PopupTier.S
}

/** Lines in a clear: rows and columns whose cells were all cleared. */
internal fun clearedLineCount(cells: List<ge.yet.game.blockblast.domain.model.Position>): Int {
    val rows = cells.groupingBy { it.y }.eachCount().count { it.value == Grid.SIZE }
    val cols = cells.groupingBy { it.x }.eachCount().count { it.value == Grid.SIZE }
    return rows + cols
}

/**
 * The XL board punch: the board layer alone drops 6 dp after the 80 ms
 * anticipation hold and springs back. The host frame and the tray never move,
 * and nothing punches in reduced motion (the caller skips it).
 */
internal class BoardPunchState {
    val offsetDp = Animatable(0f)

    suspend fun punch() {
        val total = 900
        val peak = RewardCurve.peakMillis(total) - RewardCurve.HoldMillis
        offsetDp.snapTo(0f)
        kotlinx.coroutines.delay(RewardCurve.HoldMillis.toLong())
        offsetDp.animateTo(PopupTier.XL.punch.value, tween(peak, easing = FunfolioEasing.Standard))
        offsetDp.animateTo(0f, tween(total - RewardCurve.HoldMillis - peak, easing = FunfolioEasing.Drop))
    }
}

@Composable
internal fun rememberBoardPunchState(): BoardPunchState = remember { BoardPunchState() }

/** Applies the board punch of [state] to the board layer. */
internal fun Modifier.boardPunch(state: BoardPunchState): Modifier = this.graphicsLayer {
    translationY = state.offsetDp.value.dp.toPx()
}
