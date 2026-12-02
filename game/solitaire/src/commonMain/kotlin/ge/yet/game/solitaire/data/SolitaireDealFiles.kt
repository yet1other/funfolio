package ge.yet.game.solitaire.data

import dev.zacsweers.metro.Inject
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.repository.SolitaireDeals
import kotlin.random.Random

/** The text of the moko files `solitaire_deals_draw1.txt` and `solitaire_deals_draw3.txt`; a platform binding reads them. */
internal interface SolitaireDealFiles {
    fun draw1(): String
    fun draw3(): String
}

/** One decimal seed per line; lines starting with `#` (the header) and blank lines are skipped. */
internal object SolitaireDealList {
    fun parse(text: String): List<Long> = text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .map { it.toLong() }
        .toList()
}

/**
 * The deal lists, read once per session on first use. The lists are already in a shuffled order
 * (the generator's seed stream), so the cursor walks them in order and wraps after the last
 * seed. If a list cannot be read, a random seed keeps the game playable (a deal that may have
 * no win).
 */
@Inject
internal class DefaultSolitaireDeals(private val files: SolitaireDealFiles) : SolitaireDeals {
    private val draw1 by lazy { read(files::draw1) }
    private val draw3 by lazy { read(files::draw3) }

    override fun seed(mode: DrawMode, cursor: Int): Long {
        val list = if (mode == DrawMode.DRAW_1) draw1 else draw3
        if (list.isEmpty()) return Random.nextLong(0, 1L shl 32)
        return list[cursor.mod(list.size)]
    }

    private fun read(text: () -> String): List<Long> = try {
        SolitaireDealList.parse(text())
    } catch (_: Exception) {
        emptyList()
    }
}
