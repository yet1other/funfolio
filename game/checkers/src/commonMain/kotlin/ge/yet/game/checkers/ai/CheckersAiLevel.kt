package ge.yet.game.checkers.ai

import ge.yet.game.checkers.engine.draughts.Engine

/**
 * The brief's five level names and maximum think times, each mapped onto one of
 * the ported [Engine]'s five levels (depth and carelessness are the engine's own).
 */
internal enum class CheckersAiLevel(
    val number: Int,
    internal val engineLevel: Engine.Level,
    val maxThinkMillis: Long,
) {
    NOVICE(1, Engine.Level.BEGINNER, 150),
    CASUAL(2, Engine.Level.NOVICE, 300),
    CLUB(3, Engine.Level.INTERMEDIATE, 600),
    STRONG(4, Engine.Level.ADVANCED, 900),
    EXPERT(5, Engine.Level.STRONG, 2_500);

    /** Hint is offered at levels 1–3 only, as in Chess. */
    val offersHint: Boolean get() = number <= 3

    companion object {
        fun ofNumber(number: Int): CheckersAiLevel? = entries.firstOrNull { it.number == number }

        /** The Hint search: the Club engine level, without carelessness noise. */
        val Hint: CheckersAiLevel get() = CLUB
    }
}
