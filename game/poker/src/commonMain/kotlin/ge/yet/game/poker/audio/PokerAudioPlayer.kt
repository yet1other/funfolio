package ge.yet.game.poker.audio

/**
 * The semantic sound seam (brief "Sound moments"): the store reports what happened at the
 * table and never handles SFX names or DSP commands. The composer replaces the program behind
 * it; this interface stays stable.
 */
internal interface PokerAudioPlayer {
    /** The table music ("Late lounge") starts; called once the table is loaded. */
    fun start()

    /** One card flies to a seat: called once per card, 60 ms apart, as the deal plays. */
    fun onDealCard()

    /** A seat checked: two soft knuckle taps. */
    fun onCheck()

    /** A seat called [chips]: clay tokens, more clicks for more chips. */
    fun onCall(chips: Int)

    /** A seat bet [chips] (nothing was bet before on this street). */
    fun onBet(chips: Int)

    /** A seat raised, putting in [chips]: the same tokens, a little firmer. */
    fun onRaise(chips: Int)

    /** A seat went all-in (called instead of [onCall], [onBet] or [onRaise]). */
    fun onAllIn()

    /** A seat folded: cards slid face down. */
    fun onFold()

    /** One community card flips: called once per card, 80 ms apart. */
    fun onCardFlip()

    /** A pot was won; [toYou] when you won (some of) it. */
    fun onPotWon(toYou: Boolean)

    /** A typed raise was refused: a muted low two-step. */
    fun onInvalidRaise()

    /** You ran out of chips. */
    fun onBust()

    /** You won the table. */
    fun onTableWon()

    /** You have to act ([toAct] true) or no longer have to: the music drops 3 dB while you act. */
    fun onYouToAct(toAct: Boolean)

    /** The table's tension in 0..1 (see [PokerTension]); called when the table changes. */
    fun setTension(level: Float)

    /**
     * An AI started ([thinking] true) or stopped thinking. The call suspends while the change
     * fades in; the caller runs it in its own scope and cancels it when a newer call replaces it.
     */
    suspend fun onAiThinking(thinking: Boolean)
}
