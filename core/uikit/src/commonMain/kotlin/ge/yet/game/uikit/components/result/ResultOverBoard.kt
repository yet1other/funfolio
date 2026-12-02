package ge.yet.game.uikit.components.result

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag

/** Test tag of the shield that [ResultOverBoard] puts between the board and the panel. */
const val ResultOverBoardShieldTag = "result_over_board_shield"

/**
 * The full-pane layer for a result panel over the final board
 * ([ResultPanelPlacement.OverBoard]): no touch reaches the board, and every touch on
 * [content] reaches [content].
 *
 * The shield is a sibling *under* [content], never a parent of it. A parent that
 * consumes every pointer event also consumes the small moves of a real finger between
 * down and up, and Compose then cancels the child's click: the panel's buttons look
 * live but do nothing (Backgammon, Checkers, Chess and Dominoes after Compose 1.13).
 * Place panels here instead of adding a consuming `pointerInput` around them.
 */
@Composable
fun ResultOverBoard(
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Box(
            Modifier
                .matchParentSize()
                .testTag(ResultOverBoardShieldTag)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent().changes.forEach { it.consume() }
                    }
                },
        )
        content()
    }
}
