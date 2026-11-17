package ge.yet.game.checkers.data

import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import kotlinx.serialization.Serializable

/**
 * Version 1 of `game_snapshot`: the rule set, the start position (FEN), the moves
 * in notation (for undo and repetition, replayed on load), mode, AI level, the
 * player's colour, hints used and a resignation. A half-built capture path is
 * never saved.
 */
@Serializable
internal data class CheckersSnapshotV1(
    val version: Int = VERSION,
    val gameId: Long,
    /** Always "russian" in v1. */
    val ruleSet: String = RULE_SET,
    val startFen: String,
    val moves: List<String>,
    /** 0 = AI, 1 = two players. */
    val mode: Int,
    val aiLevel: Int,
    /** 0 = White, 1 = Black. */
    val playerColor: Int,
    val hintsUsed: Int = 0,
    /** -1 = nobody, 0 = White, 1 = Black. */
    val resignedBy: Int = -1,
) {
    companion object {
        const val VERSION: Int = 1
        const val RULE_SET: String = "russian"

        fun from(record: CheckersRecord) = CheckersSnapshotV1(
            gameId = record.gameId,
            startFen = record.startFen,
            moves = record.moves,
            mode = if (record.setup.mode == CheckersMode.AI) 0 else 1,
            aiLevel = record.setup.level.number,
            playerColor = if (record.setup.humanColor == CheckersColor.WHITE) 0 else 1,
            hintsUsed = record.hintsUsed,
            resignedBy = when (record.resignedBy) {
                null -> -1
                CheckersColor.WHITE -> 0
                CheckersColor.BLACK -> 1
            },
        )
    }
}

internal val CheckersSnapshotSpec = MiniAppSnapshotSpec(
    serializer = CheckersSnapshotV1.serializer(),
    currentVersion = CheckersSnapshotV1.VERSION,
)

internal object CheckersSchemas {
    const val MAX_MOVES = 2_000

    /** Validates [payload] completely, replaying every move; a failure means the save is corrupt. */
    fun toDomain(payload: CheckersSnapshotV1): Result<CheckersRecord> = runCatching {
        require(payload.version == CheckersSnapshotV1.VERSION)
        require(payload.ruleSet == CheckersSnapshotV1.RULE_SET)
        require(payload.gameId >= 0)
        require(payload.mode in 0..1)
        require(payload.playerColor in 0..1)
        require(payload.resignedBy in -1..1)
        require(payload.hintsUsed >= 0)
        require(payload.moves.size <= MAX_MOVES)
        val level = requireNotNull(CheckersAiLevel.ofNumber(payload.aiLevel))
        CheckersRules.fromMoves(payload.startFen, payload.moves)
        val mode = if (payload.mode == 0) CheckersMode.AI else CheckersMode.TWO_PLAYERS
        require(payload.resignedBy == -1 || mode == CheckersMode.AI)
        CheckersRecord(
            gameId = payload.gameId,
            setup = CheckersSetup(mode = mode, level = level, humanColor = if (payload.playerColor == 0) CheckersColor.WHITE else CheckersColor.BLACK),
            startFen = payload.startFen,
            moves = payload.moves,
            hintsUsed = payload.hintsUsed,
            resignedBy = when (payload.resignedBy) {
                0 -> CheckersColor.WHITE
                1 -> CheckersColor.BLACK
                else -> null
            },
        )
    }
}
