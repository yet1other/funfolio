package ge.yet.game.fruitmerge.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.uikit.game.FamilyMarkCount
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.drawPieceMark
import ge.yet.game.uikit.game.inkMarkFor
import ge.yet.game.uikit.motion.Squash
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.CoralAccent
import ge.yet.game.uikit.theme.DarkWarm
import ge.yet.game.uikit.theme.ErrorCrimson
import ge.yet.game.uikit.theme.TerracottaBrand
import ge.yet.game.uikit.theme.WarmSilver
import kotlin.math.abs

/**
 * Pressed Paper fruit: a flat paper disc cut from the palette, with a stem
 * notch, a pressed mark and a 3 dp-equivalent lower shade so stacked discs
 * separate. Tiers 1–6 use the six marks; tiers 7–10 use the same marks
 * doubled. Size and mark are the second signal, so colour is never the only one.
 *
 * The physics radius is the disc radius; nothing here changes the domain.
 * Falling stretches the disc (to 0.9 × 1.1) and an impact squashes it (to
 * 1.12 × 0.89), always keeping its area.
 */
internal fun DrawScope.drawFruit(
    level: FruitLevel,
    center: Offset,
    radius: Float,
    angleRadians: Float,
    verticalVelocity: Float,
    impact: Float,
    danger: DangerVisual,
    alpha: Float,
    merging: Boolean = false,
    isDark: Boolean = false,
) {
    if (radius <= 0f || alpha <= 0f) return
    val fill = paperFruitColor(level)
    val ink = inkMarkFor(fill)
    val squash = fruitSquash(verticalVelocity, impact)
    val tilt = visualTiltDegrees(angleRadians)
    scale(scaleX = squash.scaleX, scaleY = squash.scaleY, pivot = center) {
        rotate(degrees = tilt, pivot = center) {
            val disc = Path().apply { addOval(Rect(center, radius)) }
            drawPath(disc, fill, alpha = alpha)
            // The lower shade: a crescent along the bottom of the disc.
            clipPath(disc) {
                drawCircle(
                    color = AnthropicNearBlack.copy(alpha = LOWER_SHADE_ALPHA),
                    radius = radius,
                    center = center + Offset(0f, radius * 0.16f),
                    alpha = alpha,
                )
                drawCircle(fill, radius = radius, center = center - Offset(0f, radius * 0.02f), alpha = alpha)
            }
            drawStemNotch(center, radius, fill, if (isDark) WarmSilver else DarkWarm, alpha)
            drawPieceMark(
                mark = fruitMark(level),
                center = center,
                cellSize = radius * 1.5f,
                color = ink.copy(alpha = ink.alpha * alpha),
                doubled = fruitMarkDoubled(level),
            )
        }
    }
}

/** The stem notch: a small V cut into the top of the disc, with a short stem. */
private fun DrawScope.drawStemNotch(center: Offset, radius: Float, fill: Color, stem: Color, alpha: Float) {
    val top = Offset(center.x, center.y - radius)
    val w = radius * 0.16f
    val notch = Path().apply {
        moveTo(top.x - w, top.y - 1f)
        lineTo(top.x, top.y + w * 1.1f)
        lineTo(top.x + w, top.y - 1f)
        close()
    }
    drawPath(notch, AnthropicNearBlack.copy(alpha = 0.28f), alpha = alpha)
    drawLine(
        color = stem,
        start = Offset(top.x, top.y + w * 0.6f),
        end = Offset(top.x + w * 0.5f, top.y - w * 1.4f),
        strokeWidth = (radius * 0.07f).coerceAtLeast(1f),
        alpha = alpha,
    )
}

/** Shade under each disc so stacked discs separate. */
private const val LOWER_SHADE_ALPHA = 0.18f

/** The disc's squash or stretch, keeping its area. */
internal fun fruitSquash(verticalVelocity: Float, impact: Float): Squash {
    if (impact > 0f) return Squash.lerp(ImpactSquash, impact.coerceIn(0f, 1f))
    val falling = (abs(verticalVelocity) * 0.35f).coerceIn(0f, 1f)
    return Squash.lerp(FallStretch, falling)
}

/** Impact squash from the Motion board: 1.12 × 0.89. */
internal val ImpactSquash: Squash = Squash.horizontal(1.12f)

/** Drop stretch from the Motion board: 0.9 × 1.1. */
internal val FallStretch: Squash = Squash.vertical(1.1f)

/** The mark of [level]: the six family marks, repeated from tier 7. */
internal fun fruitMark(level: FruitLevel): PieceMark = PieceMark.entries[level.ordinal % FamilyMarkCount]

/** Tiers 7–10 carry their mark doubled. */
internal fun fruitMarkDoubled(level: FruitLevel): Boolean = level.ordinal >= FamilyMarkCount

/**
 * Tier colours from the Fruit Merge board: palette colours, or a named mix of
 * two, replacing the Material greens and reds the renderer used before.
 */
internal fun paperFruitColor(level: FruitLevel): Color = when (level) {
    FruitLevel.BLUEBERRY -> Color(0xFF3A74A5)   // FocusBlue 60 · DarkWarm 40
    FruitLevel.RASPBERRY -> Color(0xFFC0473E)   // Crimson 70 · Coral 30
    FruitLevel.STRAWBERRY -> ErrorCrimson
    FruitLevel.LIME -> Color(0xFF8E875A)        // Olive 70 · Ochre 30
    FruitLevel.MANDARIN -> CoralAccent
    FruitLevel.APPLE -> TerracottaBrand
    FruitLevel.PEAR -> Color(0xFFB89555)        // Ochre 70 · Olive 30
    FruitLevel.PEACH -> Color(0xFFE6AB96)       // Coral 60 · Ivory 40
    FruitLevel.PINEAPPLE -> Color(0xFFD8A051)   // Ochre
    FruitLevel.WATERMELON -> Color(0xFF6E7C5E)  // Olive
}
