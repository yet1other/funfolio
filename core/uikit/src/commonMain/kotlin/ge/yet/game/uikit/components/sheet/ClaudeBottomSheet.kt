package ge.yet.game.uikit.components.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.modifier.edgeLight
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.FunfolioShapeTokens

/**
 * The Pressed Paper bottom sheet: an M3 [ModalBottomSheet] with xl 28 top
 * corners and a 36×4 handle. It opens and closes with the platform motion.
 *
 * States:
 * - open: the handle is the ring color;
 * - dragging: the handle turns Coral;
 * - [busy]: the handle hides, the sheet cannot be dismissed and the content
 *   ignores touches, for example while game data is being reset;
 * - error: the content shows an inline row; the sheet itself does not change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaudeBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    content: @Composable () -> Unit,
) {
    val isBusy by rememberUpdatedState(busy)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target -> !(isBusy && target == SheetValue.Hidden) },
    )
    val dragging = sheetState.currentValue != sheetState.targetValue

    ModalBottomSheet(
        modifier = modifier.statusBarsPadding(),
        onDismissRequest = { if (!isBusy) onDismiss() },
        sheetState = sheetState,
        dragHandle = null,
        sheetGesturesEnabled = !busy,
        shape = RoundedCornerShape(topStart = FunfolioShapeTokens.xl, topEnd = FunfolioShapeTokens.xl),
        containerColor = sheetContainerColor(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().edgeLight(SheetEdgeLight.takeIf { LocalFunfolioColors.current.isDark } ?: Color.Transparent)) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = SheetHandleWidth, height = SheetHandleHeight)
                    .then(
                        if (busy) {
                            Modifier
                        } else {
                            Modifier
                                .background(
                                    if (dragging) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(SheetHandleHeight / 2),
                                )
                                .clickable(onClick = onDismiss)
                        },
                    )
                    .testTag(SheetHandleTag)
                    .clearAndSetSemantics { },
            )
            Spacer(Modifier.height(8.dp))

            Box(modifier = Modifier.padding(bottom = 8.dp)) {
                content()
                if (busy) {
                    // Consumes every touch so the content stays as it is while busy.
                    Box(
                        Modifier
                            .matchParentSize()
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent().changes.forEach { it.consume() }
                                    }
                                }
                            },
                    )
                }
            }
        }
    }
}

/** Ivory in light; one step up from true black (#1E1E1C) in dark, as on the Shell board. */
@Composable
fun sheetContainerColor(): Color =
    if (LocalFunfolioColors.current.isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

/** Rows inside the sheet sit one step away from [sheetContainerColor]. */
@Composable
fun sheetRowColor(): Color =
    if (LocalFunfolioColors.current.isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.background
    }

private val SheetEdgeLight = Ivory.copy(alpha = 0.08f)

val SheetHandleWidth = 36.dp
val SheetHandleHeight = 4.dp
const val SheetHandleTag = "sheet_handle"
