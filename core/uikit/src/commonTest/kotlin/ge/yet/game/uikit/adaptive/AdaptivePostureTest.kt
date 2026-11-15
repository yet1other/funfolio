package ge.yet.game.uikit.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.material3.adaptive.Posture
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AdaptivePostureTest {

    private fun verticalHinge(xDp: Float, widthDp: Float = 0f) =
        AdaptiveHinge(left = xDp, top = 0f, right = xDp + widthDp, bottom = 10_000f, isVertical = true)

    private fun horizontalHinge(yDp: Float, heightDp: Float = 0f) =
        AdaptiveHinge(left = 0f, top = yDp, right = 10_000f, bottom = yDp + heightDp, isVertical = false)

    @Test
    fun `folded phone stays vertical`() {
        assertEquals(AdaptiveGameArrangement.Vertical, adaptiveGameMetrics(390, 780).arrangement)
    }

    @Test
    fun `book posture splits at the hinge even below expanded width`() {
        val metrics = adaptiveGameMetrics(673f, 841f, hinge = verticalHinge(336f))
        assertEquals(AdaptiveGameArrangement.HingeTwoPane, metrics.arrangement)
    }

    @Test
    fun `tabletop puts the board above a horizontal hinge`() {
        val metrics = adaptiveGameMetrics(841f, 673f, hinge = horizontalHinge(336f))
        assertEquals(AdaptiveGameArrangement.Tabletop, metrics.arrangement)
    }

    @Test
    fun `iPhone Duo landscape reports no hinge and keeps the even split`() {
        // iOS reports no hinge to Compose, so the expanded two-pane's 50/50 split
        // keeps the pane gap on the fold axis.
        assertEquals(AdaptiveGameArrangement.TwoPane, adaptiveGameMetrics(951, 669).arrangement)
    }

    @Test
    fun `phone landscape uses the compact height two pane`() {
        assertEquals(AdaptiveGameArrangement.CompactHeightTwoPane, adaptiveGameMetrics(844, 390).arrangement)
    }

    @Test
    fun `tablet uses the two pane`() {
        assertEquals(AdaptiveGameArrangement.TwoPane, adaptiveGameMetrics(1280, 800).arrangement)
    }

    @Test
    fun `a hinge that leaves no usable pane is ignored`() {
        assertEquals(AdaptiveGameArrangement.Vertical, adaptiveGameMetrics(390f, 780f, hinge = verticalHinge(60f)).arrangement)
    }

    @Test
    fun `keep out grows the hinge by 8 dp on each side`() {
        val hinge = verticalHinge(336f, widthDp = 4f)
        assertEquals(328f, hinge.keepOutStart)
        assertEquals(348f, hinge.keepOutEnd)
    }

    @Test
    fun `window hinges map into scaffold dp and flat horizontal seams are ignored`() {
        val density = 2f
        val book = HingeInfo(Rect(672f, 0f, 672f, 1600f), isFlat = false, isVertical = true, isSeparating = true, isOccluding = false)
        val flatSeam = HingeInfo(Rect(0f, 800f, 1300f, 800f), isFlat = true, isVertical = false, isSeparating = false, isOccluding = false)
        val local = hingeInScaffold(listOf(book), windowOffsetPx = Offset(0f, 100f), sizePx = Size(1344f, 1400f), density = density)
        assertEquals(336f, local?.left)
        assertTrue(local?.isVertical == true)
        assertNull(hingeInScaffold(listOf(flatSeam), Offset.Zero, Size(1300f, 1600f), density))
        assertNull(hingeInScaffold(emptyList(), Offset.Zero, Size(1300f, 1600f), density))
    }

    @Test
    fun `no pane crosses a book hinge`() = runComposeUiTest {
        val hingeXPx = with(density) { 336.dp.toPx() }
        val posture = Posture(
            hingeList = listOf(
                HingeInfo(Rect(hingeXPx, 0f, hingeXPx, 100_000f), isFlat = false, isVertical = true, isSeparating = true, isOccluding = false),
            ),
        )
        setContent {
            AdaptiveGameScaffold(
                modifier = Modifier.size(width = 673.dp, height = 841.dp),
                supportingPaneModifier = Modifier.testTag("supporting_pane"),
                posture = posture,
                primary = { Box(Modifier.fillMaxSize().testTag("primary_content")) },
                supporting = { Box(Modifier.fillMaxWidth().height(400.dp)) },
            )
        }

        settleHinge()
        val primary = onNodeWithTag("primary_content").fetchSemanticsNode().boundsInRoot
        val supporting = onNodeWithTag("supporting_pane").fetchSemanticsNode().boundsInRoot
        val keepOutStart = with(density) { 328.dp.toPx() }
        val keepOutEnd = with(density) { 344.dp.toPx() }
        assertTrue(primary.right <= keepOutStart + 1f, "board ${primary.right} enters the hinge keep-out")
        assertTrue(supporting.left >= keepOutEnd - 1f, "controls ${supporting.left} enter the hinge keep-out")
    }

    @Test
    fun `no pane crosses a tabletop hinge`() = runComposeUiTest {
        val hingeYPx = with(density) { 336.dp.toPx() }
        val posture = Posture(
            isTabletop = true,
            hingeList = listOf(
                HingeInfo(Rect(0f, hingeYPx, 100_000f, hingeYPx), isFlat = false, isVertical = false, isSeparating = true, isOccluding = false),
            ),
        )
        setContent {
            AdaptiveGameScaffold(
                modifier = Modifier.size(width = 841.dp, height = 673.dp),
                supportingPaneModifier = Modifier.testTag("supporting_pane"),
                posture = posture,
                primary = { Box(Modifier.fillMaxSize().testTag("primary_content")) },
                supporting = { Box(Modifier.fillMaxWidth().height(100.dp)) },
            )
        }

        settleHinge()
        val primary = onNodeWithTag("primary_content").fetchSemanticsNode().boundsInRoot
        val supporting = onNodeWithTag("supporting_pane").fetchSemanticsNode().boundsInRoot
        assertTrue(primary.bottom <= with(density) { 328.dp.toPx() } + 1f, "board ${primary.bottom} enters the keep-out")
        assertTrue(supporting.top >= with(density) { 344.dp.toPx() } - 1f, "controls ${supporting.top} enter the keep-out")
        assertTrue(primary.width > 0f && primary.height > 0f)
    }

    @Test
    fun `a hinge applies only after the window position settles`() = runComposeUiTest {
        mainClock.autoAdvance = false
        val hingeXPx = with(density) { 336.dp.toPx() }
        val posture = Posture(
            hingeList = listOf(
                HingeInfo(Rect(hingeXPx, 0f, hingeXPx, 100_000f), isFlat = false, isVertical = true, isSeparating = true, isOccluding = false),
            ),
        )
        setContent {
            AdaptiveGameScaffold(
                modifier = Modifier.size(width = 673.dp, height = 841.dp),
                supportingPaneModifier = Modifier.testTag("supporting_pane"),
                posture = posture,
                primary = { Box(Modifier.fillMaxSize().testTag("primary_content")) },
                supporting = { Box(Modifier.fillMaxWidth().height(400.dp)) },
            )
        }
        mainClock.advanceTimeByFrame()
        // Before the settle: the medium-width vertical layout, board above the controls.
        val before = onNodeWithTag("supporting_pane").fetchSemanticsNode().boundsInRoot
        val boardBefore = onNodeWithTag("primary_content").fetchSemanticsNode().boundsInRoot
        assertTrue(before.top >= boardBefore.bottom - 1f)

        settleHinge()
        val after = onNodeWithTag("supporting_pane").fetchSemanticsNode().boundsInRoot
        assertTrue(after.left >= with(density) { 344.dp.toPx() } - 1f, "controls should move beside the hinge")
    }

    private fun androidx.compose.ui.test.ComposeUiTest.settleHinge() {
        mainClock.advanceTimeBy(HINGE_OFFSET_SETTLE_MILLIS + 600)
        waitForIdle()
    }
}
