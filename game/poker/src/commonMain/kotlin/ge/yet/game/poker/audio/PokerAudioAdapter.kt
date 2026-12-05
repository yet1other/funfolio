package ge.yet.game.poker.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import kotlinx.coroutines.delay

/**
 * Maps the store's semantic events to [PokerProgram] through the session-bound [MiniAppAudio].
 * Deals, folds, flips and chip sounds walk through their seeded variants, so the same sound never
 * plays twice in a row. Rejected commands are dropped; host visibility, settings and teardown own
 * suppression.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class PokerAudioAdapter(private val audio: MiniAppAudio) : PokerAudioPlayer {
    private val session = SessionAudioProgram(audio, PokerProgram)
    private var tension = Float.NaN
    private var backdrop = Float.NaN
    private var presence = 1f
    private var deals = 0
    private var folds = 0
    private var flips = 0
    private var chipPlays = 0

    override fun start() = session.start()
    override fun onDealCard() = play(PokerAudio.dealVariant(deals++))
    override fun onCheck() = play(PokerAudio.Check)
    override fun onCall(chips: Int) = play(PokerAudio.chips(chips, chipPlays++))
    override fun onBet(chips: Int) = play(PokerAudio.chips(chips, chipPlays++))
    override fun onRaise(chips: Int) = play(PokerAudio.raise(chips, chipPlays++))
    override fun onAllIn() = play(PokerAudio.AllIn)
    override fun onFold() = play(PokerAudio.foldVariant(folds++))
    override fun onCardFlip() = play(PokerAudio.flipVariant(flips++))
    override fun onPotWon(toYou: Boolean) = play(if (toYou) PokerAudio.PotToYou else PokerAudio.PotToAi)
    override fun onInvalidRaise() = play(PokerAudio.InvalidRaise)
    override fun onBust() = play(PokerAudio.Bust)
    override fun onTableWon() = play(PokerAudio.TableWon)

    /** Sends only a change; a rejected one (music suppressed) is sent again on the next change. */
    override fun onYouToAct(toAct: Boolean) {
        val value = if (toAct) 0f else 1f
        if (value != backdrop && accepted(PokerAudio.Backdrop, value)) backdrop = value
    }

    /** Sends only a changed level; a rejected one is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value != tension && accepted(PokerAudio.Tension, value)) tension = value
    }

    /**
     * Fades [PokerAudio.Presence] in [PRESENCE_STEPS] steps: one jump would click on a sounding
     * note. A rejected step stops the fade; the store sends the state again when shown.
     */
    override suspend fun onAiThinking(thinking: Boolean) {
        val target = if (thinking) 0f else 1f
        val from = presence
        if (from == target) return
        for (step in 1..PRESENCE_STEPS) {
            if (step > 1) delay(PRESENCE_STEP_MILLIS)
            val value = from + (target - from) * step / PRESENCE_STEPS
            if (!accepted(PokerAudio.Presence, value)) return
            presence = value
        }
    }

    private fun accepted(name: AudioControlName, value: Float) = audio.setControl(name, value) == AudioCommandResult.Accepted

    private fun play(name: SfxName) = session.playSfx(name)

    private companion object {
        const val PRESENCE_STEPS = 8
        const val PRESENCE_STEP_MILLIS = 30L
    }
}
