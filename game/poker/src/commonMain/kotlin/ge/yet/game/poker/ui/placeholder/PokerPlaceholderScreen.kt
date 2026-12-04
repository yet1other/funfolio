package ge.yet.game.poker.ui.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.game.PokerComponent
import ge.yet.game.poker.component.game.store.PokerStore.Intent
import ge.yet.game.poker.component.game.store.PokerStore.Note
import ge.yet.game.poker.component.game.store.PokerStore.State
import ge.yet.game.poker.component.result.PokerResultComponent
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.engine.RaisePreset

/**
 * The stage-3 placeholder (no design): the table as text, your legal actions as buttons, and
 * the sheet, leave dialog and result as plain controls. Stage 4 replaces it.
 */
@Composable
internal fun PokerPlaceholderScreen(component: PokerComponent, modifier: Modifier = Modifier, interactive: Boolean = true) {
    val state by component.model.subscribeAsState()
    val send: (Intent) -> Unit = { if (interactive) component.accept(it) }
    // The placeholder has no animation: each visual event counts as played at once.
    LaunchedEffect(state.pendingEvent?.id) { state.pendingEvent?.let { component.accept(Intent.EventPlayed(it.id)) } }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.loading) {
            Text("Loading…")
            return@Column
        }
        if (state.corruptSave) Text("The saved table could not be read; a new table is set up.")
        TableText(state)
        Actions(state, send)
        Controls(state, send)
        if (state.sheetOpen) Sheet(state, send)
        if (state.leaveDialogOpen) {
            Text("Leave this table? Your chips reset.")
            ButtonRow {
                Button(onClick = { send(Intent.ConfirmLeave) }) { Text("Leave") }
                OutlinedButton(onClick = { send(Intent.DismissLeave) }) { Text("Stay") }
            }
        }
    }
}

@Composable
private fun TableText(state: State) {
    val record = state.record ?: return
    val hand = record.hand
    Text("Table ${record.tableId} · ${record.setup.seats} seats · ${levelName(record.setup.level)} · best ${state.bestStack}")
    if (hand == null) {
        Text("No hand dealt yet")
        return
    }
    Text("Hand ${hand.number} · ${hand.street.name.lowercase()} · pot ${hand.pot} · button ${seatName(hand.button)}")
    Text("Board: ${cardsText(hand.board).ifEmpty { "-" }}")
    val shown = hand.result?.showOrder.orEmpty().toSet()
    hand.players.forEach { player ->
        val name = seatName(player.seat)
        val line = when {
            !player.inHand -> "$name: out"
            else -> buildString {
                append("$name: ${player.stack}")
                if (player.streetBet > 0) append(" · bet ${player.streetBet}")
                if (player.folded) append(" · folded")
                if (player.allIn) append(" · all-in")
                if (hand.toAct == player.seat) append(" · to act")
                if (state.thinking?.seat == player.seat) append(" · thinking")
                if (player.seat == PokerRecord.HUMAN || player.seat in shown) append(" · ${cardsText(player.hole)}")
                hand.result?.values?.get(player.seat)?.let { append(" · ${valueText(it)}") }
                hand.result?.winnings?.get(player.seat)?.takeIf { it > 0 }?.let { append(" · wins $it") }
            }
        }
        Text(line)
    }
    if (state.liveHandShown) state.liveHand?.let { Text("Your hand: ${valueText(it)}") }
    state.note?.let { Text(noteText(it)) }
    record.end?.let { Text("Table over: ${it.name.lowercase()}") }
}

@Composable
private fun Actions(state: State, send: (Intent) -> Unit) {
    val panel = state.raisePanel
    if (state.interactive) {
        ButtonRow {
            OutlinedButton(onClick = { send(Intent.Fold) }) { Text("Fold") }
            if (state.canCheck) Button(onClick = { send(Intent.Check) }) { Text("Check") }
            if (state.canCall) Button(onClick = { send(Intent.Call) }) { Text("Call ${state.callAmount}") }
            if (state.canRaise && panel == null) {
                OutlinedButton(onClick = { send(Intent.OpenRaise) }) { Text(if (state.options?.isBet == true) "Bet" else "Raise") }
            }
        }
    }
    if (panel != null && state.interactive) {
        val steps = state.raiseSteps
        val index = steps.indexOf(panel.value)
        Text("Raise to ${panel.value}")
        ButtonRow {
            OutlinedButton(onClick = { steps.getOrNull(index - 1)?.let { send(Intent.SetRaise(it)) } }) { Text("-") }
            OutlinedButton(onClick = { steps.getOrNull(index + 1)?.let { send(Intent.SetRaise(it)) } }) { Text("+") }
            RaisePreset.entries.forEach { preset ->
                OutlinedButton(onClick = { send(Intent.SetRaisePreset(preset)) }) { Text(preset.name.lowercase().replace('_', ' ')) }
            }
            Button(onClick = { send(Intent.ConfirmRaise) }) { Text("Confirm") }
            OutlinedButton(onClick = { send(Intent.CancelRaise) }) { Text("Cancel") }
        }
    }
    ButtonRow {
        if (state.showdownHold) OutlinedButton(onClick = { send(Intent.SkipShowdown) }) { Text("Skip") }
        if (state.nextHandShown) Button(onClick = { send(Intent.NextHand) }) { Text("Next hand") }
    }
}

@Composable
private fun Controls(state: State, send: (Intent) -> Unit) {
    if (state.preview) return
    ButtonRow {
        OutlinedButton(onClick = { send(Intent.ToggleLiveHand) }) { Text(if (state.liveHandShown) "Hide my hand" else "Show my hand") }
        OutlinedButton(onClick = { send(Intent.SetFourColour(!state.fourColour)) }) { Text(if (state.fourColour) "Two colours" else "Four colours") }
        if (!state.tutorialSeen) OutlinedButton(onClick = { send(Intent.CompleteTutorial) }) { Text("Tutorial done") }
        if (!state.tableOver) {
            OutlinedButton(onClick = { send(Intent.OpenNewTable) }) { Text("New table…") }
            OutlinedButton(onClick = { send(Intent.AskLeave) }) { Text("Leave table") }
        }
    }
}

@Composable
private fun Sheet(state: State, send: (Intent) -> Unit) {
    val draft = state.draft
    Text("New table: ${draft.seats} seats · ${levelName(draft.level)}")
    ButtonRow {
        (PokerSetup.MIN_SEATS..PokerSetup.MAX_SEATS).forEach { seats ->
            OutlinedButton(onClick = { send(Intent.EditDraft(draft.copy(seats = seats))) }) { Text("$seats") }
        }
    }
    ButtonRow {
        PokerAiLevel.entries.forEach { level ->
            val beaten = if (level.number in state.levelsBeaten) " ✓" else ""
            OutlinedButton(onClick = { send(Intent.EditDraft(draft.copy(level = level))) }) { Text(levelName(level) + beaten) }
        }
    }
    ButtonRow {
        Button(onClick = { send(Intent.NewTable) }) { Text(if (state.preview) "Sit down" else "New table") }
        if (!state.preview && !state.tableOver) OutlinedButton(onClick = { send(Intent.DismissNewTable) }) { Text("Close") }
    }
}

/** The result panel as text and two buttons. */
@Composable
internal fun PokerPlaceholderResult(component: PokerResultComponent, modifier: Modifier = Modifier) {
    val snapshot = component.snapshot
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when (snapshot.kind) {
                TableEnd.BUST -> "Out of chips"
                TableEnd.WON -> "Table won · ${snapshot.finalStack}"
                TableEnd.LEFT -> "Left the table"
            },
        )
        Text("${snapshot.seats} seats · ${PokerAiLevel.ofNumber(snapshot.level)?.let(::levelName)} · ${snapshot.hands} hands · best stack ${snapshot.bestStack}")
        if (snapshot.newBest) Text("New best stack (was ${snapshot.previousBest})")
        ButtonRow {
            Button(onClick = component::onNewTable) {
                Text(if (snapshot.kind == TableEnd.BUST) "Free new table" else "New table")
            }
            OutlinedButton(onClick = component::onChangeTable) { Text("Change table") }
        }
    }
}

@Composable
private fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

private val SEAT_NAMES = listOf("You", "Kip", "Mo", "Ada", "Rui", "Lev")

private fun seatName(seat: Int): String = SEAT_NAMES.getOrElse(seat) { "Seat $seat" }

private fun levelName(level: PokerAiLevel): String = level.name.lowercase().replaceFirstChar { it.uppercase() }

private fun cardsText(cards: List<Card>): String = cards.joinToString(" ")

private fun valueText(value: HandValue): String = "${value.category.name.lowercase().replace('_', ' ')} (${cardsText(value.cards)})"

private fun noteText(note: Note): String = when (note) {
    is Note.YourTurn -> if (note.toCall > 0) "Your turn · ${note.toCall} to call" else "Your turn"
    is Note.Thinking -> "${seatName(note.seat)} is thinking"
    is Note.Acted -> "${seatName(note.seat)} ${note.kind.name.lowercase()}${if (note.amount > 0) " ${note.betTo}" else ""}${if (note.allIn) " (all-in)" else ""}"
    is Note.Won -> "${note.winners.joinToString(" and ") { seatName(it) }} won ${note.amount}${note.value?.let { " · ${valueText(it)}" } ?: ""}"
}
