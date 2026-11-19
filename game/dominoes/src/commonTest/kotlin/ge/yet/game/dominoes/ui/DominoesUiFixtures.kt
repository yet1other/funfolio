package ge.yet.game.dominoes.ui

import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound

/** The canvas's long line: 6|6 led, then 6|4 4|1 1|1 1|5 5|2 2|3 3|3 to the right and 6|2 2|2 2|4 to the left. */
internal fun canvasLine(lastBy: Int = 0): LineOfPlay {
    var line = LineOfPlay.EMPTY.place(t(6, 6), 1, LineEnd.RIGHT)
    val right = listOf(t(6, 4), t(4, 1), t(1, 1), t(1, 5), t(5, 2), t(2, 3))
    val left = listOf(t(6, 2), t(2, 2), t(2, 4))
    for (step in right.indices) {
        line = line.place(right[step], 2, LineEnd.RIGHT)
        left.getOrNull(step)?.let { line = line.place(it, 3, LineEnd.LEFT) }
    }
    return line.place(t(3, 3), lastBy, LineEnd.RIGHT)
}

/**
 * A store state for rendering: a 4-player round with the canvas line, scores 64 / 71 / 58 / 40.
 * The two tiles nobody holds (1|6 and 3|5) are the boneyard.
 */
internal fun uiState(
    hands: List<List<Tile>> = listOf(
        listOf(t(6, 3), t(5, 0), t(3, 1), t(2, 0), t(6, 5)),
        listOf(t(0, 0), t(0, 1), t(0, 3), t(4, 4)),
        listOf(t(0, 4), t(5, 5), t(0, 6)),
        listOf(t(1, 2), t(3, 4), t(4, 5)),
    ),
    line: LineOfPlay = canvasLine(lastBy = 1),
    toAct: Int = 0,
    scores: List<Int> = listOf(64, 71, 58, 40),
    transform: DominoesStore.State.() -> DominoesStore.State = { this },
): DominoesStore.State {
    val round: DominoesRound = testRound(hands = hands, line = line, toAct = toAct)
    val record = savedRecord(round, scores = scores, level = DominoesAiLevel.CASUAL)
    val state = DominoesStore.State(
        loading = false,
        record = record,
        legalPlays = if (toAct == 0) DominoesRules.legalPlays(round) else emptyList(),
        tutorialSeen = true,
    )
    return state.transform()
}

/** Selects [tile] with its legal ends, as a tap does. */
internal fun DominoesStore.State.selecting(tile: Tile): DominoesStore.State =
    copy(selected = tile, legalEnds = legalPlays.filter { it.tile == tile }.map { it.end })
