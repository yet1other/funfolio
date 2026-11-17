// Ported to Kotlin from https://github.com/czlonkowski/polish-draughts-java at commit
// fa18e8c5132a2abdc71a620e5647af5aa4a142c9, file src/test/java/pl/aiadvisors/draughts/ReadmeExampleTest.java.
// Licensed under the MIT License; see LICENSE beside the ported main sources.
// Modified: JUnit 5 to kotlin.test with the same assertions and data.
package ge.yet.game.checkers.engine.draughts


import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The usage example from README.md, kept compiling and passing. */
class ReadmeExampleTest {
    @Test
    fun example() {
        val game = Game(Rules.POLISH) // or Rules.RUSSIAN
        game.play("c3-d4") // algebraic...
        game.play("23-19") // ...or numeric (1 = a1, 32 = h8)
        println(game.legalMoves()) // [d4:f6]: capturing is compulsory

        val engine = Engine(Rules.POLISH).setTimeLimitMillis(1000)
        val reply = engine.bestMove(game, Engine.Level.INTERMEDIATE)!!
        game.play(reply)

        val result = game.result() // ONGOING, or winner + reason
        println(game.position().toFen()) // W:W...:B... as in pydraughts / lidraughts
        val p = Position.parse("W:WKa1:Bc3,f4") // FEN or short "w:Ka1:c3,f4"
        println(Rules.POLISH.legalMoves(p)) // [a1:e5:g3, a1:e5:h2]

        assertEquals("[d4:f6]", Game(Rules.POLISH, game.positions()[2]).legalMoves().toString())
        assertTrue(reply.isCapture())
        assertFalse(result.isOver())
        assertEquals("[a1:e5:g3, a1:e5:h2]", Rules.POLISH.legalMoves(p).toString())
    }
}
