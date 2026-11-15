package ge.yet.game.fruitmerge.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.fruitmerge.component.result.FruitMergeResultComponent
import ge.yet.game.uikit.motion.rememberReducedMotion

@Composable
internal fun FruitMergeResultScreen(
    component: FruitMergeResultComponent,
    modifier: Modifier = Modifier,
) {
    val model by component.model.subscribeAsState()
    val reducedMotion = rememberReducedMotion()
    // The result is still: no clock runs here, so the screen draws once and idles.
    FruitMergeResultContent(
        snapshot = model.snapshot,
        faceTimeSeconds = 0f,
        reducedMotion = reducedMotion,
        onNewGame = component::onNewGame,
        modifier = modifier,
    )
}
