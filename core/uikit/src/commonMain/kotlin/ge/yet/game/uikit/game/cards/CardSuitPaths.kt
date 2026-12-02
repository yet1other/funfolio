package ge.yet.game.uikit.game.cards

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/**
 * The four suit shapes of the shared card, as SVG path data in a
 * [SuitBox] × [SuitBox] box. They are original drawings (brief "Evidence and
 * provenance"), redrawn on 2026-12-02 as one closed outline each, so a
 * filled suit has no holes and an outlined suit (the foundation slots) has
 * no crossing lines. Copied unchanged from the `SUIT` table of
 * `Cards.dc.html`.
 */
internal object CardSuitPaths {
    /** Side of the box the suit path data is drawn in. */
    const val SuitBox: Float = 20f

    const val Hearts: String =
        "M10 18.2C4.6 14 1.4 10.8 1.4 6.9C1.4 4.1 3.4 2 6 2C7.8 2 9.2 3 10 4.6C10.8 3 12.2 2 14 2" +
            "C16.6 2 18.6 4.1 18.6 6.9C18.6 10.8 15.4 14 10 18.2Z"

    const val Diamonds: String =
        "M10 1C11.6 4.4 14.2 7.4 17.6 10C14.2 12.6 11.6 15.6 10 19C8.4 15.6 5.8 12.6 2.4 10" +
            "C5.8 7.4 8.4 4.4 10 1Z"

    const val Spades: String =
        "M10 1.4C13 5 18.2 8 18.2 12C18.2 14.4 16.4 16 14.2 16C12.8 16 11.6 15.4 10.9 14.4" +
            "C11.1 16 11.8 17.4 13.4 18.6H6.6C8.2 17.4 8.9 16 9.1 14.4C8.4 15.4 7.2 16 5.8 16" +
            "C3.6 16 1.8 14.4 1.8 12C1.8 8 7 5 10 1.4Z"

    const val Clubs: String =
        "M6.6 18.6C8.6 17.4 9.3 15.6 8.49 13.54A3.9 3.9 0 1 1 6.87 7.73A3.9 3.9 0 1 1 13.13 7.73" +
            "A3.9 3.9 0 1 1 11.51 13.54C10.7 15.6 11.4 17.4 13.4 18.6Z"

    /** The path data of [suit]. */
    fun data(suit: Suit): String = when (suit) {
        Suit.Spades -> Spades
        Suit.Hearts -> Hearts
        Suit.Diamonds -> Diamonds
        Suit.Clubs -> Clubs
    }

    /** Each suit parsed once, in [Suit] order, in the unscaled box. */
    val unitPaths: List<Path> by lazy { Suit.entries.map { parseSvgPath(data(it)) } }
}

/** Parses SVG path data into a new [Path]. */
internal fun parseSvgPath(data: String): Path = PathParser().parsePathString(data).toPath()
