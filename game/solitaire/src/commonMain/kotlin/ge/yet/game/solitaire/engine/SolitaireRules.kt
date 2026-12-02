package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Played
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit

/**
 * The Klondike rules: the only entry the rest of the module calls. Original Kotlin from the
 * public rule pages in the brief (Wikipedia "Klondike (solitaire)", Bicycle Cards). Pure
 * functions over immutable [SolitaireState]; the draw rule and recycle penalty come from
 * [RuleSet].
 *
 * Funfolio choices (brief, "Rules"): unlimited passes; a foundation card may go back to the
 * tableau; a column whose only cards are a face-up run headed by a King cannot move that whole
 * run to an empty column (it would change nothing).
 */
internal object SolitaireRules {
    const val COLUMNS = 7
    const val STOCK_SIZE = 24

    // ---- the deal ----

    /**
     * Shuffles the 52 cards with Fisher–Yates over SplitMix64 from [seed] and deals them column
     * by column: column k (0-based) takes the next k + 1 cards, the last one face up; the other
     * 24 cards form the stock in shuffled order (index 0 turns first).
     */
    fun deal(seed: Long, mode: DrawMode): Deal {
        val cards = SolitaireRng.shuffle(Card.DECK, seed)
        var next = 0
        val columns = List(COLUMNS) { k ->
            val pile = cards.subList(next, next + k + 1)
            next += k + 1
            Column(faceDown = pile.dropLast(1), faceUp = listOf(pile.last()))
        }
        return Deal(seed, mode, columns, cards.subList(next, cards.size).toList())
    }

    fun start(deal: Deal): SolitaireState = SolitaireState(
        deal = deal,
        stock = deal.stock,
        waste = emptyList(),
        foundations = List(Suit.entries.size) { 0 },
        columns = deal.columns,
        score = 0,
        history = emptyList(),
    )

    fun newGame(seed: Long, mode: DrawMode): SolitaireState = start(deal(seed, mode))

    fun rules(state: SolitaireState): RuleSet = RuleSet.of(state.mode)

    // ---- legality ----

    fun isLegal(state: SolitaireState, move: Move): Boolean {
        if (state.isWon) return false
        return when (move) {
            Move.Draw -> state.stock.isNotEmpty()
            Move.Recycle -> state.stock.isEmpty() && state.waste.isNotEmpty()
            is Move.WasteToColumn -> {
                val card = state.waste.lastOrNull() ?: return false
                validColumn(move.column) && fitsColumn(card, state.columns[move.column])
            }
            Move.WasteToFoundation -> {
                val card = state.waste.lastOrNull() ?: return false
                fitsFoundation(state, card)
            }
            is Move.ColumnToFoundation -> {
                if (!validColumn(move.column)) return false
                val card = state.columns[move.column].top ?: return false
                fitsFoundation(state, card)
            }
            is Move.ColumnToColumn -> {
                if (!validColumn(move.from) || !validColumn(move.to) || move.from == move.to) return false
                val from = state.columns[move.from]
                if (move.count < 1 || move.count > from.faceUp.size) return false
                val head = from.faceUp[from.faceUp.size - move.count]
                val target = state.columns[move.to]
                if (target.isEmpty && from.faceDown.isEmpty() && move.count == from.faceUp.size) return false
                fitsColumn(head, target)
            }
            is Move.FoundationToColumn -> {
                if (!validColumn(move.column)) return false
                val card = state.foundationTop(move.suit) ?: return false
                fitsColumn(card, state.columns[move.column])
            }
        }
    }

    /** Every legal move: foundation moves, column moves, waste moves, then the stock. */
    fun legalMoves(state: SolitaireState): List<Move> {
        if (state.isWon) return emptyList()
        val moves = ArrayList<Move>()
        for (c in 0 until COLUMNS) moves.add(Move.ColumnToFoundation(c))
        moves.add(Move.WasteToFoundation)
        for (from in 0 until COLUMNS) {
            val size = state.columns[from].faceUp.size
            for (count in size downTo 1) for (to in 0 until COLUMNS) moves.add(Move.ColumnToColumn(from, count, to))
        }
        for (c in 0 until COLUMNS) moves.add(Move.WasteToColumn(c))
        for (suit in Suit.entries) for (c in 0 until COLUMNS) moves.add(Move.FoundationToColumn(suit, c))
        moves.add(Move.Draw)
        moves.add(Move.Recycle)
        return moves.filter { isLegal(state, it) }
    }

    // ---- applying and undoing ----

    /** Applies a legal [move]; throws [IllegalArgumentException] for an illegal one. */
    fun apply(state: SolitaireState, move: Move): SolitaireState {
        require(isLegal(state, move)) { "illegal move $move" }
        val rules = rules(state)
        var stock = state.stock
        var waste = state.waste
        val foundations = state.foundations.toMutableList()
        val columns = state.columns.toMutableList()
        var delta = 0
        var drawn = 0
        var sourceColumn = -1
        val moved: Card? = when (move) {
            Move.Draw, Move.Recycle -> null
            is Move.WasteToColumn, Move.WasteToFoundation -> waste.last()
            is Move.ColumnToFoundation -> columns[move.column].faceUp.last()
            is Move.ColumnToColumn -> columns[move.from].faceUp.let { it[it.size - move.count] }
            is Move.FoundationToColumn -> Card(move.suit, foundations[move.suit.ordinal])
        }

        when (move) {
            Move.Draw -> {
                drawn = minOf(rules.drawCount, stock.size)
                waste = waste + stock.subList(0, drawn)
                stock = stock.subList(drawn, stock.size).toList()
            }
            Move.Recycle -> {
                stock = waste
                waste = emptyList()
                delta -= rules.recyclePenalty
            }
            is Move.WasteToColumn -> {
                val card = waste.last()
                waste = waste.dropLast(1)
                columns[move.column] = columns[move.column].let { it.copy(faceUp = it.faceUp + card) }
                delta += SolitaireScore.WASTE_TO_TABLEAU
            }
            Move.WasteToFoundation -> {
                val card = waste.last()
                waste = waste.dropLast(1)
                foundations[card.suit.ordinal] += 1
                delta += SolitaireScore.WASTE_TO_FOUNDATION
            }
            is Move.ColumnToFoundation -> {
                val column = columns[move.column]
                val card = column.faceUp.last()
                columns[move.column] = column.copy(faceUp = column.faceUp.dropLast(1))
                foundations[card.suit.ordinal] += 1
                delta += SolitaireScore.TABLEAU_TO_FOUNDATION
                sourceColumn = move.column
            }
            is Move.ColumnToColumn -> {
                val from = columns[move.from]
                val split = from.faceUp.size - move.count
                val run = from.faceUp.subList(split, from.faceUp.size)
                columns[move.from] = from.copy(faceUp = from.faceUp.subList(0, split).toList())
                columns[move.to] = columns[move.to].let { it.copy(faceUp = it.faceUp + run) }
                sourceColumn = move.from
            }
            is Move.FoundationToColumn -> {
                val card = Card(move.suit, foundations[move.suit.ordinal])
                foundations[move.suit.ordinal] -= 1
                columns[move.column] = columns[move.column].let { it.copy(faceUp = it.faceUp + card) }
                delta += SolitaireScore.FOUNDATION_TO_TABLEAU
            }
        }

        // A face-down card turns face up when it becomes the top card.
        var revealed = false
        if (sourceColumn >= 0) {
            val column = columns[sourceColumn]
            if (column.faceUp.isEmpty() && column.faceDown.isNotEmpty()) {
                columns[sourceColumn] = Column(faceDown = column.faceDown.dropLast(1), faceUp = listOf(column.faceDown.last()))
                revealed = true
                delta += SolitaireScore.TURN_OVER
            }
        }

        return state.copy(
            stock = stock,
            waste = waste,
            foundations = foundations,
            columns = columns,
            score = maxOf(0, state.score + delta),
            history = state.history + Played(move, revealed, state.score, drawn, moved),
        )
    }

    fun canUndo(state: SolitaireState): Boolean = state.history.isNotEmpty()

    /** Takes back the last move: the piles, the score and the move count are restored exactly. */
    fun undo(state: SolitaireState): SolitaireState {
        val played = state.history.lastOrNull() ?: return state
        var stock = state.stock
        var waste = state.waste
        val foundations = state.foundations.toMutableList()
        val columns = state.columns.toMutableList()

        fun unreveal(index: Int) {
            if (!played.revealed) return
            val column = columns[index]
            columns[index] = Column(faceDown = column.faceDown + column.faceUp.single(), faceUp = emptyList())
        }

        when (val move = played.move) {
            Move.Draw -> {
                val back = waste.subList(waste.size - played.drawn, waste.size)
                stock = back + stock
                waste = waste.dropLast(played.drawn)
            }
            Move.Recycle -> {
                waste = stock
                stock = emptyList()
            }
            is Move.WasteToColumn -> {
                val column = columns[move.column]
                waste = waste + column.faceUp.last()
                columns[move.column] = column.copy(faceUp = column.faceUp.dropLast(1))
            }
            Move.WasteToFoundation -> {
                val card = checkNotNull(played.card)
                waste = waste + card
                foundations[card.suit.ordinal] -= 1
            }
            is Move.ColumnToFoundation -> {
                unreveal(move.column)
                val card = checkNotNull(played.card)
                foundations[card.suit.ordinal] -= 1
                columns[move.column] = columns[move.column].let { it.copy(faceUp = it.faceUp + card) }
            }
            is Move.ColumnToColumn -> {
                val to = columns[move.to]
                val run = to.faceUp.subList(to.faceUp.size - move.count, to.faceUp.size)
                columns[move.to] = to.copy(faceUp = to.faceUp.dropLast(move.count))
                unreveal(move.from)
                columns[move.from] = columns[move.from].let { it.copy(faceUp = it.faceUp + run) }
            }
            is Move.FoundationToColumn -> {
                val column = columns[move.column]
                columns[move.column] = column.copy(faceUp = column.faceUp.dropLast(1))
                foundations[move.suit.ordinal] += 1
            }
        }

        return state.copy(
            stock = stock,
            waste = waste,
            foundations = foundations,
            columns = columns,
            score = played.scoreBefore,
            history = state.history.dropLast(1),
        )
    }

    // ---- replay ----

    /** The state after [moves] from the start of [deal]; throws on an illegal move. */
    fun replay(deal: Deal, moves: List<Move>): SolitaireState = moves.fold(start(deal)) { state, move -> apply(state, move) }

    // ---- automatic finish ----

    /** The stock and the waste are empty and every tableau card is face up: the game can finish itself. */
    fun canAutoFinish(state: SolitaireState): Boolean =
        !state.isWon && state.stock.isEmpty() && state.waste.isEmpty() && state.columns.all { it.faceDown.isEmpty() }

    /** The next automatic-finish move: the lowest-ranked top card that fits its foundation (leftmost on a tie). */
    fun nextFinishMove(state: SolitaireState): Move.ColumnToFoundation? {
        if (!canAutoFinish(state)) return null
        var best: Int = -1
        var bestRank = Int.MAX_VALUE
        state.columns.forEachIndexed { index, column ->
            val top = column.top ?: return@forEachIndexed
            if (top.rank < bestRank && fitsFoundation(state, top)) {
                best = index
                bestRank = top.rank
            }
        }
        return if (best >= 0) Move.ColumnToFoundation(best) else null
    }

    // ---- tap-to-move, drag and targets ----

    /** The card at [source], or null when there is none. */
    fun cardAt(state: SolitaireState, source: CardSource): Card? = when (source) {
        CardSource.Waste -> state.waste.lastOrNull()
        is CardSource.Foundation -> state.foundationTop(source.suit)
        is CardSource.Column -> state.columns.getOrNull(source.column)?.faceUp?.getOrNull(source.index)
    }

    /** The move that takes [source] (with the cards on it) to [target], or null when it is illegal. */
    fun moveTo(state: SolitaireState, source: CardSource, target: CardTarget): Move? {
        cardAt(state, source) ?: return null
        val move: Move = when (source) {
            CardSource.Waste -> when (target) {
                is CardTarget.Foundation -> Move.WasteToFoundation
                is CardTarget.Column -> Move.WasteToColumn(target.column)
            }
            is CardSource.Foundation -> when (target) {
                is CardTarget.Foundation -> return null
                is CardTarget.Column -> Move.FoundationToColumn(source.suit, target.column)
            }
            is CardSource.Column -> {
                val count = state.columns[source.column].faceUp.size - source.index
                when (target) {
                    is CardTarget.Foundation -> if (count == 1) Move.ColumnToFoundation(source.column) else return null
                    is CardTarget.Column -> Move.ColumnToColumn(source.column, count, target.column)
                }
            }
        }
        if (move is Move.WasteToFoundation || move is Move.ColumnToFoundation) {
            val card = cardAt(state, source)!!
            if (target != CardTarget.Foundation(card.suit)) return null
        }
        return move.takeIf { isLegal(state, it) }
    }

    /** Every legal target of [source], in tap-to-move order (the first one is the tap's move). */
    fun legalTargets(state: SolitaireState, source: CardSource): List<CardTarget> {
        val card = cardAt(state, source) ?: return emptyList()
        val targets = ArrayList<CardTarget>()
        // 1. a foundation
        val foundation = CardTarget.Foundation(card.suit)
        if (moveTo(state, source, foundation) != null) targets.add(foundation)
        // 2 and 3. a tableau card: the moves that reveal a card first (one source column, so
        //    either every tableau move reveals or none does), leftmost first
        // 4. an empty column (King only)
        val occupied = ArrayList<CardTarget>()
        val empty = ArrayList<CardTarget>()
        for (c in 0 until COLUMNS) {
            val target = CardTarget.Column(c)
            if (moveTo(state, source, target) == null) continue
            if (state.columns[c].isEmpty) empty.add(target) else occupied.add(target)
        }
        targets.addAll(occupied)
        targets.addAll(empty)
        return targets
    }

    /**
     * Tap-to-move: the move to the best legal target (brief order: a foundation, a tableau move
     * that reveals a card, any tableau move, an empty column), or null when the card has no
     * target (the tap is refused). A tap on the stock is [stockTap].
     */
    fun tapMove(state: SolitaireState, source: CardSource): Move? {
        val target = legalTargets(state, source).firstOrNull() ?: return null
        return moveTo(state, source, target)
    }

    /** The stock tap: [Move.Draw], or [Move.Recycle] on an empty stock, or null when both piles are empty. */
    fun stockTap(state: SolitaireState): Move? = when {
        isLegal(state, Move.Draw) -> Move.Draw
        isLegal(state, Move.Recycle) -> Move.Recycle
        else -> null
    }

    // ---- the safe move (Hint without a solver line) ----

    /**
     * A move that never hurts: a foundation move (lowest rank first), a tableau move that turns
     * a card over, a King run into an empty column from over face-down cards, a waste card to
     * the tableau, then the stock. Null when there is none (the stock and waste are empty and
     * nothing moves).
     */
    fun safeMove(state: SolitaireState): Move? {
        if (state.isWon) return null
        val legal = legalMoves(state)
        legal.filter { it is Move.ColumnToFoundation || it is Move.WasteToFoundation }
            .minByOrNull { move ->
                when (move) {
                    is Move.ColumnToFoundation -> state.columns[move.column].top!!.rank
                    else -> state.waste.last().rank
                }
            }?.let { return it }
        legal.firstOrNull { move ->
            move is Move.ColumnToColumn &&
                move.count == state.columns[move.from].faceUp.size &&
                state.columns[move.from].faceDown.isNotEmpty()
        }?.let { return it }
        legal.firstOrNull { it is Move.WasteToColumn }?.let { return it }
        return stockTap(state)
    }

    private fun validColumn(index: Int): Boolean = index in 0 until COLUMNS

    private fun fitsColumn(card: Card, column: Column): Boolean {
        val top = column.top ?: return column.isEmpty && card.rank == Card.KING
        return card.buildsOn(top)
    }

    private fun fitsFoundation(state: SolitaireState, card: Card): Boolean = state.foundations[card.suit.ordinal] == card.rank - 1
}
