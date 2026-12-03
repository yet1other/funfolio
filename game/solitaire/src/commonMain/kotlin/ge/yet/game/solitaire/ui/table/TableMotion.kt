package ge.yet.game.solitaire.ui.table

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MotionToken
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.motion.ReducedMotionFallback
import kotlin.math.PI
import kotlin.math.sin

/**
 * The id of the last one-shot event the screen played, kept in saveable state: the store keeps
 * its last events until the next action, so a recreated screen would otherwise play them again.
 */
@Stable
internal class PlayedEvents(private var played: Long) {
    /** The [events] not seen before (nor marked played by the store), which marks them played. */
    fun claim(events: List<SolitaireVisualEvent>, storePlayed: Long): List<SolitaireVisualEvent> {
        val fresh = events.filter { it.id > played && it.id > storePlayed }
        events.lastOrNull()?.let { played = maxOf(played, it.id) }
        return fresh
    }

    companion object {
        val Saver: Saver<PlayedEvents, Long> = Saver(save = { it.played }, restore = { PlayedEvents(it) })
    }
}

/** The events to animate now: each one is returned for one action only, never for a replay. */
@Composable
internal fun rememberFreshEvents(events: List<SolitaireVisualEvent>, storePlayed: Long): List<SolitaireVisualEvent> {
    val played = rememberSaveable(saver = PlayedEvents.Saver) { PlayedEvents(0) }
    return remember(events.lastOrNull()?.id) { played.claim(events, storePlayed) }
}

/** One card on its way from where it was to where it lies now. Positions are dp. */
internal class Flight(
    val card: Card,
    val from: Offset,
    val to: Offset,
    val fromFaceUp: Boolean,
    val toFaceUp: Boolean,
    val delay: Int,
    val duration: Int,
    val easing: Easing,
    /** Reduced motion: the card fades in at its place. */
    val fade: Boolean,
    /** The card changes pile; a card that only shifts in its column is drawn under those. */
    val changesPile: Boolean,
) {
    /** Set on the first frame, so the flight starts when it is first seen. */
    var start = NOT_STARTED

    fun progress(now: Long): Float = if (start == NOT_STARTED) 0f else ((now - start - delay).toFloat() / duration).coerceIn(0f, 1f)

    fun position(now: Long): Offset {
        if (fade) return to
        val t = easing.transform(progress(now))
        return Offset(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
    }
}

/** A one-shot effect in place, timed by the table's frame clock. */
internal class Pulse(val delay: Int, val duration: Int) {
    var start = NOT_STARTED

    /** 0..1 while it plays, null before and after. */
    fun progress(now: Long): Float? {
        if (start == NOT_STARTED) return null
        val t = (now - start - delay).toFloat() / duration
        return if (t < 0f || t >= 1f) null else t
    }

    fun isOver(now: Long): Boolean = start != NOT_STARTED && now - start >= delay + duration
}

private const val NOT_STARTED = Long.MIN_VALUE

/**
 * Everything that moves on the table, on one frame clock that runs only while something moves.
 * A change of game slides each card from where it was to where it is, so a move, an undo, a
 * turn of the stock and the automatic finish (whose flights overlap) share one path. A new deal,
 * a new size and a recreated screen show the settled table at once.
 */
@Stable
internal class TableMotion {
    private var layout: TableLayout? = null
    private val flying = BooleanArray(Card.DECK_SIZE)
    private val flights = ArrayList<Flight>()

    /** Where the released cards of a drag were let go (dp): their flight starts there. */
    private val released = HashMap<Card, Offset>()

    private var generation by mutableIntStateOf(0)
    private var now by mutableLongStateOf(0L)

    /** The source held by the finger and how far it has moved (px). */
    var dragged by mutableStateOf<CardSource?>(null)
        private set
    var dragBy by mutableStateOf(Offset.Zero)

    /** The foundations' presses (a completed suit) and stamps (the win). */
    private val presses = arrayOfNulls<Pulse>(Suit.entries.size)
    private val stamps = arrayOfNulls<Pulse>(Suit.entries.size)
    private var shake: Pulse? = null
    private var flash: Pulse? = null
    var refused: Card? = null
        private set

    /** Reading it in a draw lambda redraws on every frame of the clock. */
    val frame: Long get() = now

    fun isFlying(card: Card): Boolean = flying[card.code]

    /** The flights in drawing order. */
    fun flights(): List<Flight> = flights

    fun startDrag(source: CardSource) {
        dragBy = Offset.Zero
        dragged = source
    }

    /** Lets the dragged cards go at [positions]; the next [sync] slides them to their place. */
    fun release(positions: Map<Card, Offset>) {
        released.putAll(positions)
        dragged = null
        dragBy = Offset.Zero
    }

    /** Takes the table as composed now. Call it from a `SideEffect`: it runs before the frame is drawn. */
    fun sync(next: TableLayout, fresh: List<SolitaireVisualEvent>, reduced: Boolean) {
        val previous = layout
        layout = next
        if (previous == null) return
        if (previous === next) {
            returnReleased(next, reduced)
            return
        }
        val played = previous.game !== next.game && fresh.isNotEmpty() && fresh.none { it is SolitaireVisualEvent.Dealt }
        if (played && previous.geometry == next.geometry) slide(previous, next, reduced) else clearFlights()
        released.clear()
        if (flights.isNotEmpty()) generation++
    }

    private fun clearFlights() {
        flights.clear()
        flying.fill(false)
    }

    private fun slide(previous: TableLayout, next: TableLayout, reduced: Boolean) {
        val moved = ArrayList<Flight>()
        var stagger = 0
        for (code in drawingOrder(next)) {
            val card = Card.fromCode(code)
            val pile = next.pileOf(code)
            val changesPile = pile != previous.pileOf(code)
            val current = released[card] ?: flights.firstOrNull { it.card == card }?.position(now) ?: previous.positionOf(code)
            val to = next.positionOf(code)
            val flips = previous.isFaceUp(code) != next.isFaceUp(code)
            if (!changesPile && !flips && current == to) continue
            // A whole pile turned over (a recycle) only shows the cards that were, or are, on top.
            if (!previous.isVisible(code) && !next.isVisible(code)) continue
            if (reduced && !changesPile) continue
            val toFoundation = pile in TableLayout.FIRST_FOUNDATION_PILE until TableLayout.FIRST_COLUMN_PILE
            val inPlace = !changesPile && flips
            val token = when {
                inPlace -> MotionTokens.Tap
                toFoundation && changesPile -> MotionTokens.Drop
                else -> MotionTokens.Snap
            }
            moved += Flight(
                card = card,
                from = current,
                to = to,
                fromFaceUp = previous.isFaceUp(code),
                toFaceUp = next.isFaceUp(code),
                // A revealed card turns as the run above it leaves; a run's cards follow each other.
                delay = when {
                    reduced -> 0
                    inPlace && next.isFaceUp(code) -> REVEAL_DELAY_MILLIS
                    changesPile -> RUN_STAGGER_MILLIS * stagger++
                    else -> 0
                },
                duration = token.millis(reduced),
                easing = if (reduced || inPlace) LinearEasing else FunfolioEasing.Snap,
                fade = reduced,
                changesPile = changesPile,
            )
        }
        // Flights of earlier steps of the finish go on unless their card moved again.
        flights.removeAll { old -> moved.any { it.card == old.card } || next.positionOf(old.card.code) != old.to }
        flights += moved
        flights.sortWith(compareBy<Flight> { it.changesPile })
        flying.fill(false)
        flights.forEach { flying[it.card.code] = true }
    }

    private fun returnReleased(next: TableLayout, reduced: Boolean) {
        if (released.isEmpty()) return
        if (!reduced) {
            for ((card, from) in released) {
                flights.removeAll { it.card == card }
                flights += Flight(
                    card, from, next.positionOf(card.code), fromFaceUp = true, toFaceUp = true, delay = 0,
                    duration = MotionTokens.Snap.durationMillis, easing = FunfolioEasing.Snap, fade = false, changesPile = true,
                )
                flying[card.code] = true
            }
            generation++
        }
        released.clear()
    }

    /** The in-place effects of [fresh] (brief, "Feedback and rewards"); none in reduced motion. */
    fun play(fresh: List<SolitaireVisualEvent>, reduced: Boolean) {
        if (reduced) return
        for (event in fresh) {
            when (event) {
                is SolitaireVisualEvent.SuitComplete ->
                    presses[event.suit.ordinal] = Pulse(MotionTokens.Drop.durationMillis, MotionTokens.Merge.durationMillis)
                is SolitaireVisualEvent.Refused -> {
                    refused = event.card
                    shake = Pulse(0, 2 * MotionTokens.Tap.durationMillis)
                    flash = Pulse(0, 2 * MotionTokens.Tap.durationMillis + MotionTokens.Merge.durationMillis)
                }
                is SolitaireVisualEvent.Won -> for (suit in Suit.entries) {
                    stamps[suit.ordinal] = Pulse(STAMP_STAGGER_MILLIS * suit.ordinal, MotionTokens.Merge.durationMillis * 2)
                }
                else -> Unit
            }
        }
        generation++
    }

    /** The sideways offset of the refused card: 3 dp twice, `tap` 80 each. */
    fun shakeDp(now: Long): Float = shake?.progress(now)?.let { sin(it * 4f * PI.toFloat()) * SHAKE_DP } ?: 0f

    /** The refused outline's alpha: one flash. */
    fun flashAlpha(now: Long): Float = flash?.progress(now)?.let { 1f - it * it } ?: 0f

    fun press(suit: Suit, now: Long): Float? = presses[suit.ordinal]?.progress(now)
    fun stamp(suit: Suit, now: Long): Float? = stamps[suit.ordinal]?.progress(now)

    private fun tick(time: Long): Boolean {
        for (flight in flights) if (flight.start == NOT_STARTED) flight.start = time
        val pulses = presses.asList() + stamps.asList() + shake + flash
        for (pulse in pulses) if (pulse != null && pulse.start == NOT_STARTED) pulse.start = time
        flights.removeAll { flight ->
            (flight.progress(time) >= 1f).also { if (it) flying[flight.card.code] = false }
        }
        now = time
        return flights.isNotEmpty() || pulses.any { it != null && !it.isOver(time) }
    }

    @Composable
    fun RunClock() {
        LaunchedEffect(generation) {
            if (generation == 0) return@LaunchedEffect
            do { val more = withFrameMillis(::tick) } while (more)
        }
    }

    /** The codes of the cards from the bottom of each pile up: the waste, the foundations, the columns, the stock. */
    private fun drawingOrder(layout: TableLayout): List<Int> = buildList(Card.DECK_SIZE) {
        val game = layout.game
        game.waste.forEach { add(it.code) }
        for (suit in Suit.entries) for (rank in 1..game.foundations[suit.ordinal]) add(Card(suit, rank).code)
        game.columns.forEach { column ->
            column.faceDown.forEach { add(it.code) }
            column.faceUp.forEach { add(it.code) }
        }
        game.stock.asReversed().forEach { add(it.code) }
    }

    private companion object {
        const val RUN_STAGGER_MILLIS = 30
        const val REVEAL_DELAY_MILLIS = 100
        const val STAMP_STAGGER_MILLIS = 80
        const val SHAKE_DP = 3f
    }
}

private fun MotionToken.millis(reduced: Boolean): Int {
    val fallback = reduced.takeIf { it }?.let { this.reduced as? ReducedMotionFallback.Fade }
    return fallback?.durationMillis ?: durationMillis
}
