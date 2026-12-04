package ge.yet.game.poker.audio

import ge.yet.game.miniapp.audio.AudioControlName
import ge.yet.game.miniapp.audio.SfxName
import ge.yet.game.poker.domain.model.PokerSetup

/** Typed control and SFX names of [PokerProgram]; only the audio adapter uses them. */
internal object PokerAudio {
    /** The table's tension (0..1, see [PokerTension]): the glass accents come in as it rises. */
    val Tension = AudioControlName("tension")

    /** 1 while you act, 0 while an AI thinks: the glass accents drop out while an AI thinks. */
    val Presence = AudioControlName("presence")

    /** 1 while you are not to act, 0 while you have to: the music drops 3 dB while you act. */
    val Backdrop = AudioControlName("backdrop")

    val Deal = SfxName("poker_deal")
    val Check = SfxName("poker_check")
    val AllIn = SfxName("poker_all_in")
    val Fold = SfxName("poker_fold")
    val Flip = SfxName("poker_flip")
    val PotToYou = SfxName("poker_pot_you")
    val PotToAi = SfxName("poker_pot_ai")
    val InvalidRaise = SfxName("poker_invalid_raise")
    val Bust = SfxName("poker_bust")
    val TableWon = SfxName("poker_table_won")

    /** A call or bet, by size: a few tokens, more, many. */
    val Chips: List<SfxName> = List(CHIP_SIZES) { SfxName("poker_chips_${it + 1}") }

    /** A raise, by size: the same tokens, a little firmer. */
    val Raise: List<SfxName> = List(CHIP_SIZES) { SfxName("poker_raise_${it + 1}") }

    /** The size class of [chips] put in: up to 3 big blinds, up to 15, more. */
    fun size(chips: Int): Int = when {
        chips <= PokerSetup.BIG_BLIND * 3 -> 0
        chips <= PokerSetup.BIG_BLIND * 15 -> 1
        else -> 2
    }

    val allSfx: List<SfxName> =
        listOf(Deal, Check, AllIn, Fold, Flip, PotToYou, PotToAi, InvalidRaise, Bust, TableWon) + Chips + Raise

    const val CHIP_SIZES = 3

    /** The music's level while you act: 3 dB down. */
    const val ACTING_GAIN = 0.708f
}
