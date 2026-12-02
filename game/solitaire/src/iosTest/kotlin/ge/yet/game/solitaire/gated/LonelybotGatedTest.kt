// Contains a port of tests/no_cycle.rs from https://github.com/vuonghy2442/lonelybot at commit
// 41023bcd7cd9ea90bfbe9540d0220289b564e3fb (MIT; see LICENSE and NOTICE in the main source set's
// lonelybot directory). Modified: translated to Kotlin; `#[ignore]` becomes an environment gate.

package ge.yet.game.solitaire.gated

import ge.yet.game.solitaire.engine.lonelybot.Callback
import ge.yet.game.solitaire.engine.lonelybot.Control
import ge.yet.game.solitaire.engine.lonelybot.Encode
import ge.yet.game.solitaire.engine.lonelybot.FullPruner
import ge.yet.game.solitaire.engine.lonelybot.LonelybotGolden
import ge.yet.game.solitaire.engine.lonelybot.LonelybotGoldenTest
import ge.yet.game.solitaire.engine.lonelybot.MoveMask
import ge.yet.game.solitaire.engine.lonelybot.Solitaire
import ge.yet.game.solitaire.engine.lonelybot.TpTable
import ge.yet.game.solitaire.engine.lonelybot.ksShuffle
import ge.yet.game.solitaire.engine.lonelybot.traverse
import kotlin.test.Test
import kotlin.test.assertEquals

/** Gated lonelybot runs: `SOLITAIRE_FULL_GOLDEN=1` and `SOLITAIRE_NO_CYCLE=1`. */
class LonelybotGatedTest {
    /** Every row of the golden file, 2 × 1 000 Klondike-Solver seeds. */
    @Test
    fun fullGolden() {
        gatedEnv("SOLITAIRE_FULL_GOLDEN") ?: return
        for (drawStep in listOf(1, 3)) {
            for (row in LonelybotGolden.rows(drawStep)) LonelybotGoldenTest.assertGolden(row, drawStep)
        }
        println("GOLDEN all 2000 rows match")
    }

    private class CycleCallback : Callback<FullPruner> {
        val history = TpTable()

        override fun onWin(game: Solitaire): Control = Control.Ok

        override fun onMoveGen(moveList: MoveMask, encode: Encode): Control =
            if (!history.insert(encode)) Control.Halt else Control.Ok

        override fun onBacktrack(game: Solitaire, encode: Encode): Control {
            history.remove(encode)
            return Control.Ok
        }
    }

    @Test
    fun testNoCycle() {
        gatedEnv("SOLITAIRE_NO_CYCLE") ?: return
        val tp = TpTable()
        for (seed in 0 until 2) {
            tp.clear()
            val game = Solitaire.new(ksShuffle(seed), 3)
            assertEquals(Control.Ok, traverse(game, FullPruner(), tp, CycleCallback()))
        }
    }
}
