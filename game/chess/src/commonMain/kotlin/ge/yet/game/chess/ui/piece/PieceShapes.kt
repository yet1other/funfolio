package ge.yet.game.chess.ui.piece

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import ge.yet.game.chess.domain.rules.ChessPieceType

/**
 * Original flat paper cuts for the six pieces, in a unit square (0..1, y down,
 * every base sits on y = 0.84). Built once and drawn scaled, so the draw path
 * allocates nothing.
 *
 * - pawn: a disc on a short trapezoid;
 * - rook: a block with two square cut notches;
 * - knight: a folded paper head, two angled planes with a fold line;
 * - bishop: a tall drop with a diagonal slit;
 * - queen: a fan of three points on a base;
 * - king: a tall base with a cut cross slot.
 */
internal object PieceShapes {
    private val outlines: Array<Path> = Array(ChessPieceType.entries.size) { build(ChessPieceType.entries[it]) }

    /** The knight's fold line, drawn as a stroke over the fill (unit coordinates). */
    val knightFoldStart = Offset(0.55f, 0.24f)
    val knightFoldEnd = Offset(0.47f, 0.62f)

    fun outline(type: ChessPieceType): Path = outlines[type.ordinal]

    private fun build(type: ChessPieceType): Path = when (type) {
        ChessPieceType.PAWN -> union(
            circle(0.5f, 0.36f, 0.135f),
            polygon(0.40f, 0.50f, 0.60f, 0.50f, 0.74f, 0.84f, 0.26f, 0.84f),
        )
        ChessPieceType.ROOK -> difference(
            union(
                rect(0.30f, 0.28f, 0.70f, 0.78f),
                rect(0.22f, 0.74f, 0.78f, 0.84f),
            ),
            union(rect(0.39f, 0.27f, 0.46f, 0.39f), rect(0.54f, 0.27f, 0.61f, 0.39f)),
        )
        ChessPieceType.KNIGHT -> polygon(
            0.28f, 0.84f,
            0.72f, 0.84f,
            0.68f, 0.62f,
            0.74f, 0.42f,
            0.55f, 0.18f,
            0.44f, 0.24f,
            0.26f, 0.40f,
            0.30f, 0.50f,
            0.44f, 0.46f,
            0.36f, 0.64f,
        )
        ChessPieceType.BISHOP -> difference(
            union(drop(), rect(0.26f, 0.76f, 0.74f, 0.84f)),
            polygon(0.52f, 0.30f, 0.58f, 0.34f, 0.46f, 0.52f, 0.40f, 0.48f),
        )
        ChessPieceType.QUEEN -> polygon(
            0.24f, 0.84f,
            0.76f, 0.84f,
            0.70f, 0.60f,
            0.80f, 0.24f,
            0.61f, 0.46f,
            0.50f, 0.16f,
            0.39f, 0.46f,
            0.20f, 0.24f,
            0.30f, 0.60f,
        )
        ChessPieceType.KING -> difference(
            union(
                roundRect(0.31f, 0.20f, 0.69f, 0.80f, 0.10f),
                rect(0.22f, 0.74f, 0.78f, 0.84f),
            ),
            union(rect(0.47f, 0.28f, 0.53f, 0.56f), rect(0.39f, 0.36f, 0.61f, 0.42f)),
        )
    }

    private fun drop(): Path = Path().apply {
        moveTo(0.5f, 0.14f)
        cubicTo(0.62f, 0.30f, 0.70f, 0.46f, 0.66f, 0.62f)
        cubicTo(0.64f, 0.70f, 0.60f, 0.76f, 0.58f, 0.80f)
        lineTo(0.42f, 0.80f)
        cubicTo(0.40f, 0.76f, 0.36f, 0.70f, 0.34f, 0.62f)
        cubicTo(0.30f, 0.46f, 0.38f, 0.30f, 0.5f, 0.14f)
        close()
    }

    private fun circle(cx: Float, cy: Float, r: Float) = Path().apply {
        addOval(Rect(cx - r, cy - r, cx + r, cy + r))
    }

    private fun rect(l: Float, t: Float, r: Float, b: Float) = Path().apply { addRect(Rect(l, t, r, b)) }

    private fun roundRect(l: Float, t: Float, r: Float, b: Float, radius: Float) = Path().apply {
        addRoundRect(RoundRect(Rect(l, t, r, b), CornerRadius(radius)))
    }

    private fun polygon(vararg xy: Float) = Path().apply {
        moveTo(xy[0], xy[1])
        var i = 2
        while (i < xy.size) {
            lineTo(xy[i], xy[i + 1])
            i += 2
        }
        close()
    }

    private fun union(a: Path, b: Path) = Path().apply { op(a, b, PathOperation.Union) }
    private fun difference(a: Path, b: Path) = Path().apply { op(a, b, PathOperation.Difference) }
}
