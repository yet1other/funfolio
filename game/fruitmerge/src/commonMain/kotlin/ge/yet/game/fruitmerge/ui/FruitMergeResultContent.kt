package ge.yet.game.fruitmerge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import ge.yet.game.uikit.components.result.ResultPanel
import ge.yet.game.uikit.theme.TabularFigures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ge.yet.game.fruitmerge.component.result.FruitMergeResultSnapshot
import ge.yet.game.fruitmerge.domain.model.FruitMergeState
import ge.yet.game.fruitmerge.domain.model.RunPhase
import ge.yet.game.fruitmerge.generated.resources.MR
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_best_score
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_board_description
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_danger_line
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_game_over
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_game_over_supporting
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_new_game
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_score
import ge.yet.game.uikit.components.score.ScoreCardState
import ge.yet.game.uikit.components.score.compactScore
import ge.yet.game.uikit.components.score.scoreCardState
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun FruitMergeResultContent(
    snapshot: FruitMergeResultSnapshot,
    faceTimeSeconds: Float,
    reducedMotion: Boolean,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scoreState = scoreCardState(snapshot.bestScore, snapshot.bestImprovedInRun)
    val palette = rememberFruitMergePalette()
    // Frozen terminal board: physics already settled, the crate keeps the
    // exact pile that crossed the danger line so the loss reason is visible.
    val frozenBoard = FruitMergeState(
        bodies = snapshot.bodies,
        score = snapshot.score,
        bestScore = snapshot.bestScore,
        bestImprovedInRun = snapshot.bestImprovedInRun,
        dangerSeconds = snapshot.dangerSeconds,
        runOrdinal = snapshot.runOrdinal,
        phase = RunPhase.RESULT,
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .semantics { testTag = FruitMergeTestTags.Result },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FruitMergeBoard(
            game = frozenBoard,
            faceTimeSeconds = faceTimeSeconds,
            reducedMotion = reducedMotion,
            boardDescription = stringResource(
                MR.strings.fruitmerge_board_description,
                snapshot.score,
                snapshot.bodies.size,
            ),
            dangerDescription = stringResource(MR.strings.fruitmerge_danger_line),
            onClearTarget = {},
            showPreview = false,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .semantics { testTag = FruitMergeTestTags.Board },
        )
        // The result sits on the shared panel under the frozen sheet.
        ResultPanel(
            headline = stringResource(MR.strings.fruitmerge_game_over),
            score = compactScore(snapshot.score),
            scoreDescription = "${stringResource(MR.strings.fruitmerge_score)} ${snapshot.score}",
            primaryLabel = stringResource(MR.strings.fruitmerge_new_game),
            onPrimary = onNewGame,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 12.dp),
            scoreModifier = Modifier.semantics { testTag = FruitMergeTestTags.ResultScore },
            primaryModifier = Modifier.semantics { testTag = FruitMergeTestTags.NewGame },
            supporting = {
                Text(
                    text = stringResource(MR.strings.fruitmerge_game_over_supporting),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (scoreState != ScoreCardState.ScoreOnly) {
                    ResultValue(
                        label = if (scoreState == ScoreCardState.BestOnly) {
                            "♛ " + stringResource(MR.strings.fruitmerge_best_score)
                        } else {
                            stringResource(MR.strings.fruitmerge_best_score)
                        },
                        value = snapshot.bestScore,
                        tag = FruitMergeTestTags.ResultBest,
                    )
                }
            },
        )
    }
}

@Composable
private fun ResultValue(label: String, value: Long, tag: String) {
    Column(
        modifier = Modifier.semantics {
            testTag = tag
            contentDescription = "$label $value"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            compactScore(value),
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TabularFigures),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
