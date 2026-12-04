package ge.yet.game.poker.ai

/**
 * The three AI levels (brief "AI"). All are original Kotlin. A seat shows "Thinking" for a time
 * drawn from [thinkMinMillis]..[thinkMaxMillis] with a seeded generator; [thinkMaxMillis] is also
 * the runner's deadline: when it passes, the search returns its best action so far.
 * [rollouts] is the size of the Monte Carlo equity estimate.
 */
internal enum class PokerAiLevel(val number: Int, val thinkMinMillis: Long, val thinkMaxMillis: Long, val rollouts: Int) {
    /** Plays many hands, calls too often, bluffs 4%, never folds a pair. */
    LOOSE(number = 1, thinkMinMillis = 600, thinkMaxMillis = 900, rollouts = 120),

    /** A starting-hand chart by position; calls when its equity beats the pot odds; c-bets 55%; bluffs 8%. */
    STEADY(number = 2, thinkMinMillis = 700, thinkMaxMillis = 1_200, rollouts = 250),

    /** 400 rollouts against ranges narrowed by the actions seen; sizes by board texture; bluffs 10–12% with blockers; reads your fold rate. */
    SHARP(number = 3, thinkMinMillis = 900, thinkMaxMillis = 1_600, rollouts = 400),
    ;

    companion object {
        fun ofNumber(number: Int): PokerAiLevel? = entries.firstOrNull { it.number == number }
    }
}

/** Asked between steps of a search: true stops it (the deadline passed or the coroutine was cancelled). */
internal fun interface SearchBudget {
    fun exhausted(): Boolean

    companion object {
        val Unlimited: SearchBudget = SearchBudget { false }
    }
}
