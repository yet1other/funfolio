package ge.yet.game.solitaire.data

import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.SolitaireRules
import kotlinx.serialization.Serializable

/** One saved tableau column: card codes (0..51), face-down bottom first, then the face-up run. */
@Serializable
internal data class ColumnV1(val down: List<Int>, val up: List<Int>)

/**
 * Version 1 of `deal_snapshot` (brief "Persistence"): the seed and mode, every pile with its
 * face-up flags (the columns' down and up runs; the stock and waste are face down and face up),
 * the four foundation heights, the score, the move count and the Undo stack as moves only. The
 * hint is not saved.
 *
 * Loading replays [moves] from the seed's deal through the rules, which rebuilds each move's
 * Undo record exactly, and then requires every saved pile, the score and the move count to
 * equal the replay: a snapshot that does not match is corrupt.
 */
@Serializable
internal data class SolitaireSnapshotV1(
    val version: Int = VERSION,
    val seed: Long,
    /** 1 or 3. */
    val drawCount: Int,
    val columns: List<ColumnV1>,
    /** Next card to turn first. */
    val stock: List<Int>,
    /** Bottom first, top last. */
    val waste: List<Int>,
    /** Heights in Spades, Hearts, Diamonds, Clubs order. */
    val foundations: List<Int>,
    val score: Int,
    val moveCount: Int,
    val moves: List<String>,
) {
    companion object {
        const val VERSION: Int = 1

        fun from(state: SolitaireState) = SolitaireSnapshotV1(
            seed = state.seed,
            drawCount = state.mode.drawCount,
            columns = state.columns.map { column -> ColumnV1(column.faceDown.map { it.code }, column.faceUp.map { it.code }) },
            stock = state.stock.map { it.code },
            waste = state.waste.map { it.code },
            foundations = state.foundations,
            score = state.score,
            moveCount = state.moveCount,
            moves = state.history.map { encodeMove(it.move) },
        )
    }
}

internal val SolitaireSnapshotSpec = MiniAppSnapshotSpec(
    serializer = SolitaireSnapshotV1.serializer(),
    currentVersion = SolitaireSnapshotV1.VERSION,
)

/** Moves as short strings: `D`, `R`, `WC<col>`, `WF`, `CF<col>`, `CC<from>.<count>.<to>`, `FC<suit>.<col>`. */
internal fun encodeMove(move: Move): String = when (move) {
    Move.Draw -> "D"
    Move.Recycle -> "R"
    is Move.WasteToColumn -> "WC${move.column}"
    Move.WasteToFoundation -> "WF"
    is Move.ColumnToFoundation -> "CF${move.column}"
    is Move.ColumnToColumn -> "CC${move.from}.${move.count}.${move.to}"
    is Move.FoundationToColumn -> "FC${move.suit.ordinal}.${move.column}"
}

internal fun decodeMove(text: String): Move {
    fun numbers(prefix: String): List<Int> = text.removePrefix(prefix).split('.').map { it.toInt() }
    return when {
        text == "D" -> Move.Draw
        text == "R" -> Move.Recycle
        text == "WF" -> Move.WasteToFoundation
        text.startsWith("WC") -> Move.WasteToColumn(numbers("WC").single())
        text.startsWith("CF") -> Move.ColumnToFoundation(numbers("CF").single())
        text.startsWith("CC") -> numbers("CC").let { (from, count, to) -> Move.ColumnToColumn(from, count, to) }
        text.startsWith("FC") -> numbers("FC").let { (suit, column) -> Move.FoundationToColumn(Suit.entries[suit], column) }
        else -> throw IllegalArgumentException("move $text")
    }
}

internal object SolitaireSchemas {
    fun toDomain(payload: SolitaireSnapshotV1): Result<SolitaireState> = runCatching {
        require(payload.version == SolitaireSnapshotV1.VERSION) { "version ${payload.version}" }
        val mode = when (payload.drawCount) {
            1 -> DrawMode.DRAW_1
            3 -> DrawMode.DRAW_3
            else -> throw IllegalArgumentException("draw ${payload.drawCount}")
        }
        var state = SolitaireRules.newGame(payload.seed, mode)
        for (text in payload.moves) {
            val move = decodeMove(text)
            require(SolitaireRules.isLegal(state, move)) { "illegal $text" }
            state = SolitaireRules.apply(state, move)
        }
        val saved = SolitaireSnapshotV1.from(state)
        require(saved.columns == payload.columns) { "columns" }
        require(saved.stock == payload.stock && saved.waste == payload.waste) { "stock" }
        require(saved.foundations == payload.foundations) { "foundations" }
        require(saved.score == payload.score && saved.moveCount == payload.moveCount) { "score" }
        state
    }
}
