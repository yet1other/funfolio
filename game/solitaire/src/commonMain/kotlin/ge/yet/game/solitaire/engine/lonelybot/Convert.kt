// Ported from https://github.com/vuonghy2442/lonelybot at commit 41023bcd7cd9ea90bfbe9540d0220289b564e3fb,
// file src/convert.rs.
// Licensed under the MIT License; see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal;
// InvalidMove is a false or null return.

package ge.yet.game.solitaire.engine.lonelybot

/** Appends the standard moves of [m] to [moveSeq]; false (InvalidMove) leaves [game] unchanged. */
internal fun convertMove(game: StandardSolitaire, m: Move, moveSeq: MutableList<StandardMove>): Boolean {
    val c = m.card
    when (m.kind) {
        Move.DECK_PILE -> {
            val cnt = game.findDeckCard(c) ?: return false
            val pile = game.findFreePile(c) ?: return false
            repeat(cnt) { moveSeq.add(StandardMove.DRAW_NEXT) }
            moveSeq.add(StandardMove(Pos.Deck, Pos.Pile(pile), c))
        }
        Move.DECK_STACK -> {
            if (c.rank != game.getStack().get(c.suit)) return false
            val cnt = game.findDeckCard(c) ?: return false
            repeat(cnt) { moveSeq.add(StandardMove.DRAW_NEXT) }
            moveSeq.add(StandardMove(Pos.Deck, Pos.Stack(c.suit), c))
        }
        Move.STACK_PILE -> {
            if (c.rank + 1 != game.getStack().get(c.suit)) return false
            val pile = game.findFreePile(c) ?: return false
            moveSeq.add(StandardMove(Pos.Stack(c.suit), Pos.Pile(pile), c))
        }
        Move.REVEAL -> {
            val pileFrom = game.findTopCard(c) ?: return false
            val pileTo = game.findFreePile(c) ?: return false
            if (pileTo == pileFrom) return false
            moveSeq.add(StandardMove(Pos.Pile(pileFrom), Pos.Pile(pileTo), c))
        }
        Move.PILE_STACK -> {
            if (c.rank != game.getStack().get(c.suit)) return false
            val (pile, cards) = game.findCard(c) ?: return false
            val moveCard = cards.getOrNull(1)
            if (moveCard != null) {
                val pileOther = game.findFreePile(moveCard) ?: return false
                if (pile == pileOther) return false
                moveSeq.add(StandardMove(Pos.Pile(pile), Pos.Pile(pileOther), moveCard))
            }
            moveSeq.add(StandardMove(Pos.Pile(pile), Pos.Stack(c.suit), c))
        }
        else -> return false
    }
    return true
}

/**
 * Converts and executes the moves. Returns null (InvalidMove) when one of the moves is not
 * valid; the game then stops before that move.
 */
internal fun convertMoves(game: StandardSolitaire, m: List<Move>): List<StandardMove>? {
    val moveSeq = ArrayList<StandardMove>()
    for (mm in m) {
        val start = moveSeq.size
        if (!convertMove(game, mm, moveSeq)) return null
        for (i in start until moveSeq.size) {
            val validMove = game.doMove(moveSeq[i])
            check(validMove)
        }
    }
    return moveSeq
}
