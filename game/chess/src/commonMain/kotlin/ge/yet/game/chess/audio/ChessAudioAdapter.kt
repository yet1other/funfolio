package ge.yet.game.chess.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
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
internal class ChessAudioAdapter(audio: MiniAppAudio) : ChessAudioPlayer {
    private val session = SessionAudioProgram(audio, ChessProgram)

    override fun start() = session.start()
    override fun onSelect() = play(ChessAudio.Select)

    override fun onMove(capture: Boolean, castle: Boolean) {
        play(ChessAudio.Move)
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

    private fun play(name: SfxName) = session.playSfx(name)
}
