package ge.yet.game.backgammon.domain.model

import ge.yet.game.backgammon.ai.BackgammonAiLevel

internal enum class BackgammonMode { AI, TWO_PLAYERS }

/** The new-game sheet's colour choice; Random is resolved when the game starts. */
internal enum class BackgammonSideChoice { WHITE, BLACK, RANDOM }

/** How a game is played: against the AI at [level] with the player on [humanSide], or two players on one device. */
internal data class BackgammonSetup(
    val mode: BackgammonMode = BackgammonMode.AI,
    val level: BackgammonAiLevel = BackgammonAiLevel.CASUAL,
    val humanSide: BackgammonSide = BackgammonSide.WHITE,
) {
    val aiSide: BackgammonSide? get() = if (mode == BackgammonMode.AI) humanSide.opponent else null

    fun isHuman(side: BackgammonSide): Boolean = mode == BackgammonMode.TWO_PLAYERS || side == humanSide
}

/**
 * Everything one game needs to resume: its id, its setup, the game itself and the
 * previous turn's moves ([lastTurn], for the flat last-move tint).
 */
internal data class BackgammonRecord(
    val gameId: Long,
    val setup: BackgammonSetup,
    val game: BackgammonGame,
    val lastTurn: List<CheckerMove> = emptyList(),
)
