package ge.yet.game.dominoes

import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.Tile

/** `t(6, 3)` is the tile 3|6. */
internal fun t(a: Int, b: Int): Tile = Tile.of(a, b)

/** A line built from (tile, end) plays by seat 0; the first play is the lead. */
internal fun lineOf(vararg plays: Pair<Tile, LineEnd>): LineOfPlay =
    plays.fold(LineOfPlay.EMPTY) { line, (tile, end) -> line.place(tile, 0, end) }

/**
 * A hand-built round. Unless given, the boneyard holds every tile that is not in a hand or
 * on the line, in the set's order, so the 28 tiles are always accounted for.
 */
internal fun testRound(
    hands: List<List<Tile>>,
    line: LineOfPlay = LineOfPlay.EMPTY,
    boneyard: List<Tile>? = null,
    toAct: Int = 0,
    leader: Int = 0,
    number: Int = 2,
    voids: List<Set<Int>>? = null,
): DominoesRound {
    val used = hands.flatten() + line.placements.map { it.tile }
    return DominoesRound(
        number = number,
        leader = leader,
        hands = hands,
        boneyard = boneyard ?: Tile.DoubleSix.filter { it !in used },
        line = line,
        toAct = toAct,
        voids = voids ?: List(hands.size) { emptySet() },
    )
}
