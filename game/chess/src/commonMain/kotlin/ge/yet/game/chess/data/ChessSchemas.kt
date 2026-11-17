package ge.yet.game.chess.data

import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import kotlinx.serialization.Serializable

/**
 * Version 1 of `game_snapshot`: the start FEN and the SAN move list (positions
 * are always replayed), mode, AI level, the player's colour, hints used and
 * a resignation. The brief's face-to-face flag is gone with owner override 1.
 */
@Serializable
internal data class ChessSnapshotV1(
    val version: Int = VERSION,
    val gameId: Long,
    val startFen: String,
    val sans: List<String>,
    /** 0 = AI, 1 = two players. */
    val mode: Int,
    /** 1..5. */
    val aiLevel: Int,
    /** 0 = White, 1 = Black. */
    val playerColor: Int,
    val hintsUsed: Int = 0,
    /** -1 = nobody, 0 = White, 1 = Black. */
    val resignedBy: Int = -1,
) {
    companion object {
        const val VERSION: Int = 1

        fun from(record: ChessRecord) = ChessSnapshotV1(
            gameId = record.gameId,
            startFen = record.startFen,
            sans = record.sans,
            mode = if (record.setup.mode == ChessMode.AI) 0 else 1,
            aiLevel = record.setup.level.number,
            playerColor = if (record.setup.humanColor == ChessColor.WHITE) 0 else 1,
            hintsUsed = record.hintsUsed,
            resignedBy = when (record.resignedBy) {
                null -> -1
                ChessColor.WHITE -> 0
                ChessColor.BLACK -> 1
            },
        )
    }
}

internal val ChessSnapshotSpec = MiniAppSnapshotSpec(
    serializer = ChessSnapshotV1.serializer(),
    currentVersion = ChessSnapshotV1.VERSION,
)

internal object ChessSchemas {
    /** A sanity bound: no real game comes near it, a corrupt list might. */
    const val MAX_PLIES = 2_000

    /**
     * Validates [payload] completely, including replaying every SAN move from
     * the start FEN; a failure means the save is corrupt.
     */
    fun toDomain(payload: ChessSnapshotV1): Result<ChessRecord> = runCatching {
        require(payload.version == ChessSnapshotV1.VERSION)
        require(payload.gameId >= 0)
        require(payload.mode in 0..1)
        require(payload.playerColor in 0..1)
        require(payload.resignedBy in -1..1)
        require(payload.hintsUsed >= 0)
        require(payload.sans.size <= MAX_PLIES)
        val level = requireNotNull(ChessAiLevel.ofNumber(payload.aiLevel))
        ChessRules.fromSan(payload.startFen, payload.sans) // throws on a bad FEN or an illegal move
        val mode = if (payload.mode == 0) ChessMode.AI else ChessMode.TWO_PLAYERS
        require(payload.resignedBy == -1 || mode == ChessMode.AI)
        ChessRecord(
            gameId = payload.gameId,
            setup = ChessSetup(mode = mode, level = level, humanColor = if (payload.playerColor == 0) ChessColor.WHITE else ChessColor.BLACK),
            startFen = payload.startFen,
            sans = payload.sans,
            hintsUsed = payload.hintsUsed,
            resignedBy = when (payload.resignedBy) {
                0 -> ChessColor.WHITE
                1 -> ChessColor.BLACK
                else -> null
            },
        )
    }
}
