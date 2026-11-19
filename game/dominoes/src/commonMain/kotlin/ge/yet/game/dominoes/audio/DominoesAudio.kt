package ge.yet.game.dominoes.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import ge.yet.game.miniapp.audio.presets.WoodenPlacementThock

/** Typed control and SFX names of the Dominoes program; only the audio adapter uses them. */
internal object DominoesAudio {
    /** The table's tension (0..1, see [DominoesTension]); the composer's music will follow it. */
    val Tension = AudioControlName("tension")

    /** 1 while the player acts, 0 while an AI thinks; the composer's music thins with it. */
    val Presence = AudioControlName("presence")

    val Select = SfxName("dominoes_select")
    val Draw = SfxName("dominoes_draw")
    val Pass = SfxName("dominoes_pass")
    val Illegal = SfxName("dominoes_illegal")
    val Domino = SfxName("dominoes_domino")
    val PointsToYou = SfxName("dominoes_points_you")
    val PointsToAi = SfxName("dominoes_points_ai")
    val Block = SfxName("dominoes_block")
    val MatchWin = SfxName("dominoes_match_win")
    val MatchLoss = SfxName("dominoes_match_loss")
    val NewBest = SfxName("dominoes_new_best")

    /** A tile set down: three variants, played in turn so no two plays in a row sound the same. */
    val PlayVariants: List<SfxName> = List(PLAY_VARIANTS) { SfxName("dominoes_play_${it + 1}") }

    fun playVariant(play: Int): SfxName = PlayVariants[play.mod(PLAY_VARIANTS)]

    val allSfx: List<SfxName> =
        PlayVariants + listOf(Select, Draw, Pass, Illegal, Domino, PointsToYou, PointsToAi, Block, MatchWin, MatchLoss, NewBest)

    const val PLAY_VARIANTS = 3
}

/**
 * A simple placeholder program built only from existing presets (WoodenPlacementThock,
 * PlacementClick, SuccessSweep), with no music tracks yet. The composer replaces it; the
 * [DominoesAudioPlayer] seam, the names above and the two controls stay stable.
 */
internal val DominoesProgram = audioProgram {
    tempo(72f)
    control(DominoesAudio.Tension.value, default = DominoesTension.DEAL, range = 0f..1f)
    control(DominoesAudio.Presence.value, default = 1f, range = 0f..1f)
    DominoesAudio.PlayVariants.forEachIndexed { index, name ->
        include(WoodenPlacementThock(name = name.value, gain = 0.85f + 0.05f * index))
    }
    include(PlacementClick(name = DominoesAudio.Select.value, gain = 0.2f))
    include(PlacementClick(name = DominoesAudio.Draw.value, gain = 0.15f))
    include(WoodenPlacementThock(name = DominoesAudio.Pass.value, gain = 0.45f))
    include(PlacementClick(name = DominoesAudio.Illegal.value, gain = 0.18f))
    include(WoodenPlacementThock(name = DominoesAudio.Domino.value, gain = 1f))
    include(SuccessSweep(name = DominoesAudio.PointsToYou.value, gain = 0.35f))
    include(WoodenPlacementThock(name = DominoesAudio.PointsToAi.value, gain = 0.5f))
    include(WoodenPlacementThock(name = DominoesAudio.Block.value, gain = 0.6f))
    include(SuccessSweep(name = DominoesAudio.MatchWin.value, gain = 0.5f))
    include(WoodenPlacementThock(name = DominoesAudio.MatchLoss.value, gain = 0.6f))
    include(SuccessSweep(name = DominoesAudio.NewBest.value, gain = 0.4f))
}
