package ge.yet.game.backgammon.audio

import dev.zacsweers.metro.Inject
import ge.yet.game.backgammon.domain.model.BackgammonWinKind

/** A silent player until the procedural program lands. */
@Inject
internal class SilentBackgammonAudio : BackgammonAudioPlayer {
    override fun start() = Unit
    override fun onRoll() = Unit
    override fun onSelect() = Unit
    override fun onMove() = Unit
    override fun onHit() = Unit
    override fun onEnter() = Unit
    override fun onBearOff() = Unit
    override fun onIllegal() = Unit
    override fun onNoMove() = Unit
    override fun onWin(kind: BackgammonWinKind) = Unit
    override fun onLoss() = Unit
    override fun onNewBest() = Unit
    override fun setTension(level: Float) = Unit
}
