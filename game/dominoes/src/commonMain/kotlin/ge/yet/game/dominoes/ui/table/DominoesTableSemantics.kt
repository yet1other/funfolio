package ge.yet.game.dominoes.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_end_lead
import ge.yet.game.dominoes.generated.resources.dominoes_end_left
import ge.yet.game.dominoes.generated.resources.dominoes_end_right
import ge.yet.game.dominoes.generated.resources.dominoes_state_last
import ge.yet.game.dominoes.generated.resources.dominoes_state_legal
import ge.yet.game.dominoes.generated.resources.dominoes_table_tile
import ge.yet.game.dominoes.generated.resources.dominoes_table_tile_double

internal const val TableTileTagPrefix = "dominoes_table_tile_"
internal const val EndTagPrefix = "dominoes_end_"

/**
 * Invisible nodes over the mat Canvas, so a screen reader reads every table
 * tile ("Table tile 5 and 5, double, last played") and each open end ("Left
 * end, 3, legal end") and plays tap-tap by double-tap on an end. Pointer input
 * stays on the Canvas.
 */
@Composable
internal fun DominoesTableSemantics(model: MatModel, onPlayOn: (LineEnd) -> Unit) {
    val last = stringResource(MR.strings.dominoes_state_last)
    val legal = stringResource(MR.strings.dominoes_state_legal)
    val layout = model.layout
    for (laid in layout.tiles) {
        val tile = laid.placement.tile
        var text = stringResource(
            if (tile.isDouble) MR.strings.dominoes_table_tile_double else MR.strings.dominoes_table_tile,
            laid.first,
            laid.second,
        )
        if (tile == model.newest) text = "$text, $last"
        Node(laid.rect, text, "$TableTileTagPrefix${tile.code}", onTap = null)
    }
    val selected = model.selected
    if (model.line.isEmpty) {
        if (selected != null && model.legalEnds.isNotEmpty()) {
            val end = model.legalEnds.first()
            Node(layout.slot(end, selected), "${stringResource(MR.strings.dominoes_end_lead)}, $legal", "${EndTagPrefix}lead") { onPlayOn(end) }
        }
        return
    }
    for (open in layout.ends) {
        val base = stringResource(if (open.end == LineEnd.LEFT) MR.strings.dominoes_end_left else MR.strings.dominoes_end_right, open.value)
        val text = if (open.end in model.legalEnds) "$base, $legal" else base
        val area = if (selected != null) layout.hitArea(open.end, selected) else Rect(open.dot, LineLayout.MIN_TARGET_DP / 2f)
        Node(area, text, "$EndTagPrefix${open.end.name.lowercase()}", onTap = if (model.interactive && selected != null) ({ onPlayOn(open.end) }) else null)
    }
}

@Composable
private fun Node(rect: Rect, description: String, tag: String, onTap: (() -> Unit)?) {
    Box(
        Modifier
            .offset(rect.left.dp, rect.top.dp)
            .size(rect.width.dp, rect.height.dp)
            .testTag(tag)
            .semantics {
                contentDescription = description
                if (onTap != null) {
                    role = Role.Button
                    onClick { onTap(); true }
                }
            },
    )
}

/** Speaks [text] politely once it changes: "Kip plays 6 and 6 on the right end". */
@Composable
internal fun PlayAnnouncer(text: String?) {
    if (text == null) return
    Box(
        Modifier.size(with(LocalDensity.current) { 1f.toDp() }).semantics {
            contentDescription = text
            liveRegion = LiveRegionMode.Polite
        },
    )
}
