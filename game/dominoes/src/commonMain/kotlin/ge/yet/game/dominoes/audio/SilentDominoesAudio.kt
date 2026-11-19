package ge.yet.game.dominoes.audio

import dev.zacsweers.metro.Inject

/** Plays nothing, until the adapter over the session audio replaces it. */
@Inject
internal class SilentDominoesAudio : DominoesAudioPlayer {
    override fun start() = Unit
    override fun onSelect() = Unit
    override fun onPlay() = Unit
    override fun onDraw() = Unit
    override fun onPass() = Unit
    override fun onIllegal() = Unit
    override fun onDomino() = Unit
    override fun onRoundPoints(toPlayer: Boolean) = Unit
    override fun onBlock() = Unit
    override fun onMatchWin() = Unit
    override fun onMatchLoss() = Unit
    override fun onNewBest() = Unit
    override fun setTension(level: Float) = Unit
    override suspend fun onAiThinking(thinking: Boolean) = Unit
}
