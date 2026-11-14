package ge.yet.game.twentyfortyeight.ui.common

import androidx.compose.runtime.Composable
import ge.yet.game.twentyfortyeight.generated.resources.MR
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_moves_count
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_new_game_not_saved
import ge.yet.game.twentyfortyeight.generated.resources.twentyfortyeight_progress_not_saved
import ge.yet.game.twentyfortyeight.component.playing.store.UiErrorCode
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource

@Composable
internal fun errorText(code: UiErrorCode): String = when (code) {
    UiErrorCode.ProgressNotSaved -> stringResource(MR.strings.twentyfortyeight_progress_not_saved)
    UiErrorCode.NewGameNotSaved -> stringResource(MR.strings.twentyfortyeight_new_game_not_saved)
}

@Composable
internal fun movesValue(value: Long): String = pluralStringResource(
    MR.plurals.twentyfortyeight_moves_count,
    value.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
    value,
)
