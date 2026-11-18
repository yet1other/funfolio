package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.domain.model.BackgammonSide.WHITE
import ge.yet.game.backgammon.engine.BackgammonNetwork
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.engine.board
import ge.yet.game.backgammon.engine.gameWith
import ge.yet.game.backgammon.engine.wildbg.eval.TestNetworks
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackgammonNetworkPlayerTest {
    private val player = BackgammonNetworkPlayer(BackgammonNetwork(TestNetworks.composite()))
    private fun search() = BackgammonSearch(Random(1), player)

    @Test
    fun strongMakesTheFivePointWithAnOpening31() {
        val game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(3, 1))
        val play = search().choose(game, BackgammonAiLevel.STRONG, SearchBudget.Unlimited)
        assertEquals(WHITE to 2, play.result.at(5))
    }

    @Test
    fun expertMakesTheFivePointForBlack() {
        val game = gameWith(BackgammonBoard.STARTING, BLACK, BackgammonDice(3, 1))
        val play = search().choose(game, BackgammonAiLevel.EXPERT, SearchBudget.Unlimited)
        assertEquals(BLACK to 2, play.result.at(20))
    }

    @Test
    fun aWinningPlayIsTakenAtOnce() {
        val board = board(white = mapOf(2 to 1, 1 to 1, 0 to 13), black = mapOf(12 to 15))
        for (level in listOf(BackgammonAiLevel.STRONG, BackgammonAiLevel.EXPERT)) {
            val play = search().choose(gameWith(board, WHITE, BackgammonDice(6, 5)), level, SearchBudget.Unlimited)
            assertEquals(15, play.result.off(WHITE), "level $level")
        }
    }

    @Test
    fun anExhaustedBudgetFallsBackToTheLevelFourChoice() {
        val game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(6, 2))
        val strong = search().choose(game, BackgammonAiLevel.STRONG, SearchBudget.Unlimited)
        val expertOutOfTime = search().choose(game, BackgammonAiLevel.EXPERT) { true }
        assertEquals(strong, expertOutOfTime)
    }

    @Test
    fun networkPlaysAreLegal() {
        val game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(5, 5))
        val legal = BackgammonRules.legalPlays(game.board, WHITE, game.dice!!).map { it.result }.toSet()
        for (level in listOf(BackgammonAiLevel.STRONG, BackgammonAiLevel.EXPERT)) {
            assertTrue(search().choose(game, level, SearchBudget.Unlimited).result in legal)
        }
    }
}
