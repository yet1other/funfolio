package ge.yet.game.uikit.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Pressed Paper shape scale, in dp. */
object FunfolioShapeTokens {
    val xs = 4.dp   // cells, tiles under 40 dp
    val sm = 8.dp   // 2048 tiles, chips inside a pane
    val md = 14.dp  // buttons, fields, score chips
    val lg = 22.dp  // catalog cards, result panel
    val xl = 28.dp  // sheet top, dialogs
    val notch = 12.dp
}

val FunfolioShapes = Shapes(
    extraSmall = RoundedCornerShape(FunfolioShapeTokens.xs),
    small = RoundedCornerShape(FunfolioShapeTokens.sm),
    medium = RoundedCornerShape(FunfolioShapeTokens.md),
    large = RoundedCornerShape(FunfolioShapeTokens.lg),
    extraLarge = RoundedCornerShape(FunfolioShapeTokens.xl),
)

/**
 * A rounded rectangle whose top-end corner is cut by a straight [notch] chamfer.
 * The folio notch of the game boards and the 2048 tiles from 128 up.
 * The chamfer follows the layout direction: top-right in LTR, top-left in RTL.
 */
class NotchShape(
    private val cornerRadius: Dp = FunfolioShapeTokens.lg,
    private val notch: Dp = FunfolioShapeTokens.notch,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val maxCut = minOf(size.width, size.height) / 2f
        val r = with(density) { cornerRadius.toPx() }.coerceIn(0f, maxCut)
        val n = with(density) { notch.toPx() }.coerceIn(0f, maxCut)
        val radius = CornerRadius(r)
        val rounded = RoundRect(
            left = 0f, top = 0f, right = size.width, bottom = size.height,
            topLeftCornerRadius = if (layoutDirection == LayoutDirection.Ltr) radius else CornerRadius.Zero,
            topRightCornerRadius = if (layoutDirection == LayoutDirection.Ltr) CornerRadius.Zero else radius,
            bottomRightCornerRadius = radius,
            bottomLeftCornerRadius = radius,
        )
        val path = Path().apply { addRoundRect(rounded) }
        val cut = Path().apply {
            if (layoutDirection == LayoutDirection.Ltr) {
                moveTo(size.width - n, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, n)
            } else {
                moveTo(n, 0f)
                lineTo(0f, 0f)
                lineTo(0f, n)
            }
            close()
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, path, cut))
    }

    override fun equals(other: Any?): Boolean =
        other is NotchShape && other.cornerRadius == cornerRadius && other.notch == notch

    override fun hashCode(): Int = 31 * cornerRadius.hashCode() + notch.hashCode()

    override fun toString(): String = "NotchShape(cornerRadius=$cornerRadius, notch=$notch)"
}
