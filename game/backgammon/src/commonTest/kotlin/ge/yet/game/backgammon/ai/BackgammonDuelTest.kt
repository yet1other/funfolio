package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.engine.BackgammonNetwork
import ge.yet.game.backgammon.engine.wildbg.eval.TestNetworks
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * R7 (engine-decision.md): level 3 against level 4 in seeded self-play duels. Not a gate on
 * strength: a short run that prints the win rate. The tuning runs (1,000+ games per setting)
 * and their figures are in acceptance.md.
 */
class BackgammonDuelTest {
    @Test
    fun clubAgainstStrongPrintsAWinRate() {
        val strong = BackgammonSelfPlay.player(
            BackgammonAiLevel.STRONG,
            BackgammonSearch(Random(9), BackgammonNetworkPlayer(BackgammonNetwork(TestNetworks.composite()))),
        )
        val club = BackgammonSelfPlay.player(BackgammonAiLevel.CLUB, BackgammonSearch(Random(1)))
        val result = BackgammonSelfPlay.duel(club, strong, games = 10)
        println("R7 duel: Club won ${result.firstWins} of ${result.games} against Strong, points ${result.firstPoints}:${result.secondPoints}")
        assertEquals(10, result.games)
    }
}
