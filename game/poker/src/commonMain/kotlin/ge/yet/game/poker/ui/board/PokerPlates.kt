package ge.yet.game.poker.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.poker.component.game.store.PokerStore.PokerThinking
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.ui.common.chipsText
import ge.yet.game.poker.ui.common.face
import ge.yet.game.poker.ui.common.seatMark
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.PieceMarkCellFraction
import ge.yet.game.uikit.game.cards.CardStyle
import ge.yet.game.uikit.game.cards.PlayingCardPainter
import ge.yet.game.uikit.game.cards.drawCardBack
import ge.yet.game.uikit.game.cards.drawPlayingCard
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.theme.AnthropicSerif
import ge.yet.game.uikit.theme.FunfolioShapeTokens
import ge.yet.game.uikit.theme.TabularFigures

/** Plate text: 12 sp, tabular figures. */
internal val PlateText = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontFeatureSettings = TabularFigures)

/** One AI seat's plate: what it shows and how it reads aloud. */
@Immutable
internal data class SeatPlateModel(
    val seat: Int,
    val name: String,
    val stack: Int,
    /** The pill's words ("Call 40", "Fold", "Out"); null shows the card backs. */
    val status: String?,
    /** The last seat that acted: its pill is tinted. */
    val tinted: Boolean,
    val folded: Boolean,
    /** Dealt into the hand and still holding its cards face down. */
    val backs: Boolean,
    val acting: Boolean,
    val thinking: PokerThinking?,
    val thinkingLabel: String,
    val dealer: Boolean,
    val dealerLabel: String,
    /** The two cards turned face up at a showdown, with "Kip · Full house" under them. */
    val shown: List<Card>?,
    val shownLine: String?,
    val winning: Set<Card>,
    val description: String,
)

/**
 * A seat plate (84 × 68, md corners): Ivory with a 1 dp OliveGray outline (dark DarkSurface with
 * `edgeLight`); the seat's `PieceMark`, its name and the dealer button; the chip glyph and the
 * stack; the status pill or two card backs; the thinking bar at the bottom. The seat to act has a
 * 2 dp mark-ink outline. A folded seat keeps its contrast: a "Fold" pill and a slashed card slot.
 * At a showdown the plate shows the two cards face up and "Kip · Full house" under them.
 */
@Composable
internal fun SeatPlate(
    model: SeatPlateModel,
    colors: PokerColors,
    motion: BoardMotion,
    painter: PlayingCardPainter,
    fourColour: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(FunfolioShapeTokens.md)
    Box(
        modifier
            .plateBackground(colors, shape, model.acting)
            .clearAndSetSemantics { contentDescription = model.description },
    ) {
        val shown = model.shown
        if (shown != null) {
            ShownCards(shown, model.winning, model.shownLine.orEmpty(), colors, painter, fourColour)
        } else {
            // The canvas rows: name at +4, stack at +23, the pill row at +44 (18 tall; 20 with the backs).
            Column(Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    MarkGlyph(seatMark(model.seat), colors.text, Modifier.size(14.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = model.name,
                        style = PlateText.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = if (model.dealer) 12.dp else 0.dp),
                    )
                }
                Spacer(Modifier.height(1.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChipGlyph(colors.secondaryText, Modifier.padding(start = 2.dp).size(10.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(chipsText(model.stack), style = PlateText, color = colors.secondaryText, maxLines = 1)
                }
                Spacer(Modifier.height(3.dp))
                // The status pill on the left; on the right "Thinking", the folded slot, or the
                // two backs (only while the seat shows no pill, as on the canvas).
                Row(Modifier.fillMaxWidth().heightIn(min = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (model.status != null) {
                        StatusPill(
                            text = model.status,
                            tinted = model.tinted,
                            colors = colors,
                            write = if (motion.pillSeat == model.seat) motion.pillWrite else 1f,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    when {
                        model.thinking != null -> Text(
                            model.thinkingLabel,
                            style = PlateText.copy(fontSize = 10.sp, lineHeight = 13.sp),
                            color = colors.secondaryText,
                            maxLines = 1,
                        )
                        model.folded -> FoldedSlot(colors, Modifier.size(28.dp, 18.dp))
                        model.backs && model.status == null -> CardBacks(model.seat, motion, painter, colors, Modifier.size(30.dp, 20.dp))
                    }
                }
            }
            model.thinking?.let { ThinkingBar(it, colors, Modifier.align(Alignment.BottomCenter).padding(start = 6.dp, end = 6.dp, bottom = 4.dp)) }
        }
        if (model.dealer) DealerButton(model.dealerLabel, colors, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp))
    }
}

/** The plate's paper: the fill, the outline (2 dp mark ink when [acting]) and the dark top edge. */
internal fun Modifier.plateBackground(colors: PokerColors, shape: RoundedCornerShape, acting: Boolean): Modifier {
    val outline = colors.plateOutline
    val border = when {
        acting -> Modifier.border(2.dp, colors.mark, shape)
        outline != null -> Modifier.border(1.dp, outline, shape)
        else -> Modifier
    }
    return this
        .background(colors.plate, shape)
        .then(border)
        .drawBehind {
            colors.plateEdge?.let { edge ->
                val inset = 10.dp.toPx()
                drawLine(edge, Offset(inset, 0.5.dp.toPx()), Offset(size.width - inset, 0.5.dp.toPx()), 1.dp.toPx())
            }
        }
}

/** Two face-up 37 × 52 cards; the winning ones rise 6 dp over a 2 dp mark-ink underline. */
@Composable
private fun ShownCards(cards: List<Card>, winning: Set<Card>, line: String, colors: PokerColors, painter: PlayingCardPainter, fourColour: Boolean) {
    Box(Modifier.fillMaxWidth().heightIn(min = PLATE_H_DP.dp)) {
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            val style = CardStyle(fourColour = fourColour, dark = colors.isDark)
            cards.take(2).forEachIndexed { index, card ->
                val up = card in winning
                val x = (4f + index * 39f).dp.toPx()
                val y = (4f - if (up) LIFT_DP else 0f).dp.toPx()
                drawPlayingCard(painter, card.face(), SHOWN_CARD_DP.dp, style, Offset(x, y))
                if (up) drawRect(colors.mark, Offset(x + 6.dp.toPx(), 52.dp.toPx()), Size(25.dp.toPx(), 2.dp.toPx()))
            }
        }
        Text(
            text = line,
            style = PlateText.copy(fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.text,
            // One line under the cards, as on the canvas (the plate's description reads it whole).
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 2.dp, top = 54.dp, bottom = 1.dp),
        )
    }
}

/** A seat's `PieceMark` in a 14 dp box, drawn in the text colour. */
@Composable
internal fun MarkGlyph(mark: PieceMark, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        // The canvas glyph spans 8 of the 14 dp box.
        drawPieceMark(mark, center, size.minDimension * (8f / 14f) / PieceMarkCellFraction, color)
    }
}

/** The chip glyph (brief "No currency"): a 10 dp ring, 1.5 dp stroke, with a 2 dp centre dot. */
@Composable
internal fun ChipGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 1.5.dp.toPx()
        drawCircle(color, radius = size.minDimension / 2f - stroke / 2f, style = Stroke(stroke))
        drawCircle(color, radius = 1.dp.toPx())
    }
}

/**
 * The status pill: 18 dp, 10.5 sp semibold, WarmSand (dark Dark400); the last action's pill is
 * tinted. A check writes itself in ([write], `tap` 80).
 */
@Composable
internal fun StatusPill(text: String, tinted: Boolean, colors: PokerColors, write: Float = 1f, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 18.dp)
            .background(if (tinted) colors.pillTint else colors.pill, RoundedCornerShape(9.dp))
            .drawWithContent { clipRect(right = size.width * write) { this@drawWithContent.drawContent() } }
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = PlateText.copy(fontSize = 10.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.text,
            maxLines = 1,
        )
    }
}

/** A folded seat's card slot: a 1 dp outline and a 2 dp `Slash` across it, no dimming. */
@Composable
private fun FoldedSlot(colors: PokerColors, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 28f
        drawRoundRect(
            colors.secondaryText,
            topLeft = Offset(0.5f * u, 0.5f * u),
            size = Size(size.width - u, size.height - u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * u),
            style = Stroke(1.dp.toPx()),
        )
        drawLine(colors.secondaryText, Offset(3f * u, 15f * u), Offset(25f * u, 3f * u), 2.dp.toPx(), StrokeCap.Round)
    }
}

/** Two shared card backs, 14 × 20, 2 dp apart; each shows once its deal flight has landed. */
@Composable
private fun CardBacks(seat: Int, motion: BoardMotion, painter: PlayingCardPainter, colors: PokerColors, modifier: Modifier) {
    Canvas(modifier.graphicsLayer { alpha = motion.dealAlpha }) {
        for (round in 0..1) {
            if (motion.landed(seat, round)) drawCardBack(painter, BACK_CARD_DP.dp, colors.isDark, Offset((round * 16f).dp.toPx(), 0f))
        }
    }
}

/**
 * The 2 dp determinate bar under the plate: it fills once from the turn's start over the seat's
 * think time and holds full until the action. No loop.
 */
@Composable
private fun ThinkingBar(thinking: PokerThinking, colors: PokerColors, modifier: Modifier) {
    val progress = remember(thinking) { Animatable(0f) }
    LaunchedEffect(thinking) {
        val total = thinking.thinkMillis.coerceAtLeast(1)
        val elapsed = thinking.startedAt.elapsedNow().inWholeMilliseconds.coerceIn(0, total)
        progress.snapTo(elapsed.toFloat() / total)
        progress.animateTo(1f, tween((total - elapsed).toInt(), easing = LinearEasing))
    }
    Canvas(modifier.fillMaxWidth().height(2.dp)) {
        val radius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f)
        drawRoundRect(colors.track, cornerRadius = radius)
        drawRoundRect(colors.mark, size = Size(size.width * progress.value, size.height), cornerRadius = radius)
    }
}

/** The dealer button: an 18 dp Ivory disc, 1.5 dp NearBlack outline, "D" 10 sp bold. */
@Composable
internal fun DealerButton(label: String, colors: PokerColors, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    Box(
        modifier
            .size(18.dp)
            .background(colors.dealerDisc, CircleShape)
            .border(1.5.dp, colors.dealerInk, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // A glyph on a fixed disc: it keeps its size at large type (the plate's description names the dealer).
        Text(
            text = label,
            style = TextStyle(fontSize = (10f / fontScale).sp, lineHeight = (11f / fontScale).sp, fontWeight = FontWeight.Bold),
            color = colors.dealerInk,
        )
    }
}

/** Your plate's model (146 × 84). */
@Immutable
internal data class YourPlateModel(
    val title: String,
    val stack: Int,
    /** "Pair of sevens": your live best hand, once there is one to name. */
    val handName: String?,
    val acting: Boolean,
    val dealer: Boolean,
    val dealerLabel: String,
    val description: String,
)

/**
 * Your plate: the `Dot` mark and "You · to act", the chip glyph and your stack (13 sp), and the
 * live hand name in serif; the dealer button when it is yours. A 2 dp mark-ink outline while you act.
 */
@Composable
internal fun YourPlate(model: YourPlateModel, colors: PokerColors, landscape: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(FunfolioShapeTokens.md)
    Box(
        modifier
            .plateBackground(colors, shape, model.acting)
            .clearAndSetSemantics { contentDescription = model.description },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = if (landscape) 6.dp else 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MarkGlyph(PieceMark.Dot, colors.text, Modifier.size(14.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    model.title,
                    style = PlateText.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    maxLines = 2,
                    modifier = Modifier.padding(end = if (model.dealer) 12.dp else 0.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChipGlyph(colors.secondaryText, Modifier.padding(start = 2.dp).size(10.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    chipsText(model.stack),
                    style = PlateText.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    maxLines = 1,
                )
            }
            model.handName?.let {
                Text(
                    it,
                    style = TextStyle(fontFamily = AnthropicSerif, fontSize = if (landscape) 11.sp else 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (model.dealer) DealerButton(model.dealerLabel, colors, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp))
    }
}

/** The pot ledger's model. */
@Immutable
internal data class LedgerModel(
    val title: String,
    /** Label and amount of each ruled line. */
    val lines: List<Pair<String, String>>,
    val total: String,
    /** With one side pot, the marks of the seats that can win it. */
    val sideMarks: List<Int>,
    /** More than one side pot: a tap opens the full ledger. */
    val tappable: Boolean,
    val description: String,
)

/**
 * The pot ledger (92 × 68, the signature element): "POT", one ruled line per finished street,
 * a double rule and the total, right-aligned. Ivory with 1 dp RingWarm rules (dark DarkSurface,
 * Dark400 rules). The newest line writes itself in ([BoardMotion.ledgerWrite], `snap` 160).
 */
@Composable
internal fun PotLedger(model: LedgerModel, colors: PokerColors, motion: BoardMotion, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    val dense = model.lines.size > 2
    val lineStyle = PlateText.copy(fontSize = if (dense) 9.sp else 10.sp, lineHeight = if (dense) 10.sp else 13.sp)
    val outline = colors.ledgerOutline
    Column(
        modifier
            .background(colors.ledger, shape)
            .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier)
            .clearAndSetSemantics {
                contentDescription = model.description
                if (model.tappable) {
                    role = Role.Button
                    onClick { onOpen(); true }
                }
            }
            .then(if (model.tappable) Modifier.clickable(onClick = onOpen) else Modifier)
            .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Text(
            model.title.uppercase(),
            style = PlateText.copy(fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
            color = colors.secondaryText,
            maxLines = 1,
        )
        Spacer(Modifier.height(1.dp))
        model.lines.forEachIndexed { index, (label, amount) ->
            val write = if (index == model.lines.lastIndex) motion.ledgerWrite else 1f
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = write }
                    .drawWithContent { clipRect(right = size.width * write) { this@drawWithContent.drawContent() } }
                    .drawBehind { drawLine(colors.ledgerRule, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx()) }
                    .padding(bottom = 1.dp),
            ) {
                Text(label, style = lineStyle, color = colors.secondaryText, maxLines = 1, modifier = Modifier.weight(1f))
                Text(amount, style = lineStyle, color = colors.text, maxLines = 1)
            }
        }
        // The double rule.
        Canvas(Modifier.fillMaxWidth().padding(top = 1.dp).height(4.dp)) {
            val px = 1.dp.toPx()
            drawLine(colors.secondaryText, Offset(0f, px / 2f), Offset(size.width, px / 2f), px)
            drawLine(colors.secondaryText, Offset(0f, size.height - px / 2f), Offset(size.width, size.height - px / 2f), px)
        }
        Text(
            model.total,
            style = PlateText.copy(fontSize = if (model.total.length > 6) 10.sp else 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold),
            color = colors.text,
            textAlign = TextAlign.End,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
        )
        if (model.sideMarks.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                model.sideMarks.forEach { MarkGlyph(seatMark(it), colors.secondaryText, Modifier.size(10.dp)) }
            }
        }
    }
}

/** The plate's showdown cards and the backs (dp widths of the shared card). */
internal const val SHOWN_CARD_DP = 37f
internal const val BACK_CARD_DP = 14f
