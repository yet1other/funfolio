package ge.yet.game.blockblast.ui.game

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.blockblast.component.tray.PieceTrayComponent
import ge.yet.game.blockblast.component.tray.TraySlotComponent
import ge.yet.game.blockblast.domain.model.Piece
import ge.yet.game.blockblast.domain.model.Polyomino
import ge.yet.game.uikit.components.modifier.edgeLight
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.LocalFunfolioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private typealias DragStart = (
    piece: Piece,
    startPositionInWindow: Offset,
    pieceOriginOffset: Offset,
    sourcePositionInWindow: Offset,
) -> Unit
private typealias DragMove = (positionInWindow: Offset) -> Unit
private typealias DragEnd = () -> Unit
private typealias DragCancel = () -> Unit

private const val SLOT_COUNT = 3

/**
 * Bottom tray showing up to three selectable/draggable pieces.
 *
 * Slot identity is owned by [PieceTrayComponent] (keyed on `pieceId`), so
 * placing a piece keeps every survivor's component alive while `animateBounds`
 * slides the right-hand neighbours leftward to fill the freed slot. The
 * entrance Animatable is keyed on `pieceId` too, so it fires only for
 * newly-arrived pieces.
 */
@Composable
internal fun PieceTray(
    tray: PieceTrayComponent,
    modifier: Modifier = Modifier,
    dragEnabled: Boolean = true,
    spatialMotionEnabled: Boolean = true,
    vertical: Boolean = false,
    onDragStart: DragStart? = null,
    onDragMove: DragMove? = null,
    onDragEnd: DragEnd? = null,
    onDragCancel: DragCancel? = null,
) {
    val slots by tray.slots.subscribeAsState()

    BoxWithConstraints(
        modifier = modifier
            .then(if (vertical) Modifier else Modifier.fillMaxWidth())
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .edgeLight(LocalFunfolioColors.current.edgeLight)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Each slot is exactly 1/3 of the tray, regardless of how many are
        // present — combined with a start-aligned arrangement this turns
        // "neighbour placed" into a fixed-distance slide instead of a reflow.
        // Beside the board the tray stacks vertically with fixed-size slots.
        val slotWidth: Dp = if (vertical) VerticalTraySlot else maxWidth / SLOT_COUNT
        // A wide tray under a tablet's board keeps a phone's height and leaves the rest to the board.
        val slotHeight: Dp = minOf(slotWidth, TraySlotMaxHeight)

        LookaheadScope {
            val slotsContent: @Composable () -> Unit = {
                slots.forEach { slot ->
                    key(slot.piece.pieceId) {
                        TraySlot(
                            slot = slot,
                            onDragStart = { piece, startPositionInWindow, originOffset, sourcePositionInWindow ->
                                tray.clearSelection()
                                onDragStart?.invoke(
                                    piece,
                                    startPositionInWindow,
                                    originOffset,
                                    sourcePositionInWindow,
                                )
                            },
                            onDragMove = onDragMove,
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragCancel,
                            dragEnabled = dragEnabled,
                            spatialMotionEnabled = spatialMotionEnabled,
                            modifier = Modifier
                                .size(slotWidth, slotHeight)
                                .then(
                                    if (spatialMotionEnabled) {
                                        Modifier.animateBounds(this@LookaheadScope)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
            if (vertical) {
                Column(
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { slotsContent() }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically,
                ) { slotsContent() }
            }
        }
    }
}

@Composable
private fun TraySlot(
    slot: TraySlotComponent,
    onDragStart: DragStart?,
    onDragMove: DragMove?,
    onDragEnd: DragEnd?,
    onDragCancel: DragCancel?,
    dragEnabled: Boolean,
    spatialMotionEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val piece = slot.piece
    val isSelected by slot.isSelected.subscribeAsState()
    val canFit by slot.canFit.subscribeAsState()

    val entrance = rememberSlotEntrance(
        pieceId = piece.pieceId,
        spawnIndex = slot.spawnIndex,
        spatialMotionEnabled = spatialMotionEnabled,
    )
    var isPressed by remember { mutableStateOf(false) }
    val isHighlighted = isSelected || isPressed

    // Press-in to 0.96, lift to 1.06 when selected; nothing grows on touch.
    val targetScale = when {
        isPressed -> TrayPressedScale
        isSelected -> LiftScale
        canFit -> 1f
        else -> 0.92f
    }
    val pieceScale = if (spatialMotionEnabled) {
        animateFloatAsState(targetScale, animationSpec = spring(), label = "pieceScale")
    } else {
        null
    }
    val pieceAlpha = animateFloatAsState(
        targetValue = if (canFit) 1f else 0.45f,
        animationSpec = tween(220),
        label = "pieceAlpha",
    )

    val pColor = themedPieceColor(piece.colorId, LocalFunfolioColors.current.isDark)
    val slotBg = animateColorAsState(
        targetValue = if (isHighlighted) pColor.copy(alpha = 0.18f)
        else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(120),
        label = "slotBg",
    )
    val borderColor = if (isHighlighted) pColor else Color.Transparent

    Box(
        modifier = modifier
            .padding(6.dp)
            // A restrained, non-overshooting entrance keeps tray refreshes
            // legible without competing with the grid for attention.
            .graphicsLayer {
                scaleX = entrance.scale.value
                scaleY = entrance.scale.value
                alpha = entrance.alpha.value
                translationY = entrance.translateY.value
            }
            .graphicsLayer {
                scaleX = pieceScale?.value ?: 1f
                scaleY = pieceScale?.value ?: 1f
            }
            .clip(RoundedCornerShape(14.dp))
            .drawBehind { drawRect(slotBg.value) }
            .then(
                if (isHighlighted) Modifier.border(2.dp, borderColor, RoundedCornerShape(14.dp))
                else Modifier,
            )
            .traySlotPointerInput(
                piece = piece,
                enabled = dragEnabled,
                onPressedChange = { isPressed = it },
                onTap = slot::onTap,
                onDragStart = onDragStart,
                onDragMove = onDragMove,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.graphicsLayer { alpha = pieceAlpha.value }) {
            MiniPiece(
                shape = piece.shape,
                colorId = piece.colorId,
            )
        }
    }
}

/** Slot size of the vertical tray beside the board. */
private val VerticalTraySlot = 104.dp

/** The tallest tray slot; wider slots are no longer square. A phone's slot is narrower than this. */
private val TraySlotMaxHeight = 128.dp

/* ────────────────────────────── Animation helpers ─────────────────────────── */

private class SlotEntrance(
    val scale: Animatable<Float, *>,
    val alpha: Animatable<Float, *>,
    val translateY: Animatable<Float, *>,
)

/**
 * Compact entrance keyed on [pieceId], so survivors keep their settled state.
 * A short stagger communicates that a new tray was dealt without turning the
 * refresh into a sequence the player has to wait through.
 */
@Composable
private fun rememberSlotEntrance(
    pieceId: Long,
    spawnIndex: Int,
    spatialMotionEnabled: Boolean,
): SlotEntrance {
    val initialY = with(LocalDensity.current) { 8.dp.toPx() }
    val scale = remember(pieceId) {
        Animatable(if (spatialMotionEnabled) 0.95f else 1f)
    }
    val alpha = remember(pieceId) {
        Animatable(if (spatialMotionEnabled) 0f else 1f)
    }
    val translateY = remember(pieceId) {
        Animatable(if (spatialMotionEnabled) initialY else 0f)
    }
    val entranceGate = remember(pieceId) { OneShotMotionGate<Unit>() }
    LaunchedEffect(pieceId, spatialMotionEnabled) {
        val motionDecision = entranceGate.consume(
            eventIdentity = Unit,
            motionEnabled = spatialMotionEnabled,
        )
        if (!spatialMotionEnabled) {
            scale.snapTo(1f)
            alpha.snapTo(1f)
            translateY.snapTo(0f)
        }
        if (!motionDecision.shouldRunMotion) return@LaunchedEffect

        delay(spawnIndex * 40L)
        val settle = tween<Float>(durationMillis = 180, easing = LinearOutSlowInEasing)
        launch { scale.animateTo(1f, settle) }
        launch { alpha.animateTo(1f, settle) }
        launch { translateY.animateTo(0f, settle) }
    }
    return remember(pieceId) { SlotEntrance(scale, alpha, translateY) }
}

/* ──────────────────────────────── Pointer input ───────────────────────────── */

/**
 * Single-finger tap + long-press-drag handler. Drag starts after the pointer
 * travels past `touchSlop`; a release without crossing slop is a tap.
 */
@Composable
private fun Modifier.traySlotPointerInput(
    piece: Piece,
    enabled: Boolean,
    onPressedChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    onDragStart: DragStart?,
    onDragMove: DragMove?,
    onDragEnd: DragEnd?,
    onDragCancel: DragCancel?,
): Modifier {
    if (!enabled) return this

    var slotCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val onDragStartLatest by rememberUpdatedState(onDragStart)
    val onDragMoveLatest by rememberUpdatedState(onDragMove)
    val onDragEndLatest by rememberUpdatedState(onDragEnd)
    val onDragCancelLatest by rememberUpdatedState(onDragCancel)
    val onTapLatest by rememberUpdatedState(onTap)
    val onPressedChangeLatest by rememberUpdatedState(onPressedChange)

    return this
        .onGloballyPositioned { coords ->
            slotCoordinates = coords
        }
        .pointerInput(piece.pieceId, enabled) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent()
                    if (downEvent.type != PointerEventType.Press) continue
                    val downChange = downEvent.changes.firstOrNull() ?: continue
                    if (slotCoordinates?.isAttached != true) continue

                    val cleanup = TrayGestureCleanup(
                        onPressedChange = onPressedChangeLatest,
                        onDragCommit = { onDragEndLatest?.invoke() },
                        onDragCancel = { onDragCancelLatest?.invoke() },
                    )
                    try {
                        onPressedChangeLatest(true)
                        val downPos = downChange.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break

                            when (event.type) {
                                PointerEventType.Move -> {
                                    val delta = change.position - downPos
                                    val coordinates = slotCoordinates
                                    if (coordinates == null || !coordinates.isAttached) break
                                    if (!cleanup.isDragging && delta.getDistance() > touchSlop) {
                                        cleanup.markDragStarted()
                                        onDragStartLatest?.invoke(
                                            piece,
                                            coordinates.localToWindow(downPos),
                                            downPos,
                                            coordinates.localToWindow(
                                                Offset(
                                                    x = coordinates.size.width / 2f,
                                                    y = coordinates.size.height / 2f,
                                                ),
                                            ),
                                        )
                                    }
                                    if (cleanup.isDragging) {
                                        change.consume()
                                        onDragMoveLatest?.invoke(
                                            coordinates.localToWindow(change.position),
                                        )
                                    }
                                }
                                PointerEventType.Release -> {
                                    if (slotCoordinates?.isAttached != true) break
                                    if (cleanup.isDragging) {
                                        cleanup.commitDragOnce()
                                    } else {
                                        onTapLatest()
                                    }
                                    break
                                }
                            }
                        }
                    } finally {
                        cleanup.finish()
                    }
                }
            }
        }
}

/* ────────────────────────────── Piece rendering ───────────────────────────── */

/** Renders a polyomino shape as small paper tiles with their marks. No gloss or shimmer. */
@Composable
private fun MiniPiece(
    shape: Polyomino,
    colorId: Int,
    cellSize: Dp = 10.dp,
    gap: Dp = 2.dp,
) {
    val cols = shape.width
    val rows = shape.height
    val totalW = cols * cellSize + (cols - 1) * gap
    val totalH = rows * cellSize + (rows - 1) * gap
    Box(modifier = Modifier.size(totalW, totalH)) {
        shape.cells.forEach { pos ->
            BlockPiece(
                colorId = colorId,
                cellSize = cellSize,
                modifier = Modifier.offset(
                    x = pos.x * (cellSize + gap),
                    y = pos.y * (cellSize + gap),
                ),
            )
        }
    }
}

/** Tray press-in scale. */
private const val TrayPressedScale = 0.96f
