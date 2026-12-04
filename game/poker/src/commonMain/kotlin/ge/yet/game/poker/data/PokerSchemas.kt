package ge.yet.game.poker.data

import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.FoldStats
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.domain.model.TableSeat
import ge.yet.game.poker.engine.PokerRules
import ge.yet.game.miniapp.api.MiniAppSnapshotSpec
import kotlinx.serialization.Serializable

/**
 * The current hand as saved: its seed and deck order (card codes), its button, and the steps
 * taken so far, in order:
 * - `f` fold, `k` check, `c` call, `r<amount>` bet or raise to amount;
 * - `d` the next street dealt, `s` the showdown after the river.
 *
 * The hole cards, the board, the street, the bets, the pot ledger and the history are stored
 * as the cross-check fields and are rebuilt by replaying the steps on the engine.
 */
@Serializable
internal data class HandV1(
    val number: Int,
    val seed: Long,
    val deck: List<Int>,
    val button: Int,
    /** Each seat's chips as the hand began (0 for a seat out of the hand). */
    val startStacks: List<Int>,
    val steps: List<String>,
    /** Cross-check: each seat's hole cards (empty for a seat out of the hand). */
    val holes: List<List<Int>>,
    val board: List<Int>,
    /** The Street ordinal. */
    val street: Int,
    /** The HandPhase ordinal. */
    val phase: Int,
    /** The seat to act, or -1. */
    val toAct: Int,
    /** Each seat's bet on this street. */
    val streetBets: List<Int>,
    /** Each seat's chips put in this hand. */
    val committed: List<Int>,
    /** The pot ledger, one amount per closed street. */
    val ledger: List<Int>,
)

/**
 * Version 1 of `table_snapshot` (brief "Persistence"): the setup, the seats (stack and out
 * flag; names and marks belong to the seat index), the button, the shuffle's generator state,
 * the hands played, the fold rates, the session stats and the current hand. Load replays the
 * hand on the engine, so an illegal step, a wrong card or a lost chip makes the save corrupt,
 * and the result of a finished hand is derived again.
 */
@Serializable
internal data class PokerSnapshotV1(
    val version: Int = VERSION,
    val tableId: Long,
    val seed: Long,
    /** 2..6. */
    val seats: Int,
    /** 1..3. */
    val level: Int,
    val stacks: List<Int>,
    val out: List<Boolean>,
    val button: Int,
    val rngState: Long,
    val handsPlayed: Int,
    val foldFaced: List<Int>,
    val foldFolded: List<Int>,
    /** Your best stack at this table. */
    val bestStack: Int,
    /** Your all-time best when the table started. */
    val bestBefore: Int,
    /** [TableEnd] by name, or "" while the table goes on. */
    val end: String = "",
    val hand: HandV1? = null,
) {
    companion object {
        const val VERSION: Int = 1

        fun from(record: PokerRecord): PokerSnapshotV1 {
            val table = record.table
            return PokerSnapshotV1(
                tableId = record.tableId,
                seed = record.seed,
                seats = record.setup.seats,
                level = record.setup.level.number,
                stacks = table.seats.map { it.stack },
                out = table.seats.map { it.out },
                button = table.button,
                rngState = table.rngState,
                handsPlayed = table.handsPlayed,
                foldFaced = table.foldStats.map { it.faced },
                foldFolded = table.foldStats.map { it.folded },
                bestStack = record.bestStack,
                bestBefore = record.bestBefore,
                end = record.end?.name ?: "",
                hand = table.hand?.let(::hand),
            )
        }

        private fun hand(hand: PokerHand) = HandV1(
            number = hand.number,
            seed = hand.seed,
            deck = hand.deck.map { it.code },
            button = hand.button,
            startStacks = hand.players.map { if (it.inHand) it.stack + it.committed else 0 },
            steps = steps(hand),
            holes = hand.players.map { player -> player.hole.map { it.code } },
            board = hand.board.map { it.code },
            street = hand.street.ordinal,
            phase = hand.phase.ordinal,
            toAct = hand.toAct ?: -1,
            streetBets = hand.players.map { it.streetBet },
            committed = hand.players.map { it.committed },
            ledger = hand.ledger.map { it.amount },
        )

        /** The engine steps that rebuild [hand] from its deal. */
        fun steps(hand: PokerHand): List<String> {
            val steps = hand.history.mapNotNull { event ->
                when (event) {
                    is HandEvent.Action -> when (event.kind) {
                        ActionKind.FOLD -> "f"
                        ActionKind.CHECK -> "k"
                        ActionKind.CALL -> "c"
                        ActionKind.BET, ActionKind.RAISE -> "r${event.betTo}"
                    }
                    is HandEvent.Dealt -> "d"
                    is HandEvent.Blind, is HandEvent.Returned -> null
                }
            }
            return if (hand.result?.showdown == true) steps + "s" else steps
        }
    }
}

internal val PokerSnapshotSpec = MiniAppSnapshotSpec(
    serializer = PokerSnapshotV1.serializer(),
    currentVersion = PokerSnapshotV1.VERSION,
)

internal object PokerSchemas {
    /**
     * Validates [payload] completely: the setup, every seat, the 52 cards each once, the hand
     * replayed step by step under the rules (an illegal step fails), the cross-check fields
     * against the replay, every chip of the table still there, and the end against the table.
     * A failure means the save is corrupt.
     */
    fun toDomain(payload: PokerSnapshotV1): Result<PokerRecord> = runCatching {
        require(payload.version == PokerSnapshotV1.VERSION)
        require(payload.tableId >= 0)
        val level = requireNotNull(PokerAiLevel.ofNumber(payload.level)) { "level ${payload.level}" }
        val setup = PokerSetup(payload.seats, level)
        val count = setup.seats
        require(payload.stacks.size == count && payload.out.size == count) { "seats" }
        require(payload.foldFaced.size == count && payload.foldFolded.size == count) { "fold stats" }
        require(payload.stacks.all { it >= 0 })
        require(payload.out.indices.all { !payload.out[it] || payload.stacks[it] == 0 }) { "a seat out with chips" }
        require(payload.foldFaced.indices.all { payload.foldFolded[it] in 0..payload.foldFaced[it] }) { "fold stats" }
        require(payload.button in 0 until count)
        require(payload.handsPlayed >= 0)
        require(payload.bestStack >= 0 && payload.bestBefore >= 0)

        val seats = payload.stacks.indices.map { TableSeat(payload.stacks[it], payload.out[it]) }
        val foldStats = payload.foldFaced.indices.map { FoldStats(payload.foldFaced[it], payload.foldFolded[it]) }
        val saved = payload.hand
        val table = if (saved == null) {
            require(payload.handsPlayed == 0) { "hands played without a hand" }
            PokerTable(seats, payload.button, payload.rngState, handsPlayed = 0, hand = null, foldStats = foldStats)
        } else {
            replay(saved, payload, seats, foldStats)
        }
        require(table.totalChips == count * PokerSetup.STARTING_STACK) { "chips ${table.totalChips}" }

        val end = if (payload.end.isEmpty()) null else TableEnd.valueOf(payload.end)
        if (end != null && end != TableEnd.LEFT) require(PokerRules.outcome(table) == end) { "end $end" }
        PokerRecord(
            tableId = payload.tableId,
            setup = setup,
            seed = payload.seed,
            table = table,
            bestStack = payload.bestStack,
            bestBefore = payload.bestBefore,
            end = end,
        )
    }

    /** Deals [saved] again from its deck and replays its steps; the result must match the save. */
    private fun replay(saved: HandV1, payload: PokerSnapshotV1, seats: List<TableSeat>, foldStats: List<FoldStats>): PokerTable {
        val count = seats.size
        require(saved.number == payload.handsPlayed && saved.number >= 1) { "hand number" }
        require(saved.deck.size == Card.DECK_SIZE && saved.deck.toSet() == (0 until Card.DECK_SIZE).toSet()) { "the deck" }
        require(saved.button == payload.button) { "button" }
        require(saved.holes.size == count && saved.streetBets.size == count && saved.committed.size == count) { "hand seats" }
        require(saved.startStacks.size == count && saved.startStacks.all { it >= 0 }) { "start stacks" }
        val start = saved.startStacks.map { stack -> if (stack == 0) TableSeat(0, out = true) else TableSeat(stack) }
        var table = PokerTable(
            seats = start,
            button = saved.button,
            rngState = 0,
            handsPlayed = 0, // so the deal keeps the saved button
            hand = null,
            foldStats = foldStats,
        )
        table = PokerRules.startHand(table, saved.deck.map(Card::fromCode))
        for (step in saved.steps) {
            table = when {
                step == "f" -> PokerRules.apply(table, PokerAction.Fold)
                step == "k" -> PokerRules.apply(table, PokerAction.Check)
                step == "c" -> PokerRules.apply(table, PokerAction.Call)
                step.startsWith("r") -> PokerRules.apply(table, PokerAction.RaiseTo(step.drop(1).toInt()))
                step == "d" -> PokerRules.advance(table).also { require(!it.hand!!.isComplete) { "a street after the river" } }
                step == "s" -> PokerRules.advance(table).also { require(it.hand!!.isComplete) { "a showdown before the river" } }
                else -> throw IllegalArgumentException("step $step")
            }
        }
        val hand = requireNotNull(table.hand)
        require(hand.button == saved.button) { "button" }
        require(hand.players.map { player -> player.hole.map { it.code } } == saved.holes) { "hole cards" }
        require(hand.board.map { it.code } == saved.board) { "board" }
        require(hand.street.ordinal == saved.street && hand.phase.ordinal == saved.phase && (hand.toAct ?: -1) == saved.toAct) { "street" }
        require(hand.players.map { it.streetBet } == saved.streetBets && hand.players.map { it.committed } == saved.committed) { "bets" }
        require(hand.ledger.map { it.amount } == saved.ledger) { "ledger" }
        require(table.seats == seats) { "stacks" }
        return table.copy(
            button = saved.button,
            rngState = payload.rngState,
            handsPlayed = payload.handsPlayed,
            hand = hand.copy(number = saved.number, seed = saved.seed),
            foldStats = foldStats,
        )
    }
}
