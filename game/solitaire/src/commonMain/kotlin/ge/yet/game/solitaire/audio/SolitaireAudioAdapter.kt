package ge.yet.game.solitaire.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/**
 * Maps the store's semantic sound calls to [SolitaireAudio.program] through the session-bound
 * [MiniAppAudio]. Rejected commands are dropped; host visibility, settings and teardown own
 * suppression. The placeholder program has one finish-step sound; the composer's program will
 * pitch each step (+1 semitone, capped at 12) from the step index this seam passes.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class SolitaireAudioAdapter(private val audio: MiniAppAudio) : SolitaireAudioPlayer {
    private val session = SessionAudioProgram(audio, SolitaireAudio.program)
    private var tension = Float.NaN

    override fun start() = session.start()
    override fun onNewDeal() = play(SolitaireAudio.NewDeal)
    override fun onStockTurn() = play(SolitaireAudio.StockTurn)
    override fun onMove() = play(SolitaireAudio.Move)
    override fun onFoundation() = play(SolitaireAudio.Foundation)
    override fun onReveal() = play(SolitaireAudio.Reveal)
    override fun onRecycle() = play(SolitaireAudio.Recycle)
    override fun onRefused() = play(SolitaireAudio.Refused)
    override fun onSuitComplete() = play(SolitaireAudio.SuitComplete)
    override fun onFinishStep(index: Int) = play(SolitaireAudio.FinishStep)
    override fun onWin() = play(SolitaireAudio.Win)

    /** Sends only a changed level; a rejected one (music suppressed) is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value == tension) return
        if (audio.setControl(SolitaireAudio.Tension, value) == AudioCommandResult.Accepted) tension = value
    }

    private fun play(name: SfxName) = session.playSfx(name)
}
