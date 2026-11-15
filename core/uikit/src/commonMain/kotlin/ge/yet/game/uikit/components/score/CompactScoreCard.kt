package ge.yet.game.uikit.components.score

import ge.yet.game.uikit.components.result.cappedScoreStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ge.yet.game.uikit.theme.StoneGray
import ge.yet.game.uikit.theme.TabularFigures

/** What a [ScoreChip] shows. */
@Immutable
sealed interface ScoreChipValue {
    /** A value, with an optional positive [increment] just added (`+120` and a Coral underline). */
    data class Shown(val value: Long, val increment: Long = 0L) : ScoreChipValue

    /** No value yet, such as a first-ever best: an em dash in a dashed outline. */
    data object Empty : ScoreChipValue

    /** The value is still loading: a skeleton bar. */
    data object Loading : ScoreChipValue

    /** The value could not be saved. [message] is the localized reason, for example "not saved". */
    data class NotSaved(val value: Long, val message: String) : ScoreChipValue
}

val ScoreChipMinHeight: Dp = 56.dp

/**
 * The Pressed Paper score chip: an overline label over a 28 sp serif numeral
 * with tabular figures, on md 14 corners. The chip is one accessibility node
 * whose description carries the full, unabbreviated value.
 *
 * @param format turns the value into the numeral; it may abbreviate.
 */
@Composable
fun ScoreChip(
    label: String,
    value: ScoreChipValue,
    modifier: Modifier = Modifier,
    format: (Long) -> String = ::compactScore,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val container = when (value) {
        is ScoreChipValue.NotSaved -> scheme.errorContainer
        ScoreChipValue.Empty -> scheme.background
        else -> scheme.surface
    }
    val labelColor = when (value) {
        is ScoreChipValue.NotSaved -> scheme.onErrorContainer
        ScoreChipValue.Empty -> StoneGray
        else -> scheme.onSurfaceVariant
    }
    val numeralColor = when (value) {
        is ScoreChipValue.NotSaved -> scheme.onErrorContainer
        ScoreChipValue.Empty -> StoneGray
        else -> scheme.onSurface
    }
    val hairline = scheme.outlineVariant
    val ring = scheme.outline
    val underline = scheme.tertiary
    val description = when (value) {
        is ScoreChipValue.Shown -> "$label ${value.value}"
        is ScoreChipValue.NotSaved -> "$label ${value.value}, ${value.message}"
        ScoreChipValue.Empty, ScoreChipValue.Loading -> label
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = ScoreChipMinHeight)
            .clip(shape)
            .background(container, shape)
            .then(
                when (value) {
                    is ScoreChipValue.NotSaved -> Modifier
                    ScoreChipValue.Empty -> Modifier.drawBehind {
                        val outline = shape.createOutline(size, layoutDirection, this)
                        drawOutline(
                            outline,
                            ring,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                            ),
                        )
                    }
                    else -> Modifier.border(BorderStroke(1.dp, hairline), shape)
                },
            )
            .then(
                if (value is ScoreChipValue.Shown && value.increment > 0) {
                    Modifier.drawBehind {
                        val h = 3.dp.toPx()
                        drawRect(underline, topLeft = Offset(0f, size.height - h), size = Size(size.width, h))
                    }
                } else {
                    Modifier
                },
            )
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label.uppercase(),
                style = ChipLabelStyle(),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            when (value) {
                is ScoreChipValue.Shown -> if (value.increment > 0) {
                    Text(text = "+${value.increment}", style = ChipLabelStyle(), color = underline, maxLines = 1)
                }
                is ScoreChipValue.NotSaved -> Text(
                    text = "· ${value.message}",
                    style = ChipLabelStyle(),
                    color = labelColor,
                    maxLines = 1,
                )
                else -> Unit
            }
        }
        when (value) {
            ScoreChipValue.Loading -> Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(width = 64.dp, height = 20.dp)
                    .background(scheme.surfaceVariant, MaterialTheme.shapes.extraSmall)
                    .testTag(ScoreChipSkeletonTag),
            )
            else -> Text(
                text = when (value) {
                    is ScoreChipValue.Shown -> format(value.value)
                    is ScoreChipValue.NotSaved -> format(value.value)
                    else -> EmptyNumeral
                },
                style = cappedScoreStyle(MaterialTheme.typography.headlineMedium.copy(
                    lineHeight = 32.sp,
                    fontFeatureSettings = TabularFigures,
                )),
                color = numeralColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ChipLabelStyle() = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 16.sp)

/** Shown in place of a value that does not exist yet. */
const val EmptyNumeral = "—"

const val ScoreChipSkeletonTag = "score_chip_skeleton"

/** Two [ScoreChip]s side by side, typically Score and Best. */
@Composable
fun CompactScoreCard(
    primaryLabel: String,
    primaryValue: Long,
    secondaryLabel: String,
    secondaryValue: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScoreChip(primaryLabel, ScoreChipValue.Shown(primaryValue), Modifier.weight(1f))
        ScoreChip(secondaryLabel, ScoreChipValue.Shown(secondaryValue), Modifier.weight(1f))
    }
}

fun compactScore(value: Long): String {
    val safeValue = value.coerceAtLeast(0)
    val (divisor, suffix) = when {
        safeValue >= TRILLION -> TRILLION to "T"
        safeValue >= BILLION -> BILLION to "B"
        safeValue >= MILLION -> MILLION to "M"
        safeValue >= THOUSAND -> THOUSAND to "K"
        else -> return safeValue.toString()
    }
    val whole = safeValue / divisor
    val decimal = (safeValue % divisor) / (divisor / 10)
    return if (decimal == 0L) "$whole$suffix" else "$whole.$decimal$suffix"
}

private const val THOUSAND = 1_000L
private const val MILLION = 1_000_000L
private const val BILLION = 1_000_000_000L
private const val TRILLION = 1_000_000_000_000L
