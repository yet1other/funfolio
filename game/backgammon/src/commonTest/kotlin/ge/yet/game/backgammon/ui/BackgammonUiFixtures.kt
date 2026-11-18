package ge.yet.game.backgammon.ui

import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSetup
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.engine.BackgammonDiceRng
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.backgammon.testBoard

/**
 * A board from the canvas's absolute numbering: [white] and [black] map an
 * absolute point (White's numbering) to a count; [whiteBar] / [blackBar] sit on
 * the bar and the rest is borne off.
 */
internal fun canvasBoard(
    white: Map<Int, Int>,
    black: Map<Int, Int>,
    whiteBar: Int = 0,
    blackBar: Int = 0,
): BackgammonBoard = testBoard(
    white = white + if (whiteBar > 0) mapOf(BackgammonBoard.BAR to whiteBar) else emptyMap(),
    black = black.mapKeys { 25 - it.key } + if (blackBar > 0) mapOf(BackgammonBoard.BAR to blackBar) else emptyMap(),
)

/** The canvas "mid" position. */
internal val MidBoard: BackgammonBoard = canvasBoard(
    white = mapOf(24 to 1, 13 to 3, 8 to 1, 6 to 7, 5 to 2, 4 to 1),
    black = mapOf(1 to 2, 12 to 4, 17 to 3, 19 to 4, 20 to 2),
)

/**
 * A store state for rendering: [board] with [side] to move and [dice] rolled,
 * then [moves] (from/die pairs in the mover's own numbering) played this turn.
 */
internal fun uiState(
    board: BackgammonBoard = BackgammonBoard.STARTING,
    side: BackgammonSide = BackgammonSide.WHITE,
    dice: BackgammonDice? = null,
    moves: List<Pair<Int, Int>> = emptyList(),
    lastTurn: List<CheckerMove> = emptyList(),
    setup: BackgammonSetup = BackgammonSetup(mode = BackgammonMode.AI, level = BackgammonAiLevel.CLUB, humanSide = BackgammonSide.WHITE),
    transform: BackgammonStore.State.() -> BackgammonStore.State = { this },
): BackgammonStore.State {
    var game = BackgammonGame(
        board = board,
        sideToMove = side,
        dice = dice,
        turnMoves = emptyList(),
        turnStart = board,
        rngState = BackgammonDiceRng.seed(11),
    )
    for ((from, die) in moves) {
        val move = BackgammonRules.legalMoves(game).first { it.from == from && it.die == die }
        game = BackgammonRules.move(game, move)
    }
    val record = BackgammonRecord(gameId = 1, setup = setup, game = game, lastTurn = if (game.turnMoves.isEmpty()) lastTurn else emptyList())
    val human = !game.isOver && setup.isHuman(game.sideToMove)
    val state = BackgammonStore.State(
        loading = false,
        record = record,
        legalMoves = if (human && game.rolled) BackgammonRules.legalMoves(game) else emptyList(),
        noLegalMove = game.rolled && BackgammonRules.hasNoLegalMove(game),
        tutorialSeen = true,
    )
    return state.transform()
}

/** [side]'s checker move [from] → [to] (absolute points, null for the bar or the tray) with [die]. */
internal fun move(side: BackgammonSide, from: Int?, to: Int?, die: Int, hit: Boolean = false): CheckerMove = CheckerMove(
    side = side,
    from = from?.let(side::ownPoint) ?: BackgammonBoard.BAR,
    to = to?.let(side::ownPoint) ?: BackgammonBoard.OFF,
    die = die,
    hit = hit,
)

/** Selects the checker on absolute [point] with its legal moves, as a tap does. */
internal fun BackgammonStore.State.selecting(point: Int): BackgammonStore.State {
    val target = ge.yet.game.backgammon.component.game.BackgammonTarget.Point(point)
    return copy(selected = target, targets = legalMoves.filter { it.fromPoint == point })
}
