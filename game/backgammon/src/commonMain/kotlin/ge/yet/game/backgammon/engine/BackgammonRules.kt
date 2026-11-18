package ge.yet.game.backgammon.engine

import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonResult
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.engine.wildbg.BgMove
import ge.yet.game.backgammon.engine.wildbg.Dice
import ge.yet.game.backgammon.engine.wildbg.GameResult
import ge.yet.game.backgammon.engine.wildbg.GameState
import ge.yet.game.backgammon.engine.wildbg.O_BAR
import ge.yet.game.backgammon.engine.wildbg.Position
import ge.yet.game.backgammon.engine.wildbg.X_BAR

/**
 * The only door to the ported wildbg engine (original code, not a port).
 *
 * wildbg sees only the side to move ("x", 24 → 1) and generates whole-roll final
 * positions. This adapter adds what the game needs on top:
 * - the absolute White/Black [BackgammonBoard] around wildbg's side-to-move [Position];
 * - per-die legality: one checker step is legal only if the remaining dice can still
 *   reach one of wildbg's legal final positions, so the both-dice, higher-die and
 *   doubles rules hold step by step without being coded twice;
 * - the opening roll, Roll / move / Undo / Done, resignation and the seeded dice.
 *
 * Every function is pure.
 */
internal object BackgammonRules {
    // ---- the absolute board around wildbg's side-to-move Position ----

    /** [board] as wildbg sees it when [mover] is to move: mover = x (24 → 1, bar 25), opponent = o. */
    fun toPosition(board: BackgammonBoard, mover: BackgammonSide): Position {
        val own = board.slots(mover)
        val opponent = board.slots(mover.opponent)
        val pips = IntArray(26)
        for (i in 1..X_BAR) pips[i] = own[i]
        // The opponent's own point n is the mover's point 25 - n; its bar (25) is wildbg's O_BAR (0).
        for (n in 1..24) if (opponent[n] > 0) pips[25 - n] = -opponent[n]
        pips[O_BAR] = -opponent[BackgammonBoard.BAR]
        return Position.tryFrom(pips).getOrThrow()
    }

    /** The inverse of [toPosition]: a wildbg position seen by [mover] back on the absolute board. */
    fun toBoard(position: Position, mover: BackgammonSide): BackgammonBoard {
        val own = MutableList(BackgammonBoard.SLOTS) { 0 }
        val opponent = MutableList(BackgammonBoard.SLOTS) { 0 }
        for (i in 1..X_BAR) own[i] = maxOf(position.pip(i), 0)
        own[BackgammonBoard.OFF] = position.xOff
        for (i in 1..24) opponent[25 - i] = maxOf(-position.pip(i), 0)
        opponent[BackgammonBoard.BAR] = -position.pip(O_BAR)
        opponent[BackgammonBoard.OFF] = position.oOff
        return if (mover == BackgammonSide.WHITE) BackgammonBoard(own, opponent) else BackgammonBoard(opponent, own)
    }

    fun toWildbgDice(dice: BackgammonDice): Dice = Dice.new(dice.first, dice.second)

    // ---- pure queries ----

    /** The pips [side] still has to travel: 167 for each side at the start. */
    fun pipCount(board: BackgammonBoard, side: BackgammonSide): Int {
        val slots = board.slots(side)
        var sum = 0
        for (i in 1..BackgammonBoard.BAR) sum += i * slots[i]
        return sum
    }

    /** Single, gammon or backgammon once [board] has a side with all 15 borne off; null while the game goes on. */
    fun result(board: BackgammonBoard): BackgammonResult? {
        for (side in BackgammonSide.entries) {
            if (board.off(side) != BackgammonBoard.CHECKERS) continue
            val state = toPosition(board, side).gameState() as? GameState.GameOver ?: continue
            val kind = when (state.result) {
                GameResult.WinNormal -> BackgammonWinKind.SINGLE
                GameResult.WinGammon -> BackgammonWinKind.GAMMON
                GameResult.WinBg -> BackgammonWinKind.BACKGAMMON
                else -> continue
            }
            return BackgammonResult(winner = side, kind = kind)
        }
        return null
    }

    /** How many dice of [dice] the side can play from [board] (0 means "No legal move"). */
    fun playableDiceCount(board: BackgammonBoard, side: BackgammonSide, dice: BackgammonDice): Int =
        TurnAnalysis(toPosition(board, side), dice).maxDice

    /**
     * Every distinct legal whole-turn play (wildbg's final positions), each with its
     * checker moves in a legal order. A roll without a legal move gives one empty play.
     */
    fun legalPlays(board: BackgammonBoard, side: BackgammonSide, dice: BackgammonDice): List<BackgammonPlay> {
        val start = toPosition(board, side)
        val analysis = TurnAnalysis(start, dice)
        return analysis.finals.map { final ->
            BackgammonPlay(moves = orderedMoves(analysis, side, final), result = toBoard(final, side))
        }
    }

    /**
     * The ways to finish the current turn from where it stands (after the moves already
     * played): one play per distinct final board, each with its remaining moves in order.
     * Empty when the turn is complete or the dice are not rolled.
     */
    fun remainingPlays(game: BackgammonGame): List<BackgammonPlay> {
        val dice = game.dice ?: return emptyList()
        if (game.isOver) return emptyList()
        val side = game.sideToMove
        val analysis = TurnAnalysis(toPosition(game.turnStart, side), dice)
        val plays = LinkedHashMap<Position, List<CheckerMove>>()
        val visited = HashSet<Pair<Position, List<Int>>>()
        fun explore(position: Position, remaining: List<Int>, moves: List<CheckerMove>) {
            if (!visited.add(position to remaining)) return
            val steps = analysis.legalSteps(position, remaining)
            if (steps.isEmpty()) {
                if (moves.isNotEmpty()) plays.getOrPut(position) { moves }
                return
            }
            for (step in steps) {
                val rest = remaining.toMutableList().also { it.remove(step.die) }
                explore(step.after, rest, moves + step.toMove(side, position))
            }
        }
        explore(toPosition(game.board, side), game.remainingDice.sorted(), emptyList())
        return plays.map { (final, moves) -> BackgammonPlay(moves, toBoard(final, side)) }
    }

    /** The legal next single checker moves of the side to move ("which die, which checker"). */
    fun legalMoves(game: BackgammonGame): List<CheckerMove> {
        val dice = game.dice ?: return emptyList()
        if (game.isOver) return emptyList()
        val analysis = TurnAnalysis(toPosition(game.turnStart, game.sideToMove), dice)
        val current = toPosition(game.board, game.sideToMove)
        return analysis.legalSteps(current, game.remainingDice.sorted())
            .map { step -> step.toMove(game.sideToMove, current) }
    }

    /** The legal moves of the checker on [from] (the mover's own numbering, 25 = bar). */
    fun legalMovesFrom(game: BackgammonGame, from: Int): List<CheckerMove> = legalMoves(game).filter { it.from == from }

    /** True once the side to move has rolled and has no die left to play: Done may end the turn. */
    fun isTurnComplete(game: BackgammonGame): Boolean =
        game.rolled && !game.isOver && legalMoves(game).isEmpty()

    /** True when the side has rolled and cannot play a single die ("No legal move"). */
    fun hasNoLegalMove(game: BackgammonGame): Boolean {
        val dice = game.dice ?: return false
        return !game.isOver && game.turnMoves.isEmpty() && playableDiceCount(game.turnStart, game.sideToMove, dice) == 0
    }

    // ---- turn flow ----

    /**
     * A new game from the dice generator's [rngState]: each side rolls one die, a tie
     * rolls again, and the higher die moves first using both dice.
     */
    fun newGame(rngState: Long): BackgammonGame {
        var state = rngState
        while (true) {
            val (white, afterWhite) = BackgammonDiceRng.nextDie(state)
            val (black, afterBlack) = BackgammonDiceRng.nextDie(afterWhite)
            state = afterBlack
            if (white == black) continue
            val first = if (white > black) BackgammonSide.WHITE else BackgammonSide.BLACK
            val dice = if (first == BackgammonSide.WHITE) BackgammonDice(white, black) else BackgammonDice(black, white)
            return BackgammonGame(
                board = BackgammonBoard.STARTING,
                sideToMove = first,
                dice = dice,
                turnMoves = emptyList(),
                turnStart = BackgammonBoard.STARTING,
                rngState = state,
                opening = true,
            )
        }
    }

    /** The side to move rolls its two dice. */
    fun roll(game: BackgammonGame): BackgammonGame {
        require(!game.isOver && !game.rolled) { "Roll only at the start of a turn" }
        val (first, second, next) = BackgammonDiceRng.nextRoll(game.rngState)
        return game.copy(dice = BackgammonDice(first, second), rngState = next, turnMoves = emptyList(), turnStart = game.board)
    }

    /** Plays one legal checker [move]; the game ends at once when the last checker is borne off. */
    fun move(game: BackgammonGame, move: CheckerMove): BackgammonGame {
        val legal = legalMoves(game).firstOrNull { it.from == move.from && it.die == move.die }
        requireNotNull(legal) { "Illegal move $move" }
        val position = toPosition(game.board, game.sideToMove)
        val next = checkNotNull(position.tryMoveSingleChecker(legal.from, legal.die))
        val board = toBoard(next, game.sideToMove)
        return game.copy(board = board, turnMoves = game.turnMoves + legal, result = result(board))
    }

    /** Takes back the last checker move of this turn; never after the game ended. */
    fun undo(game: BackgammonGame): BackgammonGame {
        require(!game.isOver && game.turnMoves.isNotEmpty()) { "Nothing to undo" }
        val kept = game.turnMoves.dropLast(1)
        return game.copy(board = replay(game.turnStart, game.sideToMove, kept), turnMoves = kept)
    }

    /** Ends the turn once every playable die is used (or none could be); the opponent rolls next. */
    fun done(game: BackgammonGame): BackgammonGame {
        require(isTurnComplete(game)) { "The turn is not complete" }
        return game.copy(
            sideToMove = game.sideToMove.opponent,
            dice = null,
            turnMoves = emptyList(),
            turnStart = game.board,
            opening = false,
        )
    }

    /** [loser] resigns: the opponent wins a single game. */
    fun resign(game: BackgammonGame, loser: BackgammonSide): BackgammonGame {
        require(!game.isOver) { "The game is over" }
        return game.copy(result = BackgammonResult(winner = loser.opponent, kind = BackgammonWinKind.SINGLE, resigned = true))
    }

    /** [start] with [moves] played in order (each must be legal on its own). */
    fun replay(start: BackgammonBoard, side: BackgammonSide, moves: List<CheckerMove>): BackgammonBoard {
        var position = toPosition(start, side)
        for (move in moves) {
            position = requireNotNull(position.tryMoveSingleChecker(move.from, move.die)) { "Cannot replay $move" }
        }
        return toBoard(position, side)
    }

    /** The board before [moves] were played: each move taken back in reverse order. */
    fun unplay(board: BackgammonBoard, side: BackgammonSide, moves: List<CheckerMove>): BackgammonBoard {
        val own = board.slots(side).toMutableList()
        val opponent = board.slots(side.opponent).toMutableList()
        for (move in moves.asReversed()) {
            require(own[move.to] > 0) { "Cannot take back $move" }
            own[move.to] -= 1
            own[move.from] += 1
            if (move.hit) {
                require(opponent[BackgammonBoard.BAR] > 0) { "Cannot take back the hit of $move" }
                opponent[BackgammonBoard.BAR] -= 1
                opponent[25 - move.to] += 1
            }
        }
        return if (side == BackgammonSide.WHITE) BackgammonBoard(own, opponent) else BackgammonBoard(opponent, own)
    }

    // ---- internals ----

    /** The moves from the analysis' start to [final], in an order where every step is legal. */
    private fun orderedMoves(analysis: TurnAnalysis, side: BackgammonSide, final: Position): List<CheckerMove> {
        if (final == analysis.start) return emptyList()
        // wildbg's BgMove gives the steps for animation; check them, and fall back to a search.
        val details = runCatching { BgMove.new(analysis.start, final, analysis.wildbgDice).details }.getOrDefault(emptyList())
        val fromBgMove = analysis.followSteps(details.map { it.from to (it.from - it.to) }, final)
        val path = fromBgMove ?: analysis.pathTo(final) ?: error("No legal path to a wildbg final position")
        var position = analysis.start
        return path.map { (from, die) ->
            val step = TurnAnalysis.Step(from, die, checkNotNull(position.tryMoveSingleChecker(from, die)))
            step.toMove(side, position).also { position = step.after }
        }
    }

    private fun TurnAnalysis.Step.toMove(side: BackgammonSide, before: Position): CheckerMove = CheckerMove(
        side = side,
        from = from,
        to = maxOf(0, from - die),
        die = die,
        hit = after.pip(O_BAR) < before.pip(O_BAR),
    )
}

/**
 * The legal plays of one roll from one start position, and the per-die legality
 * derived from them. [maxDice] is the number of dice every legal play uses.
 */
internal class TurnAnalysis(val start: Position, val dice: BackgammonDice) {
    val wildbgDice: Dice = BackgammonRules.toWildbgDice(dice)

    /** wildbg's legal final positions, back in the mover's view (wildbg returns them side-switched). */
    val finals: Set<Position> = start.allPositionsAfterMoving(wildbgDice).mapTo(LinkedHashSet()) { it.sidesSwitched() }

    private val allDice: List<Int> = dice.values.sorted()
    private val depthMemo = HashMap<Pair<Position, List<Int>>, Int>()
    private val completeMemo = HashMap<Pair<Position, List<Int>>, Boolean>()

    /** The most dice that can be played in sequence from [start]. */
    val maxDice: Int = depth(start, allDice)

    data class Step(val from: Int, val die: Int, val after: Position)

    /** The legal next steps from [current] with the dice [remaining] (sorted). */
    fun legalSteps(current: Position, remaining: List<Int>): List<Step> =
        candidateSteps(current, remaining).filter { canComplete(it.after, remaining.minusOne(it.die)) }

    /** Follows [steps] (from, die) from [start]; returns them when all are legal and they end at [final]. */
    fun followSteps(steps: List<Pair<Int, Int>>, final: Position): List<Pair<Int, Int>>? {
        if (steps.isEmpty()) return null
        var position = start
        var remaining = allDice
        for ((from, die) in steps) {
            if (die !in remaining) return null
            val step = legalSteps(position, remaining).firstOrNull { it.from == from && it.die == die } ?: return null
            position = step.after
            remaining = remaining.minusOne(die)
        }
        return if (position == final) steps else null
    }

    /** Any legal step sequence from [start] to [final]. */
    fun pathTo(final: Position): List<Pair<Int, Int>>? {
        fun search(position: Position, remaining: List<Int>): List<Pair<Int, Int>>? {
            if (stepsLeft(remaining) == 0) return if (position == final) emptyList() else null
            for (step in legalSteps(position, remaining)) {
                val rest = search(step.after, remaining.minusOne(step.die)) ?: continue
                return listOf(step.from to step.die) + rest
            }
            return null
        }
        return search(start, allDice)
    }

    private fun stepsLeft(remaining: List<Int>): Int = maxDice - (allDice.size - remaining.size)

    private fun canComplete(position: Position, remaining: List<Int>): Boolean {
        val left = stepsLeft(remaining)
        if (left < 0) return false
        if (left == 0) return position in finals
        val key = position to remaining
        completeMemo[key]?.let { return it }
        val result = candidateSteps(position, remaining).any { canComplete(it.after, remaining.minusOne(it.die)) }
        completeMemo[key] = result
        return result
    }

    private fun depth(position: Position, remaining: List<Int>): Int {
        if (remaining.isEmpty()) return 0
        val key = position to remaining
        depthMemo[key]?.let { return it }
        var best = 0
        for (step in candidateSteps(position, remaining)) {
            best = maxOf(best, 1 + depth(step.after, remaining.minusOne(step.die)))
            if (best == remaining.size) break
        }
        depthMemo[key] = best
        return best
    }

    private fun candidateSteps(position: Position, remaining: List<Int>): List<Step> {
        val steps = ArrayList<Step>()
        for (die in remaining.distinct()) {
            for (from in X_BAR downTo 1) {
                val after = position.tryMoveSingleChecker(from, die) ?: continue
                steps.add(Step(from, die, after))
            }
        }
        return steps
    }

    private fun List<Int>.minusOne(die: Int): List<Int> {
        val copy = toMutableList()
        copy.remove(die)
        return copy
    }
}
