package ge.yet.game.dominoes.ui.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.component.game.DominoesComponent
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.component.game.store.DominoesStore.Note
import ge.yet.game.dominoes.component.game.store.DominoesStore.PrimaryAction
import ge.yet.game.dominoes.component.result.DominoesMatchResultComponent
import ge.yet.game.dominoes.component.result.DominoesRoundResultComponent
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.SeatPosition

/*
 * TEMPORARY placeholder UI so the business logic can run. It is deliberately unstyled and its
 * text is not localized. The UI port replaces this whole package; delete it then.
 */

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DominoesPlaceholderScreen(component: DominoesComponent, modifier: Modifier = Modifier) {
    val state by component.model.subscribeAsState()
    // Every one-shot event counts as played at once: there is no motion here.
    LaunchedEffect(state.pendingEvent?.id) {
        state.pendingEvent?.let { component.accept(Intent.EventPlayed(it.id)) }
    }
    val record = state.record ?: return
    val round = record.round
    val positions = SeatPosition.of(round.playerCount)
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (seat in 0 until round.playerCount) {
            val flags = buildString {
                if (round.toAct == seat && !round.isOver) append(" · to act")
                if (state.thinking?.seat == seat) append(" · thinking")
                if (state.passSeat == seat) append(" · Pass")
            }
            Text("${positions[seat].name}: ${round.hands[seat].size} tiles, ${record.match.scores[seat]} points$flags")
        }
        Text("Round ${round.number} · boneyard ${round.boneyard.size}")
        Text("Line: ${if (round.line.isEmpty) "(empty)" else round.line.toString()}")
        Text(noteText(state.note, positions))
        Text("Your hand:")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (tile in round.hands[0]) {
                val selected = state.selected == tile
                val playable = state.legalPlays.any { it.tile == tile }
                Button(onClick = { component.accept(Intent.SelectTile(tile)) }, enabled = state.interactive) {
                    Text("${if (selected) "▲" else ""}[${tile.low}|${tile.high}]${if (playable) "" else " ·"}")
                }
            }
        }
        if (state.selected != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (end in state.legalEnds) {
                    val value = round.line.end(end)
                    val label = if (round.line.isEmpty) "Lead" else "${end.label()} end ($value)"
                    OutlinedButton(onClick = { component.accept(Intent.PlayOn(end)) }) { Text(label) }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { component.accept(Intent.Draw) }, enabled = state.primaryAction == PrimaryAction.DRAW) {
                Text("Draw (${round.boneyard.size})")
            }
            Button(onClick = { component.accept(Intent.Pass) }, enabled = state.primaryAction == PrimaryAction.PASS) { Text("Pass") }
            OutlinedButton(onClick = { component.accept(Intent.OpenNewMatch) }) { Text("New match") }
            if (round.isOver && !record.match.isOver && !state.roundEnding) {
                OutlinedButton(onClick = { component.accept(Intent.NextRound) }) { Text("Next round") }
            }
        }
        if (state.sheetOpen) NewMatchPlaceholder(component)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewMatchPlaceholder(component: DominoesComponent) {
    val state by component.model.subscribeAsState()
    val draft = state.draft
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("New match · play to 100")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (opponents in 1..3) {
                val chosen = draft.opponents == opponents
                OutlinedButton(onClick = { component.accept(Intent.EditDraft(draft.copy(opponents = opponents))) }) {
                    Text("${if (chosen) "✓ " else ""}$opponents opp.")
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (level in DominoesAiLevel.entries) {
                val chosen = draft.level == level
                OutlinedButton(onClick = { component.accept(Intent.EditDraft(draft.copy(level = level))) }) {
                    Text("${if (chosen) "✓ " else ""}${level.number}")
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { component.accept(Intent.NewMatch) }) { Text("Deal") }
            if (!state.preview) OutlinedButton(onClick = { component.accept(Intent.DismissNewMatch) }) { Text("Cancel") }
        }
    }
}

@Composable
internal fun RoundResultPlaceholder(component: DominoesRoundResultComponent, modifier: Modifier = Modifier) {
    val snapshot = component.snapshot
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val headline = when {
            snapshot.winner == null -> "Blocked · no score"
            snapshot.playerWon -> "Round to you"
            else -> "Round to seat ${snapshot.winner}"
        }
        Text(headline)
        Text("${if (snapshot.domino) "Domino" else "Block"} · +${snapshot.points} · pips ${snapshot.pipsLeft} · scores ${snapshot.scores}")
        Button(onClick = component::onNextRound) { Text("Next round") }
        OutlinedButton(onClick = component::onReview) { Text("Review table") }
    }
}

@Composable
internal fun MatchResultPlaceholder(component: DominoesMatchResultComponent, modifier: Modifier = Modifier) {
    val snapshot = component.snapshot
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (snapshot.playerWon) "Match won" else "Seat ${snapshot.winner} wins the match")
        Text("Scores ${snapshot.scores}")
        snapshot.newBestLevel?.let { Text("Level $it beaten") }
        Button(onClick = component::onNewMatch) { Text("New match") }
        OutlinedButton(onClick = component::onChangeLevel) { Text("Change level") }
        OutlinedButton(onClick = component::onReview) { Text("Review table") }
    }
}

private fun LineEnd.label(): String = if (this == LineEnd.LEFT) "Left" else "Right"

private fun noteText(note: Note?, positions: List<SeatPosition>): String = when (note) {
    Note.YourTurn -> "Your turn"
    Note.NoMatchDraw -> "No match: draw"
    Note.NoMatchPass -> "No match: pass"
    is Note.Thinking -> "${positions[note.seat].name} is thinking"
    is Note.Passes -> "${positions[note.seat].name} passes"
    null -> ""
}
