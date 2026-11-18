package ge.yet.game.backgammon.data

import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonResult
import ge.yet.game.backgammon.domain.model.BackgammonSetup
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import kotlinx.serialization.Serializable

/** One checker move as saved: the mover's own numbering (25 bar, 0 off), the die and whether it hit. */
@Serializable
internal data class CheckerMoveV1(val from: Int, val to: Int, val die: Int, val hit: Boolean)

/**
 * Version 1 of `game_snapshot` (brief "Persistence"): the 26 slot counts per side (0 borne off,
 * 1..24 points in the side's own numbering, 25 bar), the dice and the used dice, the side to move,
 * this turn's moves (for Undo), the seeded dice RNG state, and mode, level and colour.
 */
@Serializable
internal data class BackgammonSnapshotV1(
    val version: Int = VERSION,
    val gameId: Long,
    val white: List<Int>,
    val black: List<Int>,
    /** 0 = White, 1 = Black. */
    val sideToMove: Int,
    /** Empty before the roll, otherwise the two dice. */
    val dice: List<Int>,
    /** The die values already played this turn, in order. */
    val usedDice: List<Int>,
    val turnMoves: List<CheckerMoveV1>,
    val rngState: Long,
    val opening: Boolean = false,
    /** -1 = the game goes on, 0 = White won, 1 = Black won. */
    val winner: Int = -1,
    /** 1 single, 2 gammon, 3 backgammon (when [winner] is set). */
    val points: Int = 0,
    val resigned: Boolean = false,
    /** 0 = AI, 1 = two players. */
    val mode: Int,
    /** 1..5. */
    val aiLevel: Int,
    /** 0 = White, 1 = Black. */
    val playerColor: Int,
    /** The previous turn's moves, for the last-move tint. */
    val lastTurn: List<CheckerMoveV1> = emptyList(),
) {
    companion object {
        const val VERSION: Int = 1

        fun from(record: BackgammonRecord): BackgammonSnapshotV1 {
            val game = record.game
            val result = game.result
            return BackgammonSnapshotV1(
                gameId = record.gameId,
                white = game.board.white,
                black = game.board.black,
                sideToMove = game.sideToMove.code,
                dice = game.dice?.let { listOf(it.first, it.second) } ?: emptyList(),
                usedDice = game.usedDice,
                turnMoves = game.turnMoves.map { it.toV1() },
                rngState = game.rngState,
                opening = game.opening,
                winner = result?.winner?.code ?: -1,
                points = result?.points ?: 0,
                resigned = result?.resigned ?: false,
                mode = if (record.setup.mode == BackgammonMode.AI) 0 else 1,
                aiLevel = record.setup.level.number,
                playerColor = record.setup.humanSide.code,
                lastTurn = record.lastTurn.map { it.toV1() },
            )
        }

        private val BackgammonSide.code: Int get() = if (this == BackgammonSide.WHITE) 0 else 1
        private fun CheckerMove.toV1() = CheckerMoveV1(from, to, die, hit)
    }
}

internal val BackgammonSnapshotSpec = MiniAppSnapshotSpec(
    serializer = BackgammonSnapshotV1.serializer(),
    currentVersion = BackgammonSnapshotV1.VERSION,
)

internal object BackgammonSchemas {
    /**
     * Validates [payload] completely: the board, the dice, and this turn's moves replayed one
     * by one from the turn's start under the per-die rules. A failure means the save is corrupt.
     */
    fun toDomain(payload: BackgammonSnapshotV1): Result<BackgammonRecord> = runCatching {
        require(payload.version == BackgammonSnapshotV1.VERSION)
        require(payload.gameId >= 0)
        require(payload.mode in 0..1 && payload.playerColor in 0..1 && payload.sideToMove in 0..1)
        require(payload.winner in -1..1)
        val level = requireNotNull(BackgammonAiLevel.ofNumber(payload.aiLevel))
        val board = BackgammonBoard(payload.white, payload.black)
        val side = side(payload.sideToMove)
        val dice = when (payload.dice.size) {
            0 -> null
            2 -> BackgammonDice(payload.dice[0], payload.dice[1])
            else -> throw IllegalArgumentException("dice")
        }
        val moves = payload.turnMoves.map { CheckerMove(side, it.from, it.to, it.die, it.hit) }
        require(dice != null || moves.isEmpty())
        require(payload.usedDice == moves.map { it.die })

        val turnStart = BackgammonRules.unplay(board, side, moves)
        var game = BackgammonGame(
            board = turnStart,
            sideToMove = side,
            dice = dice,
            turnMoves = emptyList(),
            turnStart = turnStart,
            rngState = payload.rngState,
            opening = payload.opening,
        )
        for (move in moves) {
            game = BackgammonRules.move(game, move) // throws on an illegal move
            require(game.turnMoves.last() == move) { "move $move" }
        }
        require(game.board == board)

        val ruled = BackgammonRules.result(board)
        val result = when {
            payload.winner == -1 -> {
                require(ruled == null)
                null
            }
            payload.resigned -> {
                require(ruled == null && payload.points == 1)
                BackgammonResult(winner = side(payload.winner), kind = BackgammonWinKind.SINGLE, resigned = true)
            }
            else -> {
                requireNotNull(ruled)
                require(ruled.winner == side(payload.winner) && ruled.points == payload.points)
                ruled
            }
        }
        val lastTurn = payload.lastTurn.map { CheckerMove(side.opponent, it.from, it.to, it.die, it.hit) }
        require(lastTurn.size <= 4 && lastTurn.all { it.from in 1..25 && it.to in 0..24 && it.die in 1..6 })
        BackgammonRecord(
            gameId = payload.gameId,
            setup = BackgammonSetup(
                mode = if (payload.mode == 0) BackgammonMode.AI else BackgammonMode.TWO_PLAYERS,
                level = level,
                humanSide = side(payload.playerColor),
            ),
            game = game.copy(result = result),
            lastTurn = lastTurn,
        )
    }

    private fun side(code: Int): BackgammonSide = if (code == 0) BackgammonSide.WHITE else BackgammonSide.BLACK
}
