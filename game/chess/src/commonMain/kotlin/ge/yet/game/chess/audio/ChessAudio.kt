package ge.yet.game.chess.audio

import ge.yet.game.miniapp.audio.SfxName

/** Typed SFX names of the Chess program; only the audio adapter uses them. */
internal object ChessAudio {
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

    val allSfx: List<SfxName> = listOf(Select, Move, CaptureSlap, CastleRook, Check, Blocked, Promote, MateSweep, MateBell, Draw, Stamp)
}
