package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.HandCategory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PokerEvaluatorTest {
    private fun value(text: String) = PokerRules.bestHand(cards(text))

    private fun assertBeats(winner: String, loser: String) {
        val a = value(winner)
        val b = value(loser)
        assertTrue(a.score > b.score, "$winner ($a) should beat $loser ($b)")
    }

    private fun assertTies(first: String, second: String) {
        assertEquals(value(first).score, value(second).score, "$first and $second should tie")
    }

    @Test
    fun everyCategoryIsNamedWithItsKickers() {
        val cases = listOf(
            "As Kd 9h 7c 4s 3d 2h" to (HandCategory.HIGH_CARD to listOf(14, 13, 9, 7, 4)),
            "7s 7d Ah Kc 9s 3d 2h" to (HandCategory.PAIR to listOf(7, 14, 13, 9)),
            "9s 9d 4h 4c As 3d 2h" to (HandCategory.TWO_PAIR to listOf(9, 4, 14)),
            "Qs Qd Qh 8c 5s 3d 2h" to (HandCategory.THREE_OF_A_KIND to listOf(12, 8, 5)),
            "9s 8d 7h 6c 5s Kd 2h" to (HandCategory.STRAIGHT to listOf(9)),
            "Ah 9h 7h 4h 2h Kd Qs" to (HandCategory.FLUSH to listOf(14, 9, 7, 4, 2)),
            "9s 9d 9h 4c 4s Kd 2h" to (HandCategory.FULL_HOUSE to listOf(9, 4)),
            "8s 8d 8h 8c As Kd 2h" to (HandCategory.FOUR_OF_A_KIND to listOf(8, 14)),
            "9h 8h 7h 6h 5h Kd 2s" to (HandCategory.STRAIGHT_FLUSH to listOf(9)),
            "Ah Kh Qh Jh Th 2d 3s" to (HandCategory.ROYAL_FLUSH to listOf(14)),
        )
        for ((text, expected) in cases) {
            val hand = value(text)
            assertEquals(expected.first, hand.category, text)
            assertEquals(expected.second, hand.ranks, text)
            assertEquals(5, hand.cards.size, text)
        }
    }

    @Test
    fun categoriesRankInOrder() {
        val ladder = listOf(
            "As Kd 9h 7c 4s 3d 2h",
            "2s 2d Ah Kc 9s 3d 7h",
            "2s 2d 3h 3c 9s Kd 7h",
            "2s 2d 2h 3c 9s Kd 7h",
            "As 2d 3h 4c 5s Kd 9h",
            "2h 4h 6h 8h Th Kd 3s",
            "2s 2d 2h 3c 3s Kd 7h",
            "2s 2d 2h 2c 3s 4d 7h",
            "Ah 2h 3h 4h 5h Kd 9s",
            "Ah Kh Qh Jh Th 2d 3s",
        )
        ladder.zipWithNext().forEach { (lower, higher) -> assertBeats(higher, lower) }
    }

    @Test
    fun kickersDecideWithinACategory() {
        assertBeats("As Kd 9h 7c 5s 3d 2h", "As Kd 9h 7c 4s 3d 2h") // fifth card
        assertBeats("7s 7d Ah Qc 9s 3d 2h", "7s 7d Ah Jc 9s 3d 2h") // pair, second kicker
        assertBeats("9s 9d 4h 4c Ks 3d 2h", "9s 9d 4h 4c Qs 3d 2h") // two pair kicker
        assertBeats("9s 9d 5h 5c 2s 3d 4h", "9s 9d 4h 4c As 3d 2h") // second pair beats kicker
        assertBeats("Qs Qd Qh 9c 5s 3d 2h", "Qs Qd Qh 8c 7s 3d 2h") // trips kicker
        assertBeats("Th 9h 7h 4h 2h Kd Qs", "Th 9h 7h 3h 2h Kd Qs") // flush fourth card
        assertBeats("Ts Td Th 2c 2s 4d 5h", "9s 9d 9h Ac As 4d 5h") // full house by trips
        assertBeats("8s 8d 8h 8c As 2d 3h", "8s 8d 8h 8c Ks 2d 3h") // quads kicker
        assertBeats("Ts 9d 8h 7c 6s 2d 2h", "9s 8d 7h 6c 5s 2d 2h") // higher straight
    }

    @Test
    fun onlyTheBestFiveCardsCount() {
        // The sixth and seventh cards do not break a tie.
        assertTies("Ah Kh Qh Jh 9h 2s 3d", "Ah Kh Qh Jh 9h 4s 5d")
        assertTies("As Ad Ks Kd Qh 2c 3c", "As Ad Ks Kd Qh 4c 5c")
        // Three pairs: the best two pairs and the best kicker (the third pair's card).
        assertEquals(listOf(13, 12, 9), value("Ks Kd Qs Qd 9h 9c 2s").ranks)
        // Two trips make a full house of the higher trips over the lower.
        assertEquals(HandCategory.FULL_HOUSE, value("Ks Kd Kh 9s 9d 9h 2s").category)
        assertEquals(listOf(13, 9), value("Ks Kd Kh 9s 9d 9h 2s").ranks)
        // A six-card straight plays its top five.
        assertEquals(listOf(10), value("Ts 9d 8h 7c 6s 5d 2h").ranks)
    }

    @Test
    fun theWheelIsAFiveHighStraight() {
        val wheel = value("As 2d 3h 4c 5s Kd 9h")
        assertEquals(HandCategory.STRAIGHT, wheel.category)
        assertEquals(listOf(5), wheel.ranks)
        // The ace plays last in the wheel's cards.
        assertEquals(listOf(5, 4, 3, 2, 14), wheel.cards.map { it.rank })
        assertBeats("2s 3d 4h 5c 6s Kd 9h", "As 2d 3h 4c 5s Kd 9h")
        assertBeats("As 2d 3h 4c 5s Kd 9h", "As Ad 3h 4c 9s Kd 8h")
        // The steel wheel is a five-high straight flush.
        val steel = value("Ah 2h 3h 4h 5h Kd 9s")
        assertEquals(HandCategory.STRAIGHT_FLUSH, steel.category)
        assertEquals(listOf(5), steel.ranks)
        // No wrap-around: Q-K-A-2-3 is no straight.
        assertEquals(HandCategory.HIGH_CARD, value("Qs Kd Ah 2c 3s 8d 9h").category)
    }

    @Test
    fun partialHandsBeforeTheFlop() {
        assertEquals(HandCategory.PAIR, value("As Ad").category)
        assertEquals(HandCategory.HIGH_CARD, value("As Kd").category)
        assertEquals(listOf(14, 13), value("Kd As").ranks)
    }

    @Test
    fun theEvaluatorAgreesWithTheReferenceOnRandomHands() {
        val random = Random(20261204)
        repeat(20_000) { round ->
            val size = 5 + round % 3
            val hand = Card.DECK.shuffled(random).take(size)
            val expected = ReferenceEvaluator.best(hand)
            assertEquals(expected, PokerRules.score(hand.map { it.code }.toIntArray()), "$hand")
            assertEquals(expected, PokerRules.bestHand(hand).score, "$hand")
        }
    }
}
