package ge.yet.game.backgammon.engine

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonSide.BLACK
import ge.yet.game.backgammon.domain.model.BackgammonSide.WHITE
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.engine.wildbg.ALL_21
import ge.yet.game.backgammon.engine.wildbg.Dice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The brief's "Engine tests to write", through the adapter, plus the four new tests from engine-decision.md. */
class BackgammonRulesTest {
    @Test
    fun pipCountIs167AtTheStartForBothSides() {
        assertEquals(167, BackgammonRules.pipCount(BackgammonBoard.STARTING, WHITE))
        assertEquals(167, BackgammonRules.pipCount(BackgammonBoard.STARTING, BLACK))
    }

    @Test
    fun theAbsoluteBoardMatchesTheBriefSetup() {
        val board = BackgammonBoard.STARTING
        assertEquals(WHITE to 2, board.at(24))
        assertEquals(WHITE to 5, board.at(13))
        assertEquals(WHITE to 3, board.at(8))
        assertEquals(WHITE to 5, board.at(6))
        assertEquals(BLACK to 2, board.at(1))
        assertEquals(BLACK to 5, board.at(12))
        assertEquals(BLACK to 3, board.at(17))
        assertEquals(BLACK to 5, board.at(19))
    }

    @Test
    fun positionConversionRoundTripsForBothMovers() {
        val board = board(white = mapOf(25 to 1, 13 to 4, 6 to 5, 0 to 5), black = mapOf(25 to 2, 20 to 3, 8 to 10))
        for (side in listOf(WHITE, BLACK)) {
            assertEquals(board, BackgammonRules.toBoard(BackgammonRules.toPosition(board, side), side))
        }
        assertEquals(
            BackgammonRules.toPosition(board, WHITE).sidesSwitched(),
            BackgammonRules.toPosition(board, BLACK),
        )
    }

    // Move generation for each die and for doubles

    @Test
    fun eachDieOffersItsOwnStepsFromTheOpening() {
        val game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(3, 1))
        val moves = BackgammonRules.legalMoves(game)
        assertTrue(moves.any { it.from == 8 && it.die == 3 && it.to == 5 })
        assertTrue(moves.any { it.from == 6 && it.die == 1 && it.to == 5 })
        assertTrue(moves.all { it.die == 3 || it.die == 1 })
        // Point 24 - 1 = 23 is open; 24 - 3 = 21 too.
        assertTrue(moves.any { it.from == 24 && it.die == 1 })
    }

    @Test
    fun aDoublePlaysFourTimesOneDieAtATime() {
        var game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(2, 2))
        repeat(4) {
            val moves = BackgammonRules.legalMoves(game)
            assertTrue(moves.isNotEmpty())
            assertTrue(moves.all { it.die == 2 })
            game = BackgammonRules.move(game, moves.first())
        }
        assertTrue(BackgammonRules.isTurnComplete(game))
        assertEquals(167 - 8, BackgammonRules.pipCount(game.board, WHITE))
    }

    @Test
    fun blackMovesInTheMirrorNumbering() {
        val game = gameWith(BackgammonBoard.STARTING, BLACK, BackgammonDice(6, 5))
        val moved = BackgammonRules.move(game, BackgammonRules.legalMovesFrom(game, 24).first { it.die == 6 })
        // Black's own 24 is the absolute point 1; with a 6 it lands on own 18 = absolute 7.
        assertEquals(BLACK to 1, moved.board.at(1))
        assertEquals(BLACK to 1, moved.board.at(7))
    }

    // Both dice, and the higher-die rule

    @Test
    fun bothDiceMustBePlayedWhenPossible() {
        // One white checker on 13 and two dice that can both be played in sequence.
        val board = board(white = mapOf(13 to 1, 0 to 14), black = mapOf(23 to 2, 0 to 13))
        val game = gameWith(board, WHITE, BackgammonDice(3, 1))
        // Both dice are playable in sequence, so every first step must leave a second one.
        val after = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first())
        assertTrue(BackgammonRules.legalMoves(after).isNotEmpty())
    }

    /** New: the higher die is forced with no checker on the bar (either die alone is playable, both are not). */
    @Test
    fun higherDieIsForcedWithNoCheckerOnTheBar() {
        // White's only checker on its 13; Black holds White's point 2 (Black's own 23). 13 → 7 (6) and 13 → 8 (5)
        // are open, but both continue to the blocked point 2, so only one die can be played: the higher one.
        val board = board(white = mapOf(13 to 1, 0 to 14), black = mapOf(23 to 2, 0 to 13))
        val game = gameWith(board, WHITE, BackgammonDice(6, 5))
        val moves = BackgammonRules.legalMoves(game)
        assertEquals(listOf(13 to 6), moves.map { it.from to it.die })
        assertEquals(1, BackgammonRules.playableDiceCount(board, WHITE, BackgammonDice(6, 5)))
        val played = BackgammonRules.move(game, moves.single())
        assertTrue(BackgammonRules.isTurnComplete(played))
        assertFailsWith<IllegalArgumentException> {
            BackgammonRules.move(game, moves.single().copy(die = 5, to = 8))
        }
    }

    @Test
    fun onlyTheSmallerDieWhenTheBiggerCannotMove() {
        // upstream forced_only_smaller_die, through the adapter: White 7:2, Black holds White's 2.
        val board = board(white = mapOf(7 to 2, 0 to 13), black = mapOf(23 to 2, 0 to 13))
        val game = gameWith(board, WHITE, BackgammonDice(5, 2))
        assertEquals(setOf(7 to 2), BackgammonRules.legalMoves(game).map { it.from to it.die }.toSet())
    }

    // Entry from the bar

    @Test
    fun aCheckerOnTheBarMustEnterFirst() {
        val board = board(white = mapOf(25 to 1, 13 to 14), black = mapOf(19 to 15))
        val game = gameWith(board, WHITE, BackgammonDice(4, 2))
        val first = BackgammonRules.legalMoves(game)
        assertTrue(first.all { it.fromBar })
        // White enters on 25 - n: 21 with a 4, 23 with a 2.
        assertEquals(setOf(21, 23), first.map { it.to }.toSet())
    }

    /** New: a fully closed board returns the identical position for each of the 21 rolls. */
    @Test
    fun aFullyClosedBoardReturnsTheIdenticalPositionForEveryRoll() {
        // Black holds White's entry points 19..24 (Black's own 1..6) with two checkers each.
        val board = board(
            white = mapOf(25 to 1, 13 to 14),
            black = mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 14 to 3),
        )
        for ((dice, _) in ALL_21) {
            val roll = when (dice) {
                is Dice.Double -> BackgammonDice(dice.die, dice.die)
                is Dice.Mixed -> BackgammonDice(dice.dice.big, dice.dice.small)
            }
            val plays = BackgammonRules.legalPlays(board, WHITE, roll)
            assertEquals(1, plays.size, "roll $roll")
            assertEquals(board, plays.single().result, "roll $roll")
            assertTrue(plays.single().moves.isEmpty())
            assertEquals(0, BackgammonRules.playableDiceCount(board, WHITE, roll))
        }
    }

    // Bearing off

    @Test
    fun bearOffFromTheHighestPointWhenTheDiePointIsEmpty() {
        val board = board(white = mapOf(4 to 2, 2 to 3, 0 to 10), black = mapOf(24 to 15))
        val game = gameWith(board, WHITE, BackgammonDice(6, 5))
        val moves = BackgammonRules.legalMoves(game)
        // Points 6 and 5 are empty and nothing is higher than 4: both dice bear off from 4.
        assertEquals(setOf(4 to 6, 4 to 5), moves.map { it.from to it.die }.toSet())
        assertTrue(moves.all { it.bearsOff })
    }

    @Test
    fun noBearOffWhileACheckerIsOutsideHome() {
        val board = board(white = mapOf(7 to 1, 4 to 2, 0 to 12), black = mapOf(24 to 15))
        val game = gameWith(board, WHITE, BackgammonDice(4, 1))
        val firstSteps = BackgammonRules.legalMoves(game)
        assertFalse(firstSteps.any { it.bearsOff })
    }

    @Test
    fun aHigherDieMayMoveInsideHomeInsteadOfBearingOff() {
        val board = board(white = mapOf(6 to 1, 5 to 1, 0 to 13), black = mapOf(24 to 15))
        val game = gameWith(board, WHITE, BackgammonDice(3, 2))
        val moves = BackgammonRules.legalMoves(game)
        assertTrue(moves.any { it.from == 6 && it.die == 3 && it.to == 3 })
        assertFalse(moves.any { it.bearsOff && it.from == 6 })
    }

    // Hit and re-entry

    @Test
    fun aHitSendsTheBlotToTheBar() {
        // A black blot on the absolute point 21 (Black's own 4); White on 24 hits it with a 3.
        val board = board(white = mapOf(24 to 1, 6 to 14), black = mapOf(4 to 1, 13 to 14))
        val game = gameWith(board, WHITE, BackgammonDice(3, 1))
        val hit = BackgammonRules.legalMoves(game).first { it.from == 24 && it.die == 3 }
        assertTrue(hit.hit)
        val after = BackgammonRules.move(game, hit)
        assertEquals(1, after.board.bar(BLACK))
        assertEquals(WHITE to 1, after.board.at(21))
    }

    /** New: a hit, then re-entry across one side switch. */
    @Test
    fun hitThenReentryAcrossOneSideSwitch() {
        val board = board(white = mapOf(24 to 1, 6 to 14), black = mapOf(4 to 1, 13 to 14))
        var game = gameWith(board, WHITE, BackgammonDice(3, 1))
        game = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first { it.from == 24 && it.die == 3 })
        game = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first())
        game = BackgammonRules.done(game)
        assertEquals(BLACK, game.sideToMove)
        game = game.copy(dice = BackgammonDice(5, 2))
        val entries = BackgammonRules.legalMoves(game)
        assertTrue(entries.isNotEmpty() && entries.all { it.fromBar })
        // Black enters on the absolute point n: 5 or 2.
        assertEquals(setOf(5, 2), entries.map { it.toPoint }.toSet())
        game = BackgammonRules.move(game, entries.first { it.die == 5 })
        assertEquals(0, game.board.bar(BLACK))
        assertEquals(BLACK to 1, game.board.at(5))
    }

    // Single, gammon and backgammon

    @Test
    fun singleWhenTheLoserBoreOffAtLeastOne() {
        val board = board(white = mapOf(0 to 15), black = mapOf(0 to 1, 6 to 14))
        val result = BackgammonRules.result(board)
        assertEquals(WHITE, result?.winner)
        assertEquals(BackgammonWinKind.SINGLE, result?.kind)
        assertEquals(1, result?.points)
    }

    @Test
    fun gammonWhenTheLoserBoreOffNone() {
        val board = board(white = mapOf(0 to 15), black = mapOf(10 to 15))
        assertEquals(BackgammonWinKind.GAMMON, BackgammonRules.result(board)?.kind)
        assertEquals(2, BackgammonRules.result(board)?.points)
    }

    @Test
    fun backgammonWhenTheLoserIsInTheWinnersHomeBoard() {
        // Black's own 20 is White's point 5, inside White's home board.
        val board = board(white = mapOf(0 to 15), black = mapOf(20 to 1, 10 to 14))
        assertEquals(BackgammonWinKind.BACKGAMMON, BackgammonRules.result(board)?.kind)
        assertEquals(3, BackgammonRules.result(board)?.points)
    }

    @Test
    fun backgammonWhenTheLoserIsOnTheBar() {
        val board = board(white = mapOf(0 to 15), black = mapOf(25 to 1, 10 to 14))
        assertEquals(BackgammonWinKind.BACKGAMMON, BackgammonRules.result(board)?.kind)
    }

    @Test
    fun blackWinsMirrorTheScoring() {
        val board = board(white = mapOf(22 to 1, 10 to 14), black = mapOf(0 to 15))
        val result = BackgammonRules.result(board)
        assertEquals(BLACK, result?.winner)
        assertEquals(BackgammonWinKind.BACKGAMMON, result?.kind)
    }

    @Test
    fun bearingOffTheLastCheckerEndsTheGameAtOnce() {
        val board = board(white = mapOf(1 to 1, 0 to 14), black = mapOf(12 to 15))
        val game = BackgammonRules.move(gameWith(board, WHITE, BackgammonDice(3, 1)), checkerMove(1, 1))
        assertEquals(BackgammonWinKind.GAMMON, game.result?.kind)
        assertTrue(game.isOver)
        assertTrue(BackgammonRules.legalMoves(game).isEmpty())
        assertFailsWith<IllegalArgumentException> { BackgammonRules.undo(game) }
    }

    @Test
    fun resignationGivesTheOpponentASingleGame() {
        val game = BackgammonRules.resign(BackgammonRules.newGame(BackgammonDiceRng.seed(3)), WHITE)
        assertEquals(BLACK, game.result?.winner)
        assertEquals(1, game.result?.points)
        assertTrue(game.result!!.resigned)
    }

    // The no-legal-move pass

    /** New: BackgammonRules reports zero playable dice, and Done passes the turn. */
    @Test
    fun noLegalMoveReportsZeroPlayableDiceAndPasses() {
        val board = board(
            white = mapOf(25 to 2, 13 to 13),
            black = mapOf(1 to 2, 2 to 2, 3 to 2, 4 to 2, 5 to 2, 6 to 2, 14 to 3),
        )
        val game = gameWith(board, WHITE, BackgammonDice(6, 3))
        assertEquals(0, BackgammonRules.playableDiceCount(board, WHITE, BackgammonDice(6, 3)))
        assertTrue(BackgammonRules.hasNoLegalMove(game))
        assertTrue(BackgammonRules.legalMoves(game).isEmpty())
        assertTrue(BackgammonRules.isTurnComplete(game))
        val passed = BackgammonRules.done(game)
        assertEquals(BLACK, passed.sideToMove)
        assertNull(passed.dice)
        assertEquals(board, passed.board)
    }

    // Turn flow

    @Test
    fun theOpeningRollUsesOneDieEachAndTheHigherSideMovesFirst() {
        repeat(50) { seed ->
            val game = BackgammonRules.newGame(BackgammonDiceRng.seed(seed.toLong()))
            val dice = checkNotNull(game.dice)
            assertFalse(dice.isDouble, "a tie rolls again")
            assertTrue(dice.first > dice.second, "the first die is the mover's, and it is the higher one")
            assertTrue(game.opening)
            assertEquals(BackgammonBoard.STARTING, game.board)
        }
    }

    @Test
    fun theOpeningIsDeterministicForASeed() {
        assertEquals(
            BackgammonRules.newGame(BackgammonDiceRng.seed(42)),
            BackgammonRules.newGame(BackgammonDiceRng.seed(42)),
        )
    }

    @Test
    fun undoWorksPerDieUntilDone() {
        var game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(4, 4))
        val boards = mutableListOf(game.board)
        repeat(4) {
            game = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first())
            boards += game.board
        }
        repeat(4) { index ->
            game = BackgammonRules.undo(game)
            assertEquals(boards[3 - index], game.board)
            assertEquals(4 - index - 1, game.turnMoves.size)
        }
        assertFailsWith<IllegalArgumentException> { BackgammonRules.undo(game) }
    }

    @Test
    fun doneIsRefusedWhileADieCanStillBePlayed() {
        val game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(6, 5))
        assertFalse(BackgammonRules.isTurnComplete(game))
        assertFailsWith<IllegalArgumentException> { BackgammonRules.done(game) }
    }

    @Test
    fun rollingIsSeededAndAdvancesTheState() {
        val start = gameWith(BackgammonBoard.STARTING, WHITE, null)
        val first = BackgammonRules.roll(start)
        assertEquals(first, BackgammonRules.roll(start))
        assertTrue(first.rngState != start.rngState)
    }

    @Test
    fun unplayReversesATurnWithHits() {
        val board = board(white = mapOf(24 to 1, 6 to 14), black = mapOf(4 to 1, 13 to 14))
        var game = gameWith(board, WHITE, BackgammonDice(3, 1))
        game = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first { it.from == 24 && it.die == 3 })
        game = BackgammonRules.move(game, BackgammonRules.legalMoves(game).first())
        assertEquals(board, BackgammonRules.unplay(game.board, WHITE, game.turnMoves))
    }

    @Test
    fun legalPlaysListEveryFinalWithLegalOrderedSteps() {
        val plays = BackgammonRules.legalPlays(BackgammonBoard.STARTING, WHITE, BackgammonDice(6, 1))
        assertTrue(plays.isNotEmpty())
        for (play in plays) {
            assertEquals(play.result, BackgammonRules.replay(BackgammonBoard.STARTING, WHITE, play.moves))
            var game = gameWith(BackgammonBoard.STARTING, WHITE, BackgammonDice(6, 1))
            for (move in play.moves) game = BackgammonRules.move(game, move)
            assertTrue(BackgammonRules.isTurnComplete(game))
        }
    }

    private fun checkerMove(from: Int, die: Int) =
        ge.yet.game.backgammon.domain.model.CheckerMove(WHITE, from, maxOf(0, from - die), die, hit = false)
}

/** A board from own-numbering slot maps; checkers not placed are borne off. */
internal fun board(white: Map<Int, Int>, black: Map<Int, Int>): BackgammonBoard {
    fun side(slots: Map<Int, Int>): List<Int> {
        val list = MutableList(BackgammonBoard.SLOTS) { 0 }
        for ((slot, count) in slots) list[slot] += count
        list[BackgammonBoard.OFF] += BackgammonBoard.CHECKERS - list.sum()
        return list
    }
    return BackgammonBoard(side(white), side(black))
}

internal fun gameWith(board: BackgammonBoard, side: ge.yet.game.backgammon.domain.model.BackgammonSide, dice: BackgammonDice?) =
    BackgammonGame(
        board = board,
        sideToMove = side,
        dice = dice,
        turnMoves = emptyList(),
        turnStart = board,
        rngState = BackgammonDiceRng.seed(7),
    )

class BackgammonRulesPropertyTest {
    /**
     * Over seeded random games, the boards reachable by playing legal single steps until the
     * turn is complete are exactly wildbg's legal final positions, and every step sequence
     * uses the same number of dice.
     */
    @Test
    fun perDieStepsReachExactlyTheWildbgFinals() {
        val random = kotlin.random.Random(20261118)
        var checkedTurns = 0
        repeat(6) { gameIndex ->
            var game = BackgammonRules.newGame(BackgammonDiceRng.seed(gameIndex.toLong()))
            while (!game.isOver && checkedTurns < 240) {
                if (!game.rolled) game = BackgammonRules.roll(game)
                val finals = BackgammonRules.legalPlays(game.board, game.sideToMove, game.dice!!).map { it.result }.toSet()
                val reached = HashSet<BackgammonBoard>()
                val lengths = HashSet<Int>()
                fun explore(state: BackgammonGame) {
                    val moves = BackgammonRules.legalMoves(state)
                    if (moves.isEmpty()) {
                        reached += state.board
                        lengths += state.turnMoves.size
                        return
                    }
                    for (move in moves.distinctBy { it.from to it.die }) explore(BackgammonRules.move(state, move))
                }
                explore(game)
                assertEquals(finals, reached, "turn $checkedTurns of game $gameIndex, dice ${game.dice}")
                assertEquals(1, lengths.size)
                assertEquals(BackgammonRules.playableDiceCount(game.board, game.sideToMove, game.dice!!), lengths.single())
                checkedTurns++
                // Continue with a random legal play.
                while (true) {
                    val moves = BackgammonRules.legalMoves(game)
                    if (moves.isEmpty() || game.isOver) break
                    game = BackgammonRules.move(game, moves[random.nextInt(moves.size)])
                }
                if (!game.isOver) game = BackgammonRules.done(game)
            }
        }
        assertTrue(checkedTurns > 100)
    }
}
