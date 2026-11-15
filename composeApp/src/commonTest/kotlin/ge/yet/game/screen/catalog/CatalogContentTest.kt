package ge.yet.game.screen.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.value.MutableValue
import ge.yet.game.feature.catalog.CatalogComponent
import funfolio.composeapp.generated.resources.MR
import funfolio.composeapp.generated.resources.catalog_empty_title
import funfolio.composeapp.generated.resources.catalog_placeholder
import funfolio.composeapp.generated.resources.play
import ge.yet.game.miniapp.api.MiniAppCategoryId
import ge.yet.game.miniapp.api.MiniAppId
import ge.yet.game.miniapp.compose.MiniAppManifest
import ge.yet.game.testing.PlatformTest
import ge.yet.game.uikit.theme.FunfolioTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CatalogContentTest : PlatformTest() {
    @Test
    fun card_is_the_only_direct_launch_action() = runComposeUiTest {
        val component = FakeCatalogComponent()
        setContent { TestCatalog(component) }

        onNodeWithTag("catalog_title").assertIsDisplayed()
        onNodeWithTag("catalog_background").assertIsDisplayed()
        assertEquals(
            onNodeWithTag("catalog_content").getUnclippedBoundsInRoot(),
            onNodeWithTag("catalog_background").getUnclippedBoundsInRoot(),
        )
        onNodeWithTag("catalog_play_game.blockblast").assertDoesNotExist()
        onNodeWithTag("catalog_card_game.blockblast")
            .assertHasClickAction()
            .performClick()
        assertEquals(listOf(component.manifest.id), component.played)
    }

    @Test
    fun launcher_card_hides_manifest_description() = runComposeUiTest {
        val component = FakeCatalogComponent()
        setContent { TestCatalog(component) }

        onNodeWithText("No apps yet").assertDoesNotExist()
        onNodeWithTag("catalog_card_game.blockblast").assertIsDisplayed()
    }

    @Test
    fun expanded_catalog_places_two_list_items_in_the_first_row() = runComposeUiTest {
        val component = FakeCatalogComponent(count = 3)
        setContent {
            Box(Modifier.size(width = 1000.dp, height = 800.dp)) {
                TestCatalog(component)
            }
        }

        val first = onNodeWithTag("catalog_card_game.test0").getUnclippedBoundsInRoot()
        val second = onNodeWithTag("catalog_card_game.test1").getUnclippedBoundsInRoot()
        val third = onNodeWithTag("catalog_card_game.test2").getUnclippedBoundsInRoot()

        assertEquals(first.top, second.top)
        assertTrue(second.left > first.left)
        assertTrue(third.top > first.top)
    }

    @Test
    fun header_has_only_the_title_and_cards_have_no_nested_actions() = runComposeUiTest {
        val component = FakeCatalogComponent()
        setContent { TestCatalog(component) }

        onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("catalog_top_bar"))).assertCountEquals(0)
        onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("catalog_card_game.blockblast")))
            .assertCountEquals(0)
        onNodeWithTag("catalog_card_game.blockblast").assertHeightIsAtLeast(72.dp)
    }

    @Test
    fun medium_window_keeps_one_centred_column_capped_at_560dp() = runComposeUiTest {
        val component = FakeCatalogComponent(count = 2)
        setContent {
            Box(Modifier.size(width = 700.dp, height = 800.dp)) {
                TestCatalog(component)
            }
        }

        val first = onNodeWithTag("catalog_card_game.test0").getUnclippedBoundsInRoot()
        val second = onNodeWithTag("catalog_card_game.test1").getUnclippedBoundsInRoot()
        assertTrue(second.top > first.top, "medium width must stay one column")
        assertTrue(first.right - first.left <= 560.dp, "card was ${first.right - first.left}")
        val startGap = first.left.value
        val endGap = 700f - first.right.value
        assertTrue(kotlin.math.abs(startGap - endGap) < 1f, "column must be centred: $startGap vs $endGap")
    }

    @Test
    fun empty_registry_shows_the_empty_state() = runComposeUiTest {
        setContent { TestCatalog(FakeCatalogComponent(count = 0)) }

        onNodeWithTag("catalog_empty").assertIsDisplayed()
        onNodeWithText("No apps yet").assertIsDisplayed()
        onNodeWithTag("catalog_grid").assertDoesNotExist()
    }

    @Composable
    private fun TestCatalog(component: CatalogComponent) {
        FunfolioTheme {
            CatalogContent(
                component = component,
                modifier = Modifier,
            )
        }
    }

    private class FakeCatalogComponent(
        count: Int = 1,
    ) : CatalogComponent {
        private val baseManifest = MiniAppManifest(
            id = MiniAppId("game.blockblast"),
            // The card renders its title, so it needs a resource that resolves on
            // every platform; moko's Android mock is resource ID 0.
            title = MR.strings.play,
            description = MR.strings.catalog_empty_title,
            icon = MR.images.catalog_placeholder,
            category = MiniAppCategoryId("game"),
            sortPriority = 0,
        )
        private val manifests = if (count == 1) {
            listOf(baseManifest)
        } else {
            List(count) { index ->
                baseManifest.copy(id = MiniAppId("game.test$index"))
            }
        }
        val manifest: MiniAppManifest
            get() = manifests.first()
        val played = mutableListOf<MiniAppId>()
        override val model = MutableValue(CatalogComponent.Model(manifests))

        override fun onPlayClicked(id: MiniAppId) {
            played += id
        }


    }
}
