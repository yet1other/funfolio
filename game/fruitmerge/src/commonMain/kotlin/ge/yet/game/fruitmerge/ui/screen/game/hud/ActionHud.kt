package ge.yet.game.fruitmerge.ui.screen.game.hud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.fruitmerge.generated.resources.MR
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_ad_disclosure
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_cancel
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_clear_with_ad
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_clear_with_count
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_shake_with_ad
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_shake_with_count
import ge.yet.game.fruitmerge.ui.FruitMergeTestTags
import ge.yet.game.fruitmerge.ui.MarketToolButton
import ge.yet.game.uikit.components.icon.BombFilled
import ge.yet.game.uikit.components.icon.Vibration

/**
 * The bomb (clear one fruit) and the crate handle (shake). Each badge shows its
 * free charges, or "AD" once they are spent, and the spoken label says so.
 */
@Composable
internal fun ActionHud(
    tools: FruitToolsState,
    handleRotationDegrees: Float,
    onClear: () -> Unit,
    onCancelClear: () -> Unit,
    onShake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val advertisement = stringResource(MR.strings.fruitmerge_ad_disclosure)
    val clearLabel = if (tools.freeClears > 0) {
        stringResource(MR.strings.fruitmerge_clear_with_count, tools.freeClears)
    } else {
        "${stringResource(MR.strings.fruitmerge_clear_with_ad)}, $advertisement"
    }
    val shakeLabel = if (tools.freeShakes > 0) {
        stringResource(MR.strings.fruitmerge_shake_with_count, tools.freeShakes)
    } else {
        "${stringResource(MR.strings.fruitmerge_shake_with_ad)}, $advertisement"
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarketToolButton(
            badge = chargesBadge(tools.freeClears),
            icon = BombFilled,
            contentDescription = if (tools.isTargeting) stringResource(MR.strings.fruitmerge_cancel) else clearLabel,
            enabled = tools.clearEnabled,
            onClick = if (tools.isTargeting) onCancelClear else onClear,
            modifier = Modifier.semantics { testTag = FruitMergeTestTags.Clear },
        )
        MarketToolButton(
            badge = chargesBadge(tools.freeShakes),
            icon = Vibration,
            contentDescription = shakeLabel,
            enabled = tools.shakeEnabled,
            onClick = onShake,
            iconRotationDegrees = handleRotationDegrees,
            modifier = Modifier.semantics { testTag = FruitMergeTestTags.Shake },
        )
    }
}

private fun chargesBadge(freeCharges: Int): String = if (freeCharges > 0) freeCharges.toString() else "AD"
