package ge.yet.game.solitaire.ui.table

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import kotlin.math.max

/** One card that shows on the table: where it lies (dp) and the part of it nothing covers. */
@Immutable
internal data class PlacedCard(
    val card: Card,
    val rect: Rect,
    /** The visible strip; the whole card for the top card of a pile. */
    val strip: Rect,
    val faceUp: Boolean,
    val tight: Boolean = false,
    /** What a touch on it picks up; null for a card that cannot be picked up (face down, under the waste's top). */
    val source: CardSource? = null,
)

/**
 * Every card of [game] in place, in dp. [cards] holds the waste fan and the tableau in drawing
 * order; the stock and the foundations are piles of which only the top shows. [slots] and
 * [piles] also give every one of the 52 cards a place, so the motion layer can slide any card
 * from where it was to where it is.
 */
@Immutable
internal class TableLayout private constructor(
    val game: SolitaireState,
    val geometry: TableGeometry,
    /** True when the cards draw the compact face (always below 46 dp). */
    val compact: Boolean,
    val fans: List<ColumnFan>,
    val cards: List<PlacedCard>,
    private val slots: Array<Offset>,
    private val piles: IntArray,
    private val up: BooleanArray,
    private val visible: BooleanArray,
) {
    fun positionOf(card: Int): Offset = slots[card]

    /** Stock 0, waste 1, foundations 2–5, columns 6–12. */
    fun pileOf(card: Int): Int = piles[card]
    fun isFaceUp(card: Int): Boolean = up[card]
    fun isVisible(card: Int): Boolean = visible[card]

    fun placed(source: CardSource): PlacedCard? = cards.firstOrNull { it.source == source }

    fun placed(card: Card): PlacedCard? = cards.firstOrNull { it.card == card }

    /** Where [source]'s card lies, with the cards on it. */
    fun run(source: CardSource): List<PlacedCard> = when (source) {
        CardSource.Waste -> listOfNotNull(placed(source))
        is CardSource.Foundation -> listOfNotNull(
            game.foundationTop(source.suit)?.let {
                val rect = geometry.foundation(source.suit)
                PlacedCard(it, rect, rect, faceUp = true, source = source)
            },
        )
        is CardSource.Column -> cards.filter { (it.source as? CardSource.Column)?.let { s -> s.column == source.column && s.index >= source.index } == true }
    }

    /** The card or the empty slot a legal target's outline goes around. */
    fun targetRect(target: CardTarget): Rect = when (target) {
        is CardTarget.Foundation -> geometry.foundation(target.suit)
        is CardTarget.Column -> game.columns[target.column].top?.let { placed(it)?.rect } ?: geometry.emptyColumn(target.column)
    }

    /** The whole pile a dragged card can be dropped on. */
    private fun dropArea(target: CardTarget): Rect {
        val rect = targetRect(target)
        return if (target is CardTarget.Column) Rect(rect.left, geometry.tableauTop, rect.right, geometry.tableauBottom) else rect
    }

    /** The target the dragged card [dragged] covers most, if it covers any. */
    fun dropTarget(dragged: Rect, targets: List<CardTarget>): CardTarget? = targets
        .map { target -> target to dropArea(target).let { if (it.overlaps(dragged)) it.intersect(dragged) else Rect.Zero } }
        .filter { (_, overlap) -> overlap.width > 0f && overlap.height > 0f }
        .maxByOrNull { (_, overlap) -> overlap.width * overlap.height }
        ?.first

    fun hit(at: Offset): TableHit? {
        if (at in geometry.stock.atLeast(TableGeometry.MIN_TARGET)) return TableHit.Stock
        if (at.y < geometry.tableauTop - 2f) {
            cards.lastOrNull { it.source == CardSource.Waste }?.let { if (at in it.rect.inflate(1.5f)) return TableHit.Waste }
            if (at in geometry.waste) return TableHit.Waste
            return Suit.entries.firstOrNull { at in geometry.foundation(it).inflate(1.5f) }?.let(TableHit::Foundation)
        }
        for (column in game.columns.indices) {
            val cell = if (game.columns[column].isEmpty) geometry.emptyColumn(column).atLeast(TableGeometry.MIN_TARGET) else null
            if (cell != null) {
                if (at in cell) return TableHit.Column(column)
                continue
            }
            val x = geometry.columnX(column)
            if (at.x < x - 1.5f || at.x >= x + geometry.cardWidth + 1.5f) continue
            val card = cards.lastOrNull { it.rect.left == x && it.pileColumn() == column && at.y >= it.strip.top && at.y < it.strip.bottom } ?: return null
            return (card.source as? CardSource.Column)?.let { TableHit.FaceUp(it.column, it.index) } ?: TableHit.Column(column)
        }
        return null
    }

    private fun PlacedCard.pileColumn(): Int = piles[card.code] - FIRST_COLUMN_PILE

    companion object {
        const val STOCK_PILE = 0
        const val WASTE_PILE = 1
        const val FIRST_FOUNDATION_PILE = 2
        const val FIRST_COLUMN_PILE = 6

        fun of(game: SolitaireState, geometry: TableGeometry): TableLayout {
            val w = geometry.cardWidth
            val room = geometry.tableauBottom - geometry.tableauTop
            val full = if (w < ge.yet.game.uikit.game.cards.CardGeometry.FullFaceMinWidth) {
                null
            } else {
                game.columns.map { ColumnFan.full(w, room, it.faceDown.size, it.faceUp.size) }.takeIf { null !in it }?.filterNotNull()
            }
            val fans = full ?: game.columns.map { ColumnFan.compact(w, geometry.landscape, room, it.faceDown.size, it.faceUp.size) }

            val slots = Array(Card.DECK_SIZE) { geometry.stock.topLeft }
            val piles = IntArray(Card.DECK_SIZE)
            val up = BooleanArray(Card.DECK_SIZE)
            val visible = BooleanArray(Card.DECK_SIZE)
            val cards = ArrayList<PlacedCard>(Card.DECK_SIZE)

            val fan = wasteFan(game)
            game.waste.forEachIndexed { index, card ->
                val step = max(0, index - (game.waste.size - fan))
                val rect = geometry.cardAt(geometry.waste.left + step * geometry.wasteStep, geometry.top)
                slots[card.code] = rect.topLeft
                piles[card.code] = WASTE_PILE
                up[card.code] = true
                // One card under the fan shows while a card leaves it.
                val top = index == game.waste.lastIndex
                if (index >= game.waste.size - fan - 1) {
                    visible[card.code] = index >= game.waste.size - fan
                    val strip = if (top) rect else Rect(rect.left, rect.top, rect.left + geometry.wasteStep, rect.bottom)
                    cards += PlacedCard(card, rect, strip, faceUp = true, source = if (top) CardSource.Waste else null)
                }
            }
            for (suit in Suit.entries) {
                val height = game.foundations[suit.ordinal]
                for (rank in 1..height) {
                    val code = Card(suit, rank).code
                    slots[code] = geometry.foundation(suit).topLeft
                    piles[code] = FIRST_FOUNDATION_PILE + suit.ordinal
                    up[code] = true
                    visible[code] = rank == height
                }
            }
            game.columns.forEachIndexed { column, pile ->
                val x = geometry.columnX(column)
                var y = geometry.tableauTop
                val count = pile.size
                (pile.faceDown + pile.faceUp).forEachIndexed { index, card ->
                    val faceUp = index >= pile.faceDown.size
                    val rect = geometry.cardAt(x, y)
                    val step = if (faceUp) fans[column].up else fans[column].down
                    val strip = if (index == count - 1) rect else Rect(x, y, rect.right, y + step)
                    slots[card.code] = rect.topLeft
                    piles[card.code] = FIRST_COLUMN_PILE + column
                    up[card.code] = faceUp
                    visible[card.code] = true
                    cards += PlacedCard(
                        card, rect, strip, faceUp, fans[column].tight,
                        source = if (faceUp) CardSource.Column(column, index - pile.faceDown.size) else null,
                    )
                    y += step
                }
            }
            return TableLayout(game, geometry, compact = full == null, fans, cards, slots, piles, up, visible)
        }

        /** The waste cards still fanned: what is left of the last turn, or the pile's top card. */
        internal fun wasteFan(game: SolitaireState): Int {
            if (game.waste.isEmpty()) return 0
            var taken = 0
            for (played in game.history.asReversed()) {
                when (played.move) {
                    Move.Draw -> return (played.drawn - taken).coerceIn(1, game.waste.size)
                    Move.WasteToFoundation, is Move.WasteToColumn -> taken += 1
                    else -> Unit
                }
            }
            return minOf(game.mode.drawCount, game.waste.size)
        }

        /** The cards the last move carried; they wear the `CardLast` tint until the next move. */
        fun lastMoved(game: SolitaireState): Set<Card> = when (val move = game.history.lastOrNull()?.move) {
            is Move.ColumnToColumn -> game.columns[move.to].faceUp.takeLast(move.count).toSet()
            is Move.WasteToColumn -> setOfNotNull(game.columns[move.column].top)
            is Move.FoundationToColumn -> setOfNotNull(game.columns[move.column].top)
            is Move.ColumnToFoundation, Move.WasteToFoundation -> setOfNotNull(game.history.last().card)
            Move.Draw, Move.Recycle, null -> emptySet()
        }
    }
}
