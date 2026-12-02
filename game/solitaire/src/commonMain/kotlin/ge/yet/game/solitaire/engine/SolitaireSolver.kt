package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.engine.lonelybot.CyclePruner
import ge.yet.game.solitaire.engine.lonelybot.Deck
import ge.yet.game.solitaire.engine.lonelybot.FullPruner
import ge.yet.game.solitaire.engine.lonelybot.Pos
import ge.yet.game.solitaire.engine.lonelybot.Pruner
import ge.yet.game.solitaire.engine.lonelybot.SearchResult
import ge.yet.game.solitaire.engine.lonelybot.SearchStatistics
import ge.yet.game.solitaire.engine.lonelybot.Solitaire
import ge.yet.game.solitaire.engine.lonelybot.StandardMove
import ge.yet.game.solitaire.engine.lonelybot.StandardSolitaire
import ge.yet.game.solitaire.engine.lonelybot.TerminateSignal
import ge.yet.game.solitaire.engine.lonelybot.convertMoves
import ge.yet.game.solitaire.engine.lonelybot.solveWithTracking
import ge.yet.game.solitaire.engine.lonelybot.Card as LonelyCard

/** What the solver knows about a position. */
internal sealed interface SolverResult {
    /** A replay-checked winning line from the position: every move legal, 52 cards home at the end. */
    data class Won(val moves: List<Move>) : SolverResult

    /** No win from here: both the full pruner and the rigorous cycle pruner found none. */
    data object NoWin : SolverResult

    /** The limit or the deadline came first, or a found line failed the replay. */
    data object Unknown : SolverResult
}

/** How far one search may go. [stop] is polled every [CHECK_EVERY] visits. */
internal class SolverBudget(
    val nodeLimit: Long,
    val stop: () -> Boolean = { false },
) {
    companion object {
        const val CHECK_EVERY = 256
    }
}

/**
 * The only entry to the ported lonelybot solver. It maps a game position (the solver sees the
 * face-down cards and the stock order: Hint may use them, owner decision 2026-12-02) to
 * lonelybot's mid-game facade, searches with its full pruner, converts the result to standard
 * moves and **replays every move through [SolitaireRules]**. A line counts only when that
 * replay is legal and ends with all 52 cards on the foundations. An "Unsolvable" from the full
 * pruner is checked again with the rigorous [CyclePruner] (upstream issue #15) before it
 * becomes [SolverResult.NoWin].
 */
internal object SolitaireSolver {
    /** Statistics of the last search on this thread; for the benchmark and tests only. */
    class Stats {
        var visits: Long = 0
        var uniqueStates: Long = 0
        var cycleRecheck: Boolean = false
    }

    fun solve(state: SolitaireState, budget: SolverBudget, stats: Stats = Stats()): SolverResult {
        if (state.isWon) return SolverResult.Won(emptyList())
        return try {
            val first = search(state, FullPruner(), budget, stats)
            when (first.first) {
                SearchResult.Solved -> verify(state, first.second!!)
                SearchResult.Unsolvable -> {
                    stats.cycleRecheck = true
                    val second = search(state, CyclePruner(), budget, stats)
                    when (second.first) {
                        SearchResult.Unsolvable -> SolverResult.NoWin
                        SearchResult.Solved -> verify(state, second.second!!)
                        else -> SolverResult.Unknown
                    }
                }
                else -> SolverResult.Unknown
            }
        } catch (cancellation: kotlin.coroutines.cancellation.CancellationException) {
            throw cancellation
        } catch (_: RuntimeException) {
            SolverResult.Unknown
        }
    }

    private fun <P : Pruner<P>> search(
        state: SolitaireState,
        root: P,
        budget: SolverBudget,
        stats: Stats,
    ): Pair<SearchResult, List<StandardMove>?> {
        val standard = toStandard(state)
        val game = Solitaire.from(standard)
        val counter = Counter(budget, stats)
        val (result, moves) = solveWithTracking(game, counter, counter, root)
        if (result != SearchResult.Solved) return result to null
        val converted = convertMoves(standard.copy(), moves!!) ?: return SearchResult.Crashed to null
        return result to converted
    }

    /** Replays [line] through the rules; the line counts only if every move is legal and the deal is won. */
    private fun verify(start: SolitaireState, line: List<StandardMove>): SolverResult {
        var state = start
        val moves = ArrayList<Move>(line.size)
        for (standard in line) {
            val move = toGameMove(state, standard) ?: return SolverResult.Unknown
            if (!SolitaireRules.isLegal(state, move)) return SolverResult.Unknown
            state = SolitaireRules.apply(state, move)
            moves.add(move)
        }
        return if (state.isWon) SolverResult.Won(moves) else SolverResult.Unknown
    }

    // ---- the mapping to lonelybot ----

    /** lonelybot's suits 0 and 1 share a colour, as do 2 and 3. */
    fun lonelySuit(suit: Suit): Int = when (suit) {
        Suit.HEARTS -> 0
        Suit.DIAMONDS -> 1
        Suit.SPADES -> 2
        Suit.CLUBS -> 3
    }

    private val GAME_SUITS: Array<Suit> = arrayOf(Suit.HEARTS, Suit.DIAMONDS, Suit.SPADES, Suit.CLUBS)

    fun toLonely(card: Card): LonelyCard = LonelyCard.of(card.rank - 1, lonelySuit(card.suit))

    fun fromLonely(card: LonelyCard): Card = Card(GAME_SUITS[card.suit], card.rank + 1)

    /**
     * The position as lonelybot's explicit-pile facade. The waste (bottom first) and then the
     * stock (next card first) always keep the order of the deal's stock, which is the deck
     * template.
     */
    fun toStandard(state: SolitaireState): StandardSolitaire {
        val template = state.deal.stock.map(::toLonely)
        val deck = Deck.fromMidgame(
            currentCards = (state.waste + state.stock).map(::toLonely),
            drawCur = state.waste.size,
            drawStep = state.mode.drawCount,
            fullDeckTemplate = template,
        )
        val stack = IntArray(4)
        for (suit in Suit.entries) stack[lonelySuit(suit)] = state.foundations[suit.ordinal]
        return StandardSolitaire.fromMidgame(
            hiddenPiles = state.columns.map { column -> column.faceDown.map(::toLonely) },
            openPiles = state.columns.map { column -> column.faceUp.map(::toLonely) },
            stack = stack,
            deck = deck,
            validate = true,
        )
    }

    /** One standard move as a game move in [state], or null when it does not map. */
    fun toGameMove(state: SolitaireState, move: StandardMove): Move? {
        val from = move.from
        val to = move.to
        return when {
            from == Pos.Deck && to == Pos.Deck -> if (state.stock.isNotEmpty()) Move.Draw else Move.Recycle
            from == Pos.Deck && to is Pos.Pile -> Move.WasteToColumn(to.index)
            from == Pos.Deck && to is Pos.Stack -> Move.WasteToFoundation
            from is Pos.Pile && to is Pos.Stack -> Move.ColumnToFoundation(from.index)
            from is Pos.Pile && to is Pos.Pile -> {
                val faceUp = state.columns[from.index].faceUp
                val index = faceUp.indexOf(fromLonely(move.card))
                if (index < 0) null else Move.ColumnToColumn(from.index, faceUp.size - index, to.index)
            }
            from is Pos.Stack && to is Pos.Pile -> Move.FoundationToColumn(GAME_SUITS[from.suit], to.index)
            else -> null
        }
    }

    /** The visit counter (node limit) and the terminate signal (node limit or [SolverBudget.stop]). */
    private class Counter(private val budget: SolverBudget, private val stats: Stats) : SearchStatistics, TerminateSignal {
        private var visits = 0L
        private var stopped = false

        override fun hitAState(depth: Int) {
            visits += 1
            stats.visits += 1
        }

        override fun hitUniqueState(depth: Int, nMoves: Int) {
            stats.uniqueStates += 1
        }

        override fun finishMove(depth: Int) {}

        override fun isTerminated(): Boolean {
            if (stopped) return true
            if (visits >= budget.nodeLimit) stopped = true
            if (visits % SolverBudget.CHECK_EVERY == 0L && budget.stop()) stopped = true
            return stopped
        }
    }
}
