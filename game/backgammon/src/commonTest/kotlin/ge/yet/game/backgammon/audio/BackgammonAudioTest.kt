package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.savedRecord
import ge.yet.game.backgammon.testBoard
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackgammonAudioTest {
    @Test
    fun theProgramDeclaresEveryTypedSfxAndTheTensionControl() {
        assertEquals(BackgammonAudio.allSfx.map { it.value }.toSet(), BackgammonProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(listOf(BackgammonAudio.Tension), BackgammonProgram.controls.map { it.name })
        assertEquals(BackgammonTension.OPENING, BackgammonProgram.controls.single().default)
    }

    @Test
    fun theAdapterMapsEverySemanticEventToItsSfx() {
        val audio = RecordingMiniAppAudio()
        val adapter = BackgammonAudioAdapter(audio)
        adapter.start()
        adapter.onRoll(); adapter.onSelect(); adapter.onMove(); adapter.onHit(); adapter.onEnter(); adapter.onBearOff()
        adapter.onIllegal(); adapter.onNoMove(); adapter.onWin(BackgammonWinKind.GAMMON); adapter.onLoss(); adapter.onNewBest()
        assertEquals(1, audio.music)
        assertEquals(BackgammonAudio.allSfx, audio.sfx)
    }

    @Test
    fun onlyAChangedTensionIsSent() {
        val audio = RecordingMiniAppAudio()
        val adapter = BackgammonAudioAdapter(audio)
        adapter.setTension(0.3f)
        adapter.setTension(0.3f)
        adapter.setTension(0.4f)
        assertEquals(listOf(0.3f, 0.4f), audio.controls)
    }

    @Test
    fun tensionIsLowInTheOpeningAndRisesWithTheBarBlotsAndACloseRace() {
        val opening = BackgammonTension.of(savedRecord().game)
        assertEquals(BackgammonTension.OPENING, opening)
        val onBar = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(25 to 1, 13 to 14), black = mapOf(13 to 15))).game)
        assertTrue(onBar > opening)
        val blot = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(20 to 1, 6 to 14), black = mapOf(8 to 15))).game)
        assertTrue(blot > opening, "a White blot 3 pips in front of Black's checkers on White's 17")
        val closeRace = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(6 to 5), black = mapOf(6 to 5))).game)
        val wideRace = BackgammonTension.of(savedRecord(board = testBoard(white = mapOf(1 to 5), black = mapOf(6 to 5))).game)
        assertTrue(closeRace > wideRace)
        for (value in listOf(opening, onBar, blot, closeRace, wideRace)) {
            assertEquals(0f, (value * 20f) - kotlin.math.round(value * 20f), 1e-4f, "quantized to 0.05")
        }
    }

    @Test
    fun aFinishedGameIsCalm() {
        val last = savedRecord(board = testBoard(white = mapOf(1 to 1), black = mapOf(13 to 15)), dice = ge.yet.game.backgammon.domain.model.BackgammonDice(2, 1))
        val won = BackgammonRules.move(last.game, BackgammonRules.legalMoves(last.game).first())
        assertEquals(BackgammonTension.FINISHED, BackgammonTension.of(won))
        assertTrue(BackgammonBoard.STARTING.white.sum() == 15)
    }
}

private class RecordingMiniAppAudio : MiniAppAudio {
    var music = 0
    val sfx = mutableListOf<SfxName>()
    val controls = mutableListOf<Float>()
    override fun playMusic(program: AudioProgram): AudioCommandResult { music++; return AudioCommandResult.Accepted }
    override fun stopMusic(fadeOut: ge.yet.game.miniapp.audio.AudioDuration): AudioCommandResult = AudioCommandResult.Accepted
    override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name; return AudioCommandResult.Accepted }
    override fun setControl(name: AudioControlName, value: Float): AudioCommandResult { controls += value; return AudioCommandResult.Accepted }
}
