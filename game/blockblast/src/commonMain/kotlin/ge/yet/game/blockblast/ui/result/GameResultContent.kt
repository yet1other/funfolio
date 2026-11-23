package ge.yet.game.blockblast.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.blockblast.component.result.GameResultComponent
import ge.yet.game.blockblast.generated.resources.MR
import ge.yet.game.blockblast.generated.resources.blockblast_best
import ge.yet.game.blockblast.generated.resources.blockblast_cd_advertisement
import ge.yet.game.blockblast.generated.resources.blockblast_game_over
import ge.yet.game.blockblast.generated.resources.blockblast_game_over_subtitle
import ge.yet.game.blockblast.generated.resources.blockblast_new_best
import ge.yet.game.blockblast.generated.resources.blockblast_new_game
import ge.yet.game.blockblast.generated.resources.blockblast_revive
import ge.yet.game.blockblast.generated.resources.blockblast_score
import ge.yet.game.blockblast.ui.game.GameGrid
import ge.yet.game.uikit.motion.rememberReducedMotion
import ge.yet.game.miniapp.compose.MiniAppAdGate
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun GameResultContent(
    component: GameResultComponent,
    interstitialGate: MiniAppAdGate,
    modifier: Modifier = Modifier,
) {
    val model by component.model.subscribeAsState()
    val reducedMotion = rememberReducedMotion()
    val continueAvailable = interstitialGate.isAvailable
    LaunchedEffect(component, continueAvailable) {
        if (!continueAvailable) component.onContinueUnavailable()
    }

    GameResultContent(
        // Never show a revive that would be granted without its ad.
        model = if (continueAvailable) model else model.copy(canContinue = false),
        onPrimaryClicked = {
            component.onPrimaryClicked(interstitialGate.request)
        },
        reducedMotion = reducedMotion,
        willShowAd = interstitialGate.willShowAd,
        modifier = modifier,
    )

}

@Composable
internal fun GameResultContent(
    model: GameResultComponent.Model,
    onPrimaryClicked: () -> Unit,
    reducedMotion: Boolean = false,
    willShowAd: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val layoutPolicy = resultLayoutPolicy(
                widthDp = maxWidth.value,
                heightDp = maxHeight.value,
            )
            if (maxWidth > maxHeight) {
                LandscapeResultLayout(
                    model = model,
                    layoutPolicy = layoutPolicy,
                    reducedMotion = reducedMotion,
                    willShowAd = willShowAd,
                    onPrimaryClicked = onPrimaryClicked,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PortraitResultLayout(
                    model = model,
                    layoutPolicy = layoutPolicy,
                    reducedMotion = reducedMotion,
                    willShowAd = willShowAd,
                    onPrimaryClicked = onPrimaryClicked,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun PortraitResultLayout(
    model: GameResultComponent.Model,
    layoutPolicy: ResultLayoutPolicy,
    reducedMotion: Boolean,
    willShowAd: Boolean,
    onPrimaryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(
            horizontal = layoutPolicy.horizontalPaddingDp.dp,
            vertical = layoutPolicy.verticalPaddingDp.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ResultBoard(
            model = model,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        Spacer(Modifier.height(layoutPolicy.sectionSpacingDp.dp))
        ResultActions(
            model = model,
            layoutPolicy = layoutPolicy,
            willShowAd = willShowAd,
            onPrimaryClicked = onPrimaryClicked,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        )
    }
}

@Composable
private fun LandscapeResultLayout(
    model: GameResultComponent.Model,
    layoutPolicy: ResultLayoutPolicy,
    reducedMotion: Boolean,
    willShowAd: Boolean,
    onPrimaryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(
            horizontal = layoutPolicy.horizontalPaddingDp.dp,
            vertical = layoutPolicy.verticalPaddingDp.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResultBoard(
            model = model,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        Spacer(Modifier.width(layoutPolicy.sectionSpacingDp.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ResultActions(
                model = model,
                layoutPolicy = layoutPolicy,
                willShowAd = willShowAd,
                onPrimaryClicked = onPrimaryClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
            )
        }
    }
}

@Composable
private fun ResultBoard(
    model: GameResultComponent.Model,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val boardSize = minOf(maxWidth, maxHeight, MAX_RESULT_BOARD_SIZE)
        GameGrid(
            grid = model.snapshot.finalGrid,
            selectedPiece = null,
            onCellTapped = { _, _ -> },
            modifier = Modifier.size(boardSize),
            interactive = false,
            reducedMotion = reducedMotion,
        )
    }
}

@Composable
private fun ResultActions(
    model: GameResultComponent.Model,
    layoutPolicy: ResultLayoutPolicy,
    willShowAd: Boolean,
    onPrimaryClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ResultCard(
        model = model,
        scoreLabel = stringResource(MR.strings.blockblast_score),
        bestLabel = stringResource(MR.strings.blockblast_best),
        newBestLabel = stringResource(MR.strings.blockblast_new_best),
        continueLabel = stringResource(MR.strings.blockblast_revive),
        newGameLabel = stringResource(MR.strings.blockblast_new_game),
        advertisementLabel = if (willShowAd) {
            stringResource(MR.strings.blockblast_cd_advertisement)
        } else {
            null
        },
        layoutPolicy = layoutPolicy,
        onPrimaryClicked = onPrimaryClicked,
        modifier = modifier,
        headline = stringResource(MR.strings.blockblast_game_over),
        subtitle = stringResource(MR.strings.blockblast_game_over_subtitle),
    )
}

private val MAX_RESULT_BOARD_SIZE: Dp = 420.dp
