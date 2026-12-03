package ge.yet.game.solitaire.data

import dev.zacsweers.metro.Inject
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.repository.SolitaireDeals

/** Walks [SolitaireDealSeeds] in order and wraps after the last seed. */
@Inject
internal class DefaultSolitaireDeals : SolitaireDeals {
    override fun seed(mode: DrawMode, cursor: Int): Long {
        val seeds = SolitaireDealSeeds.of(mode)
        return seeds[cursor.mod(seeds.size)]
    }
}
