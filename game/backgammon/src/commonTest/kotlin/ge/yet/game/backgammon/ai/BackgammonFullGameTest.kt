package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.engine.BackgammonNetwork
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.engine.wildbg.eval.TestNetworks
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Two AI players play 200 seeded games to the end. Every checker move goes through
 * BackgammonRules.move (per-die legality), and each turn is checked against the rules:
 * 15 checkers a side, the dice used as the rules demand, and a legal result at the end.
 */
class BackgammonFullGameTest {
    @Test
    fun twoHundredSeededAiGamesEndWithALegalResult() {
        val network = BackgammonNetworkPlayer(BackgammonNetwork(TestNetworks.composite()))
        val levels = BackgammonAiLevel.entries.filter { it != BackgammonAiLevel.EXPERT }
        val kinds = mutableMapOf<BackgammonWinKind, Int>()
        var turns = 0
        repeat(200) { index ->
            val whiteLevel = levels[index % levels.size]
            val blackLevel = levels[(index / levels.size) % levels.size]
            val white = BackgammonSelfPlay.player(whiteLevel, BackgammonSearch(Random(index), network))
            val black = BackgammonSelfPlay.player(blackLevel, BackgammonSearch(Random(index + 10_000), network))
            val game = BackgammonSelfPlay.playGame(
                seed = 50_000L + index,
                white = white,
                black = black,
                validate = true,
                onTurn = { turn ->
                    turns++
                    val dice = assertNotNull(turn.dice)
                    for (side in BackgammonSide.entries) {
                        assertEquals(BackgammonBoard.CHECKERS, turn.board.slots(side).sum())
                    }
                    // The play must use exactly as many dice as the rules allow.
                    val legal = BackgammonRules.legalPlays(turn.board, turn.sideToMove, dice)
                    val count = BackgammonRules.playableDiceCount(turn.board, turn.sideToMove, dice)
                    assertTrue(legal.all { it.moves.size == count })
                },
            )
            val result = assertNotNull(game.result, "game $index")
            assertEquals(BackgammonBoard.CHECKERS, game.board.off(result.winner), "game $index: the winner bore off 15")
            assertTrue(game.board.off(result.winner.opponent) < BackgammonBoard.CHECKERS)
            assertEquals(BackgammonRules.result(game.board), result, "game $index: the result follows the rules")
            assertTrue(result.points in 1..3)
            kinds[result.kind] = (kinds[result.kind] ?: 0) + 1
        }
        println("Full games: 200 games, $turns turns, results $kinds")
        assertEquals(200, kinds.values.sum())
    }
}
