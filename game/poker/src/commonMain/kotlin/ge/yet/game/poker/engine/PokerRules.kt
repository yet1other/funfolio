package ge.yet.game.poker.engine

import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.ActionOptions
import ge.yet.game.poker.domain.model.Card
import ge.yet.game.poker.domain.model.FoldStats
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.HandPlayer
import ge.yet.game.poker.domain.model.HandResult
import ge.yet.game.poker.domain.model.HandValue
import ge.yet.game.poker.domain.model.LedgerLine
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.model.PotShare
import ge.yet.game.poker.domain.model.Street
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.domain.model.TableSeat

/**
 * The rules of No-Limit Texas Hold'em (brief "Rules"): the only entry to the engine. Pure
 * functions over the immutable models; every step returns a new [PokerTable].
 *
 * A hand runs: [startHand] (button, blinds, deal) → [apply] for each action while
 * [HandPhase.BETTING] → [advance] at each [HandPhase.STREET_END] (the next street, or the
 * showdown after the river) → [HandPhase.COMPLETE].
 */
internal object PokerRules {
    const val SMALL_BLIND: Int = PokerSetup.SMALL_BLIND
    const val BIG_BLIND: Int = PokerSetup.BIG_BLIND

    // ---- the table ----

    /** A new table of [seats] seats with [stack] chips each; the first button is drawn from [seed]. */
    fun newTable(seats: Int, seed: Long, stack: Int = PokerSetup.STARTING_STACK): PokerTable {
        require(seats in PokerSetup.MIN_SEATS..PokerSetup.MAX_SEATS) { "seats $seats" }
        val (button, state) = PokerRng.nextInt(PokerRng.seed(seed), seats)
        return PokerTable(
            seats = List(seats) { TableSeat(stack) },
            button = button,
            rngState = state,
            handsPlayed = 0,
            hand = null,
            foldStats = List(seats) { FoldStats() },
        )
    }

    /** How the table ended for you once the last hand is complete: bust, won, or null to play on. */
    fun outcome(table: PokerTable): TableEnd? {
        val hand = table.hand
        if (hand != null && !hand.isComplete) return null
        return when {
            table.seats[PokerRecord.HUMAN].stack == 0 -> TableEnd.BUST
            table.seats.indices.none { it != PokerRecord.HUMAN && table.seats[it].stack > 0 } -> TableEnd.WON
            else -> null
        }
    }

    /**
     * Deals the next hand: seats with no chips leave the table, the button moves one seat
     * clockwise (the first hand keeps the drawn button), the blinds are posted (heads-up, the
     * button posts the small blind) and two hole cards go to each seat, one at a time clockwise
     * from the small blind. [deck] replaces the seeded shuffle (tests only).
     */
    fun startHand(table: PokerTable, deck: List<Card>? = null): PokerTable {
        require(table.hand?.isComplete ?: true) { "a hand is running" }
        val seats = table.seats.map { if (it.stack == 0) it.copy(out = true) else it }
        val active = seats.indices.filter { !seats[it].out }
        require(active.size >= 2) { "fewer than two seats with chips" }
        val button = if (table.handsPlayed == 0 && !seats[table.button].out) table.button else nextActive(seats, table.button)
        val smallBlind = if (active.size == 2) button else nextActive(seats, button)
        val bigBlind = nextActive(seats, smallBlind)

        val (handSeed, rngState) = PokerRng.nextLong(table.rngState)
        val cards = deck?.also { require(it.size == Card.DECK_SIZE && it.toSet().size == Card.DECK_SIZE) { "a deck of 52" } }
            ?: PokerRng.shuffle(Card.DECK, PokerRng.seed(handSeed)).first

        val order = dealOrder(seats, smallBlind)
        val holes = HashMap<Int, List<Card>>(order.size)
        order.forEachIndexed { index, seat -> holes[seat] = listOf(cards[index], cards[index + order.size]) }

        var players = seats.mapIndexed { index, seat ->
            HandPlayer(seat = index, inHand = !seat.out, hole = holes[index] ?: emptyList(), stack = seat.stack)
        }
        val history = ArrayList<HandEvent>()
        for ((seat, blind) in listOf(smallBlind to SMALL_BLIND, bigBlind to BIG_BLIND)) {
            val player = players[seat]
            val amount = minOf(blind, player.stack)
            players = players.replace(seat, player.copy(stack = player.stack - amount, streetBet = amount, committed = amount))
            history += HandEvent.Blind(seat, amount, big = seat == bigBlind && blind == BIG_BLIND, allIn = player.stack == amount)
        }
        var hand = PokerHand(
            number = table.handsPlayed + 1,
            seed = handSeed,
            deck = cards,
            button = button,
            smallBlind = smallBlind,
            bigBlind = bigBlind,
            players = players,
            board = emptyList(),
            street = Street.PREFLOP,
            phase = HandPhase.BETTING,
            toAct = null,
            // A short big blind still sets the full blind as the bet to call.
            currentBet = BIG_BLIND,
            lastRaiseSize = BIG_BLIND,
            lastAggressor = null,
            ledger = emptyList(),
            history = history,
        )
        // Before the flop the action starts left of the big blind (heads-up: the button).
        val first = nextToAct(hand, bigBlind)
        hand = if (first == null) closeStreet(hand) else hand.copy(toAct = first)
        return table.copy(seats = seats, button = button, rngState = rngState, handsPlayed = table.handsPlayed + 1, hand = hand)
    }

    /** The seats in dealing order: clockwise from [first] over the seats in the hand. */
    fun dealOrder(seats: List<TableSeat>, first: Int): List<Int> =
        (0 until seats.size).map { (first + it) % seats.size }.filter { !seats[it].out }

    // ---- actions ----

    /** What the seat to act may do; null when nobody is to act. */
    fun options(hand: PokerHand): ActionOptions? {
        if (hand.phase != HandPhase.BETTING) return null
        val seat = hand.toAct ?: return null
        val player = hand.players[seat]
        val owed = (hand.currentBet - player.streetBet).coerceAtLeast(0)
        val toCall = minOf(owed, player.stack)
        val maxRaiseTo = player.streetBet + player.stack
        // A seat that acted may raise again only when it faces a full raise since then.
        val reopened = !player.acted || hand.currentBet - player.actedAt >= hand.lastRaiseSize
        val someoneCanRespond = hand.players.any { it.seat != seat && it.canBet }
        val canRaise = maxRaiseTo > hand.currentBet && reopened && someoneCanRespond
        return ActionOptions(
            seat = seat,
            toCall = toCall,
            canCheck = owed == 0,
            canRaise = canRaise,
            minRaiseTo = minOf(hand.currentBet + hand.lastRaiseSize, maxRaiseTo),
            maxRaiseTo = maxRaiseTo,
            isBet = hand.currentBet == 0,
            currentBet = hand.currentBet,
            pot = hand.pot,
        )
    }

    fun isLegal(options: ActionOptions, action: PokerAction): Boolean = when (action) {
        PokerAction.Fold -> true
        PokerAction.Check -> options.canCheck
        PokerAction.Call -> !options.canCheck
        is PokerAction.RaiseTo -> options.canRaise && action.amount in options.minRaiseTo..options.maxRaiseTo
    }

    fun isLegal(table: PokerTable, action: PokerAction): Boolean {
        val options = table.hand?.let(::options) ?: return false
        return isLegal(options, action)
    }

    /** The seat to act makes [action]. Throws on an illegal action. */
    fun apply(table: PokerTable, action: PokerAction): PokerTable {
        val hand = requireNotNull(table.hand) { "no hand" }
        val options = requireNotNull(options(hand)) { "nobody to act" }
        require(isLegal(options, action)) { "illegal $action for $options" }
        val seat = options.seat
        val player = hand.players[seat]
        var players = hand.players
        var currentBet = hand.currentBet
        var lastRaiseSize = hand.lastRaiseSize
        var lastAggressor = hand.lastAggressor
        val event: HandEvent.Action
        when (action) {
            PokerAction.Fold -> {
                players = players.replace(seat, player.copy(folded = true, acted = true, actedAt = currentBet))
                event = HandEvent.Action(seat, hand.street, ActionKind.FOLD, 0, player.streetBet, allIn = false)
            }
            PokerAction.Check -> {
                players = players.replace(seat, player.copy(acted = true, actedAt = currentBet))
                event = HandEvent.Action(seat, hand.street, ActionKind.CHECK, 0, player.streetBet, allIn = false)
            }
            PokerAction.Call -> {
                val put = options.toCall
                val after = player.copy(stack = player.stack - put, streetBet = player.streetBet + put, committed = player.committed + put, acted = true, actedAt = currentBet)
                players = players.replace(seat, after)
                event = HandEvent.Action(seat, hand.street, ActionKind.CALL, put, after.streetBet, allIn = after.stack == 0)
            }
            is PokerAction.RaiseTo -> {
                val put = action.amount - player.streetBet
                val increment = action.amount - currentBet
                val full = increment >= lastRaiseSize
                val kind = if (currentBet == 0) ActionKind.BET else ActionKind.RAISE
                if (full) {
                    lastRaiseSize = increment
                    // A full bet or raise reopens the action for every other seat.
                    players = players.map { if (it.seat != seat) it.copy(acted = false) else it }
                }
                currentBet = action.amount
                lastAggressor = seat
                val after = player.copy(stack = player.stack - put, streetBet = action.amount, committed = player.committed + put, acted = true, actedAt = currentBet)
                players = players.replace(seat, after)
                event = HandEvent.Action(seat, hand.street, kind, put, action.amount, allIn = after.stack == 0)
            }
        }
        val stats = if (options.toCall > 0) {
            val old = table.foldStats[seat]
            table.foldStats.replace(seat, FoldStats(old.faced + 1, old.folded + if (action == PokerAction.Fold) 1 else 0))
        } else {
            table.foldStats
        }
        var next = hand.copy(
            players = players,
            currentBet = currentBet,
            lastRaiseSize = lastRaiseSize,
            lastAggressor = lastAggressor,
            history = hand.history + event,
        )
        next = when {
            players.count { it.live } == 1 -> complete(closeStreet(next).copy(phase = HandPhase.STREET_END), showdown = false)
            else -> {
                val toAct = nextToAct(next, seat)
                if (toAct == null) closeStreet(next) else next.copy(toAct = toAct)
            }
        }
        val updated = table.copy(hand = next, foldStats = stats)
        return if (next.isComplete) updated.withComplete(next) else updated
    }

    /**
     * After a street's betting: the next street (its board cards dealt, the action from the first
     * seat left of the button), or the showdown after the river. When fewer than two seats can
     * still bet, the streets are dealt without betting (each one stops at [HandPhase.STREET_END]).
     */
    fun advance(table: PokerTable): PokerTable {
        val hand = requireNotNull(table.hand) { "no hand" }
        require(hand.phase == HandPhase.STREET_END) { "the street is not over" }
        if (hand.street == Street.RIVER) {
            val done = complete(hand, showdown = true)
            return table.copy(hand = done).withComplete(done)
        }
        val street = Street.entries[hand.street.ordinal + 1]
        val dealt = hand.players.count { it.inHand } * 2
        val newCards = hand.deck.subList(dealt + hand.board.size, dealt + street.boardSize)
        var next = hand.copy(
            street = street,
            board = hand.board + newCards,
            phase = HandPhase.BETTING,
            toAct = null,
            currentBet = 0,
            lastRaiseSize = BIG_BLIND,
            lastAggressor = null,
            players = hand.players.map { it.copy(streetBet = 0, acted = false, actedAt = 0) },
            history = hand.history + HandEvent.Dealt(street, newCards),
        )
        val first = nextToAct(next, next.button)
        next = if (first == null) next.copy(phase = HandPhase.STREET_END) else next.copy(toAct = first)
        return table.copy(hand = next)
    }

    // ---- hands and pots ----

    /** The best hand of [cards] (2..7). */
    fun bestHand(cards: List<Card>): HandValue = PokerEvaluator.best(cards)

    /** The score of the best five of `codes[0 until count]` (5..7 card codes). */
    fun score(codes: IntArray, count: Int = codes.size): Int = PokerEvaluator.score(codes, count)

    /** The pots now: the main pot first, then the side pots. */
    fun pots(hand: PokerHand): List<Pot> = PokerPots.build(hand.players)

    /** The seat's best hand with the board so far, or null for a seat not in the hand. */
    fun handOf(hand: PokerHand, seat: Int): HandValue? {
        val player = hand.players[seat]
        if (!player.inHand || player.hole.isEmpty()) return null
        return bestHand(player.hole + hand.board)
    }

    // ---- raise sizes ----

    /** "Raise to" for a raise panel preset. */
    fun raisePreset(options: ActionOptions, preset: RaisePreset): Int = PokerSizing.preset(options, preset)

    /** "Raise to" for a raise of [fraction] of the pot after the call, in the legal range. */
    fun potFraction(options: ActionOptions, fraction: Float): Int = PokerSizing.potFraction(options, fraction)

    /** The raise slider's stops: the minimum, every big blind above it, the presets and all-in. */
    fun raiseSteps(options: ActionOptions): List<Int> = PokerSizing.steps(options)

    /** The slider stop nearest to [value]. */
    fun snapRaise(options: ActionOptions, value: Int): Int = PokerSizing.snap(options, value)

    /** [amount] rounded to a multiple of 10 inside the legal range. */
    fun roundRaise(options: ActionOptions, amount: Int): Int = PokerSizing.round(options, amount)

    // ---- internals ----

    /** The next seat clockwise after [from] that must act on this street, or null when the round is over. */
    private fun nextToAct(hand: PokerHand, from: Int): Int? {
        val canBet = hand.players.count { it.canBet }
        val size = hand.players.size
        for (step in 1..size) {
            val player = hand.players[(from + step) % size]
            if (needsToAct(player, hand.currentBet, canBet)) return player.seat
        }
        return null
    }

    private fun needsToAct(player: HandPlayer, currentBet: Int, canBet: Int): Boolean =
        player.canBet && (player.streetBet < currentBet || (!player.acted && canBet >= 2))

    /**
     * Ends the street's betting: an uncalled bet goes back to its seat, the street's bets go into
     * a new ledger line, and the hand waits at [HandPhase.STREET_END].
     */
    private fun closeStreet(hand: PokerHand): PokerHand {
        var players = hand.players
        val history = hand.history.toMutableList()
        val sorted = players.filter { it.inHand }.sortedByDescending { it.streetBet }
        val top = sorted[0]
        val second = sorted.getOrNull(1)?.streetBet ?: 0
        if (top.streetBet > second) {
            val back = top.streetBet - second
            players = players.replace(top.seat, top.copy(stack = top.stack + back, streetBet = second, committed = top.committed - back))
            history += HandEvent.Returned(top.seat, hand.street, back)
        }
        val line = LedgerLine(hand.street, players.sumOf { it.streetBet })
        return hand.copy(
            players = players.map { it.copy(streetBet = 0) },
            ledger = hand.ledger + line,
            history = history,
            phase = HandPhase.STREET_END,
            toAct = null,
        )
    }

    /** Awards the pots: at a showdown by the best hands, otherwise all to the one live seat. */
    private fun complete(hand: PokerHand, showdown: Boolean): PokerHand {
        val players = hand.players
        val size = players.size
        val live = players.filter { it.live }.map { it.seat }
        val values: Map<Int, HandValue> = if (showdown) live.associateWith { bestHand(players[it].hole + hand.board) } else emptyMap()
        val winnings = IntArray(size)
        val shares = PokerPots.build(players).map { pot ->
            val winners = if (showdown) {
                val best = pot.eligible.maxOf { values.getValue(it).score }
                pot.eligible.filter { values.getValue(it).score == best }
            } else {
                pot.eligible
            }
            val split = PokerPots.split(pot.amount, winners, hand.button, size)
            winners.forEachIndexed { index, seat -> winnings[seat] += split[index] }
            PotShare(pot.amount, pot.eligible, winners, split)
        }
        val returned = IntArray(size)
        hand.history.filterIsInstance<HandEvent.Returned>().forEach { returned[it.seat] += it.amount }
        val showOrder = if (showdown) showOrder(hand, live) else emptyList()
        return hand.copy(
            phase = HandPhase.COMPLETE,
            toAct = null,
            result = HandResult(
                showdown = showdown,
                pots = shares,
                showOrder = showOrder,
                values = values,
                winnings = winnings.toList(),
                returned = returned.toList(),
            ),
        )
    }

    /**
     * The last aggressor on the river shows first; with no bet on the river, the first live seat
     * left of the button. Then clockwise.
     */
    private fun showOrder(hand: PokerHand, live: List<Int>): List<Int> {
        val size = hand.players.size
        val aggressor = hand.lastAggressor?.takeIf { hand.street == Street.RIVER && it in live }
        val first = aggressor ?: (1..size).map { (hand.button + it) % size }.first { it in live }
        return (0 until size).map { (first + it) % size }.filter { it in live }
    }

    /** The table after [hand] is complete: each seat's stack is what it has behind plus what it won. */
    private fun PokerTable.withComplete(hand: PokerHand): PokerTable {
        val result = requireNotNull(hand.result)
        return copy(
            hand = hand,
            seats = seats.mapIndexed { index, seat ->
                val player = hand.players[index]
                if (player.inHand) seat.copy(stack = player.stack + result.winnings[index]) else seat
            },
        )
    }

    private fun nextActive(seats: List<TableSeat>, from: Int): Int {
        for (step in 1..seats.size) {
            val seat = (from + step) % seats.size
            if (!seats[seat].out) return seat
        }
        error("no seat in play")
    }

    private fun <T> List<T>.replace(index: Int, value: T): List<T> = toMutableList().also { it[index] = value }
}
