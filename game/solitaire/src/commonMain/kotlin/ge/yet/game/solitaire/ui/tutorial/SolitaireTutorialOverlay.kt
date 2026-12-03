package ge.yet.game.solitaire.ui.tutorial

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.component.game.store.SolitaireLesson
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_tutorial_skip
import ge.yet.game.solitaire.ui.table.TableLayout
import ge.yet.game.uikit.components.tutorial.TutorialOverlayScaffold
import ge.yet.game.uikit.components.tutorial.TutorialSkipButton

internal object SolitaireTutorialTags {
    const val Overlay = "solitaire_tutorial"
    const val Skip = "solitaire_tutorial_skip"
}

/**
 * The wordless tutorial over the scripted table. Touches pass through, so each step ends on the
 * real action: drag the 6 onto the 7, tap the Ace, tap the stock.
 */
@Composable
internal fun SolitaireTutorialOverlay(
    step: Int,
    layout: TableLayout,
    /** Where the table starts in this overlay's own pixels. */
    tableInViewport: Offset,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val (spot, path) = tutorialStep(step, layout) ?: return
    fun Offset.px() = this * density + tableInViewport
    TutorialOverlayScaffold(
        spotlights = listOf(Rect(spot.topLeft.px(), spot.bottomRight.px())),
        fingerPath = path.map { it.px() },
        spotlightCornerRadius = 14.dp,
        modifier = modifier.fillMaxSize().testTag(SolitaireTutorialTags.Overlay),
        skip = {
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomEnd) {
                TutorialSkipButton(
                    label = stringResource(MR.strings.solitaire_tutorial_skip),
                    onClick = onSkip,
                    modifier = Modifier.testTag(SolitaireTutorialTags.Skip),
                )
            }
        },
    )
}

/** The spotlight and the finger's path (dp) for [step]; null once the last step was played. */
private fun tutorialStep(step: Int, layout: TableLayout): Pair<Rect, List<Offset>>? {
    fun tap(rect: Rect) = rect.inflate(4f) to listOf(rect.center + Offset(0f, rect.height * 0.3f), rect.center)
    return when (val move = SolitaireLesson.steps.getOrNull(step)) {
        is Move.ColumnToColumn -> {
            val from = layout.run(CardSource.Column(move.from, 0)).firstOrNull()?.rect ?: return null
            val to = layout.targetRect(CardTarget.Column(move.to))
            val around = Rect(minOf(from.left, to.left), minOf(from.top, to.top), maxOf(from.right, to.right), maxOf(from.bottom, to.bottom))
            around.inflate(4f) to listOf(from.center, to.center + Offset(0f, to.height * 0.25f))
        }
        is Move.ColumnToFoundation -> layout.run(CardSource.Column(move.column, 0)).firstOrNull()?.let { tap(it.rect) }
        Move.Draw -> tap(layout.geometry.stock)
        else -> null
    }
}
