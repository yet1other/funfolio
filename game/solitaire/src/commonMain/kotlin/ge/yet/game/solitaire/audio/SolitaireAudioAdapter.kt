package ge.yet.game.solitaire.audio

import com.app.common.decompose.coroutineScope
import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.miniapp.audio.AudioCommandResult
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Maps the store's semantic sound calls to [SolitaireProgram] through the session-bound
 * [MiniAppAudio]. Stock turns and moves walk through their seeded variants, and each finish
 * step picks its pitched flick. Rejected commands are dropped; host visibility, settings and
 * teardown own suppression.
 *
 * The engine applies a control at once, so a large tension change (the automatic finish sets
 * 1, a new deal sets 0) is faded on [scope] in steps of at most [MAX_STEP], [STEP_MILLIS] apart;
 * one jump would click on a sounding layer. The same scope plays the deal's flicks after the
 * riffle, because one trigger has no internal delay.
 */
@SingleIn(MiniAppSessionScope::class)
internal class SolitaireAudioAdapter(
    private val audio: MiniAppAudio,
    private val scope: CoroutineScope,
) : SolitaireAudioPlayer {
    /** The session graph's constructor: fades and the deal flicks run on the session's main-thread lifecycle scope. */
    @Inject
    constructor(audio: MiniAppAudio, context: ComponentContext) : this(audio, context.coroutineScope())

    private val session = SessionAudioProgram(audio, SolitaireProgram)
    private var stockTurns = 0
    private var moves = 0

    /** The last level the engine accepted; NaN until the first. */
    private var tension = Float.NaN
    private var goal = Float.NaN
    private var fade: Job? = null
    private var dealFlicks: Job? = null

    override fun start() = session.start()
    /** The riffle now, the seven deal flicks as it ends. A later deal replaces pending flicks. */
    override fun onNewDeal() {
        play(SolitaireAudio.NewDeal)
        dealFlicks?.cancel()
        dealFlicks = scope.launch {
            delay(DEAL_FLICKS_DELAY_MILLIS)
            play(SolitaireAudio.DealFlicks)
        }
    }
    override fun onStockTurn() = play(SolitaireAudio.stockTurnVariant(stockTurns++))
    override fun onMove() = play(SolitaireAudio.moveVariant(moves++))
    override fun onFoundation() = play(SolitaireAudio.Foundation)
    override fun onReveal() = play(SolitaireAudio.Reveal)
    override fun onRecycle() = play(SolitaireAudio.Recycle)
    override fun onRefused() = play(SolitaireAudio.Refused)
    override fun onSuitComplete() = play(SolitaireAudio.SuitComplete)
    override fun onFinishStep(index: Int) = play(SolitaireAudio.finishStep(index))
    override fun onWin() = play(SolitaireAudio.Win)

    /**
     * Sends only a changed level. A small change (one 0.05 step of [SolitaireTension]) goes at
     * once, and so does the first level of the session; a larger change is faded. A rejected
     * level (music suppressed) stops the fade and is sent again on the next call.
     */
    override fun setTension(level: Float) {
        val target = level.coerceIn(0f, 1f)
        if (target == goal && fade?.isActive == true) return
        fade?.cancel()
        fade = null
        goal = target
        if (target == tension) return
        val from = tension
        if (from.isNaN() || abs(target - from) <= MAX_STEP + EPSILON) {
            send(target)
            return
        }
        val steps = ceil((abs(target - from) - EPSILON) / MAX_STEP).toInt()
        fade = scope.launch {
            for (step in 1..steps) {
                if (step > 1) delay(STEP_MILLIS)
                val value = if (step == steps) target else from + (target - from) * step / steps
                if (!send(value)) return@launch
            }
        }
    }

    private fun send(value: Float): Boolean {
        val accepted = audio.setControl(SolitaireAudio.Tension, value) == AudioCommandResult.Accepted
        if (accepted) tension = value
        return accepted
    }

    private fun play(name: SfxName) = session.playSfx(name)

    internal companion object {
        const val MAX_STEP = 0.05f
        const val STEP_MILLIS = 40L
        const val DEAL_FLICKS_DELAY_MILLIS = 430L
        private const val EPSILON = 1e-4f
    }
}
