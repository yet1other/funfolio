package ge.yet.game.uikit.game

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.v2.runComposeUiTest
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class NewBestSequenceTest {

    @Test
    fun phases_follow_each_other_strike_count_stamp() {
        assertEquals(200 + 600 + 220, NewBestTimeline.TotalMillis)
    }

    @Test
    fun count_starts_after_the_strike_and_ends_on_the_new_best() {
        assertEquals(1_000L, NewBestTimeline.countValue(1_000, 2_000, elapsedMillis = 0))
        assertEquals(1_000L, NewBestTimeline.countValue(1_000, 2_000, elapsedMillis = NewBestTimeline.StrikeMillis))
        assertEquals(2_000L, NewBestTimeline.countValue(1_000, 2_000, elapsedMillis = NewBestTimeline.StrikeMillis + NewBestTimeline.CountMillis))
        val samples = (0..NewBestTimeline.TotalMillis step 50).map { NewBestTimeline.countValue(1_000, 2_000, it) }
        assertTrue(samples.zipWithNext().all { (a, b) -> b >= a }, "count must never go down: $samples")
    }

    @Test
    fun a_first_best_skips_the_count() {
        assertEquals(500L, NewBestTimeline.countValue(500, 500, 0))
        assertEquals(500L, NewBestTimeline.countValue(900, 500, 0))
    }

    @Test
    fun the_full_new_best_is_announced_and_the_sequence_finishes() = runComposeUiTest {
        var finished = false
        setContent {
            FunfolioTheme {
                NewBestSequence(previousBest = 1_200, newBest = 4_210, stampLabel = "New best", onFinished = { finished = true })
            }
        }
        onNodeWithContentDescription("New best 4210").assertExists()
        mainClock.advanceTimeBy(NewBestTimeline.TotalMillis.toLong() + 500)
        waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun the_stamp_only_form_shows_no_number_and_announces_only_the_label() = runComposeUiTest {
        var finished = false
        setContent {
            FunfolioTheme {
                NewBestSequence(stampLabel = "Level 3 beaten", stampStyle = NewBestStampStyle.Outlined, onFinished = { finished = true })
            }
        }
        // One polite announcement of the label alone: no count is appended ("Level 3 beaten 3").
        onNodeWithContentDescription("Level 3 beaten")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        onNodeWithContentDescription("Level 3 beaten", substring = true).assertExists()
        assertEquals(
            listOf(listOf("Level 3 beaten")),
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), useUnmergedTree = true)
                .fetchSemanticsNodes().map { it.config[SemanticsProperties.ContentDescription] },
        )
        // No struck old value and no counted number: the stamp is the only text drawn.
        val texts = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
        assertTrue(texts.all { it == "LEVEL 3 BEATEN" }, "only the stamp is drawn, was $texts")
        mainClock.advanceTimeBy(NewBestTimeline.StampMillis.toLong() + 200)
        waitForIdle()
        assertTrue(finished)
    }
}
