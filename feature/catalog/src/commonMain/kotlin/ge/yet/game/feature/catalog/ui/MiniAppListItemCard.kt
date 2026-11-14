package ge.yet.game.feature.catalog.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ge.yet.game.miniapp.compose.MiniAppManifest
import dev.icerock.moko.resources.compose.painterResource
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun MiniAppListItemCard(
    manifest: MiniAppManifest,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onPlay,
        modifier = modifier.testTag("catalog_card_${manifest.id.value}"),
        // Same surface as the native iOS catalog card: a flat rounded tile one
        // step lighter than the page (white on light, dark grey on true black).
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = catalogCardColor()),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        ListItem(
            modifier = Modifier.heightIn(min = 88.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = {
                Text(
                    text = stringResource(manifest.title),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Image(
                    painter = painterResource(manifest.icon),
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("catalog_icon_${manifest.id.value}"),
                )
            },
        )
    }
}

@Composable
private fun catalogCardColor(): Color {
    val colors = MaterialTheme.colorScheme
    return if (colors.background.luminance() > 0.5f) {
        colors.surfaceContainerLowest
    } else {
        colors.surfaceContainer
    }
}
