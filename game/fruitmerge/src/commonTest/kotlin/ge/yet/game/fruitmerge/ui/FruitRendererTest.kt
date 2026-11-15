package ge.yet.game.fruitmerge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.theme.ErrorCrimson
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FruitRendererTest {

    @Test
    fun `a fruit is a flat disc in its tier colour`() = runComposeUiTest {
        setContent { FruitCanvas(FruitLevel.STRAWBERRY, tag = "fruit") }

        val pixels = onNodeWithTag("fruit").captureToImage().toPixelMap()
        // Upper left of the disc, clear of the mark, the shade and the stem.
        val sample = pixels[pixels.width / 2 - pixels.width / 7, pixels.height / 2 - pixels.height / 12]
        assertTrue(abs(sample.red - ErrorCrimson.red) < 0.04f, "red $sample")
        assertTrue(abs(sample.green - ErrorCrimson.green) < 0.04f, "green $sample")
        assertTrue(abs(sample.blue - ErrorCrimson.blue) < 0.04f, "blue $sample")
        // Outside the disc nothing is drawn.
        assertEquals(0f, pixels[2, 2].alpha)
    }

    @Test
    fun `every tier has its own colour and the six marks repeat doubled from tier seven`() {
        assertEquals(FruitLevel.entries.size, FruitLevel.entries.map(::paperFruitColor).toSet().size)
        assertEquals(PieceMark.Dot, fruitMark(FruitLevel.BLUEBERRY))
        assertEquals(PieceMark.Square, fruitMark(FruitLevel.APPLE))
        assertEquals(PieceMark.Dot, fruitMark(FruitLevel.PEAR))
        assertFalse(fruitMarkDoubled(FruitLevel.APPLE))
        assertTrue(fruitMarkDoubled(FruitLevel.PEAR))
        assertTrue(fruitMarkDoubled(FruitLevel.WATERMELON))
    }

    @Test
    fun `drop stretch and impact squash keep the area`() {
        assertEquals(1f, ImpactSquash.area, 1e-5f)
        assertEquals(1.12f, ImpactSquash.scaleX, 1e-5f)
        assertEquals(1.1f, FallStretch.scaleY, 1e-5f)
        listOf(0f to 0f, 0f to 0.5f, 2f to 0f, 0f to 1f).forEach { (velocity, impact) ->
            assertEquals(1f, fruitSquash(velocity, impact).area, 1e-4f)
        }
        assertEquals(1f, fruitSquash(0f, 0f).scaleX, 1e-5f)
    }

    @Test
    fun `the crease deepens with time over the fold and counts its ticks down`() {
        val calm = creaseStyle(0f)
        assertEquals(0f, calm.risk)
        assertEquals(12f, calm.dashGap)
        assertEquals(CREASE_TICKS, calm.ticksLeft)

        val deep = creaseStyle(10f)
        assertEquals(1f, deep.risk)
        assertEquals(4f, deep.dashGap)
        assertEquals(0, deep.ticksLeft)

        val samples = (0..30).map { creaseStyle(it * 0.05f) }
        assertTrue(samples.zipWithNext().all { (a, b) -> b.dashGap <= a.dashGap && b.ticksLeft <= a.ticksLeft })
    }
}

@Composable
private fun FruitCanvas(level: FruitLevel, tag: String) {
    Canvas(Modifier.size(144.dp).testTag(tag)) {
        drawFruit(
            level = level,
            center = center,
            radius = size.minDimension * 0.30f,
            angleRadians = 0f,
            verticalVelocity = 0f,
            impact = 0f,
            danger = DangerVisual(intensity = 0f, crying = false),
            alpha = 1f,
        )
    }
}
