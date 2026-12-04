package ge.yet.game.poker.ui.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStoreFactory
import ge.yet.game.poker.domain.model.PokerHand

/**
 * The id of the last one-shot table event the screen played, kept in saveable state. The store
 * keeps its last event until the next one, so a recreated screen (Android recreates the
 * Activity on a theme change) would otherwise play the last deal, win popup or flecks again
 * over the settled table.
 */
@Stable
internal class PlayedEvent(initial: Long) {
    private var played: Long = initial

    /** True the first time [id] is seen (and not already played by the store's count), which marks it played. */
    fun claim(id: Long, storePlayed: Long): Boolean {
        if (id == played || id <= storePlayed) {
            played = maxOf(played, id)
            return false
        }
        played = id
        return true
    }

    companion object {
        const val NONE = Long.MIN_VALUE
        val Saver: Saver<PlayedEvent, Long> = Saver(save = { it.played }, restore = { PlayedEvent(it) })
    }
}

/** The event to animate now: [event] the first time it is seen, null for a replay. */
@Composable
internal fun rememberFreshEvent(event: PokerVisualEvent?, storePlayed: Long): PokerVisualEvent? {
    val played = rememberSaveable(saver = PlayedEvent.Saver) { PlayedEvent(PlayedEvent.NONE) }
    return remember(event?.id) { event?.takeIf { played.claim(it.id, storePlayed) } }
}

/**
 * Where the parts of the table sit, in the screen's own pixels (relative to the screen's root),
 * for the flights, the popups and the tutorial's spotlights.
 */
@Stable
internal class BoardAnchors {
    var mat by mutableStateOf(Rect.Zero)
    var ledger by mutableStateOf(Rect.Zero)
    var community by mutableStateOf(Rect.Zero)
    var hole by mutableStateOf(Rect.Zero)
    var check by mutableStateOf(Rect.Zero)
    var raise by mutableStateOf(Rect.Zero)
    var slider by mutableStateOf(Rect.Zero)
    var halfPot by mutableStateOf(Rect.Zero)

    /** Each seat's plate; seat 0 is your plate. */
    val plates = mutableStateMapOf<Int, Rect>()

    /** Your two hole cards. */
    val holeCards = mutableStateMapOf<Int, Rect>()
}

/**
 * What the table holds back while an event plays: cards still in flight, community cards still
 * to flip, the ledger line still to be written, the pill being written, the refused value's
 * shake and the mat's punch. A new instance comes with each fresh event, already set for its
 * first frame, so nothing shows early; a replayed event gets the idle instance.
 */
@Stable
internal class BoardMotion(
    /** The deal's order of seats ([PokerVisualEvent.Dealt.seats]); empty when no deal plays. */
    val dealOrder: List<Int> = emptyList(),
) {
    /** Milliseconds since the deal began; [IDLE] when no deal plays. */
    var dealClock by mutableFloatStateOf(IDLE)

    /** The reduced-motion deal: every card fades in at once. */
    var dealAlpha by mutableFloatStateOf(1f)

    /** Community cards still flipping, by board index: 0 face down, 1 face up (an alpha with [flipFade]). */
    val flips = mutableStateMapOf<Int, Float>()
    var flipFade by mutableStateOf(false)

    /** The newest ledger line's write, 0 to 1. */
    var ledgerWrite by mutableFloatStateOf(1f)

    /** The seat whose pill is being written ("Check"), and how far. */
    var pillSeat by mutableIntStateOf(-1)
    var pillWrite by mutableFloatStateOf(1f)

    /** The refused raise value's shake, in dp. */
    var shake by mutableFloatStateOf(0f)

    /** The refused value's one flash of the refused colour (1 while it shows). */
    var flash by mutableFloatStateOf(0f)

    /** The XL punch, 0 to 1 (1 at rest). */
    var punch by mutableFloatStateOf(1f)

    /** Card [round] (0 or 1) of [seat] has landed (always, when no deal plays). */
    fun landed(seat: Int, round: Int): Boolean {
        if (dealClock >= IDLE) return true
        val index = dealOrder.indexOf(seat)
        if (index < 0) return true
        val card = round * dealOrder.size + index
        return dealClock >= card * PokerStoreFactory.DEAL_GAP_MILLIS + PokerStoreFactory.DEAL_CARD_MILLIS
    }

    companion object {
        const val IDLE = Float.MAX_VALUE

        /** The motion for a fresh [event] over [hand], set for its first frame. */
        fun of(event: PokerVisualEvent?, hand: PokerHand?, reducedMotion: Boolean): BoardMotion = when (event) {
            is PokerVisualEvent.Dealt -> BoardMotion(event.seats).apply {
                if (reducedMotion) dealAlpha = 0f else dealClock = 0f
            }
            is PokerVisualEvent.StreetDealt -> BoardMotion().apply {
                val size = hand?.board?.size ?: 0
                for (index in (size - event.cards.size).coerceAtLeast(0) until size) flips[index] = 0f
                flipFade = reducedMotion
            }
            is PokerVisualEvent.Acted -> BoardMotion().apply {
                if (hand != null && sweeps(hand)) ledgerWrite = 0f
                if (event.kind == ge.yet.game.poker.domain.model.ActionKind.CHECK) {
                    pillSeat = event.seat
                    pillWrite = if (reducedMotion) 1f else 0f
                }
            }
            is PokerVisualEvent.RaiseRefused -> BoardMotion().apply { flash = 1f }
            else -> BoardMotion()
        }
    }
}
