package ge.yet.game.solitaire.domain.repository

import ge.yet.game.solitaire.domain.model.DrawMode

/** The solver-checked deal lists: the seed at a position of a mode's list (it wraps around). */
internal fun interface SolitaireDeals {
    fun seed(mode: DrawMode, cursor: Int): Long
}
