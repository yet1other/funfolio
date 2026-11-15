package ge.yet.game.fallingblocks.ui.screen.root

import ge.yet.game.uikit.components.result.cappedScoreStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import ge.yet.game.fallingblocks.component.root.RootComponent
import ge.yet.game.fallingblocks.generated.resources.MR
import ge.yet.game.fallingblocks.generated.resources.fallingblocks_level_label
import ge.yet.game.fallingblocks.generated.resources.fallingblocks_score_label
import ge.yet.game.uikit.theme.TabularFigures
import ge.yet.game.uikit.components.score.compactScore
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val playing = (stack.active.instance as? RootComponent.Child.Playing)?.component ?: return
    val model by playing.model.subscribeAsState()
    if (model.loading) return
    // The board's top bar: Score and Level. Next and the line count sit under the well.
    FallingBlocksScoreHeader(
        score = model.game?.score ?: 0,
        level = model.game?.level ?: 1,
    )
}

/** Score and Level chips for the host top bar, as on the Falling Blocks board. */
@Composable
internal fun FallingBlocksScoreHeader(
    score: Long,
    level: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.testTag("falling_blocks_score_header"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopBarChip(
            label = stringResource(MR.strings.fallingblocks_score_label),
            value = compactScore(score),
            spoken = "${stringResource(MR.strings.fallingblocks_score_label)} $score",
        )
        TopBarChip(
            label = stringResource(MR.strings.fallingblocks_level_label),
            value = level.toString(),
            spoken = "${stringResource(MR.strings.fallingblocks_level_label)} $level",
        )
    }
}

internal const val ScorePillTag = "falling_blocks_score_pill"

/** A flat chip: an overline label over a serif value with tabular figures. */
@Composable
private fun TopBarChip(
    label: String,
    value: String,
    spoken: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .testTag(ScorePillTag)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp, lineHeight = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = cappedScoreStyle(MaterialTheme.typography.titleLarge.copy(
                fontSize = 17.sp,
                lineHeight = 20.sp,
                fontFeatureSettings = TabularFigures,
            )),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
    }
}
