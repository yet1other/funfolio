package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.AudioCommandRejection
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.AudioDuration
import ge.yet.game.miniapp.audio.AudioProgram
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.testing.AudioTestControlValue
import ge.yet.game.miniapp.audio.testing.AudioTestRenderRequest
import ge.yet.game.miniapp.audio.testing.AudioTestRenderResult
import ge.yet.game.miniapp.audio.testing.AudioTestSfxTrigger
import ge.yet.game.miniapp.audio.testing.ExperimentalMiniAppAudioTestingApi
import ge.yet.game.miniapp.audio.testing.MiniAppAudioTestRenderer
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalMiniAppAudioTestingApi::class)
class PokerAudioTest {
    private class RecordingAudio(var accept: Boolean = true) : MiniAppAudio {
        val commands = mutableListOf<String>()
        val controls = mutableListOf<Pair<String, Float>>()
        private fun result() = if (accept) AudioCommandResult.Accepted else AudioCommandResult.Rejected(AudioCommandRejection.PLAYBACK_SUPPRESSED)

        override fun playMusic(program: AudioProgram): AudioCommandResult = result().also { commands += "music" }
        override fun stopMusic(fadeOut: AudioDuration): AudioCommandResult = result().also { commands += "stop" }
        override fun playSfx(program: AudioProgram, name: SfxName): AudioCommandResult = result().also { commands += name.value }
        override fun setControl(name: AudioControlName, value: Float): AudioCommandResult = result().also { commands += name.value; controls += name.value to value }
    }

    @Test
    fun theProgramDeclaresEverySfxTheThreeLayersAndTheControls() {
        assertEquals(PokerAudio.allSfx.map { it.value }.toSet(), PokerProgram.soundEffects.map { it.name.value }.toSet())
        assertEquals(PokerAudio.allSfx.size, PokerAudio.allSfx.toSet().size)
        assertEquals(setOf("poker_pad", "poker_bass", "poker_bell"), PokerProgram.musicTracks.map { it.name.value }.toSet())
        assertEquals(listOf(PokerAudio.Tension, PokerAudio.Presence, PokerAudio.Backdrop), PokerProgram.controls.map { it.name })
        assertEquals(PokerTension.BETWEEN_HANDS, PokerProgram.controls[0].default)
        assertEquals(1f, PokerProgram.controls[1].default)
        assertEquals(1f, PokerProgram.controls[2].default)
        assertEquals(70f, PokerProgram.tempo.bpm)
    }

    @Test
    fun everyScoreNoteIsInAMinor() {
        (PokerScore.PAD + PokerScore.BASS + PokerScore.BELL).forEach { midi ->
            assertTrue(midi % 12 in PokerScore.PITCH_CLASSES, "MIDI $midi is outside A minor")
        }
    }

    @Test
    fun theProgramCompilesAndEverySfxRenders() {
        PokerAudio.allSfx.forEach { name ->
            val result = MiniAppAudioTestRenderer.render(
                PokerProgram,
                AudioTestRenderRequest(sampleRate = 24_000, frameCount = 24_000, includeMusic = false, sfxTriggers = listOf(AudioTestSfxTrigger(name, 0))),
            )
            val pcm = assertIs<AudioTestRenderResult.Success>(result, name.value).pcm
            assertTrue(pcm.peak > 0f && pcm.peak.isFinite(), "${name.value} sounds")
        }
    }

    @Test
    fun theMusicDropsWhileYouAct() {
        fun level(backdrop: Float): Double {
            val result = MiniAppAudioTestRenderer.render(
                PokerProgram,
                AudioTestRenderRequest(
                    sampleRate = 24_000,
                    frameCount = 24_000 * 6,
                    controls = listOf(AudioTestControlValue(PokerAudio.Tension, 0.3f), AudioTestControlValue(PokerAudio.Backdrop, backdrop)),
                ),
            )
            return assertIs<AudioTestRenderResult.Success>(result).pcm.rms
        }
        val full = level(1f)
        val acting = level(0f)
        assertTrue(full > 0.0)
        // -3 dB in amplitude: 0.708 of the level, within the reverb's slack.
        assertTrue(acting / full in 0.62..0.80, "ratio ${acting / full}")
    }

    @Test
    fun theAdapterMapsEachMomentToItsSfx() {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.start()
        adapter.start()
        adapter.onDealCard()
        adapter.onCheck()
        adapter.onCall(20)
        adapter.onBet(200)
        adapter.onRaise(900)
        adapter.onAllIn()
        adapter.onFold()
        adapter.onCardFlip()
        adapter.onPotWon(toYou = true)
        adapter.onPotWon(toYou = false)
        adapter.onInvalidRaise()
        adapter.onBust()
        adapter.onTableWon()
        assertEquals(
            listOf(
                "music", "poker_deal", "poker_check", "poker_chips_1", "poker_chips_2", "poker_raise_3", "poker_all_in",
                "poker_fold", "poker_flip", "poker_pot_you", "poker_pot_ai", "poker_invalid_raise", "poker_bust", "poker_table_won",
            ),
            audio.commands,
        )
    }

    @Test
    fun controlsAreSentOnlyWhenTheyChangeAndRetriedAfterARejection() {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.setTension(0.2f)
        adapter.setTension(0.2f)
        adapter.onYouToAct(true)
        adapter.onYouToAct(true)
        adapter.onYouToAct(false)
        audio.accept = false
        adapter.setTension(0.3f)
        audio.accept = true
        adapter.setTension(0.3f)
        adapter.setTension(4f)
        assertEquals(
            listOf("tension" to 0.2f, "backdrop" to 0f, "backdrop" to 1f, "tension" to 0.3f, "tension" to 0.3f, "tension" to 1f),
            audio.controls,
        )
    }

    @Test
    fun thinkingFadesThePresenceInSteps() = runTest {
        val audio = RecordingAudio()
        val adapter = PokerAudioAdapter(audio)
        adapter.onAiThinking(true)
        val steps = audio.controls.filter { it.first == "presence" }.map { it.second }
        assertEquals(8, steps.size)
        assertEquals(0f, steps.last())
        assertTrue(steps.zipWithNext().all { (a, b) -> b < a })
        adapter.onAiThinking(true)
        assertEquals(8, audio.commands.size, "no change, nothing sent")
        adapter.onAiThinking(false)
        assertEquals(1f, audio.controls.last().second)
    }
}
