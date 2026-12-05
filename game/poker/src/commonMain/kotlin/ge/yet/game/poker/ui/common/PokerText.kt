package ge.yet.game.poker.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.domain.model.Suit
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_act_all_in
import ge.yet.game.poker.generated.resources.poker_act_bets
import ge.yet.game.poker.generated.resources.poker_act_calls
import ge.yet.game.poker.generated.resources.poker_act_checks
import ge.yet.game.poker.generated.resources.poker_act_folds
import ge.yet.game.poker.generated.resources.poker_act_raises
import ge.yet.game.poker.generated.resources.poker_act_you_all_in
import ge.yet.game.poker.generated.resources.poker_act_you_bet
import ge.yet.game.poker.generated.resources.poker_act_you_call
import ge.yet.game.poker.generated.resources.poker_act_you_check
import ge.yet.game.poker.generated.resources.poker_act_you_fold
import ge.yet.game.poker.generated.resources.poker_act_you_raise
import ge.yet.game.poker.generated.resources.poker_card_ace
import ge.yet.game.poker.generated.resources.poker_card_jack
import ge.yet.game.poker.generated.resources.poker_card_king
import ge.yet.game.poker.generated.resources.poker_card_name
import ge.yet.game.poker.generated.resources.poker_card_queen
import ge.yet.game.poker.generated.resources.poker_category_flush
import ge.yet.game.poker.generated.resources.poker_category_four_of_a_kind
import ge.yet.game.poker.generated.resources.poker_category_full_house
import ge.yet.game.poker.generated.resources.poker_category_high_card
import ge.yet.game.poker.generated.resources.poker_category_pair
import ge.yet.game.poker.generated.resources.poker_category_royal_flush
import ge.yet.game.poker.generated.resources.poker_category_straight
import ge.yet.game.poker.generated.resources.poker_category_straight_flush
import ge.yet.game.poker.generated.resources.poker_category_three_of_a_kind
import ge.yet.game.poker.generated.resources.poker_category_two_pair
import ge.yet.game.poker.generated.resources.poker_hand_flush
import ge.yet.game.poker.generated.resources.poker_hand_four_of_a_kind
import ge.yet.game.poker.generated.resources.poker_hand_full_house
import ge.yet.game.poker.generated.resources.poker_hand_high_card
import ge.yet.game.poker.generated.resources.poker_hand_pair
import ge.yet.game.poker.generated.resources.poker_hand_straight
import ge.yet.game.poker.generated.resources.poker_hand_straight_flush
import ge.yet.game.poker.generated.resources.poker_hand_three_of_a_kind
import ge.yet.game.poker.generated.resources.poker_hand_two_pair
import ge.yet.game.poker.generated.resources.poker_level_loose
import ge.yet.game.poker.generated.resources.poker_level_sharp
import ge.yet.game.poker.generated.resources.poker_level_steady
import ge.yet.game.poker.generated.resources.poker_names_two
import ge.yet.game.poker.generated.resources.poker_rank_many_10
import ge.yet.game.poker.generated.resources.poker_rank_many_11
import ge.yet.game.poker.generated.resources.poker_rank_many_12
import ge.yet.game.poker.generated.resources.poker_rank_many_13
import ge.yet.game.poker.generated.resources.poker_rank_many_14
import ge.yet.game.poker.generated.resources.poker_rank_many_2
import ge.yet.game.poker.generated.resources.poker_rank_many_3
import ge.yet.game.poker.generated.resources.poker_rank_many_4
import ge.yet.game.poker.generated.resources.poker_rank_many_5
import ge.yet.game.poker.generated.resources.poker_rank_many_6
import ge.yet.game.poker.generated.resources.poker_rank_many_7
import ge.yet.game.poker.generated.resources.poker_rank_many_8
import ge.yet.game.poker.generated.resources.poker_rank_many_9
import ge.yet.game.poker.generated.resources.poker_rank_one_10
import ge.yet.game.poker.generated.resources.poker_rank_one_11
import ge.yet.game.poker.generated.resources.poker_rank_one_12
import ge.yet.game.poker.generated.resources.poker_rank_one_13
import ge.yet.game.poker.generated.resources.poker_rank_one_14
import ge.yet.game.poker.generated.resources.poker_rank_one_2
import ge.yet.game.poker.generated.resources.poker_rank_one_3
import ge.yet.game.poker.generated.resources.poker_rank_one_4
import ge.yet.game.poker.generated.resources.poker_rank_one_5
import ge.yet.game.poker.generated.resources.poker_rank_one_6
import ge.yet.game.poker.generated.resources.poker_rank_one_7
import ge.yet.game.poker.generated.resources.poker_rank_one_8
import ge.yet.game.poker.generated.resources.poker_rank_one_9
import ge.yet.game.poker.generated.resources.poker_seat_ada
import ge.yet.game.poker.generated.resources.poker_seat_kip
import ge.yet.game.poker.generated.resources.poker_seat_lev
import ge.yet.game.poker.generated.resources.poker_seat_mo
import ge.yet.game.poker.generated.resources.poker_seat_rui
import ge.yet.game.poker.generated.resources.poker_seat_you
import ge.yet.game.poker.generated.resources.poker_street_flop
import ge.yet.game.poker.generated.resources.poker_street_preflop
import ge.yet.game.poker.generated.resources.poker_street_river
import ge.yet.game.poker.generated.resources.poker_street_turn
import ge.yet.game.poker.generated.resources.poker_suit_clubs
import ge.yet.game.poker.generated.resources.poker_suit_diamonds
import ge.yet.game.poker.generated.resources.poker_suit_hearts
import ge.yet.game.poker.generated.resources.poker_suit_spades
import ge.yet.game.uikit.game.PieceMark
import ge.yet.game.uikit.game.cards.CardFace
import ge.yet.game.uikit.game.cards.Rank
import ge.yet.game.uikit.game.cards.Suit as CardSuit

/** "2 000": digit groups of three with a no-break space, as the canvas writes chips. */
internal fun chipsText(amount: Int): String = chipsText(amount.toLong())

internal fun chipsText(amount: Long): String {
    if (amount < 0) return "-" + chipsText(-amount)
    return amount.toString().reversed().chunked(3).joinToString(" ").reversed()
}

/** The seat names: you, then Kip, Mo, Ada, Rui and Lev clockwise. */
internal fun seatName(seat: Int): StringResource = when (seat) {
    PokerRecord.HUMAN -> MR.strings.poker_seat_you
    1 -> MR.strings.poker_seat_kip
    2 -> MR.strings.poker_seat_mo
    3 -> MR.strings.poker_seat_ada
    4 -> MR.strings.poker_seat_rui
    else -> MR.strings.poker_seat_lev
}

/** Each seat's `PieceMark`, drawn in the text colour: you `Dot`, then Bar, Ring, Cross, Chevron, Square. */
internal fun seatMark(seat: Int): PieceMark = when (seat) {
    PokerRecord.HUMAN -> PieceMark.Dot
    1 -> PieceMark.Bar
    2 -> PieceMark.Ring
    3 -> PieceMark.Cross
    4 -> PieceMark.Chevron
    else -> PieceMark.Square
}

internal fun levelName(level: PokerAiLevel): StringResource = when (level) {
    PokerAiLevel.LOOSE -> MR.strings.poker_level_loose
    PokerAiLevel.STEADY -> MR.strings.poker_level_steady
    PokerAiLevel.SHARP -> MR.strings.poker_level_sharp
}

internal fun streetName(street: Street): StringResource = when (street) {
    Street.PREFLOP -> MR.strings.poker_street_preflop
    Street.FLOP -> MR.strings.poker_street_flop
    Street.TURN -> MR.strings.poker_street_turn
    Street.RIVER -> MR.strings.poker_street_river
}

/** The shared card face of a poker card (the Ace is rank 14 here and `Rank.Ace` there). */
internal fun Card.face(): CardFace = FACES[code]

private val FACES: List<CardFace> = Card.DECK.map { card ->
    val rank = if (card.rank == Card.ACE) Rank.Ace else Rank.entries[card.rank - 1]
    val suit = when (card.suit) {
        Suit.SPADES -> CardSuit.Spades
        Suit.HEARTS -> CardSuit.Hearts
        Suit.DIAMONDS -> CardSuit.Diamonds
        Suit.CLUBS -> CardSuit.Clubs
    }
    CardFace(rank, suit)
}

/** "ace of spades", "7 of hearts", "king of diamonds". */
@Composable
internal fun cardName(card: Card): String {
    val rank = when (card.rank) {
        Card.ACE -> stringResource(MR.strings.poker_card_ace)
        Card.KING -> stringResource(MR.strings.poker_card_king)
        Card.QUEEN -> stringResource(MR.strings.poker_card_queen)
        Card.JACK -> stringResource(MR.strings.poker_card_jack)
        else -> card.rank.toString()
    }
    val suit = stringResource(
        when (card.suit) {
            Suit.SPADES -> MR.strings.poker_suit_spades
            Suit.HEARTS -> MR.strings.poker_suit_hearts
            Suit.DIAMONDS -> MR.strings.poker_suit_diamonds
            Suit.CLUBS -> MR.strings.poker_suit_clubs
        },
    )
    return stringResource(MR.strings.poker_card_name, rank, suit)
}

internal fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

private fun rankOne(rank: Int): StringResource = when (rank) {
    2 -> MR.strings.poker_rank_one_2
    3 -> MR.strings.poker_rank_one_3
    4 -> MR.strings.poker_rank_one_4
    5 -> MR.strings.poker_rank_one_5
    6 -> MR.strings.poker_rank_one_6
    7 -> MR.strings.poker_rank_one_7
    8 -> MR.strings.poker_rank_one_8
    9 -> MR.strings.poker_rank_one_9
    10 -> MR.strings.poker_rank_one_10
    11 -> MR.strings.poker_rank_one_11
    12 -> MR.strings.poker_rank_one_12
    13 -> MR.strings.poker_rank_one_13
    else -> MR.strings.poker_rank_one_14
}

private fun rankMany(rank: Int): StringResource = when (rank) {
    2 -> MR.strings.poker_rank_many_2
    3 -> MR.strings.poker_rank_many_3
    4 -> MR.strings.poker_rank_many_4
    5 -> MR.strings.poker_rank_many_5
    6 -> MR.strings.poker_rank_many_6
    7 -> MR.strings.poker_rank_many_7
    8 -> MR.strings.poker_rank_many_8
    9 -> MR.strings.poker_rank_many_9
    10 -> MR.strings.poker_rank_many_10
    11 -> MR.strings.poker_rank_many_11
    12 -> MR.strings.poker_rank_many_12
    13 -> MR.strings.poker_rank_many_13
    else -> MR.strings.poker_rank_many_14
}

/** "Two pair, kings and sevens", "Flush, ace high", "Full house, nines over fours", "Pair of sevens". */
@Composable
internal fun handName(value: HandValue): String {
    val first = value.ranks.getOrElse(0) { Card.ACE }
    val second = value.ranks.getOrElse(1) { Card.ACE }
    return when (value.category) {
        HandCategory.HIGH_CARD -> stringResource(MR.strings.poker_hand_high_card, stringResource(rankOne(first)))
        HandCategory.PAIR -> stringResource(MR.strings.poker_hand_pair, stringResource(rankMany(first)))
        HandCategory.TWO_PAIR -> stringResource(MR.strings.poker_hand_two_pair, stringResource(rankMany(first)), stringResource(rankMany(second)))
        HandCategory.THREE_OF_A_KIND -> stringResource(MR.strings.poker_hand_three_of_a_kind, stringResource(rankMany(first)))
        HandCategory.STRAIGHT -> stringResource(MR.strings.poker_hand_straight, stringResource(rankOne(first)))
        HandCategory.FLUSH -> stringResource(MR.strings.poker_hand_flush, stringResource(rankOne(first)))
        HandCategory.FULL_HOUSE -> stringResource(MR.strings.poker_hand_full_house, stringResource(rankMany(first)), stringResource(rankMany(second)))
        HandCategory.FOUR_OF_A_KIND -> stringResource(MR.strings.poker_hand_four_of_a_kind, stringResource(rankMany(first)))
        HandCategory.STRAIGHT_FLUSH -> stringResource(MR.strings.poker_hand_straight_flush, stringResource(rankOne(first)))
        HandCategory.ROYAL_FLUSH -> stringResource(MR.strings.poker_category_royal_flush)
    }
}

/** The category alone: "Full house", "Two pair" (plates at a showdown, the M popup). */
@Composable
internal fun categoryName(category: HandCategory): String = stringResource(
    when (category) {
        HandCategory.HIGH_CARD -> MR.strings.poker_category_high_card
        HandCategory.PAIR -> MR.strings.poker_category_pair
        HandCategory.TWO_PAIR -> MR.strings.poker_category_two_pair
        HandCategory.THREE_OF_A_KIND -> MR.strings.poker_category_three_of_a_kind
        HandCategory.STRAIGHT -> MR.strings.poker_category_straight
        HandCategory.FLUSH -> MR.strings.poker_category_flush
        HandCategory.FULL_HOUSE -> MR.strings.poker_category_full_house
        HandCategory.FOUR_OF_A_KIND -> MR.strings.poker_category_four_of_a_kind
        HandCategory.STRAIGHT_FLUSH -> MR.strings.poker_category_straight_flush
        HandCategory.ROYAL_FLUSH -> MR.strings.poker_category_royal_flush
    },
)

/** Your plate's name for the live hand, as the canvas writes it: "Pair of sevens", "Two pair", "Full house". */
@Composable
internal fun plateHandName(value: HandValue): String =
    if (value.category == HandCategory.PAIR) handName(value) else categoryName(value.category)

/** "Kip raises to 120", "Mo folds", "Ada checks", "Rui calls 40", "Lev is all-in for 380"; "You raise to 120". */
@Composable
internal fun actionText(seat: Int, kind: ActionKind, amount: Int, betTo: Int, allIn: Boolean): String {
    if (seat == PokerRecord.HUMAN) {
        return when {
            allIn && kind != ActionKind.FOLD -> stringResource(MR.strings.poker_act_you_all_in, chipsText(betTo))
            kind == ActionKind.FOLD -> stringResource(MR.strings.poker_act_you_fold)
            kind == ActionKind.CHECK -> stringResource(MR.strings.poker_act_you_check)
            kind == ActionKind.CALL -> stringResource(MR.strings.poker_act_you_call, chipsText(amount))
            kind == ActionKind.BET -> stringResource(MR.strings.poker_act_you_bet, chipsText(betTo))
            else -> stringResource(MR.strings.poker_act_you_raise, chipsText(betTo))
        }
    }
    val name = stringResource(seatName(seat))
    return when {
        allIn && kind != ActionKind.FOLD -> stringResource(MR.strings.poker_act_all_in, name, chipsText(betTo))
        kind == ActionKind.FOLD -> stringResource(MR.strings.poker_act_folds, name)
        kind == ActionKind.CHECK -> stringResource(MR.strings.poker_act_checks, name)
        kind == ActionKind.CALL -> stringResource(MR.strings.poker_act_calls, name, chipsText(amount))
        kind == ActionKind.BET -> stringResource(MR.strings.poker_act_bets, name, chipsText(betTo))
        else -> stringResource(MR.strings.poker_act_raises, name, chipsText(betTo))
    }
}

/** "Kip", "Kip and you", "Kip, Mo and you". */
@Composable
internal fun namesText(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> stringResource(MR.strings.poker_names_two, names.dropLast(1).joinToString(", "), names.last())
}

/** The canvas "⋯": three dots, drawn so the glyph does not depend on the platform font. */
internal val MoreDots: ImageVector by lazy {
    ImageVector.Builder(name = "PokerMoreDots", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            for (x in listOf(5f, 12f, 19f)) {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(x - 2f, 12f)
                    arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x + 2f, y1 = 12f)
                    arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x - 2f, y1 = 12f)
                    close()
                }
            }
        }
        .build()
}
