package ge.yet.game.uikit.game.cards

import androidx.compose.ui.graphics.Path
import ge.yet.game.uikit.game.cards.CourtInk.B
import ge.yet.game.uikit.game.cards.CourtInk.N
import ge.yet.game.uikit.game.cards.CourtInk.O
import ge.yet.game.uikit.game.cards.CourtInk.P
import ge.yet.game.uikit.game.cards.CourtInk.S

/*
 * The twelve court figures and the three compact head glyphs.
 *
 * Original drawings made for Funfolio on 2026-12-02 (brief, "Court art:
 * original drawings"); no third-party card set, commercial deck, app or game
 * was traced or copied. The path data is copied unchanged from the `COURT`
 * and `HEADG` tables of `Cards.dc.html`.
 *
 * Each figure is drawn in a [CourtBox] (52 × 132 unit) box that fills the inner
 * court frame. Only the upper half is drawn: it is clipped to the polygon above
 * the division line from (0, 72) to (52, 60), which passes through the centre
 * (26, 66), and drawn again turned 180° about the centre, so the card reads the
 * same from both ends. A suit-ink line marks the cut.
 */

/** The fill or stroke role of one court layer. */
internal enum class CourtInk {
    /** Suit ink (Crimson, NearBlack, SuitBlue4 or SuitGreen4). */
    S,

    /** [CardFaceColors.CourtOchre]. */
    O,

    /** [CardFaceColors.CourtBlue]. */
    B,

    /** Ivory paper. */
    P,

    /** None. */
    N,
}

/** One layer of a court figure: a [fill], a [stroke] of [width] box units, and SVG path [data]. */
internal class CourtLayer(val fill: CourtInk, val stroke: CourtInk, val width: Float, val data: String)

private fun L(fill: CourtInk, stroke: CourtInk, width: Float, data: String) = CourtLayer(fill, stroke, width, data)

internal object CourtFigures {
    /** Width of the figure box, in units. */
    const val BoxWidth: Float = 52f

    /** Height of the figure box, in units. */
    const val BoxHeight: Float = 132f

    /** The division line runs from (0, [CutLeftY]) to ([BoxWidth], [CutRightY]). */
    const val CutLeftY: Float = 72f
    const val CutRightY: Float = 60f

    /** Width of the division line, in units (0.75 dp at 54 dp). */
    const val CutWidth: Float = 1.5f

    /** The layers of [rank] (a court) of [suit], upper half only, in drawing order. */
    fun layers(rank: Rank, suit: Suit): List<CourtLayer> = figures[index(rank, suit)]

    /** 0..11: Kings, Queens, Jacks, each in [Suit] order. */
    fun index(rank: Rank, suit: Suit): Int {
        require(rank.isCourt) { "$rank is not a court card" }
        return (Rank.King.ordinal - rank.ordinal) * Suit.entries.size + suit.ordinal
    }

    /** The half-figure clip: the box above the division line, in units. */
    fun halfClip(): Path = Path().apply {
        moveTo(0f, 0f)
        lineTo(BoxWidth, 0f)
        lineTo(BoxWidth, CutRightY)
        lineTo(0f, CutLeftY)
        close()
    }

    /** Each figure's layers parsed once, in [index] order, in the unscaled box. */
    val unitPaths: List<List<Path>> by lazy { figures.map { figure -> figure.map { parseSvgPath(it.data) } } }

    /** The compact face's bold head glyph of [rank], in a 20 × 20 box: crown (K), flower (Q), cap (J). */
    fun headGlyph(rank: Rank): String = when (rank) {
        Rank.King -> HeadKing
        Rank.Queen -> HeadQueen
        Rank.Jack -> HeadJack
        else -> throw IllegalArgumentException("$rank is not a court card")
    }

    /** Each head glyph parsed once, as Jack, Queen, King ([Rank.ordinal] − [Rank.Jack]). */
    val headUnitPaths: List<Path> by lazy {
        listOf(Rank.Jack, Rank.Queen, Rank.King).map { parseSvgPath(headGlyph(it)) }
    }

    /** All twelve figures, in [index] order. */
    val figures: List<List<CourtLayer>> = listOf(
        KingSpades,
        KingHearts,
        KingDiamonds,
        KingClubs,
        QueenSpades,
        QueenHearts,
        QueenDiamonds,
        QueenClubs,
        JackSpades,
        JackHearts,
        JackDiamonds,
        JackClubs,
    )
}

/** The King's crown: three points with balls. */
private const val HeadKing: String =
    "M2.6 16.4V6.2L6.6 10.4L10 3.4L13.4 10.4L17.4 6.2V16.4ZM1 4.6a1.6 1.6 0 1 0 3.2 0" +
        "a1.6 1.6 0 1 0 -3.2 0ZM8.4 2a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0ZM15.8 4.6" +
        "a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z"

/** The Queen's flower: a tulip with two leaves. */
private const val HeadQueen: String =
    "M5 9.6C4.4 5 6 2 8 1.4L10 4.4L12 1.4C14 2 15.6 5 15 9.6C13.6 11.6 6.4 11.6 5 9.6Z " +
        "M9.2 10.8h1.6V18.6H9.2Z M10 16.4C7 16.6 4.6 15 4 12.4C7 12.2 9.4 13.8 10 16.4Z " +
        "M10 16.4C13 16.6 15.4 15 16 12.4C13 12.2 10.6 13.8 10 16.4Z"

/** The Jack's cap: a beret with a feather. */
private const val HeadJack: String =
    "M1.8 11.6C1 7.6 4.8 4.8 10.2 4.8C15.6 4.8 19.2 7.4 18.4 10.8" +
        "C15.6 12.2 5 12.6 1.8 11.6Z M4.2 13.2H15.8V16.6H4.2Z M13.2 5.4" +
        "C14.4 2.2 17 0.6 19.4 0.8C18.6 3.2 16.6 5.2 14.2 6.4Z"

private val KingSpades: List<CourtLayer> = listOf(
    L(S, S, 2.0f, "M-1 92V52C-1 44 9 40 20 38.6H34C45 40 55 44 55 52V92Z"),
    L(B, S, 2.0f, "M23 46H31V92H23Z"),
    L(O, N, 0.0f, "M25.6 50h2.8v40h-2.8Z"),
    L(P, S, 2.0f, "M14 39.4C21 47 33 47 40 39.4L40 44.6C33 52.6 21 52.6 14 44.6Z"),
    L(S, N, 0.0f, "M18 45h2l-1 2.8ZM26 48.6h2l-1 2.8ZM34 45h2l-1 2.8Z"),
    L(N, S, 9.0f, "M39 44Q44.5 59 44 56"),
    L(N, S, 5.0f, "M39 44Q44.5 59 44 56"),
    L(P, S, 1.5f, "M42 51V9L44 3L46 9V51Z"),
    L(N, S, 1.5f, "M44 12V47"),
    L(O, S, 2.0f, "M36.6 50.4H51.4V54H36.6Z"),
    L(O, S, 2.0f, "M42.2 54H45.8V62H42.2Z"),
    L(P, S, 2.0f, "M40.6 57a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M18.4 19C16.4 25 17 31 19.4 34L20.4 21Z M35.6 19C37.6 25 37 31 34.6 34L33.6 21Z"),
    L(P, S, 1.5f, "M23.6 31V40H30.4V31Z"),
    L(P, S, 2.0f, "M19 25a8 9.6 0 1 0 16 0a8 9.6 0 1 0 -16 0Z"),
    L(
        S, N, 0.0f,
        "M22.3 23.6a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM29.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(
        S, S, 1.5f,
        "M19 26C19.4 34 22 39 25 41L27 37.6L29 41C32 39 34.6 34 35 26" +
            "C32 30 29.6 30.6 27 30.6C24.4 30.6 22 30 19 26Z",
    ),
    L(O, S, 2.0f, "M17 18V7L22 12L27 3L32 12L37 7V18Z"),
    L(
        S, N, 0.0f,
        "M20.8 15.2a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM25.8 15.2a1.2 1.2 0 1 0 2.4 0" +
            "a1.2 1.2 0 1 0 -2.4 0ZM30.8 15.2a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0Z",
    ),
)

private val KingHearts: List<CourtLayer> = listOf(
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(O, S, 2.0f, "M15 46L35 92H26L11 50Z"),
    L(P, S, 2.0f, "M13 39.4C20 47 32 47 39 39.4L39 44.6C32 52.6 20 52.6 13 44.6Z"),
    L(S, N, 0.0f, "M17 45h2l-1 2.8ZM25 48.6h2l-1 2.8ZM33 45h2l-1 2.8Z"),
    L(N, S, 9.0f, "M38 45Q41.5 57 39 54"),
    L(N, S, 5.0f, "M38 45Q41.5 57 39 54"),
    L(N, S, 4.4f, "M35 66L47.4 12"),
    L(N, O, 2.0f, "M35 66L47.4 12"),
    L(O, S, 2.0f, "M43.6 9a4.4 4.4 0 1 0 8.8 0a4.4 4.4 0 1 0 -8.8 0Z"),
    L(N, S, 2.0f, "M43.6 9H52.4"),
    L(P, S, 2.0f, "M36.2 54a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M17.4 19C15.4 25 16 31 18.4 34L19.4 21Z M34.6 19C36.6 25 36 31 33.6 34L32.6 21Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M26 15.4C32.4 15.4 34.2 20.6 34.2 24.4L35.8 28L33.8 29C33.2 32.8 30 34.6 26 34.6" +
            "C21 34.6 18.4 30 18.4 25C18.4 20 21 15.4 26 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M23.4 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM29.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(
        S, S, 1.5f,
        "M18.6 26.6C19 35 23 38.4 27.4 38.4C32 38.4 34.4 34 34 29.4" +
            "C31 31.6 28 31.8 25.6 31.4C23 31 20.6 29.4 18.6 26.6Z",
    ),
    L(O, S, 2.0f, "M16 18V11C17 4 24 4 26 9C28 4 35 4 36 11V18Z"),
    L(N, S, 2.0f, "M26 9V18M26 6V1M23.4 3.2H28.6"),
    L(
        S, N, 0.0f,
        "M19.8 14.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM29.8 14.6a1.2 1.2 0 1 0 2.4 0" +
            "a1.2 1.2 0 1 0 -2.4 0Z",
    ),
)

private val KingDiamonds: List<CourtLayer> = listOf(
    L(B, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(S, S, 2.0f, "M26 39L40 42C46 47 50 58 51 92H30Z"),
    L(P, S, 2.0f, "M13 39.4C20 47 32 47 39 39.4L39 44.6C32 52.6 20 52.6 13 44.6Z"),
    L(S, N, 0.0f, "M17 45h2l-1 2.8ZM25 48.6h2l-1 2.8ZM33 45h2l-1 2.8Z"),
    L(N, S, 9.0f, "M37 45Q40.5 55 38 52"),
    L(N, S, 5.0f, "M37 45Q40.5 55 38 52"),
    L(N, S, 4.4f, "M33 66L46 8"),
    L(N, O, 2.0f, "M33 66L46 8"),
    L(
        P, S, 2.0f,
        "M45.4 11.4C48.6 10.4 51.4 10.6 53.4 12C54.6 16 53.8 20.6 51.2 23.8" +
            "C48.4 22.2 45.8 20 43.2 17.4Z",
    ),
    L(P, S, 2.0f, "M35 52a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M33 16.4C24.4 13 19 18.4 18.8 23L16 27.6L18.6 28.8L18.4 31C19 34 22.4 35.2 26 34.8" +
            "C31.6 34.2 34.2 28 33.8 22.4Z",
    ),
    L(S, N, 0.0f, "M21.1 23.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
    L(
        S, S, 1.5f,
        "M33.6 24C33.8 32 29.6 36.6 24.4 36.8L22 39.4L21.4 35.6" +
            "C19.4 34.4 18.4 32.4 18.4 29.6C21 31.2 24 31.4 26.6 30.6" +
            "C29.4 29.8 31.6 27.4 33.6 24Z",
    ),
    L(O, S, 2.0f, "M16 18L17 8L21.4 12L26 7L30.6 12L35 8L36 18Z"),
    L(N, S, 2.2f, "M26 7V0.6M23.2 3.2H28.8"),
    L(S, N, 0.0f, "M16.4 14.4H35.6V16H16.4Z"),
)

private val KingClubs: List<CourtLayer> = listOf(
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(B, S, 2.0f, "M35 41C43 44 48 54 50 92H38Z"),
    L(O, S, 2.0f, "M24.6 46H27.4V92H24.6Z"),
    L(P, S, 2.0f, "M13 39.4C20 47 32 47 39 39.4L39 44.6C32 52.6 20 52.6 13 44.6Z"),
    L(S, N, 0.0f, "M17 45h2l-1 2.8ZM25 48.6h2l-1 2.8ZM33 45h2l-1 2.8Z"),
    L(N, S, 9.0f, "M38 45Q42.5 58 41 55"),
    L(N, B, 5.0f, "M38 45Q42.5 58 41 55"),
    L(O, S, 2.0f, "M36 45a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z"),
    L(N, S, 1.8f, "M36 45H48M42 39V33M39.4 35.6H44.6"),
    L(P, S, 2.0f, "M38.2 55a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M17.4 19C15.4 25 16 31 18.4 34L19.4 21Z M34.6 19C36.6 25 36 31 33.6 34L32.6 21Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M26 15.4C19.6 15.4 17.8 20.6 17.8 24.4L16.2 28L18.2 29C18.8 32.8 22 34.6 26 34.6" +
            "C31 34.6 33.6 30 33.6 25C33.6 20 31 15.4 26 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M26.2 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM20.3 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(
        S, S, 1.5f,
        "M33.6 24C33.8 32 29.6 36.6 24.4 36.8L22 39.4L21.4 35.6" +
            "C19.4 34.4 18.4 32.4 18.4 29.6C21 31.2 24 31.4 26.6 30.6" +
            "C29.4 29.8 31.6 27.4 33.6 24Z",
    ),
    L(
        O, S, 2.0f,
        "M16 18V9C18 12 20 12 21 9.4C22 4.4 24.4 2.4 26 2.4C27.6 2.4 30 4.4 31 9.4" +
            "C32 12 34 12 36 9V18Z",
    ),
    L(S, N, 0.0f, "M24.4 14.8a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0Z"),
)

private val QueenSpades: List<CourtLayer> = listOf(
    L(S, S, 1.5f, "M17.4 44C14.4 30 16 14 27 13.6C38 14 39.6 30 36.6 44C33 40 21 40 17.4 44Z"),
    L(B, S, 2.0f, "M-1 92V52C-1 44 9 40 20 38.6H34C45 40 55 44 55 52V92Z"),
    L(S, S, 2.0f, "M14 46C8 54 4 70 3 92H22Z M40 46C46 54 50 70 51 92H32Z"),
    L(P, S, 1.5f, "M19 38.6L27 49L35 38.6Z"),
    L(N, S, 9.0f, "M39 45Q44.5 57 44 54"),
    L(N, B, 5.0f, "M39 45Q44.5 57 44 54"),
    L(N, S, 4.4f, "M44 12V66"),
    L(N, O, 2.0f, "M44 12V66"),
    L(O, S, 2.0f, "M44 2L48 7.6L44 13.2L40 7.6Z"),
    L(P, S, 2.0f, "M40.6 54a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(P, S, 1.5f, "M23.6 31V40H30.4V31Z"),
    L(
        P, S, 2.0f,
        "M27 15.4C33.4 15.4 35.2 20.6 35.2 24.4L36.8 28L34.8 29C34.2 32.8 31 34.6 27 34.6" +
            "C22 34.6 19.4 30 19.4 25C19.4 20 22 15.4 27 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M24.4 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM30.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(O, S, 2.0f, "M18 17L17.4 10L22.4 13.4L27 8L31.6 13.4L36.6 10L36 17Z"),
    L(
        P, S, 1.5f,
        "M15.6 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0ZM25.2 6.8a1.8 1.8 0 1 0 3.6 0" +
            "a1.8 1.8 0 1 0 -3.6 0ZM34.8 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0Z",
    ),
)

private val QueenHearts: List<CourtLayer> = listOf(
    L(S, S, 1.5f, "M16.4 44C13.4 30 15 14 26 13.6C37 14 38.6 30 35.6 44C32 40 20 40 16.4 44Z"),
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(O, S, 2.0f, "M17 44C21 50 31 50 35 44L39 92H13Z"),
    L(P, S, 1.5f, "M18 38.6L26 49L34 38.6Z"),
    L(N, S, 9.0f, "M38 45Q42 57 40 54"),
    L(N, S, 5.0f, "M38 45Q42 57 40 54"),
    L(N, S, 2.0f, "M40 54C41 44 43 34 45.6 26"),
    L(B, S, 1.5f, "M42.2 40C38 39.4 36.4 35.4 37.6 32.4C40.8 33 42.8 36 42.2 40Z"),
    L(
        S, S, 2.0f,
        "M39.6 19.6C39.6 15 42.6 13 46 13C49.4 13 52.4 15 52.4 19.6" +
            "C52.4 24.2 49.4 26.6 46 26.6C42.6 26.6 39.6 24.2 39.6 19.6Z",
    ),
    L(
        N, P, 1.5f,
        "M42.4 18C44.4 15.6 47.6 15.6 49.6 18M42.2 21.8C44.8 24 47.2 24 49.8 21.8M46 16.4" +
            "V19.4",
    ),
    L(P, S, 2.0f, "M36.6 54a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(P, S, 2.0f, "M18 25a8 9.6 0 1 0 16 0a8 9.6 0 1 0 -16 0Z"),
    L(
        S, N, 0.0f,
        "M21.3 23.6a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM28.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(O, S, 2.0f, "M17 17L16.4 10L21.4 13.4L26 8L30.6 13.4L35.6 10L35 17Z"),
    L(
        P, S, 1.5f,
        "M14.6 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0ZM24.2 6.8a1.8 1.8 0 1 0 3.6 0" +
            "a1.8 1.8 0 1 0 -3.6 0ZM33.8 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0Z",
    ),
)

private val QueenDiamonds: List<CourtLayer> = listOf(
    L(S, S, 1.5f, "M33 44C37 30 35 15 27 13C19 11.6 15.6 16 16 20L30 32Z"),
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(B, S, 2.0f, "M36 40C44 44 48 56 50 92H38Z"),
    L(O, S, 1.5f, "M18 38.6L26 49L34 38.6Z"),
    L(N, S, 9.0f, "M37 45Q41 56 39 53"),
    L(N, S, 5.0f, "M37 45Q41 56 39 53"),
    L(P, S, 1.6f, "M39 52L33.4 28A22 22 0 0 1 54 34Z"),
    L(N, S, 1.5f, "M39 52L38 28.4M39 52L43.2 28.6M39 52L48 30.6M39 52L52 33.4"),
    L(O, S, 1.5f, "M36.8 52a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0Z"),
    L(P, S, 2.0f, "M36.2 54.6a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M33 16.4C24.4 13 19 18.4 18.8 23L16 27.6L18.6 28.8L18.4 31C19 34 22.4 35.2 26 34.8" +
            "C31.6 34.2 34.2 28 33.8 22.4Z",
    ),
    L(S, N, 0.0f, "M21.1 23.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
    L(O, S, 2.0f, "M18 17L17.4 10L22.4 13.4L27 8L31.6 13.4L36.6 10L36 17Z"),
    L(
        P, S, 1.5f,
        "M15.6 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0ZM25.2 6.8a1.8 1.8 0 1 0 3.6 0" +
            "a1.8 1.8 0 1 0 -3.6 0ZM34.8 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0Z",
    ),
)

private val QueenClubs: List<CourtLayer> = listOf(
    L(S, S, 1.5f, "M16.4 44C13.4 30 15 14 26 13.6C37 14 38.6 30 35.6 44C32 40 20 40 16.4 44Z"),
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(O, S, 2.0f, "M14 46C8 54 4 70 3 92H18Z M38 46C44 54 48 70 49 92H34Z"),
    L(B, S, 1.5f, "M18 38.6L26 49L34 38.6Z"),
    L(N, S, 9.0f, "M38 45Q42.5 59 41 56"),
    L(N, S, 5.0f, "M38 45Q42.5 59 41 56"),
    L(N, S, 2.0f, "M41.4 56C42 46 43 38 45 30"),
    L(B, S, 1.5f, "M43 46C47 46.8 50 44.4 50 41C46.6 40.4 43.6 42.6 43 46Z"),
    L(
        O, S, 2.0f,
        "M40.4 30.6C39 24.6 40.6 19.6 43.4 18.6L45.2 22L47 18.6C50 19.8 51.4 24.6 49.6 30.6" +
            "C46.8 33.2 43.2 33.2 40.4 30.6Z",
    ),
    L(P, S, 2.0f, "M38 56a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M26 15.4C19.6 15.4 17.8 20.6 17.8 24.4L16.2 28L18.2 29C18.8 32.8 22 34.6 26 34.6" +
            "C31 34.6 33.6 30 33.6 25C33.6 20 31 15.4 26 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M26.2 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM20.3 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(O, S, 2.0f, "M17 17L16.4 10L21.4 13.4L26 8L30.6 13.4L35.6 10L35 17Z"),
    L(
        P, S, 1.5f,
        "M14.6 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0ZM24.2 6.8a1.8 1.8 0 1 0 3.6 0" +
            "a1.8 1.8 0 1 0 -3.6 0ZM33.8 9a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0Z",
    ),
)

private val JackSpades: List<CourtLayer> = listOf(
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(B, S, 2.0f, "M26 40L34 92H18Z"),
    L(P, S, 1.5f, "M16 38L19 43L22.6 40.4L26 44.6L29.4 40.4L33 43L36 38L31 35.2H21Z"),
    L(N, S, 9.0f, "M38 45Q44 58 44 55"),
    L(N, S, 5.0f, "M38 45Q44 58 44 55"),
    L(N, S, 4.2f, "M44 8V68"),
    L(N, O, 1.8f, "M44 8V68"),
    L(P, S, 1.6f, "M44 13L51.6 11.4C52.8 14.8 52.8 18.6 51.4 22L44 19.4Z"),
    L(S, S, 1.5f, "M44 14.6L38.4 16.2L44 17.8Z"),
    L(S, S, 1.5f, "M44 1L46 7.4L44 9L42 7.4Z"),
    L(P, S, 2.0f, "M40.6 55a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M32.6 19C38 23 38 32 34.6 37C32.4 36 31.4 31 31.6 27Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M33 16.4C24.4 13 19 18.4 18.8 23L16 27.6L18.6 28.8L18.4 31C19 34 22.4 35.2 26 34.8" +
            "C31.6 34.2 34.2 28 33.8 22.4Z",
    ),
    L(S, N, 0.0f, "M21.1 23.2a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0Z"),
    L(B, S, 2.0f, "M15 17C16 9 28 6 37.4 11.6C35.4 16 28 17.4 15 17Z"),
    L(N, S, 1.8f, "M32 9.4C35 4 40 2.4 42 3.4"),
)

private val JackHearts: List<CourtLayer> = listOf(
    L(O, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(S, S, 2.0f, "M17 41C10 46 5 60 4 92H24Z"),
    L(P, S, 1.5f, "M16 38L19 43L22.6 40.4L26 44.6L29.4 40.4L33 43L36 38L31 35.2H21Z"),
    L(N, S, 9.0f, "M38 45Q42 57 40 54"),
    L(N, O, 5.0f, "M38 45Q42 57 40 54"),
    L(N, B, 2.0f, "M40 54C41 44 42.6 36 44.4 30"),
    L(
        P, S, 1.6f,
        "M44.4 30C41.6 24 42.6 14 48.6 7.6C53.6 12.6 53.6 21.6 49.4 27.6" +
            "C47.8 29.6 46 30.4 44.4 30Z",
    ),
    L(N, S, 1.5f, "M44.4 30L48.6 10M45.8 23.4L43 22M47 17.6L50.6 17M45.6 25.6L49.6 25"),
    L(P, S, 2.0f, "M36.6 54a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M19.4 19C14 23 14 32 17.4 37C19.6 36 20.6 31 20.4 27Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M26 15.4C32.4 15.4 34.2 20.6 34.2 24.4L35.8 28L33.8 29C33.2 32.8 30 34.6 26 34.6" +
            "C21 34.6 18.4 30 18.4 25C18.4 20 21 15.4 26 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M23.4 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM29.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(S, S, 2.0f, "M17 16C17.6 8.6 22.6 5 27.6 5C33 5 36.4 9 36.4 15.6Z"),
    L(S, S, 1.5f, "M13.6 15.4H39.4V18H13.6Z"),
    L(N, O, 1.6f, "M19.6 12.6C24 10.8 30.6 10.8 34.4 12.6"),
)

private val JackDiamonds: List<CourtLayer> = listOf(
    L(S, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(O, S, 2.0f, "M23 44H29V92H23Z"),
    L(
        S, N, 0.0f,
        "M24.8 50a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM24.8 56a1.2 1.2 0 1 0 2.4 0" +
            "a1.2 1.2 0 1 0 -2.4 0Z",
    ),
    L(B, S, 1.5f, "M16 38L19 43L22.6 40.4L26 44.6L29.4 40.4L33 43L36 38L31 35.2H21Z"),
    L(N, S, 9.0f, "M38 45Q34.5 57 37 54"),
    L(N, S, 5.0f, "M38 45Q34.5 57 37 54"),
    L(
        O, S, 1.6f,
        "M33.6 51.6C40 55 46.6 52.4 48.4 44.6L45.6 42.4L53.6 37L54.6 46.6L51.8 45.6" +
            "C49.6 56.4 41 61 33 56.4Z",
    ),
    L(N, S, 1.5f, "M42.6 54.4L43.4 58"),
    L(P, S, 2.0f, "M33.6 54a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M17.4 19C15.4 25 16 31 18.4 34L19.4 21Z M34.6 19C36.6 25 36 31 33.6 34L32.6 21Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(P, S, 2.0f, "M18 25a8 9.6 0 1 0 16 0a8 9.6 0 1 0 -16 0Z"),
    L(
        S, N, 0.0f,
        "M21.3 23.6a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0ZM28.1 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(O, S, 2.0f, "M16.6 17C16.6 10.4 21 8 26 8C31 8 35.4 10.4 35.4 17Z"),
    L(S, S, 1.5f, "M15.4 16.4H36.6V19H15.4Z"),
    L(P, S, 1.5f, "M31.4 9.6C34.6 4.4 40 2.6 44 4C41 7.6 36.6 9.6 31.6 10.4Z"),
)

private val JackClubs: List<CourtLayer> = listOf(
    L(B, S, 2.0f, "M-2 92V52C-2 44 8 40 19 38.6H33C44 40 54 44 54 52V92Z"),
    L(S, S, 2.0f, "M34 40C42 43 48 54 50 92H36Z M18 40C10 44 4 56 2 92H16Z"),
    L(P, S, 1.5f, "M16 38L19 43L22.6 40.4L26 44.6L29.4 40.4L33 43L36 38L31 35.2H21Z"),
    L(N, S, 9.0f, "M38 45Q35 55 38 52"),
    L(N, B, 5.0f, "M38 45Q35 55 38 52"),
    L(N, S, 2.0f, "M30 66L48.6 6"),
    L(S, S, 1.5f, "M49.6 2.4L50 10L45.2 8Z"),
    L(O, S, 1.5f, "M31.6 60.6L27.8 60.2L30.4 56.6Z M33 56L29.2 55.6L31.8 52Z"),
    L(P, S, 2.0f, "M34.6 52a3.4 3.2 0 1 0 6.8 0a3.4 3.2 0 1 0 -6.8 0Z"),
    L(S, S, 1.5f, "M32.6 19C38 23 38 32 34.6 37C32.4 36 31.4 31 31.6 27Z"),
    L(P, S, 1.5f, "M22.6 31V40H29.4V31Z"),
    L(
        P, S, 2.0f,
        "M26 15.4C19.6 15.4 17.8 20.6 17.8 24.4L16.2 28L18.2 29C18.8 32.8 22 34.6 26 34.6" +
            "C31 34.6 33.6 30 33.6 25C33.6 20 31 15.4 26 15.4Z",
    ),
    L(
        S, N, 0.0f,
        "M26.2 23.6a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0ZM20.3 23.6a1.3 1.3 0 1 0 2.6 0" +
            "a1.3 1.3 0 1 0 -2.6 0Z",
    ),
    L(
        S, S, 2.0f,
        "M16.6 18.4C15.4 9.4 20.4 4.6 26.8 4.6C33 4.6 37.4 9 36 18.4" +
            "C30.6 15.4 22 15.4 16.6 18.4Z",
    ),
    L(O, S, 1.5f, "M16.8 18.6C22 15.6 30.6 15.6 35.8 18.6L35.6 20.8C30.6 18 22 18 17 20.8Z"),
    L(N, S, 1.8f, "M18.4 8.6C14.4 7.6 11 10 10.6 13.6"),
    L(O, S, 1.5f, "M8.6 15a2 2 0 1 0 4 0a2 2 0 1 0 -4 0Z"),
)
