package ge.yet.game.screen.catalog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.painterResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.miniapp.compose.MiniAppManifest
import ge.yet.game.uikit.components.modifier.edgeLight
import ge.yet.game.uikit.components.modifier.focusRing
import ge.yet.game.uikit.components.modifier.pressIn
import ge.yet.game.uikit.theme.LocalFunfolioColors

/** Catalog cards press in a little less than buttons. */
private const val CardPressedScale = 0.98f

internal val CatalogCardMinHeight = 72.dp
internal val CatalogIconSize = 52.dp

/**
 * One flat lg 22 card per MiniApp, holding one Material 3 [ListItem]. The whole
 * card is the single Play action: no nested button and no trailing affordance.
 */
@Composable
internal fun MiniAppListItemCard(
    manifest: MiniAppManifest,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.large
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val paper = LocalFunfolioColors.current
    val overlay = paper.stateOverlay
    ListItem(
        modifier = modifier
            .testTag("catalog_card_${manifest.id.value}")
            .pressIn(source, CardPressedScale)
            .focusRing(source, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .edgeLight(paper.edgeLight)
            .drawWithContent {
                drawContent()
                if (pressed) drawRect(overlay)
            }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onPlay)
            .heightIn(min = CatalogCardMinHeight),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = {
            Text(
                text = stringResource(manifest.title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = {
            Image(
                painter = painterResource(manifest.icon),
                contentDescription = null,
                modifier = Modifier
                    .size(CatalogIconSize)
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("catalog_icon_${manifest.id.value}"),
            )
        },
    )
}
