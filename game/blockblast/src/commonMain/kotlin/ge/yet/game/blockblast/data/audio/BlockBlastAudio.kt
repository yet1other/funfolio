package ge.yet.game.blockblast.data.audio

import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import ge.yet.game.blockblast.audio.BlockBlastAudio
import ge.yet.game.blockblast.domain.model.FeedbackType
import ge.yet.game.miniapp.audio.MiniAppAudio
import ge.yet.game.miniapp.audio.presets.SessionAudioProgram
import ge.yet.game.miniapp.metro.MiniAppSessionScope

internal interface BlockBlastAudioPlayer {
    fun start() = Unit
    fun playFeedback(type: FeedbackType)
    fun playPlace()
    fun playClear(lines: Int)
    fun playGameOver()
    fun playRevive()
    fun playNewBest()

    /** A piece is lifted from the tray. */
    fun playPickUp() = Unit

    /** The held piece now completes one more line; one ping per newly lit ruler tick. */
    fun playRulerLit() = Unit

    /** The piece could not land and returns to its slot. */
    fun playInvalidDrop() = Unit

    /** The clear emptied the whole board. */
    fun playBoardClear() = Unit

    /** A chain reached the XL tier (four or more). */
    fun playChainXl() = Unit
}

// Session-scoped (not by state — stateless — but by the graph identity test);
// scope lives here because Metro forbids scopes on @Binds declarations.
@SingleIn(MiniAppSessionScope::class)
internal class ProceduralBlockBlastAudioPlayer @Inject constructor(
    private val audio: MiniAppAudio,
) : BlockBlastAudioPlayer {
    private val sfx = SessionAudioProgram(audio, BlockBlastAudio.program)

    override fun start() {
        sfx.start()
    }

    override fun playFeedback(type: FeedbackType) {
        sfx.playSfx(BlockBlastAudio.voice(type))
    }

    override fun playPlace() {
        sfx.playSfx(BlockBlastAudio.Place)
    }

    override fun playClear(lines: Int) {
        BlockBlastAudio.clearChord(lines)?.let(sfx::playSfx)
    }

    override fun playPickUp() {
        sfx.playSfx(BlockBlastAudio.PickUp)
    }

    override fun playRulerLit() {
        sfx.playSfx(BlockBlastAudio.RulerLit)
    }

    override fun playInvalidDrop() {
        sfx.playSfx(BlockBlastAudio.InvalidDrop)
    }

    override fun playBoardClear() {
        sfx.playSfx(BlockBlastAudio.BoardClear)
    }

    override fun playChainXl() {
        sfx.playSfx(BlockBlastAudio.ChainXl)
    }

    override fun playGameOver() {
        sfx.playSfx(BlockBlastAudio.GameOver)
    }

    override fun playRevive() {
        sfx.playSfx(BlockBlastAudio.Revive)
    }

    override fun playNewBest() {
        sfx.playSfx(BlockBlastAudio.NewBest)
    }
}
