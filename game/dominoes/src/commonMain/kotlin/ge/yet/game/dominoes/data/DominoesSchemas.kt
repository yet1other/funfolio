package ge.yet.game.dominoes.data

import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.MatchResult
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.RoundResult
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.model.pipCount
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.engine.DrawGame
import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import kotlinx.serialization.Serializable

/** One table tile as saved: its code (`low * 10 + high`), the seat that played it and its end (-1 lead, 0 left, 1 right). */
@Serializable
internal data class PlacementV1(val tile: Int, val seat: Int, val end: Int)

/**
 * Version 1 of `match_snapshot` (brief "Persistence"): the seed and the shuffle's RNG state,
 * each hand, the boneyard in draw order, the line of play in play order with each tile's end,
 * the turn, the scores, the suits each seat showed it lacks, and the level and opponent count.
 * Tiles are codes `low * 10 + high`. The lanes of the line are the UI's layout and are derived
 * from the order, so they are not saved. The round and match results are derived again on load.
 */
@Serializable
internal data class DominoesSnapshotV1(
    val version: Int = VERSION,
    val matchId: Long,
    val seed: Long,
    val rngState: Long,
    /** 1..3. */
    val opponents: Int,
    /** 1..5. */
    val level: Int,
    val scores: List<Int>,
    val round: Int,
    val leader: Int,
    val toAct: Int,
    val hands: List<List<Int>>,
    val boneyard: List<Int>,
    val line: List<PlacementV1>,
    val voids: List<List<Int>>,
    val passesInRow: Int = 0,
    /** Round 1 before the lead: the tile code the leader must lead, else -1. */
    val requiredLead: Int = -1,
) {
    companion object {
        const val VERSION: Int = 1

        fun from(record: DominoesRecord): DominoesSnapshotV1 {
            val round = record.round
            return DominoesSnapshotV1(
                matchId = record.matchId,
                seed = record.seed,
                rngState = record.match.rngState,
                opponents = record.setup.opponents,
                level = record.setup.level.number,
                scores = record.match.scores,
                round = round.number,
                leader = round.leader,
                toAct = round.toAct,
                hands = round.hands.map { hand -> hand.map { it.code } },
                boneyard = round.boneyard.map { it.code },
                line = round.line.placements.map { placement ->
                    PlacementV1(
                        tile = placement.tile.code,
                        seat = placement.seat,
                        end = when (placement.end) {
                            null -> -1
                            LineEnd.LEFT -> 0
                            LineEnd.RIGHT -> 1
                        },
                    )
                },
                voids = round.voids.map { it.sorted() },
                passesInRow = round.passesInRow,
                requiredLead = round.requiredLead?.code ?: -1,
            )
        }
    }
}

internal val DominoesSnapshotSpec = MiniAppSnapshotSpec(
    serializer = DominoesSnapshotV1.serializer(),
    currentVersion = DominoesSnapshotV1.VERSION,
)

internal object DominoesSchemas {
    /**
     * Validates [payload] completely: the 28 tiles each once, the line replayed tile by tile
     * under end matching, every seat index, and the round and match results derived from the
     * position. A failure means the save is corrupt.
     */
    fun toDomain(payload: DominoesSnapshotV1): Result<DominoesRecord> = runCatching {
        require(payload.version == DominoesSnapshotV1.VERSION)
        require(payload.matchId >= 0)
        val level = requireNotNull(DominoesAiLevel.ofNumber(payload.level))
        val setup = DominoesSetup(payload.opponents, level)
        val players = setup.playerCount
        require(payload.hands.size == players && payload.scores.size == players && payload.voids.size == players)
        require(payload.scores.all { it >= 0 })
        require(payload.round >= 1)
        require(payload.leader in 0 until players && payload.toAct in 0 until players)
        require(payload.passesInRow in 0..players)
        require(payload.voids.all { voids -> voids.all { it in 0..Tile.MAX_PIPS } })

        val hands = payload.hands.map { hand -> hand.map(::tile) }
        val boneyard = payload.boneyard.map(::tile)
        var line = LineOfPlay.EMPTY
        payload.line.forEachIndexed { index, placement ->
            require(placement.seat in 0 until players)
            require(if (index == 0) placement.end == -1 else placement.end in 0..1) { "end at $index" }
            val end = if (placement.end == 0) LineEnd.LEFT else LineEnd.RIGHT
            line = line.place(tile(placement.tile), placement.seat, end) // throws on a mismatch
        }
        val all = hands.flatten() + boneyard + line.placements.map { it.tile }
        require(all.size == Tile.SET_SIZE && all.toSet() == Tile.DoubleSix.toSet()) { "the set" }

        val requiredLead = if (payload.requiredLead == -1) null else tile(payload.requiredLead)
        if (requiredLead != null) {
            require(line.isEmpty && payload.round == 1 && requiredLead in hands[payload.toAct])
        }

        var round = DominoesRound(
            number = payload.round,
            leader = payload.leader,
            hands = hands,
            boneyard = boneyard,
            line = line,
            toAct = payload.toAct,
            voids = payload.voids.map { it.toSet() },
            passesInRow = payload.passesInRow,
            requiredLead = requiredLead,
        )
        val emptied = hands.indices.filter { hands[it].isEmpty() }
        require(emptied.size <= 1)
        val result = when {
            emptied.isNotEmpty() -> {
                val winner = emptied.single()
                require(line.last?.seat == winner && payload.toAct == winner)
                RoundResult(RoundEndKind.DOMINO, winner, DrawGame.dominoPoints(hands, winner), hands.map { it.pipCount() })
            }
            DominoesRules.isBlocked(round) -> DrawGame.blockResult(hands)
            else -> null
        }
        round = round.copy(result = result)
        val winner = DrawGame.matchWinner(payload.scores)
        require(winner == null || result != null) { "a match winner before the round ended" }
        DominoesRecord(
            matchId = payload.matchId,
            setup = setup,
            seed = payload.seed,
            match = DominoesMatch(
                playerCount = players,
                scores = payload.scores,
                round = round,
                rngState = payload.rngState,
                target = DrawGame.target,
                result = winner?.let { MatchResult(it, payload.scores) },
            ),
        )
    }

    private fun tile(code: Int): Tile {
        require(code >= 0 && code % 10 <= Tile.MAX_PIPS && code / 10 <= code % 10) { "tile $code" }
        return Tile.fromCode(code)
    }
}
