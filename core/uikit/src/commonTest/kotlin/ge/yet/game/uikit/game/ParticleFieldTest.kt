package ge.yet.game.uikit.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParticleFieldTest {

    private fun field() = ParticleField(random = Random(7))
    private val colors = listOf(Color.Red, Color.Blue)

    @Test
    fun one_event_emits_at_most_24() {
        val field = field()
        assertEquals(24, field.emit(Offset.Zero, count = 100, colors = colors, nowMillis = 0))
        assertEquals(24, field.size)
    }

    @Test
    fun at_most_48_are_alive_and_the_oldest_make_room() {
        val field = field()
        field.emit(Offset(1f, 1f), 24, colors, nowMillis = 0)
        field.emit(Offset(2f, 2f), 24, colors, nowMillis = 10)
        field.emit(Offset(3f, 3f), 24, colors, nowMillis = 20)
        assertEquals(MaxParticlesAlive, field.size)
        assertTrue(field.particles.none { it.origin == Offset(1f, 1f) }, "oldest burst should be evicted")
        assertEquals(24, field.particles.count { it.origin == Offset(3f, 3f) })
    }

    @Test
    fun flecks_live_420_to_700ms_and_are_pruned() {
        val field = field()
        field.emit(Offset.Zero, 24, colors, nowMillis = 0)
        assertTrue(field.particles.all { it.lifeMillis in 420..700 })
        field.prune(nowMillis = 419)
        assertEquals(24, field.size)
        field.prune(nowMillis = 701)
        assertEquals(0, field.size)
    }

    @Test
    fun nothing_is_emitted_without_colors_or_count() {
        val field = field()
        assertEquals(0, field.emit(Offset.Zero, 0, colors, 0))
        assertEquals(0, field.emit(Offset.Zero, 5, emptyList(), 0))
        assertEquals(0, field.size)
    }

    @Test
    fun position_follows_velocity_and_gravity() {
        val p = Particle(Offset(10f, 10f), Offset(100f, 0f), 8f, Color.Red, FleckShape.Square, 0, 600, 0f)
        assertEquals(Offset(110f, 10f + 0.5f * 900f), p.position(1_000, gravity = 900f))
        assertEquals(0.5f, p.progress(300))
    }
}
