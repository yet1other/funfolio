package ge.yet.game.solitaire.ui.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.solitaire.component.game.SolitaireComponent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Dialog
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.component.result.SolitaireResultComponent
import ge.yet.game.solitaire.domain.model.Column as TableauColumn
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Suit

/*
 * The stage 4 placeholder: plain, unstyled Compose so the game runs and can be tested before
 * stage 5 ports the table design. The texts are deliberately not translated: stage 5 deletes
 * this package.
 */

/** The piles as text, the legal moves as buttons, Stock, Undo, Hint, New deal, Replay deal and the four-colour toggle. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SolitairePlaceholderScreen(component: SolitaireComponent, modifier: Modifier = Modifier) {
    val state by component.model.subscribeAsState()
    val pending = state.pendingEvents
    LaunchedEffect(pending) {
        pending.lastOrNull()?.let { component.accept(Intent.EventPlayed(it.id)) }
    }
    val game = state.game
    Column(modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.loading || game == null) {
            Text("Loading")
            return@Column
        }
        Text("Seed ${game.seed} · ${if (game.mode == DrawMode.DRAW_1) "Draw 1" else "Draw 3"} · score ${game.score} · ${game.moveCount} moves")
        Text("Last events: ${state.events.joinToString { it::class.simpleName.orEmpty() }}")
        if (state.corruptSave) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("The saved deal could not be read.")
                OutlinedButton(onClick = { component.accept(Intent.DismissNote) }) { Text("OK") }
            }
        }

        // The table.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { component.accept(Intent.StockTap) }, enabled = state.interactive) {
                Text(if (game.stock.isEmpty()) "Stock (empty)" else "Stock ${game.stock.size}")
            }
            Text("Waste: ${game.waste.takeLast(game.mode.drawCount).joinToString(" ").ifEmpty { "—" }}")
        }
        Text("Foundations: " + Suit.entries.joinToString("  ") { suit -> "${suit.name.first()}:${game.foundations[suit.ordinal]}" })
        game.columns.forEachIndexed { index, column -> Text("${index + 1}: ${columnText(column)}") }

        // The hint and the finish.
        when {
            state.finishing -> Text("Finishing…")
            state.isWon -> Text("Solved")
            state.hintSearching -> Text("Hint: thinking…")
            state.hint != null -> {
                val hint = state.hint!!
                Text("Hint: ${hint.move?.let(::moveText) ?: "no move"}")
                if (hint.noSureWin) Text("No sure win from here: undo to go back")
            }
        }

        // The legal moves.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (move in state.legalMoves) {
                OutlinedButton(onClick = { component.accept(Intent.Play(move)) }) { Text(moveText(move)) }
            }
        }

        // The action row.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { component.accept(Intent.Undo) }, enabled = state.canUndo) { Text("Undo") }
            Button(onClick = { component.accept(Intent.Hint) }, enabled = state.canHint) { Text("Hint") }
            Button(onClick = { component.accept(Intent.RequestNewDeal) }, enabled = !state.preview) { Text("New deal") }
            Button(onClick = { component.accept(Intent.RequestReplay) }, enabled = !state.preview) { Text("Replay deal") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Four-colour deck")
            Switch(checked = state.fourColour, onCheckedChange = { component.accept(Intent.SetFourColour(it)) })
        }

        // The New deal dialog (stage 5: PaperDialog).
        state.dialog?.let { dialog ->
            Text(
                when (dialog) {
                    Dialog.NEW_DEAL -> "Start a new deal? This deal will count as unfinished."
                    Dialog.REPLAY -> "Replay this deal from the start?"
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { component.accept(Intent.Confirm) }) { Text("Confirm") }
                OutlinedButton(onClick = { component.accept(Intent.DismissDialog) }) { Text("Cancel") }
            }
        }

        // The new-game sheet (stage 5: ClaudeBottomSheet).
        if (state.sheetOpen) {
            Text("New deal")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (mode in DrawMode.entries) {
                    val label = if (mode == DrawMode.DRAW_1) "Draw 1" else "Draw 3"
                    if (mode == state.draftMode) {
                        Button(onClick = {}) { Text(label) }
                    } else {
                        OutlinedButton(onClick = { component.accept(Intent.SelectMode(mode)) }) { Text(label) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { component.accept(Intent.Deal) }) { Text("Deal") }
                if (!state.preview) OutlinedButton(onClick = { component.accept(Intent.DismissNewDeal) }) { Text("Close") }
            }
        }
    }
}

/** The win panel's content as text and buttons (stage 5: ResultPanel over the board). */
@Composable
internal fun SolitairePlaceholderResult(component: SolitaireResultComponent, modifier: Modifier = Modifier) {
    val snapshot = component.snapshot
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Solved")
        Text("${snapshot.score}")
        Text("Draw ${snapshot.drawCount} · ${snapshot.moves} moves")
        snapshot.newBest?.let { Text("Best score: ${snapshot.previousBest ?: 0} → $it") }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = component::onNewDeal) { Text("New deal") }
            OutlinedButton(onClick = component::onReplayDeal) { Text("Replay deal") }
        }
    }
}

private fun columnText(column: TableauColumn): String =
    (column.faceDown.map { "##" } + column.faceUp.map { it.toString() }).joinToString(" ").ifEmpty { "(empty)" }

private fun moveText(move: Move): String = when (move) {
    Move.Draw -> "Draw"
    Move.Recycle -> "Recycle"
    is Move.WasteToColumn -> "Waste → ${move.column + 1}"
    Move.WasteToFoundation -> "Waste → home"
    is Move.ColumnToFoundation -> "${move.column + 1} → home"
    is Move.ColumnToColumn -> "${move.count} from ${move.from + 1} → ${move.to + 1}"
    is Move.FoundationToColumn -> "${move.suit.name.lowercase()} home → ${move.column + 1}"
}
