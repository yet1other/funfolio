package ge.yet.game.checkers.ui

import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersRules

/** A store state for rendering: [moves] replayed from [fen]. */
internal fun checkersState(
    moves: List<String> = emptyList(),
    fen: String = CheckersRules.START_FEN,
    setup: CheckersSetup = CheckersSetup(mode = CheckersMode.AI, level = CheckersAiLevel.CASUAL, humanColor = CheckersColor.WHITE),
    transform: CheckersStore.State.(CheckersRules) -> CheckersStore.State = { this },
): CheckersStore.State {
    val rules = CheckersRules.fromMoves(fen, moves)
    val record = CheckersRecord(gameId = 1, setup = setup, startFen = fen, moves = moves)
    return CheckersStore.State(loading = false, position = CheckersPosition.of(record, rules)).transform(rules)
}
