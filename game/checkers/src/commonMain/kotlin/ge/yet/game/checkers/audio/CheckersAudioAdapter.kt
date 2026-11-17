package ge.yet.game.checkers.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/** Maps the store's semantic events to [CheckersProgram]; rejected commands are dropped. */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class CheckersAudioAdapter(private val audio: MiniAppAudio) : CheckersAudioPlayer {
    private val session = SessionAudioProgram(audio, CheckersProgram)
    private var steps = 0
    private var tension = Float.NaN

    override fun start() = session.start()
    override fun onSelect() = play(CheckersAudio.Select)
    override fun onStep() = play(CheckersAudio.stepVariant(steps++))
    override fun onLanding(count: Int) = play(CheckersAudio.landing(count))
    override fun onHop() = play(CheckersAudio.Hop)
    override fun onBlocked() = play(CheckersAudio.Blocked)
    override fun onKing() = play(CheckersAudio.King)
    override fun onWin() = play(CheckersAudio.Win)
    override fun onLoss() = play(CheckersAudio.Loss)
    override fun onDraw() = play(CheckersAudio.Draw)
    override fun onNewBest() = play(CheckersAudio.Stamp)

    /** Sends only a changed level; a rejected one (music suppressed) is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value == tension) return
        if (audio.setControl(CheckersAudio.Intensity, value) == AudioCommandResult.Accepted) tension = value
    }

    private fun play(name: SfxName) = session.playSfx(name)
}
