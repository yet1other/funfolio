package ge.yet.game.backgammon.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope

/**
 * Maps the store's semantic events to [BackgammonProgram] through the session-bound
 * [MiniAppAudio]. Rolls and moves walk through their seeded variants; rejected commands
 * are dropped; host visibility, settings and teardown own suppression.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class BackgammonAudioAdapter(private val audio: MiniAppAudio) : BackgammonAudioPlayer {
    private val session = SessionAudioProgram(audio, BackgammonProgram)
    private var rolls = 0
    private var moves = 0
    private var tension = Float.NaN

    override fun start() = session.start()
    override fun onRoll() = play(BackgammonAudio.rollVariant(rolls++))
    override fun onSelect() = play(BackgammonAudio.Select)
    override fun onMove() = play(BackgammonAudio.moveVariant(moves++))
    override fun onHit() = play(BackgammonAudio.Hit)
    override fun onEnter() = play(BackgammonAudio.Enter)
    override fun onBearOff() = play(BackgammonAudio.BearOff)
    override fun onIllegal() = play(BackgammonAudio.Illegal)
    override fun onNoMove() = play(BackgammonAudio.NoMove)
    override fun onWin(kind: BackgammonWinKind) = BackgammonAudio.win(kind).forEach(::play)
    override fun onLoss() = play(BackgammonAudio.Loss)
    override fun onNewBest() = play(BackgammonAudio.NewBest)

    /** Sends only a changed level; a rejected one (music suppressed) is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value == tension) return
        if (audio.setControl(BackgammonAudio.Tension, value) == AudioCommandResult.Accepted) tension = value
    }

    private fun play(name: SfxName) = session.playSfx(name)
}
