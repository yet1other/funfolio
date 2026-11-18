package ge.yet.game.backgammon.ai

import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonResult
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.engine.BackgammonDiceRng
import ge.yet.game.backgammon.engine.BackgammonRules

/** A seeded AI-vs-AI game driver, shared by the full-game test, the duels and the benchmark. */
internal object BackgammonSelfPlay {
    fun interface Player {
        fun play(game: BackgammonGame): BackgammonPlay
    }

    fun player(level: BackgammonAiLevel, search: BackgammonSearch): Player =
        Player { game -> search.choose(game, level, SearchBudget.Unlimited) }

    /**
     * Plays one game from [seed] to the end. With [validate], every checker move goes through
     * [BackgammonRules.move] (per-die legality, step by step); otherwise the play's board is taken as is.
     */
    fun playGame(
        seed: Long,
        white: Player,
        black: Player,
        validate: Boolean,
        onTurn: (BackgammonGame) -> Unit = {},
        maxTurns: Int = 3_000,
    ): BackgammonGame {
        var game = BackgammonRules.newGame(BackgammonDiceRng.seed(seed))
        var turns = 0
        while (!game.isOver) {
            check(turns++ < maxTurns) { "Game $seed did not end in $maxTurns turns" }
            if (!game.rolled) game = BackgammonRules.roll(game)
            onTurn(game)
            val player = if (game.sideToMove == BackgammonSide.WHITE) white else black
            val play = player.play(game)
            if (validate) {
                for (move in play.moves) game = BackgammonRules.move(game, move)
                check(game.board == play.result) { "Game $seed: the moves do not lead to the play's board" }
            } else {
                game = game.copy(board = play.result, turnMoves = play.moves, result = BackgammonRules.result(play.result))
            }
            if (!game.isOver) game = BackgammonRules.done(game)
        }
        return game
    }

    data class DuelResult(val games: Int, val firstWins: Int, val firstPoints: Int, val secondPoints: Int) {
        val firstWinRate: Double get() = firstWins.toDouble() / games
    }

    /** [games] seeded games, colours alternating; "first" is [first]. */
    fun duel(first: Player, second: Player, games: Int, seedBase: Long = 1_000): DuelResult {
        var wins = 0
        var firstPoints = 0
        var secondPoints = 0
        repeat(games) { index ->
            val firstIsWhite = index % 2 == 0
            val game = playGame(
                seed = seedBase + index / 2,
                white = if (firstIsWhite) first else second,
                black = if (firstIsWhite) second else first,
                validate = false,
            )
            val result: BackgammonResult = checkNotNull(game.result)
            val firstWon = (result.winner == BackgammonSide.WHITE) == firstIsWhite
            if (firstWon) {
                wins++
                firstPoints += result.points
            } else {
                secondPoints += result.points
            }
        }
        return DuelResult(games, wins, firstPoints, secondPoints)
    }
}
