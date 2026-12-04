package ge.yet.game.poker.ui.screen.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.app.common.decompose.firstInstanceOf
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.component.root.RootComponent
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_level_loose
import ge.yet.game.poker.generated.resources.poker_level_sharp
import ge.yet.game.poker.generated.resources.poker_level_steady
import ge.yet.game.poker.generated.resources.poker_mode_tab
import ge.yet.game.poker.generated.resources.poker_seats
import ge.yet.game.poker.ui.placeholder.PokerPlaceholderResult
import ge.yet.game.poker.ui.placeholder.PokerPlaceholderScreen

/**
 * The table is drawn from the Game child kept at the bottom of the stack; when the result is
 * on top it shows over the table, whose input is off. Stage 3 shows the placeholder screens.
 */
@Composable
internal fun RootContent(component: RootComponent, modifier: Modifier = Modifier) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component
    val result = stack.active.instance as? RootComponent.Child.Result
    Box(modifier) {
        if (result != null) {
            PokerPlaceholderResult(result.component, Modifier.fillMaxSize())
        } else if (game != null) {
            PokerPlaceholderScreen(game, Modifier.fillMaxSize())
        }
    }
}

/** The host toolbar's centre tab: "6 seats · Steady". */
@Composable
internal fun RootTopBarContent(component: RootComponent) {
    val stack by component.stack.subscribeAsState()
    val game = stack.firstInstanceOf<RootComponent.Child.Game>()?.component ?: return
    val state by game.model.subscribeAsState()
    val record = state.record ?: return
    if (state.loading || state.preview) return
    Text(modeTabText(record.setup), maxLines = 1)
}

@Composable
internal fun modeTabText(setup: PokerSetup): String = stringResource(
    MR.strings.poker_mode_tab,
    pluralStringResource(MR.plurals.poker_seats, setup.seats, setup.seats),
    levelName(setup.level),
)

@Composable
internal fun levelName(level: PokerAiLevel): String = stringResource(
    when (level) {
        PokerAiLevel.LOOSE -> MR.strings.poker_level_loose
        PokerAiLevel.STEADY -> MR.strings.poker_level_steady
        PokerAiLevel.SHARP -> MR.strings.poker_level_sharp
    },
)
