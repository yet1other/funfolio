package ge.yet.game.solitaire.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.presets.Explosion
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.PowerUp
import ge.yet.game.miniapp.audio.presets.SoftRain
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import ge.yet.game.miniapp.audio.presets.WoodenPlacementThock

/**
 * The placeholder program: existing `:miniapp:audio-presets` only, renamed for Solitaire. The
 * table music is the "Rainy window" bed (`SoftRain` at density 0.3, gain 0.14) without the
 * original `GlassBell` line, which the composer writes in stage 6 together with the real card
 * sounds. The SFX names and the [Tension] control are the stable seam; the sounds behind them
 * are stand-ins.
 */
internal object SolitaireAudio {
    /** The table's tension (0..1, [SolitaireTension]); declared now so the composer can map it. */
    val Tension = AudioControlName("tension")

    val NewDeal = SfxName("solitaire_new_deal")
    val StockTurn = SfxName("solitaire_stock_turn")
    val Move = SfxName("solitaire_move")
    val Foundation = SfxName("solitaire_foundation")
    val Reveal = SfxName("solitaire_reveal")
    val Recycle = SfxName("solitaire_recycle")
    val Refused = SfxName("solitaire_refused")
    val SuitComplete = SfxName("solitaire_suit_complete")
    val FinishStep = SfxName("solitaire_finish_step")
    val Win = SfxName("solitaire_win")

    val allSfx: List<SfxName> = listOf(NewDeal, StockTurn, Move, Foundation, Reveal, Recycle, Refused, SuitComplete, FinishStep, Win)

    val program = audioProgram {
        tempo(60f)
        control(name = Tension.value, default = 0f, range = 0f..1f)
        include(SoftRain(name = "solitaire_rain", seed = 2_026_12_02L, gain = 0.14f, density = 0.3f))
        include(PowerUp(name = NewDeal.value, gain = 0.3f))
        include(PlacementClick(name = StockTurn.value, gain = 0.3f))
        include(WoodenPlacementThock(name = Move.value, gain = 0.7f))
        include(PlacementClick(name = Foundation.value, gain = 0.45f))
        include(WoodenPlacementThock(name = Reveal.value, gain = 0.45f))
        include(SuccessSweep(name = Recycle.value, gain = 0.25f))
        include(Explosion(name = Refused.value, seed = 7L, gain = 0.15f))
        include(SuccessSweep(name = SuitComplete.value, gain = 0.4f))
        include(PlacementClick(name = FinishStep.value, gain = 0.35f))
        include(SuccessSweep(name = Win.value, gain = 0.5f))
    }
}
