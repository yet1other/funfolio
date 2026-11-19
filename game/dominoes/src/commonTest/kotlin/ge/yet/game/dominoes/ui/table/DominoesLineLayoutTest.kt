package ge.yet.game.dominoes.ui.table

import androidx.compose.ui.geometry.Rect
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.ai.DominoesSelfPlay
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.ui.screen.game.HAND_TWO_ROWS_DP
import ge.yet.game.dominoes.ui.screen.game.HandGeometry
import ge.yet.game.dominoes.ui.screen.game.LANDSCAPE_PANEL_CHROME_DP
import ge.yet.game.dominoes.ui.screen.game.PANEL_DP
import ge.yet.game.dominoes.ui.screen.game.matSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** Acceptance 3: the line of play never leaves the mat, and no two tiles overlap. */
class DominoesLineLayoutTest {
    /** The mats the brief's formulas give: a 300 × 568 phone, with a two-row hand, and two landscape phones. */
    private val mats = listOf(
        "portrait 300 × 568" to matSize(300f, 568f),
        "portrait, two-row hand" to matSize(300f, 568f, HAND_TWO_ROWS_DP),
        "landscape 568 × 248" to matSize(568f, 248f),
        "landscape 620 × 248" to matSize(620f, 248f),
    )

    @Test
    fun the_portrait_mat_is_the_brief_formula() {
        assertEquals(288f, matSize(300f, 568f).width)
        assertEquals(324f, matSize(300f, 568f).height)
        assertEquals(236f, matSize(620f, 248f).height)
    }

    @Test
    fun a_lone_double_leads_crosswise_in_the_middle_of_the_middle_lane() {
        val line = LineOfPlay.EMPTY.place(Tile(6, 6), 0, LineEnd.RIGHT)
        val layout = DominoesLineLayout.layout(line, 288f, 324f)
        assertEquals(22f, layout.half)
        val lead = layout.tiles.single()
        assertTrue(lead.upright)
        assertEquals(144f, lead.rect.center.x, 0.01f)
        assertEquals(22f to 44f, lead.rect.width to lead.rect.height)
    }

    @Test
    fun a_landscape_hand_and_the_actions_fit_the_phone_height_for_every_hand_size() {
        val height = 248f
        // 2 players hold 7 and can draw the 14-tile boneyard: at most 21 tiles.
        for (count in 1..21) {
            val hand = HandGeometry.of(count, PANEL_DP, landscape = true, heightDp = height - LANDSCAPE_PANEL_CHROME_DP)
            assertTrue(LANDSCAPE_PANEL_CHROME_DP + hand.height <= height + 0.01f, "$count tiles: ${hand.height} dp hand overflows")
            assertTrue(hand.perRow * hand.tileWidth + (hand.perRow - 1) * hand.gap <= PANEL_DP + 0.01f, "$count tiles overflow the panel width")
            assertEquals(2f * hand.tileWidth, hand.tileHeight, "$count tiles keep the 1 : 2 shape")
            assertTrue(hand.tileWidth <= 36f, "$count tiles: never larger than the portrait hand")
            if (count <= 7) assertEquals(1, hand.rows, "$count tiles sit in one row, as on the canvas")
        }
    }

    @Test
    fun a_full_set_of_28_tiles_stays_on_every_mat() {
        val path = eulerianPath()
        assertEquals(Tile.SET_SIZE, path.size)
        // The lead at the start (every tile grows one way), at the end (the other way), and in the middle.
        for (lead in listOf(0, Tile.SET_SIZE - 1, Tile.SET_SIZE / 2, 7)) {
            val line = lineAround(path, lead)
            for ((name, size) in mats) check(line, size.width, size.height, "28 tiles, lead $lead, $name")
        }
    }

    @Test
    fun lines_from_real_seeded_games_with_two_three_and_four_players_stay_on_every_mat() {
        var positions = 0
        var longest = 0
        for (players in 2..4) {
            for (seed in 1L..12L) {
                val levels = List(players) { DominoesAiLevel.entries[(seed.toInt() + it) % 4] }
                DominoesSelfPlay.playMatch(seed * 31 + players, levels, onRoundEnd = { match ->
                    val line = match.round.line
                    longest = maxOf(longest, line.size)
                    // Every prefix of the round's line is a position the table showed.
                    var prefix = LineOfPlay.EMPTY
                    for (placement in line.placements) {
                        prefix = prefix.place(placement.tile, placement.seat, placement.end ?: LineEnd.RIGHT)
                        positions++
                        for ((name, size) in mats) check(prefix, size.width, size.height, "$players players, seed $seed, $name")
                    }
                })
            }
        }
        assertTrue(positions > 1000, "positions $positions")
        assertTrue(longest >= 15, "longest line $longest")
    }

    private fun check(line: LineOfPlay, width: Float, height: Float, label: String) {
        val layout = DominoesLineLayout.layout(line, width, height)
        if (!layout.fits) fail("$label: the line of ${line.size} does not fit at the smallest step")
        val mat = Rect(0f, 0f, width, height)
        for (rect in layout.drawnBounds()) {
            if (!mat.contains(rect.topLeft) || rect.right > width + EPS || rect.bottom > height + EPS) {
                fail("$label: $rect leaves the $width × $height mat (line ${line.size}, half ${layout.half})")
            }
        }
        val tiles = layout.tiles.map { it.rect }
        for (i in tiles.indices) for (j in i + 1 until tiles.size) {
            val overlap = tiles[i].intersect(tiles[j])
            if (overlap.width > EPS && overlap.height > EPS) fail("$label: tiles $i and $j overlap: ${tiles[i]} ${tiles[j]}")
        }
        assertEquals(line.size, layout.tiles.size)
        if (line.size <= 12 && height >= 300f) assertEquals(22f, layout.half, "$label: a short line keeps 44 × 22")
    }

    /** All 28 tiles as one chain (the double-six set has an Eulerian circuit: every suit appears 8 times). */
    private fun eulerianPath(): List<Pair<Int, Int>> {
        val unused = Tile.DoubleSix.toMutableSet()
        val stack = ArrayDeque(listOf(6))
        val circuit = ArrayList<Int>()
        while (stack.isNotEmpty()) {
            val v = stack.last()
            val tile = unused.firstOrNull { it.has(v) }
            if (tile == null) {
                circuit += stack.removeLast()
            } else {
                unused -= tile
                stack.addLast(tile.other(v))
            }
        }
        return circuit.zipWithNext()
    }

    /** The chain played with tile [lead] first, then outward on both sides. */
    private fun lineAround(path: List<Pair<Int, Int>>, lead: Int): LineOfPlay {
        val (a, b) = path[lead]
        var line = LineOfPlay.EMPTY.place(Tile.of(a, b), 0, LineEnd.RIGHT)
        // The part after the lead grows from the end that shows b; the part before it from the one that shows a.
        val forward = if (a == b || line.rightEnd == b) LineEnd.RIGHT else LineEnd.LEFT
        val backward = if (forward == LineEnd.RIGHT) LineEnd.LEFT else LineEnd.RIGHT
        val after = path.drop(lead + 1)
        val before = path.take(lead).asReversed()
        for (step in 0 until maxOf(after.size, before.size)) {
            after.getOrNull(step)?.let { line = line.place(Tile.of(it.first, it.second), 0, forward) }
            before.getOrNull(step)?.let { line = line.place(Tile.of(it.first, it.second), 0, backward) }
        }
        return line
    }

    private companion object {
        const val EPS = 0.01f
    }
}
