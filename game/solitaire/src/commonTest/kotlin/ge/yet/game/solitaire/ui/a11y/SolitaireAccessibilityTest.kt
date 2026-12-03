package ge.yet.game.solitaire.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.Played
import ge.yet.game.solitaire.engine.card
import ge.yet.game.solitaire.ui.SelectColumns
import ge.yet.game.solitaire.ui.screen.game.SolitaireScreen
import ge.yet.game.solitaire.ui.screen.game.SolitaireScreenTags
import ge.yet.game.solitaire.ui.selecting
import ge.yet.game.solitaire.ui.uiGame
import ge.yet.game.solitaire.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SolitaireAccessibilityTest {
    private val selectGame = uiGame(SelectColumns, waste = "2C JH 4D", foundations = listOf(3, 2, 0, 1))

    @Test
    fun cards_and_piles_read_as_the_brief_says() = runComposeUiTest {
        val moved = Played(Move.ColumnToColumn(1, 1, 5), revealed = false, scoreBefore = 0, card = card("9H"))
        val event = SolitaireVisualEvent.Moved(1, moved.move, listOf(card("9H")), points = 0)
        val columns = listOf("0 | KS QH JC", "0 | 4C", "2 | 8C 7D", "3 | TC", "3 | 5S", "5 | TS 9H", "6 | KD QS JD TH 9S 8D")
        setContent { Table(uiState(uiGame(columns, waste = "2C JH 4D", foundations = listOf(3, 2, 0, 1), last = moved)) { copy(events = listOf(event)) }) }
        onNodeWithContentDescription("7 of diamonds, face up").assertExists()
        onNodeWithContentDescription("9 of hearts, face up, last moved").assertExists()
        onNodeWithContentDescription("Stock, 8 cards").assertExists()
        onNodeWithContentDescription("Waste, 4 of diamonds on top").assertExists()
        onNodeWithContentDescription("Hearts foundation, 2 of hearts").assertExists()
        onNodeWithContentDescription("Diamonds foundation, empty").assertExists()
        onNodeWithContentDescription("Column 5, 3 face-down cards, top 5 of spades").assertExists()
        onNodeWithContentDescription("9 of hearts to column 6", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun after_a_refusal_ended_the_move_before_it_is_not_read_again() = runComposeUiTest {
        val moved = Played(Move.ColumnToColumn(1, 1, 5), revealed = false, scoreBefore = 0, card = card("9H"))
        setContent { Table(uiState(uiGame(SelectColumns, waste = "2C JH 4D", last = moved))) }
        onNodeWithContentDescription("9 of hearts to column 6", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun a_selected_card_offers_its_moves_and_marks_its_targets() = runComposeUiTest {
        val intents = mutableListOf<Intent>()
        setContent { Table(uiState(selectGame).selecting(CardSource.Column(1, 0)), onIntent = { intents += it }) }
        onNodeWithContentDescription("10 of clubs, face up, legal target").assertExists()
        val actions = onNodeWithContentDescription("9 of hearts, face up, selected").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(setOf("Move to column 4", "Move to column 6"), actions.map { it.label }.toSet())
        runOnIdle { actions.first { it.label == "Move to column 4" }.action() }
        assertEquals<Intent>(Intent.MoveTo(CardTarget.Column(3)), intents.last())
    }

    @Test
    fun at_200_percent_type_the_action_row_wraps_and_the_cards_keep_their_size() = runComposeUiTest {
        setContent { Table(uiState(selectGame), fontScale = 2f) }
        val table = onNodeWithTag(SolitaireScreenTags.Table).getUnclippedBoundsInRoot()
        val row = onNodeWithTag(SolitaireScreenTags.Actions).getUnclippedBoundsInRoot()
        assertTrue(row.bottom - row.top > 52.dp, "the row grew: $row")
        assertTrue(row.top == table.bottom && row.bottom <= 568.5.dp, "table $table, row $row")
        val card = onNodeWithContentDescription("Hearts foundation, 2 of hearts").getUnclippedBoundsInRoot()
        assertEquals(38.dp, card.right - card.left)
    }

    @Composable
    private fun Table(state: SolitaireStore.State, fontScale: Float = 1f, onIntent: (Intent) -> Unit = {}) {
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(300.dp, 568.dp)) { SolitaireScreen(state = state, onIntent = onIntent) }
            }
        }
    }
}
