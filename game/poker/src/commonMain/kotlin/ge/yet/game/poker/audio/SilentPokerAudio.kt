package ge.yet.game.poker.audio

import dev.zacsweers.metro.Inject

/** No sound yet: the program-backed adapter replaces it. */
@Inject
internal class SilentPokerAudio : PokerAudioPlayer {
    override fun start() = Unit
    override fun onDealCard() = Unit
    override fun onCheck() = Unit
    override fun onCall(chips: Int) = Unit
    override fun onBet(chips: Int) = Unit
    override fun onRaise(chips: Int) = Unit
    override fun onAllIn() = Unit
    override fun onFold() = Unit
    override fun onCardFlip() = Unit
    override fun onPotWon(toYou: Boolean) = Unit
    override fun onInvalidRaise() = Unit
    override fun onBust() = Unit
    override fun onTableWon() = Unit
    override fun onYouToAct(toAct: Boolean) = Unit
    override fun setTension(level: Float) = Unit
    override suspend fun onAiThinking(thinking: Boolean) = Unit
}
