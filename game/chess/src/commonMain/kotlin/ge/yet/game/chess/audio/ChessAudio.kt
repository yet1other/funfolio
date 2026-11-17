package ge.yet.game.chess.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName

/** Typed control and SFX names of the Chess program; only the audio adapter uses them. */
internal object ChessAudio {
    /** The adaptive music layer: 0 is a quiet opening, 1 is check in a sparse endgame. */
    val Intensity = AudioControlName("intensity")

    val Select = SfxName("select")
    val Move = SfxName("move")
    val CaptureSlap = SfxName("capture_slap")
    val CastleRook = SfxName("castle_rook")
    val Check = SfxName("check")
    val Blocked = SfxName("blocked")
    val Promote = SfxName("promote")
    val MateSweep = SfxName("mate_sweep")
    val MateBell = SfxName("mate_bell")
    val Draw = SfxName("draw")
    val Stamp = SfxName("stamp")

    /**
     * The piece set down: [Move] plus seeded siblings with a small pitch and level
     * offset each, so a run of moves never repeats one identical sample.
     */
    val MoveVariants: List<SfxName> = listOf(Move) + List(MOVE_VARIANTS - 1) { SfxName("move_${it + 2}") }

    /** The variant for the [play]th move of the session (0-based); never the same twice in a row. */
    fun moveVariant(play: Int): SfxName = MoveVariants[MOVE_ORDER[play.mod(MOVE_ORDER.size)]]

    val allSfx: List<SfxName> =
        listOf(Select) + MoveVariants + listOf(CaptureSlap, CastleRook, Check, Blocked, Promote, MateSweep, MateBell, Draw, Stamp)

    const val MOVE_VARIANTS = 5
    private val MOVE_ORDER: IntArray = seededWalk(seed = 0xC4E5_3A01L, choices = MOVE_VARIANTS, length = 12)
}

/** A stable value in -1..1 for ([seed], [index]); declaration-time only, never per frame. */
internal fun chessSeededUnit(seed: Long, index: Int): Float {
    var value = seed xor (index.toLong() * -7046029254386353131L)
    value = (value xor (value ushr 30)) * -4658895280553007687L
    value = (value xor (value ushr 27)) * -7723592293110705685L
    value = value xor (value ushr 31)
    return ((value ushr 40).toDouble() / 16_777_215.0 * 2.0 - 1.0).toFloat()
}

/** A deterministic index walk over [choices] that never stays on the same index. */
private fun seededWalk(seed: Long, choices: Int, length: Int): IntArray {
    val walk = IntArray(length)
    for (index in 1 until length) {
        val step = 1 + ((chessSeededUnit(seed, index) + 1f) * 0.5f * (choices - 1)).toInt().coerceIn(0, choices - 2)
        walk[index] = (walk[index - 1] + step) % choices
    }
    return walk
}
