package ge.yet.game.backgammon.ai

/**
 * The five AI levels (brief "AI", engine-decision.md "Levels"). Levels 1–3 are
 * original Kotlin; levels 4–5 use the ported wildbg evaluator and its CC0 networks.
 * [maxThinkMillis] is the runner's deadline: when it passes, the search returns
 * its best play so far.
 */
internal enum class BackgammonAiLevel(val number: Int, val maxThinkMillis: Long) {
    /** Random legal play, but takes a direct bear-off when one exists. */
    NOVICE(number = 1, maxThinkMillis = 100),

    /** Greedy: prefers hitting, making a point, then safety. */
    CASUAL(number = 2, maxThinkMillis = 200),

    /** 1-ply over the hand-weighted features in [BackgammonEvaluation]. */
    CLUB(number = 3, maxThinkMillis = 400),

    /** The network's rating of every full play (wildbg 0-ply). */
    STRONG(number = 4, maxThinkMillis = 900),

    /** Level 4, then the opponent's reply averaged over the 21 rolls for the top plays. */
    EXPERT(number = 5, maxThinkMillis = 1_500),
    ;

    /** Hint is offered at levels 1–3 only. */
    val offersHint: Boolean get() = number <= 3

    val usesNetwork: Boolean get() = number >= 4

    companion object {
        fun ofNumber(number: Int): BackgammonAiLevel? = entries.firstOrNull { it.number == number }

        /** The Hint search: the Club evaluation. */
        val Hint: BackgammonAiLevel get() = CLUB
    }
}
