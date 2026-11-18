package ge.yet.game.backgammon.ui.placeholder

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.game.BackgammonComponent
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.component.game.store.BackgammonStore.BackgammonDraft
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.component.result.BackgammonResultComponent
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonSideChoice
import ge.yet.game.backgammon.domain.model.CheckerMove

/*
 * TEMPORARY placeholder UI, so the game can run and be tested. It is deliberately
 * unstyled and untranslated. The UI agent deletes this whole package when it ports
 * the canvas design (Backgammon.dc.html / BackgammonBoard.dc.html).
 */

@Composable
internal fun PlaceholderGameScreen(component: BackgammonComponent, modifier: Modifier = Modifier) {
    val state by component.model.subscribeAsState()
    // Claim each one-shot event once, so a recreated screen never plays it again.
    val pending = state.pendingEvent
    LaunchedEffect(pending?.id) { pending?.let { component.accept(Intent.EventPlayed(it.id)) } }
    val record = state.record ?: return
    val game = record.game
    Column(modifier.verticalScroll(rememberScrollState()).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (state.sheetOpen) {
            NewGamePanel(state.draft, onDraft = { component.accept(Intent.EditDraft(it)) }, onStart = { component.accept(Intent.NewGame) })
        }
        val turn = if (game.isOver) "Game over: ${game.result}" else "${game.sideToMove} to move" + if (state.thinking) " (AI thinking)" else ""
        Text(turn)
        Text("Pips: White ${state.pips(BackgammonSide.WHITE)} · Black ${state.pips(BackgammonSide.BLACK)}")
        Text("Bar: White ${game.board.bar(BackgammonSide.WHITE)} · Black ${game.board.bar(BackgammonSide.BLACK)}   Off: White ${game.board.off(BackgammonSide.WHITE)} · Black ${game.board.off(BackgammonSide.BLACK)}")
        val dice = game.dice
        Text(if (dice == null) "Dice: not rolled" else "Dice ${dice.first} and ${dice.second}, used ${game.usedDice}" + if (state.noLegalMove) " — No legal move" else "")
        Board(state.selected, state.targets, game.board::at, onTap = { component.accept(Intent.Tap(it)) })
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { component.accept(Intent.Roll) }, enabled = state.canRoll) { Text("Roll") }
            Button(onClick = { component.accept(Intent.Done) }, enabled = state.canDone) { Text("Done") }
            OutlinedButton(onClick = { component.accept(Intent.Undo) }, enabled = state.canUndo) { Text("Undo") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { component.accept(Intent.Hint) }, enabled = state.hintAvailable) { Text("Hint") }
            OutlinedButton(onClick = { component.accept(Intent.Resign) }, enabled = !game.isOver && !state.reviewing) { Text("Resign") }
            OutlinedButton(onClick = { component.accept(Intent.OpenNewGame) }) { Text("New game") }
        }
        state.hint?.let { Text("Hint: ${it.label()}") }
        Text("Legal moves:")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (move in state.legalMoves) {
                OutlinedButton(onClick = { component.accept(Intent.Move(move)) }) { Text(move.label()) }
            }
        }
        if (record.lastTurn.isNotEmpty()) Text("Last turn: ${record.lastTurn.joinToString { it.label() }}")
        state.event?.let { Text("Last event: $it", fontSize = 10.sp) }
    }
}

/** The 24 points as plain boxes: 13..24 on top, 12..1 below, the bar and the tray as buttons. */
@Composable
private fun Board(
    selected: BackgammonTarget?,
    targets: List<CheckerMove>,
    at: (Int) -> Pair<BackgammonSide, Int>?,
    onTap: (BackgammonTarget) -> Unit,
) {
    val targetSet = targets.map { BackgammonTarget.to(it) }.toSet()
    @Composable
    fun Cell(point: Int) {
        val target = BackgammonTarget.Point(point)
        val content = at(point)
        val color = when {
            selected == target -> Color(0xFF81442F)
            target in targetSet -> Color(0xFF2E7D32)
            else -> Color.Gray
        }
        Box(
            Modifier.size(26.dp, 40.dp).border(1.dp, color).clickable { onTap(target) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$point\n" + (content?.let { (side, count) -> (if (side == BackgammonSide.WHITE) "W" else "B") + count } ?: ""),
                fontSize = 9.sp,
            )
        }
    }
    Column {
        Row { for (point in 13..24) Cell(point) }
        Row { for (point in 12 downTo 1) Cell(point) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { onTap(BackgammonTarget.Bar) }) { Text(if (selected == BackgammonTarget.Bar) "Bar (selected)" else "Bar") }
        OutlinedButton(onClick = { onTap(BackgammonTarget.Tray) }) { Text(if (BackgammonTarget.Tray in targetSet) "Tray (target)" else "Tray") }
    }
}

@Composable
private fun NewGamePanel(draft: BackgammonDraft, onDraft: (BackgammonDraft) -> Unit, onStart: () -> Unit) {
    Column(Modifier.border(1.dp, Color.Gray).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("New game")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (mode in BackgammonMode.entries) Choice(mode.name, draft.mode == mode) { onDraft(draft.copy(mode = mode)) }
        }
        if (draft.mode == BackgammonMode.AI) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (level in BackgammonAiLevel.entries) Choice("${level.number}", draft.level == level) { onDraft(draft.copy(level = level)) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (side in BackgammonSideChoice.entries) Choice(side.name, draft.side == side) { onDraft(draft.copy(side = side)) }
            }
        }
        Button(onClick = onStart) { Text("Start") }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) } else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
internal fun PlaceholderResultScreen(component: BackgammonResultComponent, modifier: Modifier = Modifier) {
    val result = component.snapshot
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (result.whiteWon) "White wins" else "Black wins")
        Text("${result.kind} · ${result.points} point(s)" + if (result.resigned) " (resigned)" else "")
        result.newBestLevel?.let { Text("Level $it beaten") }
        Button(onClick = component::onNewGame) { Text("New game") }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = component::onChangeLevel) { Text("Change level") }
            OutlinedButton(onClick = component::onReview) { Text("Review") }
        }
    }
}

private fun CheckerMove.label(): String =
    "${fromPoint ?: "bar"}→${toPoint ?: "off"} (${die})" + if (hit) "*" else ""
