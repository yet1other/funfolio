package ge.yet.game.chess.audio

import dev.zacsweers.metro.Inject

/** No sound until the procedural program lands. */
@Inject
internal class SilentChessAudioPlayer : ChessAudioPlayer {
    override fun start() = Unit
    override fun onSelect() = Unit
    override fun onMove(capture: Boolean, castle: Boolean) = Unit
    override fun onPromote() = Unit
    override fun onCheck() = Unit
    override fun onBlocked() = Unit
    override fun onCheckmate() = Unit
    override fun onDraw() = Unit
    override fun onNewBest() = Unit
}
