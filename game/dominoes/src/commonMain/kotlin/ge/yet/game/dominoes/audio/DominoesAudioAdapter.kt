package ge.yet.game.dominoes.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import kotlinx.coroutines.delay

/**
 * Maps the store's semantic events to [DominoesProgram] through the session-bound
 * [MiniAppAudio]. Plays and draws walk through their seeded variants; rejected commands are dropped; host
 * visibility, settings and teardown own suppression.
 */
@Inject
@SingleIn(MiniAppSessionScope::class)
internal class DominoesAudioAdapter(private val audio: MiniAppAudio) : DominoesAudioPlayer {
    private val session = SessionAudioProgram(audio, DominoesProgram)
    private var plays = 0
    private var draws = 0
    private var tension = Float.NaN
    private var presence = 1f

    override fun start() = session.start()
    override fun onSelect() = play(DominoesAudio.Select)
    override fun onPlay() = play(DominoesAudio.playVariant(plays++))
    override fun onDraw() = play(DominoesAudio.drawVariant(draws++))
    override fun onPass() = play(DominoesAudio.Pass)
    override fun onIllegal() = play(DominoesAudio.Illegal)
    override fun onDomino() = play(DominoesAudio.Domino)
    override fun onRoundPoints(toPlayer: Boolean) = play(if (toPlayer) DominoesAudio.PointsToYou else DominoesAudio.PointsToAi)
    override fun onBlock() = play(DominoesAudio.Block)
    override fun onMatchWin() = play(DominoesAudio.MatchWin)
    override fun onMatchLoss() = play(DominoesAudio.MatchLoss)
    override fun onNewBest() = play(DominoesAudio.NewBest)

    /** Sends only a changed level; a rejected one (music suppressed) is sent again on the next change. */
    override fun setTension(level: Float) {
        val value = level.coerceIn(0f, 1f)
        if (value == tension) return
        if (audio.setControl(DominoesAudio.Tension, value) == AudioCommandResult.Accepted) tension = value
    }

    /**
     * Fades [DominoesAudio.Presence] in [PRESENCE_STEPS] steps: the engine applies a control at
     * once, so one jump would click on a sounding note. A rejected step (music suppressed) stops
     * the fade; the store sends the state again when the session is shown.
     */
    override suspend fun onAiThinking(thinking: Boolean) {
        val target = if (thinking) 0f else 1f
        val from = presence
        if (from == target) return
        for (step in 1..PRESENCE_STEPS) {
            if (step > 1) delay(PRESENCE_STEP_MILLIS)
            val value = from + (target - from) * step / PRESENCE_STEPS
            if (audio.setControl(DominoesAudio.Presence, value) != AudioCommandResult.Accepted) return
            presence = value
        }
    }

    private fun play(name: SfxName) = session.playSfx(name)

    private companion object {
        const val PRESENCE_STEPS = 8
        const val PRESENCE_STEP_MILLIS = 30L
    }
}
