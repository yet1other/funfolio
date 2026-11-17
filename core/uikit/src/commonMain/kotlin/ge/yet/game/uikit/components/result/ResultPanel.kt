package ge.yet.game.uikit.components.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import ge.yet.game.uikit.components.button.PrimaryTerracottaButton
import ge.yet.game.uikit.components.button.SecondaryWarmSandButton
import ge.yet.game.uikit.components.modifier.edgeLight
import ge.yet.game.uikit.components.sheet.sheetContainerColor
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** The score display stops growing at this font scale; its description still carries the full value. */
const val ScoreDisplayMaxFontScale = 1.6f

/** Two secondary actions stack instead of sharing a row at or above this font scale. */
const val ResultActionsStackFontScale = 2f

/** Two secondary actions stack instead of sharing a row when the panel content is narrower than this. */
val ResultActionsStackWidth = 280.dp

/** One secondary action of a [ResultPanel]. */
@Immutable
data class ResultPanelAction(
    val label: String,
    val onClick: () -> Unit,
)

/**
 * Where a [ResultPanel] sits. The placement, not the game, picks the surface.
 */
enum class ResultPanelPlacement {
    /** A result destination of its own: the card surface (`surface`). */
    Standalone,

    /**
     * Floating over the final game board: the sheet surface ([sheetContainerColor]),
     * Ivory in light and one step above true black (`surfaceContainer`, #1E1E1C) in
     * dark, so the panel reads as a layer over the board and its secondary buttons
     * keep their own fill.
     */
    OverBoard,
}

/**
 * The Pressed Paper result panel shared by every game: an lg 22 card with a
 * serif [headline], an optional [detail] line, the [score] display, one primary
 * and an optional secondary button. [supporting] sits between the score and the
 * buttons (best score, new-best stamp, stats).
 *
 * @param score the display-size score; null for a result without one (no score
 *   line and no score semantics).
 * @param scoreDescription spoken instead of [score], for example the full value
 *   when [score] is abbreviated.
 * @param detail one bodyMedium line under the headline, for example how the game ended.
 * @param headlineModifier applies to the headline, for example a focus requester
 *   so keyboard and screen-reader focus lands on the result first.
 * @param primaryLeadingIcon and [primaryContentDescription] pass through to the
 *   primary button, for example to mark an action that plays an ad.
 */
@Composable
fun ResultPanel(
    headline: String,
    score: String?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    scoreDescription: String? = score,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    supporting: (@Composable ColumnScope.() -> Unit)? = null,
    primaryLeadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    primaryContentDescription: String? = null,
    headlineModifier: Modifier = Modifier,
    scoreModifier: Modifier = Modifier,
    primaryModifier: Modifier = Modifier,
    detail: String? = null,
    placement: ResultPanelPlacement = ResultPanelPlacement.Standalone,
) {
    ResultPanelLayout(
        headline = headline,
        score = score,
        scoreDescription = scoreDescription,
        detail = detail,
        primaryLabel = primaryLabel,
        onPrimary = onPrimary,
        modifier = modifier,
        supporting = supporting,
        primaryLeadingIcon = primaryLeadingIcon,
        primaryContentDescription = primaryContentDescription,
        headlineModifier = headlineModifier,
        scoreModifier = scoreModifier,
        primaryModifier = primaryModifier,
        placement = placement,
    ) {
        if (secondaryLabel != null && onSecondary != null) {
            SecondaryWarmSandButton(
                text = secondaryLabel,
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * The [ResultPanel] with one or two [secondaryActions] under the primary button.
 * Two actions share one row with equal weight; they stack at
 * [ResultActionsStackFontScale] or when the panel content is narrower than
 * [ResultActionsStackWidth]. One action is full width.
 */
@Composable
fun ResultPanel(
    headline: String,
    score: String?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryActions: List<ResultPanelAction>,
    modifier: Modifier = Modifier,
    scoreDescription: String? = score,
    detail: String? = null,
    supporting: (@Composable ColumnScope.() -> Unit)? = null,
    primaryLeadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    primaryContentDescription: String? = null,
    headlineModifier: Modifier = Modifier,
    scoreModifier: Modifier = Modifier,
    primaryModifier: Modifier = Modifier,
    placement: ResultPanelPlacement = ResultPanelPlacement.Standalone,
) {
    require(secondaryActions.size in 1..2) { "A result panel has one or two secondary actions, was ${secondaryActions.size}" }
    ResultPanelLayout(
        headline = headline,
        score = score,
        scoreDescription = scoreDescription,
        detail = detail,
        primaryLabel = primaryLabel,
        onPrimary = onPrimary,
        modifier = modifier,
        supporting = supporting,
        primaryLeadingIcon = primaryLeadingIcon,
        primaryContentDescription = primaryContentDescription,
        headlineModifier = headlineModifier,
        scoreModifier = scoreModifier,
        primaryModifier = primaryModifier,
        placement = placement,
    ) {
        SecondaryActions(secondaryActions)
    }
}

/** The panel surface for [placement]. */
@Composable
fun resultPanelColor(placement: ResultPanelPlacement): Color = when (placement) {
    ResultPanelPlacement.Standalone -> MaterialTheme.colorScheme.surface
    ResultPanelPlacement.OverBoard -> sheetContainerColor()
}

@Composable
private fun ResultPanelLayout(
    headline: String,
    score: String?,
    scoreDescription: String?,
    detail: String?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier,
    supporting: (@Composable ColumnScope.() -> Unit)?,
    primaryLeadingIcon: (@Composable (tint: Color) -> Unit)?,
    primaryContentDescription: String?,
    headlineModifier: Modifier,
    scoreModifier: Modifier,
    primaryModifier: Modifier,
    placement: ResultPanelPlacement,
    secondary: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(resultPanelColor(placement))
            .edgeLight(LocalFunfolioColors.current.edgeLight)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = headline,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = headlineModifier.semantics { heading() },
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
        if (score != null) {
            Text(
                text = score,
                style = cappedScoreStyle(MaterialTheme.typography.displayLarge),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = scoreModifier.clearAndSetSemantics { contentDescription = scoreDescription ?: score },
            )
        }
        supporting?.invoke(this)
        PrimaryTerracottaButton(
            text = primaryLabel,
            onClick = onPrimary,
            modifier = primaryModifier.fillMaxWidth().padding(top = 4.dp),
            leadingIcon = primaryLeadingIcon,
            contentDescription = primaryContentDescription,
        )
        secondary()
    }
}

@Composable
private fun SecondaryActions(actions: List<ResultPanelAction>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = actions.size == 1 ||
            LocalDensity.current.fontScale >= ResultActionsStackFontScale ||
            maxWidth < ResultActionsStackWidth
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                actions.forEach { SecondaryWarmSandButton(it.label, it.onClick, Modifier.fillMaxWidth()) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                actions.forEach { SecondaryWarmSandButton(it.label, it.onClick, Modifier.weight(1f)) }
            }
        }
    }
}

/** Shrinks [style] so it renders no larger than [ScoreDisplayMaxFontScale] times its base size. */
@Composable
fun cappedScoreStyle(style: TextStyle, maxFontScale: Float = ScoreDisplayMaxFontScale): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    if (fontScale <= maxFontScale) return style
    val factor = maxFontScale / fontScale
    return style.copy(fontSize = style.fontSize.scaled(factor), lineHeight = style.lineHeight.scaled(factor))
}

private fun TextUnit.scaled(factor: Float): TextUnit = if (this == TextUnit.Unspecified) this else this * factor
