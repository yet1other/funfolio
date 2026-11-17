package ge.yet.game.chess.ai

/**
 * The five AI levels from the brief. [maxDepth] caps iterative deepening; the
 * search also stops at [maxThinkMillis]. [noiseCentipawns] is added to each
 * root score (uniform in ±noise) and the move is drawn among the best [topN].
 */
internal enum class ChessAiLevel(
    val number: Int,
    val maxDepth: Int,
    val noiseCentipawns: Int,
    val topN: Int,
    val maxThinkMillis: Long,
    val quiescence: Boolean,
    /** log2 of the transposition-table size. */
    val tableBits: Int,
) {
    NOVICE(number = 1, maxDepth = 1, noiseCentipawns = 250, topN = 4, maxThinkMillis = 150, quiescence = false, tableBits = 12),
    CASUAL(number = 2, maxDepth = 2, noiseCentipawns = 120, topN = 3, maxThinkMillis = 300, quiescence = false, tableBits = 14),
    CLUB(number = 3, maxDepth = 3, noiseCentipawns = 40, topN = 1, maxThinkMillis = 700, quiescence = true, tableBits = 16),
    STRONG(number = 4, maxDepth = 64, noiseCentipawns = 0, topN = 1, maxThinkMillis = 1_500, quiescence = true, tableBits = 16),
    EXPERT(number = 5, maxDepth = 64, noiseCentipawns = 0, topN = 1, maxThinkMillis = 3_000, quiescence = true, tableBits = 18);

    /** Hint is offered at levels 1–3 only. */
    val offersHint: Boolean get() = number <= 3

    companion object {
        fun ofNumber(number: Int): ChessAiLevel? = entries.firstOrNull { it.number == number }

        /** The Hint search: the Club search without noise. */
        val Hint: ChessAiLevel get() = CLUB
    }
}
