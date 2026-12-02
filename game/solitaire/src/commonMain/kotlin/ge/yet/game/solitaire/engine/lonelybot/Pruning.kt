// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/pruning.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// Option<Move>/Option<Card> are the sentinels Move.NONE/Card.NONE and ExtraInfo is packed.

package ge.yet.game.solitaire.engine.lonelybot

internal interface Pruner<P : Pruner<P>> {
    // the game state is before doing the move `m`
    fun update(m: Move, revM: Move, extra: Int): P

    fun pruneMoves(game: Solitaire): MoveMask
}

internal class NoPruner : Pruner<NoPruner> {
    override fun update(m: Move, revM: Move, extra: Int): NoPruner = this

    override fun pruneMoves(game: Solitaire): MoveMask = MoveMask()
}

internal class CyclePruner(val revMove: Move = Move.NONE) : Pruner<CyclePruner> {
    override fun update(m: Move, revM: Move, extra: Int): CyclePruner = CyclePruner(revM)

    override fun pruneMoves(game: Solitaire): MoveMask = MoveMask.from(revMove)
}

internal class FullPruner(
    private val cycle: CyclePruner = CyclePruner(),
    private val lastMove: Move = Move.deckPile(Card.DEFAULT),
    private val lastExtra: Int = EXTRA_NONE,
    private val lastDraw: Card = Card.NONE,
) : Pruner<FullPruner> {
    override fun update(m: Move, revM: Move, extra: Int): FullPruner = FullPruner(
        cycle = cycle.update(m, revM, extra),
        lastMove = m,
        lastExtra = extra,
        lastDraw = when (m.kind) {
            Move.DECK_PILE -> m.card
            Move.STACK_PILE -> if (!(lastDraw != Card.NONE && m.card.goAfter(lastDraw))) lastDraw else Card.NONE
            else -> Card.NONE
        },
    )

    override fun pruneMoves(game: Solitaire): MoveMask {
        val filter = when {
            // Moving the top layer card and leave the pile empty
            // => Must move another king to fill the empty spot, otherwise it doesn't make sense
            lastMove.kind == Move.REVEAL && lastExtra == EXTRA_REVEAL_EMPTY -> MoveMask(
                pileStack = 0L.inv(),
                deckStack = 0L.inv(),
                stackPile = KING_MASK.inv(),
                deckPile = KING_MASK.inv(),
                reveal = KING_MASK.inv(),
            )

            lastMove.kind == Move.REVEAL && lastExtra >= 0 -> {
                val c = Card(lastExtra)
                val m = c.mask
                val other = c.swapSuit().mask
                val mm = m or other
                MoveMask(
                    pileStack = mm.inv(),
                    deckStack = 0L.inv(),
                    stackPile = 0,
                    deckPile = 0,
                    reveal = 0,
                )
            }
            // TODO: another case of stack and reveal without dominances
            else -> MoveMask()
        }

        if (lastDraw != Card.NONE) {
            val firstLayer = game.getHidden().firstLayerMask()

            // pruning deck :)
            val m = lastDraw.mask
            val other = lastDraw.swapSuit().mask
            val mm = m or other
            filter.pileStack = filter.pileStack or other.inv()

            // need | first layer because of this case , DP 8♠, R 10♥, DP K♠,
            // if you reveal 10 first then you forced to get K, which might prevent you from getting 8
            // if you get 8 first, you can't reveal 10, because it expects you to reveal it before
            // to get the required card to put under 8, but since it doesn't reveal anything, it's not doing it``
            filter.reveal = filter.reveal or ((mm ushr 4) or firstLayer).inv()
        }

        return filter.combine(cycle.pruneMoves(game))
    }

    fun revMove(): Move = cycle.revMove
}
