package ge.yet.game.checkers.audio

import dev.zacsweers.metro.Inject

/** No sound until the procedural program lands. */
@Inject
internal class SilentCheckersAudioPlayer : CheckersAudioPlayer {
    override fun start() = Unit
    override fun onSelect() = Unit
    override fun onStep() = Unit
    override fun onLanding(count: Int) = Unit
    override fun onHop() = Unit
    override fun onBlocked() = Unit
    override fun onKing() = Unit
    override fun onWin() = Unit
    override fun onLoss() = Unit
    override fun onDraw() = Unit
    override fun onNewBest() = Unit
}
