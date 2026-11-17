package ge.yet.game.checkers.ui.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.checkers.domain.model.CheckersPly
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_cell_empty
import ge.yet.game.checkers.generated.resources.checkers_cell_light
import ge.yet.game.checkers.generated.resources.checkers_cell_piece
import ge.yet.game.checkers.generated.resources.checkers_landing_announcement
import ge.yet.game.checkers.generated.resources.checkers_move_announcement
import ge.yet.game.checkers.generated.resources.checkers_state_landing
import ge.yet.game.checkers.generated.resources.checkers_state_must_capture
import ge.yet.game.checkers.generated.resources.checkers_state_on_path
import ge.yet.game.checkers.generated.resources.checkers_state_selected
import ge.yet.game.checkers.generated.resources.checkers_state_step
import ge.yet.game.checkers.ui.common.colorRes
import ge.yet.game.checkers.ui.common.kindRes
import kotlin.math.roundToInt

internal const val CellTagPrefix = "checkers_cell_"

/**
 * One node per cell for screen readers: "c3, white man", "d4, black king, must
 * capture", "e5, landing 2"; light cells read "not playable". A double-tap acts
 * like a tap, so steps and capture paths can be built tap by tap.
 */
@Composable
internal fun CheckersBoardSemantics(model: CheckersBoardModel, geometry: BoardGeometry, onTap: (Int) -> Unit) {
    val density = LocalDensity.current
    val cellDp = with(density) { geometry.cell.toDp() }
    val selected = stringResource(MR.strings.checkers_state_selected)
    val must = stringResource(MR.strings.checkers_state_must_capture)
    val step = stringResource(MR.strings.checkers_state_step)
    val nextIndex = model.path.size
    for (square in 0 until 64) {
        val name = CheckersSquare.name(square)
        val description = if (!CheckersSquare.isDark(square)) {
            stringResource(MR.strings.checkers_cell_light, name)
        } else {
            val piece = model.pieces[square]
            val base = if (piece == null) {
                stringResource(MR.strings.checkers_cell_empty, name)
            } else {
                stringResource(MR.strings.checkers_cell_piece, name, stringResource(colorRes(piece.color)).lowercase(), stringResource(kindRes(piece.king)))
            }
            val states = buildList {
                if (square == model.selected) add(selected)
                if (square in model.mustCapture) add(must)
                if (model.steps.any { it.to == square }) add(step)
                if (square in model.landings) add(stringResource(MR.strings.checkers_state_landing, nextIndex))
                val onPath = model.path.indexOf(square)
                if (onPath > 0) add(stringResource(MR.strings.checkers_state_on_path, onPath))
            }
            (listOf(base) + states).joinToString(", ")
        }
        Box(
            Modifier
                .offset { IntOffset(geometry.cellLeft(square).roundToInt(), geometry.cellTop(square).roundToInt()) }
                .size(cellDp)
                .testTag("$CellTagPrefix$name")
                .semantics {
                    contentDescription = description
                    if (CheckersSquare.isDark(square)) {
                        role = Role.Button
                        onClick { onTap(square); true }
                    }
                },
        )
    }
}

/** Polite announcements: the last move, or how many landings are open while a path is built. */
@Composable
internal fun CheckersAnnouncer(ply: CheckersPly?, path: List<Int>, landings: List<Int>) {
    val text = when {
        path.size > 1 -> stringResource(MR.strings.checkers_landing_announcement, path.size - 1, landings.size)
        ply != null -> stringResource(
            MR.strings.checkers_move_announcement,
            stringResource(colorRes(ply.color)),
            stringResource(kindRes(ply.piece.king)),
            ply.move.notation,
        )
        else -> return
    }
    Box(Modifier.size(with(LocalDensity.current) { 1f.toDp() }).semantics {
        contentDescription = text
        liveRegion = LiveRegionMode.Polite
    })
}
