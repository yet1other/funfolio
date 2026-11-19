package ge.yet.game.dominoes.ai

/**
 * The five AI levels (brief "AI"). All are original Kotlin. [maxThinkMillis] is the runner's
 * deadline: when it passes, the search returns its best tile so far.
 */
internal enum class DominoesAiLevel(val number: Int, val maxThinkMillis: Long) {
    /** A random legal tile. */
    NOVICE(number = 1, maxThinkMillis = 100),

    /** Its heaviest legal tile. */
    CASUAL(number = 2, maxThinkMillis = 150),

    /** The heaviest tile, but keeps a spread of suits in hand and prefers doubles early. */
    CLUB(number = 3, maxThinkMillis = 250),

    /** Club, plus the suits each opponent could not play, to block them. */
    STRONG(number = 4, maxThinkMillis = 400),

    /** Monte Carlo over 200 deals of the hidden tiles, consistent with the known passes. */
    EXPERT(number = 5, maxThinkMillis = 900),
    ;

    companion object {
        fun ofNumber(number: Int): DominoesAiLevel? = entries.firstOrNull { it.number == number }
    }
}

/** Asked between steps of a search: true stops it (the deadline passed or the coroutine was cancelled). */
internal fun interface SearchBudget {
    fun exhausted(): Boolean

    companion object {
        val Unlimited: SearchBudget = SearchBudget { false }
    }
}
