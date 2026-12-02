package ge.yet.game.fruitmerge.ui.screen.game.hud

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.ui.FruitMergeTutorialSkipButton
import ge.yet.game.fruitmerge.ui.crateHandleRotation
import ge.yet.game.fruitmerge.ui.screen.game.transfer.FruitAnchor

/**
 * The row over the crate: the tools on the leading side, and on the trailing
 * side either the tutorial's Skip or, after the tutorial, the Next card. Both
 * share one slot and cross-fade (instantly in reduced motion).
 */
@Composable
internal fun GameHeader(
    nextLevel: FruitLevel,
    tools: FruitToolsState,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    tutorialActive: Boolean,
    onSkipTutorial: () -> Unit,
    onClear: () -> Unit,
    onCancelClear: () -> Unit,
    onShake: () -> Unit,
    onNextFruitAnchorChanged: (FruitAnchor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        ActionHud(
            tools = tools,
            handleRotationDegrees = crateHandleRotation(tools.shakeStepsRemaining, reducedMotion),
            onClear = onClear,
            onCancelClear = onCancelClear,
            onShake = onShake,
        )
        Spacer(Modifier.weight(1f))
        AnimatedContent(
            targetState = tutorialActive,
            transitionSpec = {
                val duration = if (reducedMotion) 0 else SLOT_FADE_MILLIS
                fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
            },
            contentAlignment = Alignment.CenterEnd,
            label = "next_or_skip",
        ) { showSkip ->
            if (showSkip) {
                Box(Modifier.size(NextCardWidth, NextCardHeight), contentAlignment = Alignment.CenterEnd) {
                    FruitMergeTutorialSkipButton(onSkip = onSkipTutorial)
                }
            } else {
                NextFruitCard(
                    level = nextLevel,
                    faceTimeSeconds = faceTimeSeconds,
                    reducedMotion = reducedMotion,
                    onFruitAnchorChanged = onNextFruitAnchorChanged,
                )
            }
        }
    }
}

private const val SLOT_FADE_MILLIS = 200
