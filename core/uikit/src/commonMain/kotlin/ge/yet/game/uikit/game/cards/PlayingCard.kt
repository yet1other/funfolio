package ge.yet.game.uikit.game.cards

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ge.yet.game.uikit.theme.AnthropicSans
import ge.yet.game.uikit.theme.TabularFigures
import kotlin.math.sqrt

/** The four suits of the shared card. Hearts and Diamonds are red. */
enum class Suit(val isRed: Boolean) {
    Spades(isRed = false),
    Hearts(isRed = true),
    Diamonds(isRed = true),
    Clubs(isRed = false),
}

/** The thirteen ranks, Ace low, with the index [label] the card prints. */
enum class Rank(val label: String) {
    Ace("A"),
    Two("2"),
    Three("3"),
    Four("4"),
    Five("5"),
    Six("6"),
    Seven("7"),
    Eight("8"),
    Nine("9"),
    Ten("10"),
    Jack("J"),
    Queen("Q"),
    King("K"),
    ;

    /** 1 for the Ace up to 13 for the King. */
    val value: Int get() = ordinal + 1

    /** True for the Jack, the Queen and the King. */
    val isCourt: Boolean get() = this >= Jack
}

/** One face-up card. */
@Immutable
data class CardFace(val rank: Rank, val suit: Suit)

/**
 * How one card is drawn.
 *
 * @property fourColour Diamonds in SuitBlue4 and Clubs in SuitGreen4.
 * @property lastMoved The flat `CardLast` tint of the card(s) moved last.
 * @property dark The mat is dark: no bottom edge. The card stays Ivory paper.
 * @property compact Draw the compact face (one index row) at any width. Below
 *   [CardGeometry.FullFaceMinWidth] the compact face is always drawn.
 * @property tightIndex The compressed tableau strip: the compact rank is 1 sp smaller (11 sp at 38 dp).
 */
@Immutable
data class CardStyle(
    val fourColour: Boolean = false,
    val lastMoved: Boolean = false,
    val dark: Boolean = false,
    val compact: Boolean = false,
    val tightIndex: Boolean = false,
)

/**
 * The shared card drawing for one composition. It parses every path once and
 * keeps, for each card width in use, the scaled paths, strokes and measured
 * indices, so a table of 52 cards draws without allocating. Get one with
 * [rememberPlayingCardPainter] and pass it to [drawPlayingCard],
 * [drawCardBack] and [drawCardSlot].
 */
@Stable
class PlayingCardPainter internal constructor(private val textMeasurer: TextMeasurer) {
    private val sizes = ArrayList<CardSizeCache>(4)
    private var density = 0f
    private var fontScale = 0f

    internal fun cache(width: Float, scope: Density): CardSizeCache {
        if (scope.density != density || scope.fontScale != fontScale) {
            sizes.clear()
            density = scope.density
            fontScale = scope.fontScale
        }
        for (i in 0 until sizes.size) {
            val cache = sizes[i]
            if (cache.geometry.width == width) return cache
        }
        return CardSizeCache(CardGeometry.of(width), Density(density, fontScale), textMeasurer).also { sizes += it }
    }
}

/** A [PlayingCardPainter] for this composition. */
@Composable
fun rememberPlayingCardPainter(): PlayingCardPainter {
    val textMeasurer = rememberTextMeasurer(cacheSize = 0)
    return remember(textMeasurer) { PlayingCardPainter(textMeasurer) }
}

/**
 * Draws [face] as a face-up card [width] wide (height `round(w × 1.4)`) with its
 * top-left corner at [topLeft]: the Ivory body with the folio notch and the
 * outline, the 1 dp bottom edge on the light mat, the indices and the pips,
 * ace medallion or court figure. Below [CardGeometry.FullFaceMinWidth], or
 * with [CardStyle.compact], it draws the compact face. A lifted shadow is the
 * caller's job.
 */
fun DrawScope.drawPlayingCard(
    painter: PlayingCardPainter,
    face: CardFace,
    width: Dp,
    style: CardStyle = CardStyle(),
    topLeft: Offset = Offset.Zero,
) {
    val cache = painter.cache(width.value, this)
    val g = cache.geometry
    val ink = CardFaceColors.suitInk(face.suit, style.fourColour)
    translate(topLeft.x, topLeft.y) {
        drawBody(cache, CardFaceColors.face(style.lastMoved), style.dark)
        if (g.fullFace && !style.compact) drawFullFace(cache, face, ink) else drawCompactFace(cache, face, ink, style.tightIndex)
    }
}

/**
 * Draws a face-down card [width] wide at [topLeft]: the Ivory body with a
 * Terracotta field, its crease lattice, the Ivory inner rule and the diamond
 * medallion. The notch is on both the body and the field.
 */
fun DrawScope.drawCardBack(
    painter: PlayingCardPainter,
    width: Dp,
    dark: Boolean = false,
    topLeft: Offset = Offset.Zero,
) {
    val cache = painter.cache(width.value, this)
    val g = cache.geometry
    translate(topLeft.x, topLeft.y) {
        drawBody(cache, CardFaceColors.Face, dark)
        val field = cache.backField
        drawPath(field, CardFaceColors.BackField)
        clipPath(field) { drawPath(cache.backLattice, CardFaceColors.BackLattice, style = cache.hairline) }
        if (g.backHasRule) {
            drawPath(cache.backRule, CardFaceColors.BackRule, style = cache.backRuleStroke)
            drawPath(cache.backMedallionOuter, CardFaceColors.BackField)
            drawPath(cache.backMedallionOuter, CardFaceColors.BackRule, style = cache.backMedallionStroke)
            drawPath(cache.backMedallionInner, CardFaceColors.BackRule)
        }
    }
}

/**
 * Draws an empty pile [width] wide at [topLeft]: a 1 dp outline at the card's
 * corner radius and, for a foundation, the outlined [suit] in the centre.
 * OliveGray on the light mat, WarmSilver on the dark mat.
 */
fun DrawScope.drawCardSlot(
    painter: PlayingCardPainter,
    width: Dp,
    suit: Suit? = null,
    dark: Boolean = false,
    topLeft: Offset = Offset.Zero,
) {
    val cache = painter.cache(width.value, this)
    val ink = CardFaceColors.slot(dark)
    translate(topLeft.x, topLeft.y) {
        drawPath(cache.slotOutline, ink, style = cache.hairline)
        if (suit != null) {
            val size = cache.geometry.slotGlyphSize
            translate(cache.px(cache.geometry.width - size) / 2f, cache.px(cache.geometry.height - size) / 2f) {
                drawPath(cache.slotGlyphs[suit.ordinal], ink, style = cache.slotGlyphStroke)
            }
        }
    }
}

private fun DrawScope.drawBody(cache: CardSizeCache, fill: Color, dark: Boolean) {
    if (!dark) translate(top = cache.onePx) { drawPath(cache.body, CardFaceColors.DepthEdge) }
    drawPath(cache.body, fill)
    drawPath(cache.outline, CardFaceColors.Outline, style = cache.hairline)
}

private fun DrawScope.drawFullFace(cache: CardSizeCache, face: CardFace, ink: Color) {
    val g = cache.geometry
    val center = cache.center
    drawFullIndex(cache, face, ink)
    rotate(180f, center) { drawFullIndex(cache, face, ink) }
    when {
        face.rank.isCourt -> drawCourt(cache, face, ink)
        face.rank == Rank.Ace -> {
            val size = cache.px(g.aceSize(face.suit))
            translate(center.x - size / 2f, center.y - size / 2f) {
                drawPath(cache.aceGlyphs[face.suit.ordinal], ink)
            }
            drawCircle(ink, radius = cache.px(g.aceRingDiameter(face.suit)) / 2f - cache.onePx / 2f, center = center, style = cache.hairline)
        }
        else -> {
            val pips = PipLayouts[face.rank.value - 2]
            val field = g.pipField
            val half = cache.px(g.pipSize) / 2f
            val glyph = cache.pipGlyphs[face.suit.ordinal]
            for (i in 0 until pips.size / 2) {
                val px = pips[2 * i]
                val py = pips[2 * i + 1]
                val cx = cache.px(field.left + field.width * px)
                val cy = cache.px(field.top + field.height * py)
                if (py > 0.5f) {
                    rotate(180f, Offset(cx, cy)) { translate(cx - half, cy - half) { drawPath(glyph, ink) } }
                } else {
                    translate(cx - half, cy - half) { drawPath(glyph, ink) }
                }
            }
        }
    }
}

private fun DrawScope.drawFullIndex(cache: CardSizeCache, face: CardFace, ink: Color) {
    val i = face.rank.ordinal
    val rank = cache.fullRank(face.rank)
    val topLeft = Offset(cache.fullRankX[i], cache.fullRankY[i])
    scale(cache.fullRankScaleX[i], 1f, pivot = topLeft) { drawText(rank, color = ink, topLeft = topLeft) }
    val box = cache.geometry.indexSuitBox
    translate(cache.px(box.left), cache.px(box.top)) { drawPath(cache.indexGlyphs[face.suit.ordinal], ink) }
}

private fun DrawScope.drawCourt(cache: CardSizeCache, face: CardFace, ink: Color) {
    drawPath(cache.courtFrameOuter, ink, style = cache.hairline)
    val figure = cache.court(CourtFigures.index(face.rank, face.suit))
    val box = cache.geometry.courtFigureBox
    val left = cache.px(box.left)
    val top = cache.px(box.top)
    val boxCenter = Offset(cache.px(box.center.x), cache.px(box.center.y))
    for (turned in 0..1) {
        withTransform({
            if (turned == 1) rotate(180f, boxCenter)
            translate(left, top)
            clipPath(cache.courtHalfClip)
        }) {
            for (l in figure.layers.indices) {
                val layer = figure.layers[l]
                val path = figure.paths[l]
                if (layer.fill != CourtInk.N) drawPath(path, courtColor(layer.fill, ink))
                val stroke = figure.strokes[l]
                if (stroke != null) drawPath(path, courtColor(layer.stroke, ink), style = stroke)
            }
        }
    }
    translate(left, top) { drawPath(cache.courtCut, ink, style = cache.courtCutStroke) }
    drawPath(cache.courtFrameInner, ink, style = cache.courtInnerStroke)
}

private fun courtColor(role: CourtInk, ink: Color): Color = when (role) {
    CourtInk.S -> ink
    CourtInk.O -> CardFaceColors.CourtOchre
    CourtInk.B -> CardFaceColors.CourtBlue
    CourtInk.P -> CardFaceColors.Face
    CourtInk.N -> Color.Transparent
}

private fun DrawScope.drawCompactFace(cache: CardSizeCache, face: CardFace, ink: Color, tight: Boolean) {
    val g = cache.geometry
    val i = face.rank.ordinal
    val rank = cache.compactRank(face.rank, tight)
    val rankY = if (tight) cache.compactTightRankY[i] else cache.compactRankY[i]
    drawText(rank, color = ink, topLeft = Offset(cache.px(CardGeometry.CompactIndexLeft), rankY))
    val suitX = if (tight) cache.compactTightSuitX[i] else cache.compactSuitX[i]
    translate(suitX, cache.px(3f)) { drawPath(cache.compactSuitGlyphs[face.suit.ordinal], ink) }
    val size = cache.px(g.compactGlyphSize)
    val glyph = if (face.rank.isCourt) {
        cache.headGlyphs[face.rank.ordinal - Rank.Jack.ordinal]
    } else {
        cache.centreGlyphs[face.suit.ordinal]
    }
    translate(cache.center.x - size / 2f, cache.px(g.compactGlyphCenterY) - size / 2f) { drawPath(glyph, ink) }
}

/**
 * The traditional pip layouts for 2–10 as (x, y) fractions of the pip field,
 * from `Cards.dc.html`. Pips below the middle are turned 180°.
 */
internal val PipLayouts: List<FloatArray> = listOf(
    floatArrayOf(.5f, 0f, .5f, 1f),
    floatArrayOf(.5f, 0f, .5f, .5f, .5f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, .5f, .5f, 0f, 1f, 1f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, 0f, .5f, 1f, .5f, 0f, 1f, 1f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, .5f, .25f, 0f, .5f, 1f, .5f, 0f, 1f, 1f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, .5f, .25f, 0f, .5f, 1f, .5f, .5f, .75f, 0f, 1f, 1f, 1f),
    floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f / 3f, 1f, 1f / 3f, .5f, .5f, 0f, 2f / 3f, 1f, 2f / 3f, 0f, 1f, 1f, 1f),
    floatArrayOf(
        0f, 0f, 1f, 0f, .5f, 1f / 6f, 0f, 1f / 3f, 1f, 1f / 3f,
        0f, 2f / 3f, 1f, 2f / 3f, .5f, 5f / 6f, 0f, 1f, 1f, 1f,
    ),
)

/** One court figure scaled to one card width. */
internal class ScaledCourt(val layers: List<CourtLayer>, val paths: Array<Path>, val strokes: Array<Stroke?>)

/** Everything drawn at one card width, built on first use. All lengths are px. */
internal class CardSizeCache(
    val geometry: CardGeometry,
    private val density: Density,
    private val textMeasurer: TextMeasurer,
) {
    private val d = density.density

    fun px(dp: Float): Float = dp * d

    val onePx: Float = d
    val center: Offset = Offset(px(geometry.width) / 2f, px(geometry.height) / 2f)
    val hairline: Stroke = Stroke(width = d)

    // ── Body, back and slot ──────────────────────────────────────────────

    val body: Path = notchedRect(
        Rect(0f, 0f, px(geometry.width), px(geometry.height)),
        px(geometry.corner),
        px(geometry.notch),
    )

    /** The 1 dp outline, inset half its width so it stays inside the body. */
    val outline: Path = notchedRect(
        Rect(d / 2f, d / 2f, px(geometry.width) - d / 2f, px(geometry.height) - d / 2f),
        px(geometry.corner) - d / 2f,
        px(geometry.notch) - d / 2f,
    )

    val backField: Path by lazy {
        notchedRect(geometry.backField.px(), px(geometry.backFieldCorner), px(geometry.backFieldNotch))
    }

    /** Diagonal lines both ways across the field, every [CardGeometry.backLatticeStep]. */
    val backLattice: Path by lazy {
        val f = geometry.backField
        val fw = f.width
        val fh = f.height
        Path().apply {
            var k = -fh
            while (k < fw + fh) {
                moveTo(px(f.left + k), px(f.top))
                lineTo(px(f.left + k + fh), px(f.top + fh))
                moveTo(px(f.left + k + fh), px(f.top))
                lineTo(px(f.left + k), px(f.top + fh))
                k += geometry.backLatticeStep
            }
        }
    }

    /** The 1.2 dp inner rule, inset 3 dp in the field, with its own notch. */
    val backRule: Path by lazy {
        val inset = 3f
        val left = geometry.backField.left + inset
        val top = geometry.backField.top + inset
        val iw = geometry.backField.width - 2 * inset
        val ih = geometry.backField.height - 2 * inset
        val ni = maxOf(1f, geometry.backFieldNotch - 1f)
        val h = 0.75f
        Path().apply {
            moveTo(px(left + h), px(top + h))
            lineTo(px(left + iw - ni), px(top + h))
            lineTo(px(left + iw - h), px(top + ni))
            lineTo(px(left + iw - h), px(top + ih - h))
            lineTo(px(left + h), px(top + ih - h))
            close()
        }
    }
    val backRuleStroke: Stroke = Stroke(width = 1.2f * d, join = StrokeJoin.Round)

    val backMedallionOuter: Path by lazy { diamond(geometry.backMedallion) }
    val backMedallionInner: Path by lazy { diamond(geometry.backMedallion / 2f) }
    val backMedallionStroke: Stroke = Stroke(width = 1.5f * d, join = StrokeJoin.Round)

    private fun diamond(size: Float): Path {
        val c = geometry.backField.center
        return Path().apply {
            moveTo(px(c.x), px(c.y - size / 2f))
            lineTo(px(c.x + size / 2f), px(c.y))
            lineTo(px(c.x), px(c.y + size / 2f))
            lineTo(px(c.x - size / 2f), px(c.y))
            close()
        }
    }

    val slotOutline: Path by lazy {
        val r = px(geometry.corner) - d / 2f
        Path().apply {
            addRoundRect(
                RoundRect(d / 2f, d / 2f, px(geometry.width) - d / 2f, px(geometry.height) - d / 2f, CornerRadius(r)),
            )
        }
    }
    val slotGlyphs: List<Path> by lazy { CardSuitPaths.unitPaths.map { it.scaledTo(geometry.slotGlyphSize) } }

    /** 1.2 units of the 20-unit suit box, as the canvas slot. */
    val slotGlyphStroke: Stroke =
        Stroke(width = 1.2f * px(geometry.slotGlyphSize) / CardSuitPaths.SuitBox, join = StrokeJoin.Round)

    // ── Glyphs ───────────────────────────────────────────────────────────

    val indexGlyphs: List<Path> by lazy { CardSuitPaths.unitPaths.map { it.scaledTo(geometry.indexSuitSize) } }
    val pipGlyphs: List<Path> by lazy { CardSuitPaths.unitPaths.map { it.scaledTo(geometry.pipSize) } }
    val aceGlyphs: List<Path> by lazy {
        Suit.entries.map { CardSuitPaths.unitPaths[it.ordinal].scaledTo(geometry.aceSize(it)) }
    }
    val compactSuitGlyphs: List<Path> by lazy {
        CardSuitPaths.unitPaths.map { it.scaledTo(geometry.compactSuitSize) }
    }
    val centreGlyphs: List<Path> by lazy { CardSuitPaths.unitPaths.map { it.scaledTo(geometry.compactGlyphSize) } }
    val headGlyphs: List<Path> by lazy { CourtFigures.headUnitPaths.map { it.scaledTo(geometry.compactGlyphSize) } }

    private fun Path.scaledTo(sizeDp: Float): Path = scaled(px(sizeDp) / CardSuitPaths.SuitBox, px(sizeDp) / CardSuitPaths.SuitBox)

    // ── Court ────────────────────────────────────────────────────────────

    private val courtScaleX: Float = px(geometry.courtFigureBox.width) / CourtFigures.BoxWidth
    private val courtScaleY: Float = px(geometry.courtFigureBox.height) / CourtFigures.BoxHeight

    /** Stroke widths scale by the mean of the two axes (the box stretches by under 3%). */
    private val courtStrokeScale: Float = sqrt(courtScaleX * courtScaleY)

    private val courts = arrayOfNulls<ScaledCourt>(Rank.entries.count { it.isCourt } * Suit.entries.size)

    fun court(index: Int): ScaledCourt = courts[index] ?: run {
        val layers = CourtFigures.figures[index]
        val unit = CourtFigures.unitPaths[index]
        ScaledCourt(
            layers = layers,
            paths = Array(layers.size) { unit[it].scaled(courtScaleX, courtScaleY) },
            strokes = Array(layers.size) { i ->
                val layer = layers[i]
                if (layer.stroke == CourtInk.N) {
                    null
                } else {
                    Stroke(width = layer.width * courtStrokeScale, cap = StrokeCap.Round, join = StrokeJoin.Round)
                }
            },
        ).also { courts[index] = it }
    }

    val courtHalfClip: Path by lazy { CourtFigures.halfClip().scaled(courtScaleX, courtScaleY) }
    val courtCut: Path by lazy {
        Path().apply {
            moveTo(0f, CourtFigures.CutLeftY * courtScaleY)
            lineTo(CourtFigures.BoxWidth * courtScaleX, CourtFigures.CutRightY * courtScaleY)
        }
    }
    val courtCutStroke: Stroke = Stroke(width = CourtFigures.CutWidth * courtStrokeScale, cap = StrokeCap.Round)

    /** The 1 dp outer frame with 3 dp corners, inset half its width. */
    val courtFrameOuter: Path by lazy { framePath(geometry.courtFrame, d / 2f, 3f * d) }

    /** The 0.75 dp inner frame with 2 dp corners, around the figure box. */
    val courtFrameInner: Path by lazy { framePath(geometry.courtFigureBox, 0.375f * d, 2f * d) }
    val courtInnerStroke: Stroke = Stroke(width = 0.75f * d)

    private fun framePath(rect: Rect, inset: Float, radius: Float): Path = Path().apply {
        val r = rect.px()
        addRoundRect(
            RoundRect(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset, CornerRadius(radius - inset)),
        )
    }

    // ── Index text ───────────────────────────────────────────────────────

    private val fullRanks = arrayOfNulls<TextLayoutResult>(Rank.entries.size)
    private val compactRanks = arrayOfNulls<TextLayoutResult>(Rank.entries.size)
    private val compactTightRanks = arrayOfNulls<TextLayoutResult>(Rank.entries.size)

    val fullRankX = FloatArray(Rank.entries.size)
    val fullRankY = FloatArray(Rank.entries.size)

    /** Below 1 the rank is condensed: the "10" in every system font. */
    val fullRankScaleX = FloatArray(Rank.entries.size)
    val compactRankY = FloatArray(Rank.entries.size)
    val compactTightRankY = FloatArray(Rank.entries.size)

    /** Left edge of the compact suit, after the canvas rank-width estimate. */
    val compactSuitX = FloatArray(Rank.entries.size) { px(geometry.compactSuitBox(Rank.entries[it]).left) }
    val compactTightSuitX = FloatArray(Rank.entries.size) {
        px(geometry.compactSuitBox(Rank.entries[it], tight = true).left)
    }

    /**
     * The stacked rank, centred in [CardGeometry.indexRankBox] and condensed to end before
     * [CardGeometry.indexRankRight]; measured once.
     */
    fun fullRank(rank: Rank): TextLayoutResult = fullRanks[rank.ordinal] ?: run {
        val layout = measure(rank, geometry.indexRankSize, TenSpacingFull)
        val box = geometry.indexRankBox
        val left = px(CardGeometry.IndexRankLeft)
        val right = px(geometry.indexRankRight(rank))
        val width = minOf(layout.size.width.toFloat(), right - left)
        fullRankScaleX[rank.ordinal] = width / layout.size.width
        fullRankX[rank.ordinal] = (px(box.center.x) - width / 2f).coerceIn(left, right - width)
        fullRankY[rank.ordinal] = px(box.center.y) - layout.size.height / 2f
        layout.also { fullRanks[rank.ordinal] = it }
    }

    /** The compact rank, left-aligned at x 3 and centred in its row; measured once. */
    fun compactRank(rank: Rank, tight: Boolean): TextLayoutResult {
        val store = if (tight) compactTightRanks else compactRanks
        return store[rank.ordinal] ?: run {
            val layout = measure(rank, geometry.compactRankSize(tight), TenSpacingCompact)
            val box = geometry.compactRankBox(rank, tight)
            val y = px(box.center.y) - layout.size.height / 2f
            if (tight) compactTightRankY[rank.ordinal] = y else compactRankY[rank.ordinal] = y
            layout.also { store[rank.ordinal] = it }
        }
    }

    /** The rank in the platform sans, SemiBold, tabular, at [sizeDp] whatever the font scale: the card keeps its size. */
    private fun measure(rank: Rank, sizeDp: Float, tenSpacingDp: Float): TextLayoutResult {
        val fontSize = (sizeDp / density.fontScale).sp
        val style = TextStyle(
            fontFamily = AnthropicSans,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            lineHeight = fontSize,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            fontFeatureSettings = TabularFigures,
            letterSpacing = if (rank == Rank.Ten) (tenSpacingDp / sizeDp).em else 0.em,
        )
        return textMeasurer.measure(rank.label, style, softWrap = false, maxLines = 1, density = density)
    }

    private fun Rect.px(): Rect = Rect(px(left), px(top), px(right), px(bottom))

    private companion object {
        /** The canvas "10" spacing: −0.6 px on the full face, −0.5 px on the compact face. */
        const val TenSpacingFull = -0.6f
        const val TenSpacingCompact = -0.5f
    }
}

/** A copy of this path scaled by ([sx], [sy]) about the origin. */
internal fun Path.scaled(sx: Float, sy: Float): Path {
    val copy = Path()
    copy.addPath(this)
    copy.transform(Matrix().apply { scale(sx, sy) })
    return copy
}

/** A rectangle with rounded corners except the top-end one, which is cut by a [notch] chamfer (`NotchShape`). */
internal fun notchedRect(rect: Rect, radius: Float, notch: Float): Path = Path().apply {
    val r = radius.coerceAtLeast(0f)
    moveTo(rect.left + r, rect.top)
    lineTo(rect.right - notch, rect.top)
    lineTo(rect.right, rect.top + notch)
    lineTo(rect.right, rect.bottom - r)
    arcTo(Rect(rect.right - 2 * r, rect.bottom - 2 * r, rect.right, rect.bottom), 0f, 90f, false)
    lineTo(rect.left + r, rect.bottom)
    arcTo(Rect(rect.left, rect.bottom - 2 * r, rect.left + 2 * r, rect.bottom), 90f, 90f, false)
    lineTo(rect.left, rect.top + r)
    arcTo(Rect(rect.left, rect.top, rect.left + 2 * r, rect.top + 2 * r), 180f, 90f, false)
    close()
}
