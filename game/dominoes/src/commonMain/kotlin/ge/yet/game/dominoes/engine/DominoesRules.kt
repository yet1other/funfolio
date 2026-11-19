package ge.yet.game.dominoes.engine

import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.LineOfPlay
import ge.yet.game.dominoes.domain.model.MatchResult
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.RoundResult
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.model.pipCount

/**
 * The only entry to the rules: pure functions over the immutable models in `domain/model`.
 * The game-specific parts come from a [RuleSet] ([DrawGame] by default); end matching, the
 * draw-or-pass turn and the block check are common to every domino game here.
 */
internal object DominoesRules {
    const val MIN_PLAYERS: Int = 2
    const val MAX_PLAYERS: Int = 4

    /** A new match: round 1 dealt from [seed] (the same seed always deals the same match). */
    fun newMatch(playerCount: Int, seed: Long, rules: RuleSet = DrawGame): DominoesMatch {
        require(playerCount in MIN_PLAYERS..MAX_PLAYERS) { "players $playerCount" }
        val (round, state) = deal(number = 1, leader = null, playerCount = playerCount, rngState = DominoesRng.seed(seed), rules = rules)
        return DominoesMatch(playerCount, List(playerCount) { 0 }, round, state, rules.target)
    }

    /** The next round after a finished one; the previous winner leads (after a tied block, the leader's next seat). */
    fun nextRound(match: DominoesMatch, rules: RuleSet = DrawGame): DominoesMatch {
        require(match.round.isOver && !match.isOver) { "the round is not over, or the match is" }
        val leader = rules.nextLeader(match.round)
        val (round, state) = deal(match.round.number + 1, leader, match.playerCount, match.rngState, rules)
        return match.copy(round = round, rngState = state)
    }

    /**
     * Shuffles the set and deals [RuleSet.handSize] tiles to each seat in seat order; the rest
     * is the boneyard in shuffled order. Round 1 ([leader] null) uses [RuleSet.openingLead].
     */
    fun deal(number: Int, leader: Int?, playerCount: Int, rngState: Long, rules: RuleSet = DrawGame): Pair<DominoesRound, Long> {
        val (shuffled, next) = DominoesRng.shuffle(Tile.DoubleSix, rngState)
        val size = rules.handSize(playerCount)
        val hands = List(playerCount) { seat -> shuffled.subList(seat * size, (seat + 1) * size).toList() }
        val boneyard = shuffled.drop(playerCount * size)
        val (seat, required) = if (leader == null) rules.openingLead(hands) else leader to null
        val round = DominoesRound(
            number = number,
            leader = seat,
            hands = hands,
            boneyard = boneyard,
            line = LineOfPlay.EMPTY,
            toAct = seat,
            voids = List(playerCount) { emptySet() },
            requiredLead = required,
        )
        return round to next
    }

    // ---- legality ----

    /** Every legal play from [hand] on [line]. On an empty line a play is listed once, at [LineEnd.RIGHT]. */
    fun legalPlays(hand: List<Tile>, line: LineOfPlay, requiredLead: Tile? = null): List<DominoesMove.Play> {
        if (line.isEmpty) {
            val leads = if (requiredLead != null) hand.filter { it == requiredLead } else hand
            return leads.map { DominoesMove.Play(it, LineEnd.RIGHT) }
        }
        val left = line.leftEnd!!
        val right = line.rightEnd!!
        val plays = ArrayList<DominoesMove.Play>(hand.size * 2)
        for (tile in hand) {
            if (tile.has(left)) plays += DominoesMove.Play(tile, LineEnd.LEFT)
            if (tile.has(right)) plays += DominoesMove.Play(tile, LineEnd.RIGHT)
        }
        return plays
    }

    fun legalPlays(round: DominoesRound, seat: Int = round.toAct): List<DominoesMove.Play> {
        if (round.isOver) return emptyList()
        return legalPlays(round.hands[seat], round.line, round.requiredLead.takeIf { seat == round.toAct })
    }

    /** The ends where [tile] may go now for the seat to act; empty when it is not playable. */
    fun legalEnds(round: DominoesRound, tile: Tile): List<LineEnd> =
        legalPlays(round).filter { it.tile == tile }.map { it.end }

    fun canPlay(round: DominoesRound, seat: Int = round.toAct): Boolean {
        if (round.isOver) return false
        val hand = round.hands[seat]
        if (round.line.isEmpty) return hand.isNotEmpty()
        val left = round.line.leftEnd!!
        val right = round.line.rightEnd!!
        return hand.any { it.has(left) || it.has(right) }
    }

    /** The seat to act cannot play and may draw one tile. */
    fun canDraw(round: DominoesRound, rules: RuleSet = DrawGame): Boolean =
        !round.isOver && rules.drawsFromBoneyard && round.boneyard.isNotEmpty() && !canPlay(round)

    /** The seat to act cannot play and has nothing to draw. */
    fun canPass(round: DominoesRound, rules: RuleSet = DrawGame): Boolean =
        !round.isOver && !canPlay(round) && (round.boneyard.isEmpty() || !rules.drawsFromBoneyard)

    fun isLegal(round: DominoesRound, move: DominoesMove, rules: RuleSet = DrawGame): Boolean = when (move) {
        is DominoesMove.Play -> legalPlays(round).any { it.tile == move.tile && (round.line.isEmpty || it.end == move.end) }
        DominoesMove.Draw -> canDraw(round, rules)
        DominoesMove.Pass -> canPass(round, rules)
    }

    /** No seat can play and nothing can be drawn. */
    fun isBlocked(round: DominoesRound, rules: RuleSet = DrawGame): Boolean {
        if (rules.drawsFromBoneyard && round.boneyard.isNotEmpty()) return false
        if (round.line.isEmpty) return false
        return (0 until round.playerCount).none { canPlay(round, it) }
    }

    // ---- turns ----

    /** The round after the seat to act makes [move]; throws [IllegalArgumentException] if it is not legal. */
    fun play(round: DominoesRound, move: DominoesMove, rules: RuleSet = DrawGame): DominoesRound {
        require(!round.isOver) { "the round is over" }
        require(isLegal(round, move, rules)) { "illegal $move" }
        val seat = round.toAct
        return when (move) {
            is DominoesMove.Play -> {
                val hand = round.hands[seat] - move.tile
                val hands = round.hands.replace(seat, hand)
                val line = round.line.place(move.tile, seat, move.end)
                if (hand.isEmpty()) {
                    val points = rules.dominoPoints(hands, seat)
                    val result = RoundResult(RoundEndKind.DOMINO, seat, points, hands.map { it.pipCount() })
                    round.copy(hands = hands, line = line, passesInRow = 0, requiredLead = null, result = result)
                } else {
                    round.copy(
                        hands = hands,
                        line = line,
                        toAct = round.nextSeat(seat),
                        passesInRow = 0,
                        requiredLead = null,
                    ).blockedOrSelf(rules)
                }
            }
            DominoesMove.Draw -> {
                val tile = round.boneyard.first()
                // The seat could not play the open ends; any earlier knowledge is lost with the unseen tile.
                val voids = round.voids.replace(seat, openEnds(round.line))
                round.copy(
                    hands = round.hands.replace(seat, round.hands[seat] + tile),
                    boneyard = round.boneyard.drop(1),
                    voids = voids,
                    passesInRow = 0,
                ).blockedOrSelf(rules)
            }
            DominoesMove.Pass -> round.copy(
                voids = round.voids.replace(seat, round.voids[seat] + openEnds(round.line)),
                toAct = round.nextSeat(seat),
                passesInRow = round.passesInRow + 1,
            ).blockedOrSelf(rules)
        }
    }

    /** The match after the seat to act makes [move]: a finished round adds its points and may end the match. */
    fun apply(match: DominoesMatch, move: DominoesMove, rules: RuleSet = DrawGame): DominoesMatch {
        require(!match.isOver) { "the match is over" }
        val round = play(match.round, move, rules)
        val result = round.result ?: return match.copy(round = round)
        val scores = result.winner?.let { match.scores.replace(it, match.scores[it] + result.points) } ?: match.scores
        val winner = rules.matchWinner(scores)
        return match.copy(round = round, scores = scores, result = winner?.let { MatchResult(it, scores) })
    }

    fun pipCount(hand: List<Tile>): Int = hand.pipCount()

    private fun DominoesRound.blockedOrSelf(rules: RuleSet): DominoesRound =
        if (isBlocked(this, rules)) copy(result = rules.blockResult(hands)) else this

    private fun openEnds(line: LineOfPlay): Set<Int> = setOfNotNull(line.leftEnd, line.rightEnd)

    private fun <T> List<T>.replace(index: Int, value: T): List<T> = toMutableList().also { it[index] = value }
}
