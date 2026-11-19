package ge.yet.game.dominoes.audio

import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.LineEnd.LEFT
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestRenderResult
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.miniapp.audio.testing.MiniAppAudioTestRenderer
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class DominoesAudioTest {
    @Test
    fun theProgramDeclaresEveryTypedSfxAndBothControls() {
        assertEquals(DominoesAudio.allSfx.map { it.value }.toSet(), DominoesProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(DominoesAudio.allSfx.size, DominoesAudio.allSfx.toSet().size)
        assertEquals(listOf(DominoesAudio.Tension, DominoesAudio.Presence), DominoesProgram.controls.map { it.name })
        assertEquals(DominoesTension.DEAL, DominoesProgram.controls[0].default)
        assertEquals(1f, DominoesProgram.controls[1].default, "full music until an AI thinks")
        assertEquals(3, DominoesAudio.PlayVariants.size)
    }

    @Test
    fun everySfxCompilesAndSounds() {
        for (name in DominoesAudio.allSfx) {
            val result = MiniAppAudioTestRenderer.render(
                DominoesProgram,
                AudioTestRenderRequest(
                    sampleRate = 48_000,
                    frameCount = 24_000,
                    includeMusic = false,
                    sfxTriggers = listOf(AudioTestSfxTrigger(name, frameOffset = 0)),
                ),
            )
            val pcm = assertIs<AudioTestRenderResult.Success>(result, "$name").pcm
            val peak = pcm.left.maxOf { abs(it) }
            assertTrue(peak > 0.005f && peak <= 1f, "$name peak $peak")
        }
    }

    @Test
    fun theAdapterMapsEverySemanticEventToItsSfx() {
        val audio = RecordingMiniAppAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.start()
        adapter.start() // the music starts once
        repeat(3) { adapter.onPlay() }
        adapter.onSelect(); adapter.onDraw(); adapter.onPass(); adapter.onIllegal(); adapter.onDomino()
        adapter.onRoundPoints(toPlayer = true); adapter.onRoundPoints(toPlayer = false); adapter.onBlock()
        adapter.onMatchWin(); adapter.onMatchLoss(); adapter.onNewBest()
        assertEquals(1, audio.music)
        assertEquals(DominoesAudio.allSfx, audio.sfx)
        adapter.onPlay()
        assertEquals(DominoesAudio.PlayVariants[0], audio.sfx.last()) // the variants cycle
    }

    @Test
    fun onlyAChangedTensionIsSentAndARejectedOneIsSentAgain() {
        val audio = RecordingMiniAppAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.setTension(0.3f)
        adapter.setTension(0.3f)
        audio.reject = true
        adapter.setTension(0.4f)
        audio.reject = false
        adapter.setTension(0.4f)
        assertEquals(listOf(0.3f, 0.4f, 0.4f), audio.controls.map { it.second })
    }

    @Test
    fun thinkingFadesPresenceInStepsAndARejectionStopsTheFade() = runTest {
        val audio = RecordingMiniAppAudio()
        val adapter = DominoesAudioAdapter(audio)
        adapter.onAiThinking(true)
        val down = audio.controls.filter { it.first == DominoesAudio.Presence }.map { it.second }
        assertEquals(8, down.size)
        assertEquals(0f, down.last())
        assertTrue(down.zipWithNext().all { (a, b) -> b < a })
        adapter.onAiThinking(true)
        assertEquals(8, audio.controls.size) // already there
        audio.reject = true
        adapter.onAiThinking(false)
        assertEquals(9, audio.controls.size) // the first step was rejected: the fade stops
        audio.reject = false
        adapter.onAiThinking(false)
        assertEquals(1f, audio.controls.last().second)
    }

    @Test
    fun tensionIsLowAtTheDealAndRisesWithSmallHandsAnEmptyBoneyardAndANearWin() {
        val deal = DominoesTension.of(DominoesRules.newMatch(4, 3))
        assertEquals(DominoesTension.DEAL, deal)
        val bigHands = testRound(hands = listOf(List(5) { t(0, it) }, List(5) { t(1, it + 1) }), line = lineOf(t(6, 6) to RIGHT))
        val calm = DominoesTension.of(savedRecord(bigHands).match)
        assertEquals(DominoesTension.DEAL, calm)
        val oneTile = DominoesTension.of(savedRecord(bigHands.copy(hands = listOf(listOf(t(0, 1)), bigHands.hands[1]))).match)
        assertTrue(oneTile > calm)
        val emptyBoneyard = DominoesTension.of(savedRecord(bigHands.copy(boneyard = emptyList())).match)
        assertTrue(emptyBoneyard > calm)
        val near = DominoesTension.of(savedRecord(bigHands, scores = listOf(95, 10)).match)
        val far = DominoesTension.of(savedRecord(bigHands, scores = listOf(40, 10)).match)
        assertTrue(near > far)
        assertEquals(calm, far)
        for (value in listOf(deal, calm, oneTile, emptyBoneyard, near, far)) {
            assertEquals(0f, value * 20f - round(value * 20f), 1e-4f, "quantized to 0.05: $value")
            assertTrue(value in 0f..1f)
        }
    }

    @Test
    fun aFinishedRoundIsCalm() {
        val last = testRound(hands = listOf(listOf(t(3, 1)), listOf(t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val won = DominoesRules.apply(savedRecord(last).match, DominoesMove.Play(t(3, 1), LEFT))
        assertEquals(DominoesTension.FINISHED, DominoesTension.of(won))
    }

    private class RecordingMiniAppAudio : MiniAppAudio {
        var music = 0
        var reject = false
        val sfx = mutableListOf<SfxName>()
        val controls = mutableListOf<Pair<AudioControlName, Float>>()
        override fun playMusic(program: AudioProgram): AudioCommandResult { music++; return AudioCommandResult.Accepted }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = AudioCommandResult.Accepted
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult { sfx += name; return AudioCommandResult.Accepted }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult {
            controls += name to value
            return if (reject) AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED) else AudioCommandResult.Accepted
        }
    }
}
