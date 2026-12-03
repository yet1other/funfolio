package ge.yet.game.blockblast.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Rect
import ge.yet.game.blockblast.ui.overlay.GestureTutorial
import ge.yet.game.blockblast.domain.model.Grid
import ge.yet.game.blockblast.domain.model.Position
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.blockblast.component.game.GameComponent
import ge.yet.game.blockblast.ui.score.ScoreChip
import ge.yet.game.blockblast.ui.game.effects.FeedbackPopupOverlay
import ge.yet.game.blockblast.ui.game.effects.FeedbackPopupState
import ge.yet.game.blockblast.ui.game.effects.FloatingScoreOverlay
import ge.yet.game.blockblast.ui.game.effects.FloatingScoreState
import ge.yet.game.uikit.game.popup.PopupPlacer
import ge.yet.game.blockblast.ui.game.effects.boardPunch
import ge.yet.game.blockblast.ui.game.effects.clearRewardTier
import ge.yet.game.blockblast.ui.game.effects.clearedLineCount
import ge.yet.game.blockblast.ui.game.effects.comboTier
import ge.yet.game.blockblast.ui.game.effects.rememberBoardPunchState
import ge.yet.game.blockblast.ui.game.effects.rememberComboStripesState
import ge.yet.game.uikit.game.ParticleCanvas
import ge.yet.game.uikit.game.ParticleField
import ge.yet.game.uikit.game.popup.PopupTier
import androidx.compose.runtime.withFrameMillis
import ge.yet.game.uikit.game.themedPieceColor
import ge.yet.game.uikit.theme.LocalFunfolioColors
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.uikit.adaptive.AdaptiveGameLayoutPolicy
import ge.yet.game.uikit.adaptive.AdaptiveGamePane
import ge.yet.game.uikit.adaptive.AdaptiveGameScaffold
import ge.yet.game.uikit.adaptive.LocalAdaptiveGamePane
import ge.yet.game.uikit.coordinates.windowToViewport
import ge.yet.game.blockblast.ui.LocalVibrationEnabled
import kotlinx.coroutines.launch

// Ghost-piece visual constants. Shared with DragDropState so the snap
// target always matches where the floating ghost is rendered.
//
// All three are Dp — the drag pipeline converts to pixels on demand using
// LocalDensity, and the cached pixel values in `cellSizePx`/`gapPx` come
// from GameGrid.onGloballyPositioned, which re-fires on every relayout
// (rotation, foldable unfold, multi-window split). So density changes are
// transparent. The only edge case — density flipping *mid-drag* — doesn't
// happen on real devices and is intentionally not handled.
private val DRAG_GHOST_CELL_SIZE = 36.dp
private val DRAG_GHOST_GAP = 2.dp
private val DRAG_GHOST_VERTICAL_LIFT = 28.dp

@Composable
internal fun BlockBlastGameContent(
    component: GameComponent,
    modifier: Modifier = Modifier,
) {
    val uiModel by component.model.subscribeAsState()
    val model = uiModel.game
    val traySelection by component.pieceTray.selection.subscribeAsState()
    val selectedPiece = traySelection.piece
    val traySlots by component.pieceTray.slots.subscribeAsState()

    // ── Effect states ────────────────────────────────────────────────────
    val dragDrop = rememberDragDropState()
    val comboStripes = rememberComboStripesState()
    val flecks = remember { ParticleField() }
    val boardPunch = rememberBoardPunchState()
    val floatingScore = remember { FloatingScoreState() }
    val feedbackPopups = remember { FeedbackPopupState() }
    val popupPlacer = remember { PopupPlacer() }
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val isDark = LocalFunfolioColors.current.isDark
    val clearMotionGate = remember { OneShotMotionGate<Int>() }
    val gameOverMotionGate = remember { OneShotMotionGate<Unit>() }
    val screenMotion = gameMotionPolicy(
        comboLevel = model.comboLevel,
        hasDragHoverTarget = false,
        hasPrediction = false,
        reducedMotion = reducedMotion,
    )

    // Grid measurement (populated by GameGrid's onGloballyPositioned)
    var gridOriginInWindowX by remember { mutableFloatStateOf(0f) }
    var gridOriginInWindowY by remember { mutableFloatStateOf(0f) }
    var cellSizePx by remember { mutableFloatStateOf(0f) }
    var gapPx by remember { mutableFloatStateOf(0f) }

    // Measurements stay in window coordinates until a viewport-local overlay consumes them.
    var gridBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
    var trayBoundsInWindow by remember { mutableStateOf(Rect.Zero) }
    var viewportOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    val tutorialSeen by component.tutorialSeen.collectAsState()

    // The wordless tutorial dismisses itself the moment the player engages —
    // either by dragging a piece or tapping one to select it. Dismissal is
    // local + immediate (a fade-out + confetti) so it never lags behind the
    // async "seen" persistence; the flag is persisted once the exit finishes.
    var tutorialDismissing by remember { mutableStateOf(false) }
    var tutorialDismissed by remember { mutableStateOf(false) }
    val userEngaged = dragDrop.isDragging || selectedPiece != null
    LaunchedEffect(userEngaged) {
        if (userEngaged && !tutorialSeen) tutorialDismissing = true
    }

    // Viewport-local centre of a set of grid cells (or the grid centre when the
    // set is empty), used to raise bonus popups from where the move happened.
    fun cellsCenterInViewport(cells: List<Position>): Offset {
        val step = cellSizePx + gapPx
        val originInWindow = if (cells.isNotEmpty() && cellSizePx > 0f) {
            Offset(
                x = gridOriginInWindowX + cells.map { it.x }.average().toFloat() * step + cellSizePx / 2f,
                y = gridOriginInWindowY + cells.map { it.y }.average().toFloat() * step + cellSizePx / 2f,
            )
        } else {
            Offset(
                x = gridOriginInWindowX + (Grid.SIZE * cellSizePx + (Grid.SIZE - 1) * gapPx) / 2f,
                y = gridOriginInWindowY + (Grid.SIZE * cellSizePx + (Grid.SIZE - 1) * gapPx) / 2f,
            )
        }
        return windowToViewport(originInWindow, viewportOriginInWindow)
    }

    var prevComboLevel by remember { mutableStateOf(model.comboLevel) }
    LaunchedEffect(model.comboLevel, reducedMotion) {
        if (model.comboLevel > prevComboLevel && model.comboLevel > 0) {
            // First pulse — always fires
            haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
            // Second pulse for combo ≥ 3 — double-tap feel
            if (model.comboLevel >= 3) {
                kotlinx.coroutines.delay(90)
                haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
            }
            // Third pulse for combo ≥ 6 — triple-tap feel
            if (model.comboLevel >= 6) {
                kotlinx.coroutines.delay(90)
                haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
            }
            if (model.comboLevel >= 2) {
                feedbackPopups.add(
                    type = null,
                    comboLevel = model.comboLevel,
                    anchorInViewport = cellsCenterInViewport(model.lastClearedCells.cells),
                )
                // Only an XL chain punches, and only the board layer moves.
                if (!reducedMotion && comboTier(model.comboLevel) == PopupTier.XL) {
                    scope.launch { boardPunch.punch() }
                }
            }
        }
        prevComboLevel = model.comboLevel
    }

    // ── Directional haptic: tick each time drag crosses a grid cell ───────
    LaunchedEffect(dragDrop.hoverAnchor) {
        if (dragDrop.isDragging && dragDrop.hoverAnchor != null) {
            haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(model.lastFeedback) {
        if (model.lastFeedback.type != null) {
            feedbackPopups.add(
                type = model.lastFeedback.type,
                comboLevel = null,
                anchorInViewport = cellsCenterInViewport(model.lastClearedCells.cells),
            )
        }
    }

    LaunchedEffect(model.lastPointsAwarded) {
        val points = model.lastPointsAwarded.points
        if (points > 0) {
            floatingScore.add(
                points = points,
                anchorInViewport = cellsCenterInViewport(model.lastPointsAwarded.placedCells),
            )
        }
    }

    LaunchedEffect(model.lastClearedCells.nonce, reducedMotion) {
        val clearEvent = model.lastClearedCells
        val motionDecision = clearMotionGate.consume(
            eventIdentity = clearEvent.nonce,
            motionEnabled = !reducedMotion,
        )
        if (!motionDecision.shouldRunMotion) return@LaunchedEffect

        val cells = clearEvent.cells
        if (cells.isNotEmpty()) {
            val rows = cells.groupBy { it.y }.filterValues { it.size == 8 }.keys.toList()
            val cols = cells.groupBy { it.x }.filterValues { it.size == 8 }.keys.toList()
            if (rows.isNotEmpty() || cols.isNotEmpty()) {
                launch { comboStripes.sweep(rows, cols) }

                // Paper flecks by reward tier (M 8, L 16, XL 24), from the
                // centre of the cleared cells, in one budgeted field.
                val tier = clearRewardTier(
                    linesCleared = clearedLineCount(cells),
                    comboLevel = model.comboLevel,
                    boardCleared = model.grid.isBoardEmpty(),
                )
                if (tier.particles > 0) {
                    val now = withFrameMillis { it }
                    flecks.emit(
                        origin = cellsCenterInViewport(cells),
                        count = tier.particles,
                        colors = (1..6).map { themedPieceColor(it, isDark) },
                        nowMillis = now,
                    )
                }
                if (tier == PopupTier.XL && model.comboLevel < 4) {
                    // A board clear or a four-line clear punches even without a chain.
                    launch { boardPunch.punch() }
                }
            }
        }
    }

    // ── Game over: the grid desaturates row by row; here only the haptic ──
    LaunchedEffect(model.isGameOver, reducedMotion) {
        if (!model.isGameOver) {
            gameOverMotionGate.reset()
            return@LaunchedEffect
        }

        val motionDecision = gameOverMotionGate.consume(
            eventIdentity = Unit,
            motionEnabled = !reducedMotion,
        )
        if (!motionDecision.isNewEvent) return@LaunchedEffect

        haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { viewportOriginInWindow = it.positionInWindow() },
    ) {
        // The shared adaptive scaffold places the board and the tray: the tray
        // sits under the board on phones and tablets and beside it, stacked
        // vertically, in phone landscape and on a book-posture foldable.
        AdaptiveGameScaffold(
            modifier = Modifier.fillMaxSize(),
            layoutPolicy = AdaptiveGameLayoutPolicy.ControlsBelow,
            primary = {
                GameGrid(
                    grid = model.grid,
                    selectedPiece = selectedPiece,
                    onCellTapped = { x, y ->
                        val piece = selectedPiece
                        if (piece != null) {
                            component.onCellClicked(piece.pieceId, x, y)
                            component.pieceTray.clearSelection()
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .boardPunch(boardPunch)
                        .onGloballyPositioned { gridBoundsInWindow = it.boundsInWindow() },
                    dragDropState = dragDrop,
                    comboStripes = comboStripes,
                    onPreviewLinesChanged = { previous, current ->
                        // One ping per newly lit ruler tick; none as lines unlight.
                        if (current > previous) component.onDragCue(GameComponent.DragCue.RulerLit)
                    },
                    reducedMotion = reducedMotion,
                    clearedEvent = model.lastClearedCells,
                    isGameOver = model.isGameOver,
                    onGridMeasured = { originInWindowX, originInWindowY, cs, gp ->
                        gridOriginInWindowX = originInWindowX
                        gridOriginInWindowY = originInWindowY
                        cellSizePx = cs
                        gapPx = gp
                    },
                )
            },
            supporting = {
                val beside = LocalAdaptiveGamePane.current == AdaptiveGamePane.Beside
                PieceTray(
                    tray = component.pieceTray,
                    dragEnabled = !dragDrop.isReturning,
                    spatialMotionEnabled = screenMotion.spatialMotionEnabled,
                    vertical = beside,
                    modifier = Modifier
                        // Beside the board the narrow vertical tray is centred in its pane.
                        .then(if (beside) Modifier.align(Alignment.CenterHorizontally) else Modifier)
                        .padding(top = if (beside) 0.dp else 16.dp, bottom = 8.dp)
                        .onGloballyPositioned { trayBoundsInWindow = it.boundsInWindow() },
                    onDragStart = { piece, startPositionInWindow, offset, sourcePositionInWindow ->
                        if (!dragDrop.isDragging && !dragDrop.isReturning) {
                            dragDrop.startDrag(
                                piece,
                                startPositionInWindow,
                                offset,
                                sourcePositionInWindow,
                            )
                            component.onDragCue(GameComponent.DragCue.PickUp)
                            haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
                        }
                    },
                    onDragMove = { positionInWindow ->
                        dragDrop.updateDrag(
                            positionInWindow = positionInWindow,
                            gridOriginInWindow = Offset(
                                gridOriginInWindowX,
                                gridOriginInWindowY,
                            ),
                            cellSizePx = cellSizePx,
                            gapPx = gapPx,
                            grid = model.grid,
                            ghostCellSizePx = with(density) { DRAG_GHOST_CELL_SIZE.toPx() },
                            ghostGapPx = with(density) { DRAG_GHOST_GAP.toPx() },
                            verticalLiftPx = with(density) { DRAG_GHOST_VERTICAL_LIFT.toPx() },
                        )
                    },
                    onDragEnd = {
                        val piece = dragDrop.draggedPiece
                        val anchor = dragDrop.hoverAnchor
                        if (piece != null && anchor != null && dragDrop.isValidPlacement) {
                            // Valid drop — place piece
                            component.onCellClicked(piece.pieceId, anchor.first, anchor.second)
                            haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.TextHandleMove)
                            dragDrop.endDrag()
                        } else if (piece != null) {
                            // Invalid drop — retain the overlay while it returns
                            // to the source slot; the haptic supplies the reject cue.
                            haptic.vibrateIf(vibrationEnabled, HapticFeedbackType.LongPress)
                            component.onDragCue(GameComponent.DragCue.InvalidDrop)
                            dragDrop.beginReturn()
                        } else {
                            dragDrop.endDrag()
                        }
                    },
                    onDragCancel = dragDrop::endDrag,
                )
            },
        )

        // ── Floating dragged piece overlay ───────────────────────────
        if (dragDrop.isDragging || dragDrop.isReturning) {
            val piece = dragDrop.draggedPiece!!
            DraggedPieceOverlay(
                piece = piece,
                cellSize = DRAG_GHOST_CELL_SIZE,
                gap = DRAG_GHOST_GAP,
                verticalLift = DRAG_GHOST_VERTICAL_LIFT,
                dragDropState = dragDrop,
                viewportOriginInWindow = viewportOriginInWindow,
                reducedMotion = reducedMotion,
                onReturnFinished = dragDrop::finishReturn,
            )
        }

        // ── First-launch gesture tutorial ───────────────────────────────
        // A wordless looping hand demonstrates the drag gesture. Persisted
        // via Settings so it never appears again, and only renders once both
        // targets have been measured so the spotlight lands on real geometry.
        if (!reducedMotion && !tutorialSeen && !tutorialDismissed &&
            trayBoundsInWindow != Rect.Zero && gridBoundsInWindow != Rect.Zero && !model.isGameOver
        ) {
            GestureTutorial(
                trayBoundsInViewport = windowToViewport(
                    trayBoundsInWindow,
                    viewportOriginInWindow,
                ),
                gridBoundsInViewport = windowToViewport(
                    gridBoundsInWindow,
                    viewportOriginInWindow,
                ),
                piece = traySlots.firstOrNull()?.piece,
                dismissing = tutorialDismissing,
                onExitComplete = {
                    tutorialDismissed = true
                    component.onTutorialSeen()
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        ParticleCanvas(field = flecks, modifier = Modifier.fillMaxSize())

        // ── Floating score & feedback overlays ──────────────────────────
        // Popups rise from where the move happened (praise and combo from the
        // cleared lines, "+points" from the placed piece). One shared placer
        // nudges any popup that would overlap another one still on screen.
        val popupBounds = if (gridBoundsInWindow != Rect.Zero) {
            windowToViewport(gridBoundsInWindow, viewportOriginInWindow)
        } else {
            Rect.Zero
        }
        FeedbackPopupOverlay(
            state = feedbackPopups,
            placer = popupPlacer,
            boundsInViewport = popupBounds,
            reducedMotion = reducedMotion,
            modifier = Modifier.fillMaxSize(),
        )
        FloatingScoreOverlay(
            state = floatingScore,
            placer = popupPlacer,
            boundsInViewport = popupBounds,
            reducedMotion = reducedMotion,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun ScoreHeader(
    score: Long,
    bestScore: Long,
    scoreLabel: String,
    bestLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScoreChip(label = scoreLabel, value = score)
        ScoreChip(label = bestLabel, value = bestScore, highlight = true)
    }
}

/** Fires haptic feedback only when [enabled] is true. */
private fun HapticFeedback.vibrateIf(enabled: Boolean, type: HapticFeedbackType) {
    if (enabled) performHapticFeedback(type)
}
