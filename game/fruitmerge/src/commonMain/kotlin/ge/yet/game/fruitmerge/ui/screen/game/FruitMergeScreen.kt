package ge.yet.game.fruitmerge.ui.screen.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onLayoutRectChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toRect
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.fruitmerge.component.game.FruitMergeComponent
import ge.yet.game.fruitmerge.component.game.PaidActionToken
import ge.yet.game.fruitmerge.domain.model.FruitMergeState
import ge.yet.game.fruitmerge.domain.model.RunPhase
import ge.yet.game.fruitmerge.domain.model.TargetingMode
import ge.yet.game.fruitmerge.generated.resources.MR
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_board_description
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_danger_line
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_loading_game
import ge.yet.game.fruitmerge.ui.FruitMergeBoard
import ge.yet.game.fruitmerge.ui.FruitMergePresentation
import ge.yet.game.fruitmerge.ui.FruitMergeTestTags
import ge.yet.game.fruitmerge.ui.FruitMergeTutorial
import ge.yet.game.fruitmerge.ui.screen.game.evolution.FruitEvolutionStrip
import ge.yet.game.fruitmerge.ui.screen.game.hud.FruitToolsState
import ge.yet.game.fruitmerge.ui.screen.game.hud.GameHeader
import ge.yet.game.fruitmerge.ui.screen.game.input.dropInput
import ge.yet.game.fruitmerge.ui.screen.game.timeline.rememberFruitMergeTimeline
import ge.yet.game.fruitmerge.ui.screen.game.transfer.FruitAnchor
import ge.yet.game.fruitmerge.ui.screen.game.transfer.FruitTransferOverlay
import ge.yet.game.fruitmerge.ui.screen.game.transfer.FruitTransferState
import ge.yet.game.uikit.adaptive.AdaptiveGameLayoutPolicy
import ge.yet.game.uikit.adaptive.AdaptiveGameScaffold
import ge.yet.game.uikit.motion.rememberReducedMotion

/**
 * The Playing screen: the tools and Next card over the crate, the evolution
 * shelf beside or below it, and the overlays drawn over the whole viewport
 * (the flying fruit, merge presentations and the tutorial).
 */
@Composable
internal fun FruitMergeScreen(
    component: FruitMergeComponent,
    requestClearAd: (PaidActionToken) -> Unit,
    requestShakeAd: (PaidActionToken) -> Unit,
    modifier: Modifier = Modifier,
    paidActionsAvailable: Boolean = true,
) {
    val model by component.model.subscribeAsState()
    val game = model.game
    val reducedMotion = rememberReducedMotion()
    val playing = game.phase == RunPhase.PLAYING
    val timeline = rememberFruitMergeTimeline(
        component = component,
        running = model.initialized && model.visible && playing,
        reducedMotion = reducedMotion,
        clearTargeting = game.targetingMode == TargetingMode.CLEAR,
    )
    val transfers = remember(component) { FruitTransferState() }
    val tutorialActive = playing && model.tutorialStep != null
    // The Next card is not composed while the tutorial shows Skip in its slot,
    // so forget its anchor instead of animating drops from a stale position.
    LaunchedEffect(tutorialActive) {
        if (tutorialActive) transfers.nextFruitAnchor = null
    }

    val dropEnabled = model.initialized && model.tutorialReady && playing &&
        game.targetingMode == TargetingMode.NONE && game.dropCooldownSeconds <= 0f && transfers.transfer == null
    val latestDrop by rememberUpdatedState { dragged: Boolean ->
        if (!reducedMotion) transfers.launch(game.nextPreviewLevel, game.previewX)
        component.drop(dragged)
    }
    // The drop gesture restarts only when it is enabled or disabled, so it gets a stable callback.
    val onDrop = remember(component) { { dragged: Boolean -> latestDrop(dragged) } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onLayoutRectChanged(debounceMillis = 0) { transfers.viewportOriginInWindow = it.positionInWindow.toOffset() }
            .dropInput(enabled = dropEnabled, onMovePreview = component::movePreview, onDrop = onDrop)
            .semantics { testTag = FruitMergeTestTags.Viewport },
        contentAlignment = Alignment.Center,
    ) {
        if (!model.initialized || !model.tutorialReady) {
            LoadingIndicator()
            return@Box
        }
        PlayingLayout(
            game = game,
            tools = FruitToolsState.from(game, paidActionsAvailable),
            faceTimeSeconds = timeline.faceTimeSeconds,
            reducedMotion = reducedMotion,
            showBoardPreview = transfers.transfer == null || reducedMotion,
            tutorialActive = tutorialActive,
            onSkipTutorial = component::skipTutorial,
            onClear = { component.requestClearGate()?.let(requestClearAd) },
            onCancelClear = component::cancelClear,
            onShake = { component.requestShakeGate()?.let(requestShakeAd) },
            onClearTarget = component::selectClearTarget,
            onNextFruitAnchorChanged = { transfers.nextFruitAnchor = it },
            onBoardBoundsChanged = { transfers.boardBoundsInWindow = it },
        )
        transfers.transfer?.let { transfer ->
            FruitTransferOverlay(
                transfer = transfer,
                viewportOriginInWindow = transfers.viewportOriginInWindow,
                onFinished = transfers::finish,
                modifier = Modifier.fillMaxSize(),
            )
        }
        val boardBoundsInViewport = transfers.boardBoundsInViewport
        FruitMergePresentation(
            events = timeline.activePresentations,
            nowSeconds = timeline.presentationTimeSeconds,
            boardBoundsInViewport = boardBoundsInViewport,
            modifier = Modifier.fillMaxSize(),
            reducedMotion = reducedMotion,
        )
        if (playing) {
            FruitMergeTutorial(
                step = model.tutorialStep,
                boardBoundsInViewport = boardBoundsInViewport,
                previewX = game.previewX,
                reducedMotion = reducedMotion,
                onComplete = component::completeTutorial,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** The header, crate and evolution shelf in the shared adaptive scaffold. */
@Composable
private fun PlayingLayout(
    game: FruitMergeState,
    tools: FruitToolsState,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    showBoardPreview: Boolean,
    tutorialActive: Boolean,
    onSkipTutorial: () -> Unit,
    onClear: () -> Unit,
    onCancelClear: () -> Unit,
    onShake: () -> Unit,
    onClearTarget: (bodyId: Long) -> Unit,
    onNextFruitAnchorChanged: (FruitAnchor) -> Unit,
    onBoardBoundsChanged: (boundsInWindow: Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    AdaptiveGameScaffold(
        modifier = modifier.fillMaxSize(),
        supportingPaneModifier = Modifier.semantics { testTag = FruitMergeTestTags.Support },
        layoutPolicy = AdaptiveGameLayoutPolicy.CenteredVertical,
        verticalPrimaryWeight = 5f,
        header = {
            GameHeader(
                nextLevel = game.nextPreviewLevel,
                tools = tools,
                faceTimeSeconds = faceTimeSeconds,
                reducedMotion = reducedMotion,
                tutorialActive = tutorialActive,
                onSkipTutorial = onSkipTutorial,
                onClear = onClear,
                onCancelClear = onCancelClear,
                onShake = onShake,
                onNextFruitAnchorChanged = onNextFruitAnchorChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        },
        primary = {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                FruitMergeBoard(
                    game = game,
                    faceTimeSeconds = faceTimeSeconds,
                    reducedMotion = reducedMotion,
                    boardDescription = stringResource(MR.strings.fruitmerge_board_description, game.score, game.bodies.size),
                    dangerDescription = stringResource(MR.strings.fruitmerge_danger_line),
                    onClearTarget = onClearTarget,
                    showPreview = showBoardPreview,
                    modifier = Modifier
                        .fillMaxSize()
                        .onLayoutRectChanged(debounceMillis = 0) { onBoardBoundsChanged(it.boundsInWindow.toRect()) }
                        .semantics { testTag = FruitMergeTestTags.Board },
                )
            }
        },
        supporting = {
            FruitEvolutionStrip(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .height(64.dp)
                    .semantics { testTag = FruitMergeTestTags.Evolution },
            )
        },
    )
}

@Composable
private fun LoadingIndicator(modifier: Modifier = Modifier) {
    val description = stringResource(MR.strings.fruitmerge_loading_game)
    CircularProgressIndicator(modifier = modifier.semantics { contentDescription = description })
}
