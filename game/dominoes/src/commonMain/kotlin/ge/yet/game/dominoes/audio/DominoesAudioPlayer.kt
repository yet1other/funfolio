package ge.yet.game.dominoes.audio

/**
 * The semantic sound seam: the store reports what happened at the table and never handles SFX
 * names or DSP commands. The composer replaces the program behind it; this interface stays
 * stable.
 */
internal interface DominoesAudioPlayer {
    /** The session's table music starts (called once the match is loaded). */
    fun start()

    /** The player lifted a hand tile. */
    fun onSelect()

    /** A tile went to the table (any seat). */
    fun onPlay()

    /** A tile was drawn from the boneyard (any seat). */
    fun onDraw()

    /** A seat passed. */
    fun onPass()

    /** A play on a wrong end, or a tile that fits no end, was refused. */
    fun onIllegal()

    /** A seat emptied its hand. */
    fun onDomino()

    /** A round scored: [toPlayer] when the player won the points. */
    fun onRoundPoints(toPlayer: Boolean)

    /** The round blocked. */
    fun onBlock()

    /** The player won the match. */
    fun onMatchWin()

    /** An AI won the match. */
    fun onMatchLoss()

    /** An AI level was beaten for the first time. */
    fun onNewBest()

    /** The table's tension in 0..1 (see `DominoesTension`); called when the table changes. */
    fun setTension(level: Float)

    /**
     * An AI started ([thinking] true) or stopped thinking. The music thins out while it thinks.
     * The call suspends while the change fades in; the caller runs it in its own scope and
     * cancels it when a newer call replaces it.
     */
    suspend fun onAiThinking(thinking: Boolean)
}
