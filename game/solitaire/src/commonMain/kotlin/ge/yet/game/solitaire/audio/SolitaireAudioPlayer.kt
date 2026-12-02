package ge.yet.game.solitaire.audio

/**
 * The store's semantic sound seam: one call for each row of the brief's "Sound moments", plus
 * the music's tension. The store never names SFX or DSP commands; the adapter maps these calls
 * to the session's audio program. The composer replaces the program, not this seam.
 */
internal interface SolitaireAudioPlayer {
    /** Starts the table music (once per session). */
    fun start()

    /** A new deal or a replay: the riffle, then seven flicks. */
    fun onNewDeal()

    fun onStockTurn()

    /** Cards moved on the tableau (or back from a foundation). */
    fun onMove()

    /** A card landed on its foundation. */
    fun onFoundation()

    /** A tableau card turned face up. */
    fun onReveal()

    fun onRecycle()

    fun onRefused()

    /** A King completed its suit. */
    fun onSuitComplete()

    /** Step [index] (0-based) of the automatic finish: rising flicks, +1 semitone each, capped at 12. */
    fun onFinishStep(index: Int)

    fun onWin()

    /** The music's tension, 0..1 ([SolitaireTension]). */
    fun setTension(level: Float)
}
