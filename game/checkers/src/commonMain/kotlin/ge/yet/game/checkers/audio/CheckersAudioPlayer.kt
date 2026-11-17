package ge.yet.game.checkers.audio

/** The semantic sound seam: the store reports board events and never handles SFX names. */
internal interface CheckersAudioPlayer {
    fun start()
    fun onSelect()
    fun onStep()

    /** A landing was added to the stitch path; [count] is 1 for the first landing. */
    fun onLanding(count: Int)

    /** One jump of a capture sequence plays. */
    fun onHop()
    fun onBlocked()
    fun onKing()
    fun onWin()
    fun onLoss()
    fun onDraw()
    fun onNewBest()

    /** The board's tension in 0..1 (see [CheckersTension]); called when the position changes. */
    fun setTension(level: Float)
}
