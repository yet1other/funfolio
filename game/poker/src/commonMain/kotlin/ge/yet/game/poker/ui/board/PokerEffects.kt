package ge.yet.game.poker.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStoreFactory
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.ui.common.chipsText
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.cards.PlayingCardPainter
import ge.yet.game.uikit.game.cards.drawCardBack
import ge.yet.game.uikit.game.popup.PlacedPopupLayout
import ge.yet.game.uikit.game.popup.PopupBias
import ge.yet.game.uikit.game.popup.PopupCoverLimitMillis
import ge.yet.game.uikit.game.popup.PopupFadedAlpha
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.uikit.game.popup.PopupTier
import ge.yet.game.uikit.motion.FunfolioEasing
import ge.yet.game.uikit.motion.MaxReducedFadeMillis
import ge.yet.game.uikit.motion.MotionToken
import ge.yet.game.uikit.motion.MotionTokens
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.Ivory
import ge.yet.game.uikit.theme.TabularFigures
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSand
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A win popup's words for one winner: "+120", "+480 · Flush", "+1 260". */
@Immutable
internal data class WinLabel(val seat: Int, val amount: Int, val text: String)

/** Words the effects layer shows, resolved by the caller from moko strings. */
@Immutable
internal data class EffectLabels(val wins: List<WinLabel>, val tableWon: String)

/** Chips moving across the table: the chip glyph and an amount on a pill. */
private data class ChipFlight(val from: Offset, val to: Offset, val text: String)

private data class TablePopup(val id: Long, val text: String, val tier: PopupTier, val anchor: Offset, val bias: PopupBias) {
    val key: String get() = "poker_popup_$id"
}

/**
 * Every row of the brief's "Feedback and rewards", over the whole table, in the screen's own
 * pixels ([anchors]):
 * - Deal: card backs fly from the mat centre, `snap` 160, 60 ms apart (fade 120, all at once).
 * - Check: the pill writes itself, `tap` 80 (instant).
 * - Call / Bet / Raise: a bet line with the chip glyph slides in front of the plate, `snap` 160 (fade 120).
 * - Street end: the bets slide into the ledger and its new line is written, `snap` 160 (fade 120);
 *   the street's cards flip, `tap` 80 each, 80 ms apart (fade 120).
 * - Invalid raise: the value shakes 3 dp twice, `tap` 80 × 2 (instant), and flashes once.
 * - Win a pot: the total slides to the winner, `drop` 180 (`merge` 220 for M, `combo` 600 for
 *   L; fade 120 / 150), then the tiered popup at the winner's plate (L with 16 flecks).
 * - Table won: 24 flecks, the mat punch 6 dp, `combo` 900 (fade 150, no punch), XL "Table won".
 * Popups go through the shared [PopupPlacer], bias Above the plate, and small ones fade to 40%
 * after 300 ms. [event] is already de-duplicated, so a recreated table plays nothing again.
 */
@Composable
internal fun PokerEffects(
    event: PokerVisualEvent?,
    hand: PokerHand?,
    anchors: BoardAnchors,
    motion: BoardMotion,
    colors: PokerColors,
    painter: PlayingCardPainter,
    labels: EffectLabels,
    reducedMotion: Boolean,
    punch: Animatable<Float, *>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val placer = remember { PopupPlacer() }
    val popups = remember { mutableStateListOf<TablePopup>() }
    val flecks = remember { ParticleField() }
    val flights = remember { mutableStateListOf<ChipFlight>() }
    var flightT by remember { mutableStateOf(1f) }
    var flightAlpha by remember { mutableStateOf(1f) }
    val currentHand by rememberUpdatedState(hand)
    val currentLabels by rememberUpdatedState(labels)
    val fleckColors = listOf(TerracottaBrand, colors.mark, if (colors.isDark) Ivory else WarmSand)

    suspend fun fly(list: List<ChipFlight>, token: MotionToken, durationMillis: Int = token.durationMillis) {
        if (list.isEmpty()) return
        flights.clear()
        flights.addAll(list)
        if (reducedMotion) {
            flightT = 1f
            animate(0f, 1f, animationSpec = token.spec(true, durationMillis)) { v, _ -> flightAlpha = v }
        } else {
            flightAlpha = 1f
            animate(0f, 1f, animationSpec = token.spec(false, durationMillis)) { v, _ -> flightT = v }
        }
        flights.clear()
    }

    fun plateCentre(seat: Int): Offset? = anchors.plates[seat]?.takeIf { it.width > 0f }?.center

    LaunchedEffect(event?.id, motion) {
        flights.clear()
        flightT = 1f
        flightAlpha = 1f
        // The table is measured on this frame; anchors are read on the next.
        if (event != null) withFrameMillis { }
        when (event) {
            is PokerVisualEvent.Dealt -> {
                if (reducedMotion) {
                    animate(0f, 1f, animationSpec = MotionTokens.Snap.spec(true)) { v, _ -> motion.dealAlpha = v }
                    return@LaunchedEffect
                }
                val cards = event.seats.size * 2
                val total = (cards - 1) * PokerStoreFactory.DEAL_GAP_MILLIS + PokerStoreFactory.DEAL_CARD_MILLIS
                val start = withFrameMillis { it }
                while (true) {
                    val elapsed = withFrameMillis { it } - start
                    motion.dealClock = elapsed.toFloat()
                    if (elapsed >= total) break
                }
                motion.dealClock = BoardMotion.IDLE
            }
            is PokerVisualEvent.Acted -> {
                if (event.kind == ActionKind.CHECK && !reducedMotion) {
                    animate(0f, 1f, animationSpec = MotionTokens.Tap.spec(false)) { v, _ -> motion.pillWrite = v }
                }
                val hand = currentHand
                val mat = anchors.mat
                if (event.amount > 0) {
                    plateCentre(event.seat)?.let { from ->
                        val to = from + (mat.center - from) * BET_LINE_REACH
                        fly(listOf(ChipFlight(from, to, chipsText(event.betTo))), MotionTokens.Snap)
                    }
                }
                // A street checked through writes no line (the ledger skips its 0).
                if (hand != null && sweeps(hand) && hand.ledger.last().amount > 0) {
                    val street = hand.ledger.last().street
                    val ledger = anchors.ledger.center
                    val sweep = streetBets(hand, street).mapNotNull { (seat, amount) ->
                        plateCentre(seat)?.let { ChipFlight(it + (mat.center - it) * BET_LINE_REACH, ledger, chipsText(amount)) }
                    }
                    fly(sweep, MotionTokens.Snap)
                    animate(0f, 1f, animationSpec = MotionTokens.Snap.spec(reducedMotion)) { v, _ -> motion.ledgerWrite = v }
                }
            }
            is PokerVisualEvent.StreetDealt -> {
                val indices = motion.flips.keys.sorted()
                if (reducedMotion) {
                    animate(0f, 1f, animationSpec = MotionTokens.Snap.spec(true)) { v, _ -> indices.forEach { motion.flips[it] = v } }
                } else {
                    coroutineScope {
                        indices.forEachIndexed { order, index ->
                            launch {
                                delay(order * PokerStoreFactory.FLIP_GAP_MILLIS)
                                animate(0f, 1f, animationSpec = tween(MotionTokens.Tap.durationMillis, easing = LinearEasing)) { v, _ -> motion.flips[index] = v }
                            }
                        }
                    }
                }
                indices.forEach { motion.flips.remove(it) }
            }
            is PokerVisualEvent.RaiseRefused -> {
                if (!reducedMotion) {
                    // Two shakes of 3 dp, `tap` 80 each.
                    animate(0f, 1f, animationSpec = tween(MotionTokens.Tap.durationMillis * 2, easing = LinearEasing)) { v, _ ->
                        motion.shake = SHAKE_DP * kotlin.math.sin(v * 4f * kotlin.math.PI.toFloat())
                    }
                    motion.shake = 0f
                } else {
                    delay(MotionTokens.Tap.durationMillis * 2L)
                }
                motion.flash = 0f
            }
            is PokerVisualEvent.HandWon -> {
                val token = when (event.tier) {
                    PokerVisualEvent.Tier.S -> MotionTokens.Drop
                    PokerVisualEvent.Tier.M -> MotionTokens.Merge
                    PokerVisualEvent.Tier.L -> MotionTokens.Combo
                }
                val duration = if (event.tier == PokerVisualEvent.Tier.L) L_COMBO_MILLIS else token.durationMillis
                val ledger = anchors.ledger.center
                val wins = currentLabels.wins
                fly(wins.mapNotNull { win -> plateCentre(win.seat)?.let { ChipFlight(ledger, it, chipsText(win.amount)) } }, token, duration)
                val tier = when (event.tier) {
                    PokerVisualEvent.Tier.S -> PopupTier.S
                    PokerVisualEvent.Tier.M -> PopupTier.M
                    PokerVisualEvent.Tier.L -> PopupTier.L
                }
                wins.forEachIndexed { index, win ->
                    val plate = anchors.plates[win.seat] ?: return@forEachIndexed
                    val at = Offset(plate.center.x, plate.top)
                    popups += TablePopup(event.id * 8 + index, win.text, tier, at, PopupBias.Above)
                    if (tier == PopupTier.L && !reducedMotion) {
                        withFrameMillis { now -> flecks.emit(plate.center, tier.particles, fleckColors, now, speedPx = 260f * density) }
                    }
                }
            }
            is PokerVisualEvent.TableWon -> {
                val mat = anchors.mat
                popups += TablePopup(event.id * 8 + 7, currentLabels.tableWon, PopupTier.XL, Offset(mat.center.x, mat.top + mat.height * 0.4f), PopupBias.Center)
                if (!reducedMotion) {
                    withFrameMillis { now -> flecks.emit(mat.center, PopupTier.XL.particles, fleckColors, now, speedPx = 320f * density) }
                    punch.snapTo(0f)
                    punch.animateTo(1f, MotionTokens.Combo.spec(false, durationMillis = MotionTokens.Combo.maxDurationMillis))
                }
            }
            else -> Unit
        }
    }

    Box(modifier.fillMaxSize()) {
        // The deal: one card back per card still in the air.
        Canvas(Modifier.fillMaxSize()) {
            val clock = motion.dealClock
            if (clock >= BoardMotion.IDLE) return@Canvas
            val order = motion.dealOrder
            val from = anchors.mat.center
            for (card in 0 until order.size * 2) {
                val seat = order[card % order.size]
                val round = card / order.size
                val t = ((clock - card * PokerStoreFactory.DEAL_GAP_MILLIS) / PokerStoreFactory.DEAL_CARD_MILLIS).coerceIn(0f, 1f)
                if (t <= 0f || t >= 1f) continue
                val eased = FunfolioEasing.Snap.transform(t)
                val (target, widthDp) = if (seat == PokerRecord.HUMAN) {
                    (anchors.holeCards[round] ?: continue) to HOLE_W_DP
                } else {
                    val plate = anchors.plates[seat] ?: continue
                    // The two backs sit at the plate's bottom right.
                    val left = plate.right - (4f + 30f - round * 16f) * density
                    Rect(Offset(left, plate.bottom - 26f * density), Size(BACK_CARD_DP * density, 20f * density)) to BACK_CARD_DP
                }
                val w = widthDp * density
                val h = cardHeight(widthDp) * density
                val centre = from + (target.center - from) * eased
                val s = DEAL_START_SCALE + (1f - DEAL_START_SCALE) * eased
                scale(s, s, pivot = centre) {
                    drawCardBack(painter, widthDp.dp, colors.isDark, Offset(centre.x - w / 2f, centre.y - h / 2f))
                }
            }
        }
        // Chips on the move: the bet line, the sweep into the ledger, the pot to its winner.
        for (flight in flights) {
            val at = flight.from + (flight.to - flight.from) * flightT
            Box(
                Modifier
                    .offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) }
                    .graphicsLayer {
                        alpha = flightAlpha
                        translationX = -size.width / 2f
                        translationY = -size.height / 2f
                    },
            ) { BetLine(flight.text, colors) }
        }
        ParticleCanvas(flecks, Modifier.fillMaxSize())
        PlacedPopupLayout(
            placer = placer,
            boundsInViewport = Rect.Zero,
            anchorOf = { key -> popups.firstOrNull { it.key == key }?.let { it.anchor to it.bias } },
            modifier = Modifier.fillMaxSize(),
        ) {
            for (popup in popups) {
                key(popup.id) {
                    Box(Modifier.layoutId(popup.key)) {
                        PopupLabel(popup, colors, reducedMotion) {
                            placer.release(popup.key)
                            popups.remove(popup)
                        }
                    }
                }
            }
        }
    }
}

/** The bet line: the chip glyph and the amount on a pill (18 dp). Keeps its size at large type. */
@Composable
internal fun BetLine(text: String, colors: PokerColors, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier
            .clearAndSetSemantics { }
            .heightIn(min = 18.dp)
            .background(colors.pill, RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ChipGlyph(colors.text, Modifier.size(10.dp))
        Text(
            text,
            style = TextStyle(fontSize = (10.5f / fontScale).sp, lineHeight = (13f / fontScale).sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TabularFigures),
            color = colors.text,
            maxLines = 1,
        )
    }
}

/**
 * The canvas popups: S is a sans 600 label on a pill (WarmSand, dark Dark400); M is serif in
 * ink on a plate; L and XL are serif Terracotta on a plate (Ivory, dark Dark150), and XL carries
 * the tally strokes. After 300 ms a small popup fades to 40%. Popups keep their size at large type.
 */
@Composable
private fun PopupLabel(popup: TablePopup, colors: PokerColors, reducedMotion: Boolean, onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val density = LocalDensity.current
    val tier = popup.tier
    val duration = if (reducedMotion) MaxReducedFadeMillis * 3 else tier.durationMillis
    LaunchedEffect(popup.id) {
        progress.animateTo(1f, tween(duration, easing = LinearEasing))
        onFinished()
    }
    val small = tier == PopupTier.S
    val large = tier == PopupTier.L || tier == PopupTier.XL
    val fontSize = (tier.fontSize.value / density.fontScale).sp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clearAndSetSemantics { }
            .graphicsLayer {
                val t = progress.value
                val faded = if (!large && t * duration > PopupCoverLimitMillis) PopupFadedAlpha else 1f
                alpha = if (t > 0.7f) faded * (1f - t) / 0.3f else faded
                if (!reducedMotion) {
                    translationY = -tier.rise.toPx() * t
                    val peak = tier.overshoot
                    val s = if (t < 0.2f) 1f + (peak - 1f) * FunfolioEasing.Overshoot.transform(t / 0.2f) else peak - (peak - 1f) * ((t - 0.2f) / 0.8f)
                    scaleX = s
                    scaleY = s
                }
            },
    ) {
        Text(
            text = popup.text,
            style = TextStyle(
                fontFamily = if (small) AnthropicSans else AnthropicSerif,
                fontWeight = if (small) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = fontSize,
                lineHeight = fontSize * 1.15f,
                color = if (large) colors.popupAccent else colors.text,
                fontFeatureSettings = TabularFigures,
            ),
            maxLines = 1,
            modifier = Modifier
                .background(if (small) colors.popupPill else colors.popupPlate, RoundedCornerShape(if (small) 50 else 10))
                .padding(horizontal = if (small) 11.dp else 8.dp, vertical = if (small) 4.dp else 2.dp),
        )
        if (tier == PopupTier.XL) {
            // The tally: four strokes and the slash across them.
            Canvas(Modifier.padding(top = 2.dp).size(52.dp, 12.dp)) {
                val u = size.width / 52f
                val path = Path().apply {
                    for (x in listOf(9f, 19f, 29f, 39f)) {
                        moveTo(x * u, 1f * u)
                        lineTo(x * u, 11f * u)
                    }
                    moveTo(5f * u, 10f * u)
                    lineTo(47f * u, 2f * u)
                }
                drawPath(path, colors.popupAccent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

/** How far the bet line slides from the plate towards the mat centre. */
private const val BET_LINE_REACH = 0.35f

/** A dealt card leaves the mat centre a little larger than it lands. */
private const val DEAL_START_SCALE = 1.25f

/** The refused value's shake, in dp. */
internal const val SHAKE_DP = 3f

/** The all-in showdown's slide: `combo` 600. */
private const val L_COMBO_MILLIS = 600
