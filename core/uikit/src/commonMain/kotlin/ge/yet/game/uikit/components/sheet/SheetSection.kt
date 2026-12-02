package ge.yet.game.uikit.components.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A titled group inside a sheet, such as "Mode" or "Level" in a new-game
 * sheet. The title is a heading, so a screen reader can jump between groups.
 */
@Composable
fun SheetSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = SheetSectionLayout(
    title = title,
    titleStyle = MaterialTheme.typography.labelLarge,
    titleColor = MaterialTheme.colorScheme.onSurfaceVariant,
    spacing = 8.dp,
    modifier = modifier,
    content = content,
)

/**
 * The canvas variant of [SheetSection]: an 11 sp semibold uppercase label in
 * the game's secondary ink, 6 dp over its content.
 */
@Composable
fun CapsSheetSection(
    title: String,
    titleColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = SheetSectionLayout(
    title = title.uppercase(),
    titleStyle = CapsTitleStyle,
    titleColor = titleColor,
    spacing = 6.dp,
    modifier = modifier,
    content = content,
)

@Composable
private fun SheetSectionLayout(
    title: String,
    titleStyle: TextStyle,
    titleColor: Color,
    spacing: Dp,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        Text(
            text = title,
            style = titleStyle,
            color = titleColor,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

private val CapsTitleStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
