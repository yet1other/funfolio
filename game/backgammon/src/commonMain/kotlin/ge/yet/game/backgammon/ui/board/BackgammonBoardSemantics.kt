package ge.yet.game.backgammon.ui.board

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
import androidx.compose.ui.unit.IntOffset
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_announce
import ge.yet.game.backgammon.generated.resources.backgammon_announce_hit
import ge.yet.game.backgammon.generated.resources.backgammon_announce_off
import ge.yet.game.backgammon.generated.resources.backgammon_bar_empty
import ge.yet.game.backgammon.generated.resources.backgammon_bar_node
import ge.yet.game.backgammon.generated.resources.backgammon_checkers
import ge.yet.game.backgammon.generated.resources.backgammon_point_empty
import ge.yet.game.backgammon.generated.resources.backgammon_point_node
import ge.yet.game.backgammon.generated.resources.backgammon_state_last
import ge.yet.game.backgammon.generated.resources.backgammon_state_selected
import ge.yet.game.backgammon.generated.resources.backgammon_state_target
import ge.yet.game.backgammon.generated.resources.backgammon_tray_node
import ge.yet.game.backgammon.ui.common.moveFrom
import ge.yet.game.backgammon.ui.common.moveTo
import ge.yet.game.backgammon.ui.common.sideName
import kotlin.math.roundToInt

internal const val PointTagPrefix = "backgammon_point_"
internal const val BarTag = "backgammon_bar"
internal const val TrayTagPrefix = "backgammon_tray_"

/**
 * One invisible node per point, for the bar and for each tray, over the
 * board Canvas, so a screen reader reads "Point 13, 3 white checkers" or
 * "Point 18, legal target" and plays by double-tap (tap-tap; no gesture is
 * required). Points are numbered for the side at the bottom, as the player
 * sees the table. Pointer input stays on the Canvas.
 */
@Composable
internal fun BackgammonBoardSemantics(model: BackgammonBoardModel, geometry: BoardGeometry, onTap: (BackgammonTarget) -> Unit) {
    val last = stringResource(MR.strings.backgammon_state_last)
    val target = stringResource(MR.strings.backgammon_state_target)
    val selected = stringResource(MR.strings.backgammon_state_selected)
    val tinted = model.tintedPoints
    val targets = model.targets.mapNotNull { it.toPoint }.toSet()
    val view = geometry.bottom
    for (point in 1..24) {
        val number = view.ownPoint(point)
        val content = model.at(point)
        val base = if (content == null) {
            stringResource(MR.strings.backgammon_point_empty, number)
        } else {
            stringResource(MR.strings.backgammon_point_node, number, checkers(content.second, content.first))
        }
        val states = buildList {
            if (model.selected == BackgammonTarget.Point(point)) add(selected)
            if (point in tinted) add(last)
            if (point in targets) add(target)
        }
        Node(geometry.pointRect(point), (listOf(base) + states).joinToString(", "), "$PointTagPrefix$number") {
            onTap(BackgammonTarget.Point(point))
        }
    }
    val onBar = BackgammonSide.entries.filter { model.board.bar(it) > 0 }
    val bar = if (onBar.isEmpty()) {
        stringResource(MR.strings.backgammon_bar_empty)
    } else {
        stringResource(MR.strings.backgammon_bar_node, onBar.map { checkers(model.board.bar(it), it) }.joinToString(", "))
    }
    val barStates = buildList { if (model.selected == BackgammonTarget.Bar) add(selected) }
    Node(geometry.bar, (listOf(bar) + barStates).joinToString(", "), BarTag) { onTap(BackgammonTarget.Bar) }
    for (side in BackgammonSide.entries) {
        val text = stringResource(MR.strings.backgammon_tray_node, stringResource(sideName(side)), model.board.off(side))
        val isTarget = side == model.sideToMove && model.trayTarget
        Node(geometry.tray(side), if (isTarget) "$text, $target" else text, "$TrayTagPrefix${side.name.lowercase()}") {
            onTap(BackgammonTarget.Tray)
        }
    }
}

@Composable
private fun checkers(count: Int, side: BackgammonSide): String =
    pluralStringResource(MR.plurals.backgammon_checkers, count, count, stringResource(sideName(side)).lowercase())

@Composable
private fun Node(rect: Rect, description: String, tag: String, onTap: () -> Unit) {
    val density = LocalDensity.current
    Box(
        Modifier
            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
            .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() })
            .testTag(tag)
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick { onTap(); true }
            },
    )
}

/** Speaks the newest checker move politely, once per move: "White 24 to 18". */
@Composable
internal fun MoveAnnouncer(move: CheckerMove?, view: BackgammonSide) {
    if (move == null) return
    val side = stringResource(sideName(move.side))
    val from = moveFrom(move, view)
    val text = when {
        move.bearsOff -> stringResource(MR.strings.backgammon_announce_off, side, from)
        move.hit -> stringResource(MR.strings.backgammon_announce_hit, side, from, moveTo(move, view))
        else -> stringResource(MR.strings.backgammon_announce, side, from, moveTo(move, view))
    }
    Box(
        Modifier.size(with(LocalDensity.current) { 1f.toDp() }).semantics {
            contentDescription = text
            liveRegion = LiveRegionMode.Polite
        },
    )
}
