package ge.yet.game.uikit.components.result

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** The score display stops growing at this font scale; its description still carries the full value. */
const val ScoreDisplayMaxFontScale = 1.6f

/**
 * The Pressed Paper result panel shared by every game: an lg 22 card with a
 * serif [headline], the [score] display, one primary and an optional secondary
 * button. [supporting] sits between the score and the buttons (best score,
 * new-best stamp, stats).
 *
 * @param scoreDescription spoken instead of [score], for example the full value
 *   when [score] is abbreviated.
 * @param headlineModifier applies to the headline, for example a focus requester
 *   so keyboard and screen-reader focus lands on the result first.
 * @param primaryLeadingIcon and [primaryContentDescription] pass through to the
 *   primary button, for example to mark an action that plays an ad.
 */
@Composable
fun ResultPanel(
    headline: String,
    score: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    scoreDescription: String = score,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    supporting: (@Composable ColumnScope.() -> Unit)? = null,
    primaryLeadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    primaryContentDescription: String? = null,
    headlineModifier: Modifier = Modifier,
    scoreModifier: Modifier = Modifier,
    primaryModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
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
        Text(
            text = score,
            style = cappedScoreStyle(MaterialTheme.typography.displayLarge),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = scoreModifier.clearAndSetSemantics { contentDescription = scoreDescription },
        )
        supporting?.invoke(this)
        PrimaryTerracottaButton(
            text = primaryLabel,
            onClick = onPrimary,
            modifier = primaryModifier.fillMaxWidth().padding(top = 4.dp),
            leadingIcon = primaryLeadingIcon,
            contentDescription = primaryContentDescription,
        )
        if (secondaryLabel != null && onSecondary != null) {
            SecondaryWarmSandButton(
                text = secondaryLabel,
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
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
