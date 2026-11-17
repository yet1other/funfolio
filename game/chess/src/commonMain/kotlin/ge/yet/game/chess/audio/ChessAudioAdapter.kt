package ge.yet.game.chess.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/**
 * Maps the store's semantic events to [ChessProgram] through the session-bound
 * [MiniAppAudio]. Rejected commands are dropped; host visibility, settings and
 * teardown own suppression.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class ChessAudioAdapter(private val audio: MiniAppAudio) : ChessAudioPlayer {
    private val session = SessionAudioProgram(audio, ChessProgram)
    private var moves = 0
    private var tension = Float.NaN

    override fun start() = session.start()
    override fun onSelect() = play(ChessAudio.Select)

    override fun onMove(capture: Boolean, castle: Boolean) {
        play(ChessAudio.moveVariant(moves++))
        if (capture) play(ChessAudio.CaptureSlap)
        if (castle) play(ChessAudio.CastleRook)
    }

    override fun onPromote() = play(ChessAudio.Promote)
    override fun onCheck() = play(ChessAudio.Check)
    override fun onBlocked() = play(ChessAudio.Blocked)

    override fun onCheckmate() {
        play(ChessAudio.MateSweep)
        play(ChessAudio.MateBell)
    }

    override fun onDraw() = play(ChessAudio.Draw)
    override fun onNewBest() = play(ChessAudio.Stamp)

    /** Sends only a changed level; a rejected one (music suppressed) is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value == tension) return
        if (audio.setControl(ChessAudio.Intensity, value) == AudioCommandResult.Accepted) tension = value
    }

    private fun play(name: SfxName) = session.playSfx(name)
}
