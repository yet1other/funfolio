package ge.yet.game.chess.ui

import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessRules

/** A store state for rendering: [sans] replayed from [fen]. */
internal fun chessState(
    sans: List<String> = emptyList(),
    fen: String = ChessRules.START_FEN,
    setup: ChessSetup = ChessSetup(mode = ChessMode.AI, level = ChessAiLevel.CASUAL, humanColor = ChessColor.WHITE),
    transform: ChessStore.State.(ChessRules) -> ChessStore.State = { this },
): ChessStore.State {
    val rules = ChessRules.fromSan(fen, sans)
    val record = ChessRecord(gameId = 1, setup = setup, startFen = fen, sans = sans)
    val state = ChessStore.State(loading = false, position = ChessPosition.of(record, rules))
    return state.transform(rules)
}
