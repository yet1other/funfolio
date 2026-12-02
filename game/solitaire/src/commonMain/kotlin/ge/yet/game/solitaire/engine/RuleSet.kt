package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.DrawMode

/**
 * The parts of the rules that differ between variants. v1 has the two Klondike draw rules; a
 * later variant (a pass limit, Vegas scoring) adds a RuleSet, not a branch in the engine.
 */
internal interface RuleSet {
    val mode: DrawMode

    /** Cards turned per stock tap. */
    val drawCount: Int

    /** Points lost when the waste is turned over into the stock (the score stays at 0 or more). */
    val recyclePenalty: Int

    companion object {
        fun of(mode: DrawMode): RuleSet = when (mode) {
            DrawMode.DRAW_1 -> DrawOne
            DrawMode.DRAW_3 -> DrawThree
        }
    }
}

/** Draw 1: Wikipedia's Windows score, −100 for a recycle. */
internal object DrawOne : RuleSet {
    override val mode = DrawMode.DRAW_1
    override val drawCount = 1
    override val recyclePenalty = 100
}

/** Draw 3: a recycle costs 20 (a Funfolio proposal; Wikipedia gives no Draw 3 value). */
internal object DrawThree : RuleSet {
    override val mode = DrawMode.DRAW_3
    override val drawCount = 3
    override val recyclePenalty = 20
}

/** The standard score table (brief, "Standard score"). */
internal object SolitaireScore {
    const val WASTE_TO_TABLEAU = 5
    const val WASTE_TO_FOUNDATION = 10
    const val TABLEAU_TO_FOUNDATION = 10
    const val TURN_OVER = 5
    const val FOUNDATION_TO_TABLEAU = -15
}
