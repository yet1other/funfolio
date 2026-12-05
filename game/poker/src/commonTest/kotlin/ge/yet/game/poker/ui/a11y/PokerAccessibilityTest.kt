package ge.yet.game.poker.ui.a11y

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.ui.board.PokerBoardTags
import ge.yet.game.poker.ui.flopTable
import ge.yet.game.poker.ui.moFolds
import ge.yet.game.poker.ui.screen.game.PokerRowTags
import ge.yet.game.poker.ui.screen.game.PokerScreen
import ge.yet.game.poker.ui.screen.game.PokerScreenTags
import ge.yet.game.poker.ui.showdownTable
import ge.yet.game.poker.ui.sixSeatTable
import ge.yet.game.poker.ui.uiState
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.TimeSource

@OptIn(ExperimentalTestApi::class)
class PokerAccessibilityTest {
    /** Brief criterion 4: no purchase, shop or currency wording in any poker string. */
    @Test
    fun no_string_names_a_purchase_a_shop_or_a_currency() = runComposeUiTest {
        val texts = mutableListOf<String>()
        setContent {
            MR.strings.values().forEach { texts += stringResource(it) }
            MR.plurals.values().forEach { texts += pluralStringResource(it, 1, 1); texts += pluralStringResource(it, 5, 5) }
        }
        waitForIdle()
        assertTrue(texts.size > 50, "only ${texts.size} strings resolved")
        val banned = Regex("""[¤$€£¥₽₾]|\b(buy|shop|coins?|cash|purchase)""", RegexOption.IGNORE_CASE)
        // Format arguments (%1$s, %d) are not text; drop them before looking.
        val format = Regex("""%(\d+\$)?[sd]""")
        val hits = texts.filter { banned.containsMatchIn(it.replace(format, "")) }
        assertTrue(hits.isEmpty(), "purchase or currency wording: $hits")
    }

    @Test
    fun seats_pot_cards_and_the_newest_action_read_as_the_brief_says() = runComposeUiTest {
        setContent { Table(uiState(flopTable(), event = moFolds())) }
        onNodeWithContentDescription("Kip, 1940 chips, small blind, bet 40").assertExists()
        onNodeWithContentDescription("Mo, folded").assertExists()
        onNodeWithContentDescription("You, 1980 chips, dealer, to act", substring = true).assertExists()
        onNodeWithContentDescription("Pot 60: preflop 60").assertExists()
        onNodeWithContentDescription("Community card 1, king of hearts").assertExists()
        onNodeWithContentDescription("Community card 2, 7 of diamonds").assertExists()
        onNodeWithContentDescription("Community card 4, not dealt").assertExists()
        onNodeWithContentDescription("Your card, 7 of spades")
            .assert(SemanticsMatcher("taps show your hand") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Show my hand" })
        onNodeWithContentDescription("Your card, 7 of hearts").assertExists()
        // The newest action is announced politely, once.
        onNodeWithTag(PokerScreenTags.Announcer, useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Mo folds")))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun the_raise_slider_reads_its_value_and_steps_by_the_big_blind() = runComposeUiTest {
        setContent { Table(uiState(flopTable()) { copy(raisePanel = PokerStore.RaisePanel(80)) }) }
        onNodeWithTag(PokerRowTags.Slider)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Raise to 80, 80 of 1 980")))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assert(
                SemanticsMatcher("adds and subtracts one big blind") { node ->
                    node.config.getOrNull(SemanticsActions.CustomActions).orEmpty().map { it.label } == listOf("Add 20", "Subtract 20")
                },
            )
    }

    @Test
    fun a_thinking_seat_and_the_blinds_say_so() = runComposeUiTest {
        val thinking = PokerStore.PokerThinking(3, TimeSource.Monotonic.markNow(), 900, 1_500)
        setContent { Table(uiState(sixSeatTable()) { copy(thinking = thinking) }) }
        onNodeWithContentDescription("Ada, thinking").assertExists()
        onNodeWithContentDescription("Kip, 1990 chips, small blind").assertExists()
        onNodeWithContentDescription("Mo, 1980 chips, big blind").assertExists()
    }

    @Test
    fun a_showdown_names_the_shown_cards() = runComposeUiTest {
        setContent { Table(uiState(showdownTable())) }
        onNodeWithContentDescription("Kip, shows king of diamonds and queen of clubs, Pair").assertExists()
        onNodeWithContentDescription("Mo, shows 2 of clubs and 3 of diamonds, Pair").assertExists()
    }

    @Test
    fun at_200_percent_type_the_plates_grow_and_the_rows_stay_stacked() = runComposeUiTest {
        setContent { Table(uiState(sixSeatTable()), fontScale = 2f) }
        val plate = onNodeWithTag(PokerBoardTags.PlatePrefix + 1).getUnclippedBoundsInRoot()
        val mat = onNodeWithTag(PokerBoardTags.Mat).getUnclippedBoundsInRoot()
        val zone = onNodeWithTag(PokerScreenTags.Zone).getUnclippedBoundsInRoot()
        val note = onNodeWithTag(PokerRowTags.Note).getUnclippedBoundsInRoot()
        val actions = onNodeWithTag(PokerRowTags.Actions).getUnclippedBoundsInRoot()
        assertTrue(plate.bottom - plate.top > 68.dp, "the plate grew: ${plate.bottom - plate.top}")
        assertTrue(plate.bottom <= mat.bottom, "the plate stays on the mat: $plate, $mat")
        assertTrue(mat.bottom - mat.top > 234.dp, "the mat grew with its rows: $mat")
        assertTrue(zone.top >= mat.bottom && note.top >= zone.bottom && actions.top >= note.bottom, "mat $mat, zone $zone, note $note, actions $actions")
        assertTrue(actions.right <= 294.dp + 0.5.dp, "no row runs off the side: $actions")
    }

    @Composable
    private fun Table(state: PokerStore.State, fontScale: Float = 1f) {
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
            FunfolioTheme(darkTheme = false) {
                Box(Modifier.size(300.dp, 620.dp)) { PokerScreen(state = state, onIntent = {}) }
            }
        }
    }
}
