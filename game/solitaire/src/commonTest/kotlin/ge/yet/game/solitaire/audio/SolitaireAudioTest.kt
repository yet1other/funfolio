package ge.yet.game.solitaire.audio

import ge.yet.game.miniapp.testkit.NoopMiniAppAudio
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.nearlyWon
import kotlin.test.Test
import kotlin.test.assertEquals

class SolitaireAudioTest {
    @Test
    fun theProgramDeclaresEveryTypedSfxAndTheTensionControl() {
        assertEquals(SolitaireAudio.allSfx.map { it.value }.toSet(), SolitaireAudio.program.soundEffects.map { it.name.value }.toSet())
        assertEquals(SolitaireAudio.allSfx.size, SolitaireAudio.allSfx.toSet().size)
        assertEquals(listOf(SolitaireAudio.Tension), SolitaireAudio.program.controls.map { it.name })
        assertEquals(60f, SolitaireAudio.program.tempo.bpm)
    }

    @Test
    fun theAdapterDropsRejectedCommands() {
        val adapter = SolitaireAudioAdapter(NoopMiniAppAudio)
        adapter.start()
        adapter.onNewDeal()
        adapter.onFinishStep(3)
        adapter.setTension(0.5f)
        adapter.onWin()
    }

    @Test
    fun tensionIsTheShareOnTheFoundationsInStepsOfFivePercent() {
        assertEquals(0f, SolitaireTension.of(SolitaireRules.newGame(1, DrawMode.DRAW_1)))
        // 43 of 52 cards home: 0.827 → 0.85.
        val near = nearlyWon()
        assertEquals(0.85f, SolitaireTension.of(near), 1e-6f)
        assertEquals(1f, SolitaireTension.of(near, finishing = true))
    }
}
