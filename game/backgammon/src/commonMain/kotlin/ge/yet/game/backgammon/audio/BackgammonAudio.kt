package ge.yet.game.backgammon.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import ge.yet.game.miniapp.audio.presets.WoodenPlacementThock

/** Typed control and SFX names of the Backgammon program; only the audio adapter uses them. */
internal object BackgammonAudio {
    /** The table's tension (0..1); the composer's music will follow it. */
    val Tension = AudioControlName("tension")

    val Roll = SfxName("backgammon_roll")
    val Select = SfxName("backgammon_select")
    val Move = SfxName("backgammon_move")
    val Hit = SfxName("backgammon_hit")
    val Enter = SfxName("backgammon_enter")
    val BearOff = SfxName("backgammon_bear_off")
    val Illegal = SfxName("backgammon_illegal")
    val NoMove = SfxName("backgammon_no_move")
    val Win = SfxName("backgammon_win")
    val Loss = SfxName("backgammon_loss")
    val NewBest = SfxName("backgammon_new_best")

    val allSfx: List<SfxName> = listOf(Roll, Select, Move, Hit, Enter, BearOff, Illegal, NoMove, Win, Loss, NewBest)
}

/**
 * A simple placeholder program built only from existing presets (WoodenPlacementThock,
 * PlacementClick, SuccessSweep). The composer replaces it; the [BackgammonAudioPlayer]
 * seam and the names above stay stable.
 */
internal val BackgammonProgram = audioProgram {
    tempo(64f)
    control(BackgammonAudio.Tension.value, default = BackgammonTension.OPENING, range = 0f..1f)
    include(WoodenPlacementThock(name = BackgammonAudio.Roll.value, gain = 0.8f))
    include(PlacementClick(name = BackgammonAudio.Select.value, gain = 0.25f))
    include(WoodenPlacementThock(name = BackgammonAudio.Move.value))
    include(WoodenPlacementThock(name = BackgammonAudio.Hit.value, gain = 1f))
    include(WoodenPlacementThock(name = BackgammonAudio.Enter.value, gain = 0.9f))
    include(PlacementClick(name = BackgammonAudio.BearOff.value, gain = 0.35f))
    include(PlacementClick(name = BackgammonAudio.Illegal.value, gain = 0.2f))
    include(WoodenPlacementThock(name = BackgammonAudio.NoMove.value, gain = 0.5f))
    include(SuccessSweep(name = BackgammonAudio.Win.value))
    include(WoodenPlacementThock(name = BackgammonAudio.Loss.value, gain = 0.6f))
    include(SuccessSweep(name = BackgammonAudio.NewBest.value, gain = 0.4f))
}
