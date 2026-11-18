package ge.yet.game.backgammon.audio

import ge.yet.game.backgammon.domain.model.BackgammonWinKind

/**
 * The semantic sound seam: the store reports what happened at the table and never
 * handles SFX names or DSP commands. The composer replaces the program behind it;
 * this interface stays stable.
 */
internal interface BackgammonAudioPlayer {
    /** The session's table music starts (called once the game is loaded). */
    fun start()

    /** Dice were rolled (either side, including the opening roll). */
    fun onRoll()

    /** The player picked up a checker. */
    fun onSelect()

    /** A checker moved from point to point without hitting. */
    fun onMove()

    /** A checker landed on a blot and sent it to the bar. */
    fun onHit()

    /** A checker entered from the bar (without hitting; a hitting entry reports [onHit]). */
    fun onEnter()

    /** A checker was borne off. */
    fun onBearOff()

    /** A move or drop was refused. */
    fun onIllegal()

    /** The roll has no legal move; the turn passes. */
    fun onNoMove()

    /** The player (or, in two-player mode, a side) won: single, gammon or backgammon. */
    fun onWin(kind: BackgammonWinKind)

    /** The player lost against the AI. */
    fun onLoss()

    /** An AI level was beaten for the first time. */
    fun onNewBest()

    /** The table's tension in 0..1 (see `BackgammonTension`); called when the position changes. */
    fun setTension(level: Float)

    /**
     * The AI started ([thinking] true) or stopped thinking. The music thins out while it
     * thinks. The call suspends while the change fades in; the caller runs it in its own
     * scope and cancels it when a newer call replaces it.
     */
    suspend fun onAiThinking(thinking: Boolean)
}
