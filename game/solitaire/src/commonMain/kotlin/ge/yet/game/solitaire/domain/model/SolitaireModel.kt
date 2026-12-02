package ge.yet.game.solitaire.domain.model

/** The draw rule of a deal. */
internal enum class DrawMode(val drawCount: Int) {
    DRAW_1(1),
    DRAW_3(3),
}

/** One tableau column: the face-down cards (bottom first), then the face-up run (top last). */
internal data class Column(
    val faceDown: List<Card> = emptyList(),
    val faceUp: List<Card> = emptyList(),
) {
    val isEmpty: Boolean get() = faceDown.isEmpty() && faceUp.isEmpty()
    val top: Card? get() = faceUp.lastOrNull()
    val size: Int get() = faceDown.size + faceUp.size
}

/** A dealt layout: the seven columns and the stock (index 0 is the next card to turn). */
internal data class Deal(
    val seed: Long,
    val mode: DrawMode,
    val columns: List<Column>,
    val stock: List<Card>,
)

/** A player move. A stock tap is [Draw] while the stock has cards and [Recycle] when it is empty. */
internal sealed interface Move {
    /** Turns one card (Draw 1) or up to three (Draw 3) from the stock onto the waste. */
    data object Draw : Move

    /** Turns the whole waste over into an empty stock. */
    data object Recycle : Move

    data class WasteToColumn(val column: Int) : Move

    data object WasteToFoundation : Move

    data class ColumnToFoundation(val column: Int) : Move

    /** Moves the top [count] face-up cards of [from] onto [to]. */
    data class ColumnToColumn(val from: Int, val count: Int, val to: Int) : Move

    data class FoundationToColumn(val suit: Suit, val column: Int) : Move
}

/** Where a tapped or dragged card is. */
internal sealed interface CardSource {
    data object Waste : CardSource

    data class Foundation(val suit: Suit) : CardSource

    /** The face-up card at [index] of column [column]'s face-up run (with the cards on it). */
    data class Column(val column: Int, val index: Int) : CardSource
}

/** Where a card can go. */
internal sealed interface CardTarget {
    data class Foundation(val suit: Suit) : CardTarget

    data class Column(val column: Int) : CardTarget
}

/**
 * One applied move, with what Undo needs: whether a tableau card turned over, the score before
 * the move, how many cards a [Move.Draw] turned, and the card that moved (the head of a run;
 * null for the stock moves).
 */
internal data class Played(
    val move: Move,
    val revealed: Boolean,
    val scoreBefore: Int,
    val drawn: Int = 0,
    val card: Card? = null,
)

/**
 * A whole deal in progress. [foundations] holds each suit's height (0..13) in [Suit] order;
 * [history] is every applied move, oldest first, and is the unlimited Undo stack.
 */
internal data class SolitaireState(
    val deal: Deal,
    val stock: List<Card>,
    val waste: List<Card>,
    val foundations: List<Int>,
    val columns: List<Column>,
    val score: Int,
    val history: List<Played>,
) {
    val mode: DrawMode get() = deal.mode
    val seed: Long get() = deal.seed

    /** Every applied move counts, the stock turns and recycles included. */
    val moveCount: Int get() = history.size

    val foundationCount: Int get() = foundations.sum()

    val isWon: Boolean get() = foundationCount == Card.DECK_SIZE

    fun foundationTop(suit: Suit): Card? = foundations[suit.ordinal].takeIf { it > 0 }?.let { Card(suit, it) }
}
