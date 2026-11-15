package ge.yet.game.fruitmerge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import ge.yet.game.uikit.theme.AnthropicNearBlack
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.theme.NotchShape
import ge.yet.game.uikit.theme.crease
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ge.yet.game.fruitmerge.domain.model.FruitBody
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.domain.engine.FruitMergeEngine
import ge.yet.game.fruitmerge.domain.model.FruitMergeState
import ge.yet.game.fruitmerge.domain.model.RunPhase
import ge.yet.game.fruitmerge.domain.model.TargetingMode
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun FruitMergeBoard(
    game: FruitMergeState,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    boardDescription: String,
    dangerDescription: String,
    onClearTarget: (Long) -> Unit,
    showPreview: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalFunfolioColors.current.isDark
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerLow
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val creaseIdle = MaterialTheme.colorScheme.outline
    val guide = MaterialTheme.colorScheme.tertiary
    val clearTarget = MaterialTheme.colorScheme.primary
    val sheetShape = remember { NotchShape(cornerRadius = 18.dp, notch = 12.dp) }
    val targetingClear = game.targetingMode == TargetingMode.CLEAR
    val latestBodies = rememberUpdatedState(game.bodies)
    val latestClearTarget = rememberUpdatedState(onClearTarget)
    val shakeTransform = shakeVisualTransform(game.shakeStepsRemaining, reducedMotion)
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = shakeTransform.translationXDp.dp.toPx()
                rotationZ = shakeTransform.rotationDegrees
            }
            .fruitMergeClearPointerInput(
                enabled = game.phase == RunPhase.PLAYING && targetingClear,
                bodies = { latestBodies.value },
                onClearTarget = { latestClearTarget.value(it) },
            )
            .semantics {
                contentDescription = if (game.dangerSeconds > 0f) {
                    "$boardDescription. $dangerDescription"
                } else {
                    boardDescription
                }
            },
    ) {
        val transform = BoardTransform(size)
        // The play space is a sheet of paper with the folio notch, not a crate.
        val sheet = sheetShape.createOutline(Size(transform.side, transform.side), layoutDirection, this)
        translate(transform.origin.x, transform.origin.y) {
            drawOutline(sheet, sheetColor)
            drawOutline(sheet, hairline, style = Stroke(width = 1.dp.toPx()))
        }

        // The crease: the danger line is a fold that deepens while a fruit sits over it.
        val fold = creaseStyle(game.dangerSeconds)
        val dangerY = transform.worldY(FruitMergeEngine.DANGER_Y)
        val creaseStart = transform.origin.x + transform.side * 0.03f
        val creaseEnd = transform.origin.x + transform.side * 0.97f
        if (fold.risk > 0f) {
            drawRect(
                color = AnthropicNearBlack.copy(alpha = CREASE_SHADE_ALPHA * fold.risk),
                topLeft = Offset(creaseStart, dangerY),
                size = Size(creaseEnd - creaseStart, CREASE_SHADE_HEIGHT.toPx() * fold.risk),
            )
        }
        drawLine(
            color = lerp(creaseIdle, crease(fold.risk), fold.risk),
            start = Offset(creaseStart, dangerY),
            end = Offset(creaseEnd, dangerY),
            strokeWidth = (1.5f + fold.risk).dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(CREASE_DASH.toPx(), fold.dashGap.dp.toPx()),
            ),
        )
        // Tick notches count down along the fold, so the risk reads without colour.
        repeat(CREASE_TICKS) { index ->
            val x = creaseEnd - (index + 1) * CREASE_TICK_SPACING.toPx()
            val live = index < fold.ticksLeft
            drawLine(
                color = if (live) lerp(creaseIdle, crease(1f), fold.risk) else creaseIdle.copy(alpha = 0.35f),
                start = Offset(x, dangerY - CREASE_TICK_LENGTH.toPx()),
                end = Offset(x, dangerY + CREASE_TICK_LENGTH.toPx()),
                strokeWidth = 1.5.dp.toPx(),
            )
        }

        if (game.phase == RunPhase.PLAYING && !targetingClear) {
            val previewCenter = transform.world(game.previewX, PREVIEW_Y)
            val guideOpacity = guideAlpha(game.dropCooldownSeconds)
            val dotStartY = previewCenter.y + game.previewLevel.radius * transform.side * 1.25f
            val dotEndY = transform.worldY(0.78f)
            repeat(GUIDE_DOT_COUNT) { index ->
                val progress = index / (GUIDE_DOT_COUNT - 1f)
                drawCircle(
                    color = guide.copy(alpha = (0.78f - progress * 0.38f) * guideOpacity),
                    radius = transform.side * (0.010f - progress * 0.003f),
                    center = Offset(previewCenter.x, dotStartY + (dotEndY - dotStartY) * progress),
                )
            }
            if (showPreview) {
                drawFruit(
                    level = game.previewLevel,
                    center = previewCenter,
                    radius = game.previewLevel.radius * transform.side,
                    angleRadians = 0f,
                    verticalVelocity = 0f,
                    impact = 0f,
                    danger = DangerVisual(0f, false),
                    alpha = 1f,
                    isDark = isDark,
                )
            }
        }

        for (body in fruitDrawOrder(game.bodies)) {
            val danger = dangerVisual(
                topY = body.position.y - body.level.radius,
                dangerY = FruitMergeEngine.DANGER_Y,
                hasJoinedPile = body.hasJoinedPile,
            )
            drawFruit(
                level = body.level,
                center = transform.world(body.position.x, body.position.y),
                radius = body.level.radius * transform.side,
                angleRadians = if (reducedMotion) 0f else body.angle,
                verticalVelocity = body.velocity.y,
                impact = body.impact,
                danger = danger,
                alpha = 1f,
                isDark = isDark,
            )
            if (targetingClear) {
                val pulse = if (reducedMotion) 1f else 0.94f + sin(faceTimeSeconds * 5f + body.id) * 0.06f
                drawCircle(
                    color = clearTarget,
                    radius = body.level.radius * transform.side * 1.14f * pulse,
                    center = transform.world(body.position.x, body.position.y),
                    style = Stroke(width = transform.side * 0.006f),
                )
            }
        }

    }
}

@Composable
internal fun FruitPreview(
    level: FruitLevel,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val radius = min(size.width, size.height) * 0.34f
        drawFruit(
            level = level,
            center = center,
            radius = radius,
            angleRadians = 0f,
            verticalVelocity = 0f,
            impact = 0f,
            danger = DangerVisual(0f, false),
            alpha = 1f,
        )
    }
}

private fun Modifier.fruitMergeClearPointerInput(
    enabled: Boolean,
    bodies: () -> List<FruitBody>,
    onClearTarget: (Long) -> Unit,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        var last: PointerInputChange = down
        while (last.pressed) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            last = change
        }
        findClearTarget(last.position, size, bodies())?.let(onClearTarget)
    }
}

private fun findClearTarget(position: Offset, size: IntSize, bodies: List<FruitBody>): Long? {
    val side = min(size.width, size.height).toFloat().coerceAtLeast(1f)
    val origin = Offset((size.width - side) * 0.5f, (size.height - side) * 0.5f)
    val world = Offset((position.x - origin.x) / side, (position.y - origin.y) / side)
    var bestId: Long? = null
    var bestDistance = Float.POSITIVE_INFINITY
    for (body in bodies) {
        val dx = world.x - body.position.x
        val dy = world.y - body.position.y
        val distance = dx * dx + dy * dy
        val hitRadius = body.level.radius + CLEAR_TOUCH_MARGIN
        if (distance <= hitRadius * hitRadius && distance < bestDistance) {
            bestId = body.id
            bestDistance = distance
        }
    }
    return bestId
}

private data class BoardTransform(val canvasSize: Size) {
    val side: Float = min(canvasSize.width, canvasSize.height).coerceAtLeast(1f)
    val origin: Offset = Offset((canvasSize.width - side) * 0.5f, (canvasSize.height - side) * 0.5f)

    fun world(x: Float, y: Float): Offset = Offset(origin.x + x * side, origin.y + y * side)
    fun worldY(y: Float): Float = origin.y + y * side
}

internal fun fruitPreviewCenterInWindow(boardBoundsInWindow: androidx.compose.ui.geometry.Rect, previewX: Float): Offset {
    val side = min(boardBoundsInWindow.width, boardBoundsInWindow.height).coerceAtLeast(1f)
    val origin = Offset(
        x = boardBoundsInWindow.left + (boardBoundsInWindow.width - side) * 0.5f,
        y = boardBoundsInWindow.top + (boardBoundsInWindow.height - side) * 0.5f,
    )
    return Offset(
        x = origin.x + previewX.coerceIn(0f, 1f) * side,
        y = origin.y + PREVIEW_Y * side,
    )
}

private const val PREVIEW_Y: Float = 0.08f
private const val GUIDE_DOT_COUNT: Int = 11
private const val CLEAR_TOUCH_MARGIN: Float = 0.035f
/** How deep the crease is for [dangerSeconds] spent over the fold. */
internal data class CreaseStyle(
    /** 0 calm … 1 about to end the run. */
    val risk: Float,
    /** Dash gap in dp: 12 when calm, narrowing to 4. */
    val dashGap: Float,
    /** Tick notches still standing; one falls per third of the danger window. */
    val ticksLeft: Int,
)

internal fun creaseStyle(dangerSeconds: Float): CreaseStyle {
    val risk = (dangerSeconds / FruitMergeEngine.DANGER_DURATION_SECONDS).coerceIn(0f, 1f)
    val gap = CREASE_GAP_CALM + (CREASE_GAP_DEEP - CREASE_GAP_CALM) * risk
    val ticks = if (risk <= 0f) CREASE_TICKS else (CREASE_TICKS - ceil(risk * CREASE_TICKS).toInt()).coerceAtLeast(0)
    return CreaseStyle(risk = risk, dashGap = gap, ticksLeft = ticks)
}

private const val CREASE_GAP_CALM = 12f
private const val CREASE_GAP_DEEP = 4f
internal const val CREASE_TICKS = 3
private const val CREASE_SHADE_ALPHA = 0.35f
private val CREASE_SHADE_HEIGHT = 22.dp
private val CREASE_DASH = 10.dp
private val CREASE_TICK_SPACING = 14.dp
private val CREASE_TICK_LENGTH = 4.dp
