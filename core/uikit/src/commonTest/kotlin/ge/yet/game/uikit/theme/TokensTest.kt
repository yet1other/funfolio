package ge.yet.game.uikit.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TokensTest {

    @Test
    fun primary_pressed_is_terracotta_mixed_with_near_black() {
        fun mix(a: Float, b: Float) = a * 0.85f + b * 0.15f
        val expected = Color(
            red = mix(TerracottaBrand.red, AnthropicNearBlack.red),
            green = mix(TerracottaBrand.green, AnthropicNearBlack.green),
            blue = mix(TerracottaBrand.blue, AnthropicNearBlack.blue),
        )
        val tolerance = 1.5f / 255f
        assertTrue(abs(expected.red - PrimaryPressed.red) <= tolerance)
        assertTrue(abs(expected.green - PrimaryPressed.green) <= tolerance)
        assertTrue(abs(expected.blue - PrimaryPressed.blue) <= tolerance)
    }

    @Test
    fun derived_alphas_match_the_board() {
        assertEquals(0.38f, PrimaryDisabled.alpha, 0.01f)
        assertEquals(0.08f, StateOverlay.alpha, 0.01f)
        assertEquals(0.08f, StateOverlayDark.alpha, 0.01f)
        assertEquals(0.06f, EdgeLight.alpha, 0.01f)
        assertEquals(0.55f, InkMark.alpha, 0.01f)
        assertEquals(0.45f, InkMarkDark.alpha, 0.01f)
        assertEquals(WarmSilver, Piece6Dark)
    }

    @Test
    fun crease_alpha_follows_risk_and_clamps() {
        assertEquals(0f, crease(-1f).alpha)
        assertEquals(CreaseMaxAlpha, crease(2f).alpha, 0.01f)
        assertEquals(CreaseMaxAlpha / 2, crease(0.5f).alpha, 0.01f)
    }

    @Test
    fun edge_light_only_lifts_dark_surfaces() {
        assertEquals(Color.Transparent, LightFunfolioColors.edgeLight)
        assertEquals(EdgeLight, DarkFunfolioColors.edgeLight)
    }

    @Test
    fun type_scale_matches_the_board() {
        with(Typography) {
            assertEquals(56.sp, displayLarge.fontSize)
            assertEquals("tnum", displayLarge.fontFeatureSettings)
            assertEquals(34.sp, headlineLarge.fontSize)
            assertEquals(28.sp, headlineMedium.fontSize)
            assertEquals(22.sp, titleLarge.fontSize)
            assertEquals(17.sp, titleMedium.fontSize)
            assertEquals(17.sp, bodyLarge.fontSize)
            assertEquals(15.sp, bodyMedium.fontSize)
            assertEquals(15.sp, labelLarge.fontSize)
            assertEquals(13.sp, labelMedium.fontSize)
            assertEquals(12.sp, labelSmall.fontSize)
        }
    }

    @Test
    fun spacing_sits_on_the_4dp_grid() {
        val s = Spacing()
        listOf(s.s1, s.s2, s.s3, s.s4, s.s5, s.s6, s.s8, s.s10, s.s12, s.s16).forEach {
            assertEquals(0f, it.value % 4f, "$it is off the 4 dp grid")
        }
        assertEquals(48.dp, s.s12)
    }

    @Test
    fun notch_shape_cuts_only_the_top_end_corner() {
        val density = Density(1f)
        val size = Size(100f, 100f)
        val ltr = NotchShape(cornerRadius = 22.dp, notch = 12.dp).createOutline(size, LayoutDirection.Ltr, density)
        val rtl = NotchShape(cornerRadius = 22.dp, notch = 12.dp).createOutline(size, LayoutDirection.Rtl, density)
        assertIs<Outline.Generic>(ltr)
        assertIs<Outline.Generic>(rtl)
        // Inside the chamfer triangle at the top-end corner: removed.
        assertFalse(ltr.path.covers(Offset(98f, 2f)))
        assertFalse(rtl.path.covers(Offset(2f, 2f)))
        // Just below the chamfer along the end edge, and the centre: kept.
        assertTrue(ltr.path.covers(Offset(98f, 30f)))
        assertTrue(ltr.path.covers(Offset(50f, 50f)))
    }

    /** True when a 1 px square at [point] overlaps the path's fill. */
    private fun Path.covers(point: Offset): Boolean {
        val probe = Path().apply { addRect(Rect(point.x - 0.5f, point.y - 0.5f, point.x + 0.5f, point.y + 0.5f)) }
        return !Path.combine(PathOperation.Intersect, this, probe).getBounds().isEmpty
    }
}
