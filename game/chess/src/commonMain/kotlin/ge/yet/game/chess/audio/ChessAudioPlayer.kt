package ge.yet.game.chess.audio

/**
 * The semantic sound seam: the store reports what happened on the board and
 * never handles SFX names or DSP commands.
 */
internal interface ChessAudioPlayer {
    fun start()
    fun onSelect()
    fun onMove(capture: Boolean, castle: Boolean)
    fun onPromote()
    fun onCheck()
    fun onBlocked()
    fun onCheckmate()
    fun onDraw()
    fun onNewBest()

    /** The board's tension in 0..1 (see [ChessTension]); called when the position changes. */
    fun setTension(level: Float)
}
