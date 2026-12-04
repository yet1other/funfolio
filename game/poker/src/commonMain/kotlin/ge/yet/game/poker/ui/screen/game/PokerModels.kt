package ge.yet.game.poker.ui.screen.game

import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStore.Note
import ge.yet.game.poker.component.game.store.PokerStore.State
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.PokerHand
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.engine.PokerRules
import ge.yet.game.poker.engine.RaisePreset
import ge.yet.game.poker.generated.resources.MR
import ge.yet.game.poker.generated.resources.poker_announce_hand
import ge.yet.game.poker.generated.resources.poker_announce_street
import ge.yet.game.poker.generated.resources.poker_bet
import ge.yet.game.poker.generated.resources.poker_bet_amount
import ge.yet.game.poker.generated.resources.poker_bet_title
import ge.yet.game.poker.generated.resources.poker_call
import ge.yet.game.poker.generated.resources.poker_check
import ge.yet.game.poker.generated.resources.poker_chips_count
import ge.yet.game.poker.generated.resources.poker_community_card
import ge.yet.game.poker.generated.resources.poker_community_empty
import ge.yet.game.poker.generated.resources.poker_fold
import ge.yet.game.poker.generated.resources.poker_hide_hand
import ge.yet.game.poker.generated.resources.poker_ledger_blinds
import ge.yet.game.poker.generated.resources.poker_main_pot
import ge.yet.game.poker.generated.resources.poker_note_checked_to_you
import ge.yet.game.poker.generated.resources.poker_note_corrupt
import ge.yet.game.poker.generated.resources.poker_note_max_raise
import ge.yet.game.poker.generated.resources.poker_note_min_raise
import ge.yet.game.poker.generated.resources.poker_note_split
import ge.yet.game.poker.generated.resources.poker_note_street
import ge.yet.game.poker.generated.resources.poker_note_thinking
import ge.yet.game.poker.generated.resources.poker_note_wins
import ge.yet.game.poker.generated.resources.poker_note_you_win
import ge.yet.game.poker.generated.resources.poker_note_your_hand
import ge.yet.game.poker.generated.resources.poker_note_your_turn
import ge.yet.game.poker.generated.resources.poker_out_of_chips
import ge.yet.game.poker.generated.resources.poker_pill_all_in
import ge.yet.game.poker.generated.resources.poker_pill_bb
import ge.yet.game.poker.generated.resources.poker_pill_bet
import ge.yet.game.poker.generated.resources.poker_pill_call
import ge.yet.game.poker.generated.resources.poker_pill_check
import ge.yet.game.poker.generated.resources.poker_pill_fold
import ge.yet.game.poker.generated.resources.poker_pill_out
import ge.yet.game.poker.generated.resources.poker_pill_raise
import ge.yet.game.poker.generated.resources.poker_pill_sb
import ge.yet.game.poker.generated.resources.poker_popup_table_won
import ge.yet.game.poker.generated.resources.poker_popup_win
import ge.yet.game.poker.generated.resources.poker_popup_win_hand
import ge.yet.game.poker.generated.resources.poker_pot
import ge.yet.game.poker.generated.resources.poker_pot_line
import ge.yet.game.poker.generated.resources.poker_pot_node
import ge.yet.game.poker.generated.resources.poker_preset_all_in
import ge.yet.game.poker.generated.resources.poker_preset_half_pot
import ge.yet.game.poker.generated.resources.poker_preset_min
import ge.yet.game.poker.generated.resources.poker_preset_pot
import ge.yet.game.poker.generated.resources.poker_raise
import ge.yet.game.poker.generated.resources.poker_raise_of
import ge.yet.game.poker.generated.resources.poker_raise_to
import ge.yet.game.poker.generated.resources.poker_raise_to_title
import ge.yet.game.poker.generated.resources.poker_seat_you_lower
import ge.yet.game.poker.generated.resources.poker_show_hand
import ge.yet.game.poker.generated.resources.poker_shown_line
import ge.yet.game.poker.generated.resources.poker_side_pot
import ge.yet.game.poker.generated.resources.poker_side_pot_node
import ge.yet.game.poker.generated.resources.poker_slider_add
import ge.yet.game.poker.generated.resources.poker_slider_node
import ge.yet.game.poker.generated.resources.poker_slider_subtract
import ge.yet.game.poker.generated.resources.poker_state_all_in
import ge.yet.game.poker.generated.resources.poker_state_bet
import ge.yet.game.poker.generated.resources.poker_state_big_blind
import ge.yet.game.poker.generated.resources.poker_state_called
import ge.yet.game.poker.generated.resources.poker_state_checked
import ge.yet.game.poker.generated.resources.poker_state_dealer
import ge.yet.game.poker.generated.resources.poker_state_folded
import ge.yet.game.poker.generated.resources.poker_state_out
import ge.yet.game.poker.generated.resources.poker_state_raised
import ge.yet.game.poker.generated.resources.poker_state_shows
import ge.yet.game.poker.generated.resources.poker_state_small_blind
import ge.yet.game.poker.generated.resources.poker_state_thinking
import ge.yet.game.poker.generated.resources.poker_state_to_act
import ge.yet.game.poker.generated.resources.poker_dealer_mark
import ge.yet.game.poker.generated.resources.poker_thinking
import ge.yet.game.poker.generated.resources.poker_you_to_act
import ge.yet.game.poker.generated.resources.poker_your_card
import ge.yet.game.poker.generated.resources.poker_your_card_empty
import ge.yet.game.poker.generated.resources.poker_seat_you
import ge.yet.game.poker.ui.board.CommunityModel
import ge.yet.game.poker.ui.board.EffectLabels
import ge.yet.game.poker.ui.board.HoleModel
import ge.yet.game.poker.ui.board.LedgerModel
import ge.yet.game.poker.ui.board.SeatPlateModel
import ge.yet.game.poker.ui.board.Status
import ge.yet.game.poker.ui.board.WinLabel
import ge.yet.game.poker.ui.board.YourPlateModel
import ge.yet.game.poker.ui.board.blindSeat
import ge.yet.game.poker.ui.board.ledgerEntries
import ge.yet.game.poker.ui.board.ledgerPots
import ge.yet.game.poker.ui.board.madeCards
import ge.yet.game.poker.ui.board.statusOf
import ge.yet.game.poker.ui.board.winningCards
import ge.yet.game.poker.ui.common.actionText
import ge.yet.game.poker.ui.common.cardName
import ge.yet.game.poker.ui.common.categoryName
import ge.yet.game.poker.ui.common.chipsText
import ge.yet.game.poker.ui.common.handName
import ge.yet.game.poker.ui.common.namesText
import ge.yet.game.poker.ui.common.plateHandName
import ge.yet.game.poker.ui.common.seatName
import ge.yet.game.poker.ui.common.streetName

/** The status pill's words: "SB 10", "BB 20", "Call 40", "Raise 120", "Check", "Fold", "All-in", "Out". */
@Composable
internal fun statusText(status: Status): String = when (status) {
    is Status.SmallBlind -> stringResource(MR.strings.poker_pill_sb, chipsText(status.amount))
    is Status.BigBlind -> stringResource(MR.strings.poker_pill_bb, chipsText(status.amount))
    Status.Check -> stringResource(MR.strings.poker_pill_check)
    is Status.Call -> stringResource(MR.strings.poker_pill_call, chipsText(status.betTo))
    is Status.Bet -> stringResource(MR.strings.poker_pill_bet, chipsText(status.betTo))
    is Status.Raise -> stringResource(MR.strings.poker_pill_raise, chipsText(status.betTo))
    is Status.AllIn -> stringResource(MR.strings.poker_pill_all_in)
    Status.Fold -> stringResource(MR.strings.poker_pill_fold)
    Status.Out -> stringResource(MR.strings.poker_pill_out)
}

/** What a seat did on this street, for its description: "raised to 120", "checked". */
@Composable
private fun statusState(status: Status?): String? = when (status) {
    is Status.SmallBlind -> null
    is Status.BigBlind -> null
    Status.Check -> stringResource(MR.strings.poker_state_checked)
    is Status.Call -> stringResource(MR.strings.poker_state_called, chipsText(status.betTo))
    is Status.Bet -> stringResource(MR.strings.poker_state_bet, chipsText(status.betTo))
    is Status.Raise -> stringResource(MR.strings.poker_state_raised, chipsText(status.betTo))
    is Status.AllIn -> stringResource(MR.strings.poker_state_all_in)
    Status.Fold, Status.Out, null -> null
}

/** "small blind", "big blind" or "dealer" for [seat]. */
@Composable
private fun positionState(hand: PokerHand?, button: Int, seat: Int): String? = when {
    hand != null && blindSeat(hand, big = true) == seat -> stringResource(MR.strings.poker_state_big_blind)
    hand != null && blindSeat(hand, big = false) == seat -> stringResource(MR.strings.poker_state_small_blind)
    button == seat -> stringResource(MR.strings.poker_state_dealer)
    else -> null
}

/** Each AI seat's plate: "Kip, 980 chips, big blind, raised to 120, to act" / "Mo, folded" / "Ada, thinking". */
@Composable
internal fun seatPlates(state: State, record: PokerRecord): Map<Int, SeatPlateModel> {
    val hand = record.hand
    val result = hand?.result
    val button = hand?.button ?: record.table.button
    val winning = hand?.let(::winningCards).orEmpty()
    val lastActor = state.lastActor
    val dealerLabel = stringResource(MR.strings.poker_dealer_mark)
    val thinkingLabel = stringResource(MR.strings.poker_thinking)
    return (1 until record.setup.seats).associateWith { seat ->
        val name = stringResource(seatName(seat))
        val player = hand?.players?.getOrNull(seat)
        val tableSeat = record.table.seats[seat]
        val out = tableSeat.out || player?.inHand == false
        val stack = player?.stack ?: tableSeat.stack
        val status = if (out) Status.Out else hand?.let { statusOf(it, seat) }
        val folded = player?.folded == true
        val showsCards = result != null && result.showdown && seat in result.showOrder && player != null && player.hole.isNotEmpty()
        val shown = if (showsCards) player!!.hole else null
        val value = result?.values?.get(seat)
        val shownLine = if (shown != null && value != null) stringResource(MR.strings.poker_shown_line, name, categoryName(value.category)) else null
        val acting = !state.preview && hand != null && !hand.isComplete && hand.toAct == seat
        val thinking = state.thinking?.takeIf { it.seat == seat }
        val chips = pluralStringResource(MR.plurals.poker_chips_count, stack, stack)
        val description = when {
            out -> listOf(name, stringResource(MR.strings.poker_state_out))
            folded -> listOf(name, stringResource(MR.strings.poker_state_folded))
            thinking != null -> listOf(name, stringResource(MR.strings.poker_state_thinking))
            shown != null -> listOfNotNull(
                name,
                stringResource(MR.strings.poker_state_shows, cardName(shown[0]), cardName(shown.getOrElse(1) { shown[0] })),
                value?.let { categoryName(it.category) },
            )
            else -> listOfNotNull(
                name,
                chips,
                positionState(hand, button, seat),
                statusState(status),
                if (acting) stringResource(MR.strings.poker_state_to_act) else null,
            )
        }.joinToString(", ")
        SeatPlateModel(
            seat = seat,
            name = name,
            stack = stack,
            status = status?.let { statusText(it) },
            tinted = lastActor == seat && status != null && status !is Status.Out,
            folded = folded && !out,
            backs = !out && !folded && player != null && player.hole.isNotEmpty(),
            acting = acting,
            thinking = thinking,
            thinkingLabel = thinkingLabel,
            dealer = button == seat,
            dealerLabel = dealerLabel,
            shown = shown,
            shownLine = shownLine,
            winning = winning,
            description = description,
        )
    }
}

/** Your plate: "You · to act", the stack and the live hand name ("Pair of sevens"). */
@Composable
internal fun yourPlate(state: State, record: PokerRecord): YourPlateModel {
    val hand = record.hand
    val button = hand?.button ?: record.table.button
    val acting = state.humanToAct && !state.dealing
    val stack = record.humanStack
    val live = state.liveHand?.takeIf { (hand?.board?.size ?: 0) >= 3 || it.category == HandCategory.PAIR }
    val liveName = live?.let { plateHandName(it) }
    val you = stringResource(MR.strings.poker_seat_you)
    val description = listOfNotNull(
        you,
        pluralStringResource(MR.plurals.poker_chips_count, stack, stack),
        positionState(hand, button, PokerRecord.HUMAN),
        hand?.let { statusState(statusOf(it, PokerRecord.HUMAN)) },
        if (acting) stringResource(MR.strings.poker_state_to_act) else null,
        liveName,
    ).joinToString(", ")
    return YourPlateModel(
        title = if (acting) stringResource(MR.strings.poker_you_to_act) else you,
        stack = stack,
        handName = liveName,
        acting = acting,
        dealer = button == PokerRecord.HUMAN,
        dealerLabel = stringResource(MR.strings.poker_dealer_mark),
        description = description,
    )
}

/** "you" in a list of names ("Kip and you"). */
@Composable
private fun seatInList(seat: Int): String =
    if (seat == PokerRecord.HUMAN) stringResource(MR.strings.poker_seat_you_lower) else stringResource(seatName(seat))

/** The ledger: "POT", a ruled line per finished street, the total; "Pot 340: preflop 60, flop 120. Side pot 120, Kip and you". */
@Composable
internal fun ledgerModel(record: PokerRecord): Pair<LedgerModel, List<PotLine>> {
    val hand = record.hand
    val entries = hand?.let(::ledgerEntries).orEmpty()
    val lines = entries.map { entry ->
        val label = entry.street?.let { stringResource(streetName(it)) } ?: stringResource(MR.strings.poker_ledger_blinds)
        label to chipsText(entry.amount)
    }
    val total = entries.sumOf { it.amount }
    val pots = hand?.let(::ledgerPots).orEmpty().filter { it.amount > 0 }
    val spoken = lines.map { (label, amount) -> stringResource(MR.strings.poker_pot_line, label.lowercase(), amount) }.joinToString(", ")
    val sides = pots.drop(1).map { pot ->
        stringResource(MR.strings.poker_side_pot_node, chipsText(pot.amount), namesText(pot.eligible.map { seatInList(it) }))
    }
    val description = buildString {
        append(stringResource(MR.strings.poker_pot_node, chipsText(total), spoken).trimEnd(':', ' '))
        sides.forEach { append(". ").append(it) }
    }
    val potLines = pots.mapIndexed { index, pot ->
        val label = if (index == 0) stringResource(MR.strings.poker_main_pot, chipsText(pot.amount)) else stringResource(MR.strings.poker_side_pot, chipsText(pot.amount))
        PotLine(label, pot.eligible, "$label, ${namesText(pot.eligible.map { seatInList(it) })}")
    }
    val model = LedgerModel(
        title = stringResource(MR.strings.poker_pot),
        lines = lines,
        total = chipsText(total),
        sideMarks = if (pots.size == 2) pots[1].eligible else emptyList(),
        tappable = pots.size > 2,
        description = description,
    )
    return model to potLines
}

/** The five community places: "Community card 3, king of diamonds" / "Community card 4, not dealt". */
@Composable
internal fun communityModel(state: State, record: PokerRecord): CommunityModel {
    val hand = record.hand
    val board = hand?.board.orEmpty()
    val descriptions = (0 until 5).map { index ->
        val card = board.getOrNull(index)
        if (card != null) stringResource(MR.strings.poker_community_card, index + 1, cardName(card)) else stringResource(MR.strings.poker_community_empty, index + 1)
    }
    val live = state.liveHand.takeIf { state.liveHandShown }
    return CommunityModel(
        cards = board,
        descriptions = descriptions,
        lifted = hand?.let(::winningCards).orEmpty(),
        underlined = live?.let(::madeCards)?.filter { it in board }?.toSet().orEmpty(),
    )
}

/** Your hole cards: "Your card, 7 of hearts". */
@Composable
internal fun holeModel(state: State, record: PokerRecord, enabled: Boolean): HoleModel {
    val hand = record.hand
    val player = hand?.players?.getOrNull(PokerRecord.HUMAN)
    val cards = if (player != null && player.inHand) player.hole else emptyList()
    val descriptions = (0..1).map { index ->
        cards.getOrNull(index)?.let { stringResource(MR.strings.poker_your_card, cardName(it)) } ?: stringResource(MR.strings.poker_your_card_empty)
    }
    val underlined = buildSet {
        if (state.liveHandShown) state.liveHand?.let(::madeCards)?.filter { it in cards }?.let(::addAll)
        val result = hand?.result
        if (hand != null && result != null && result.showdown && result.winnings.getOrElse(PokerRecord.HUMAN) { 0 } > 0) {
            addAll(winningCards(hand).filter { it in cards })
        }
    }
    // A tap lifts both hole cards and underlines the cards that make the hand (the canvas "select").
    val lifted = if (state.liveHandShown) cards.toSet() + underlined else underlined
    return HoleModel(
        cards = cards,
        descriptions = descriptions,
        lifted = lifted,
        underlined = underlined,
        actionLabel = stringResource(if (state.liveHandShown) MR.strings.poker_hide_hand else MR.strings.poker_show_hand),
        enabled = enabled && cards.isNotEmpty(),
    )
}

/** The last action on this street by a seat other than you: what the note line names on your turn. */
private fun lastOtherAction(hand: PokerHand): HandEvent.Action? =
    (hand.history.lastOrNull { it is HandEvent.Action } as HandEvent.Action?)?.takeIf { it.street == hand.street && it.seat != PokerRecord.HUMAN }

/**
 * The note line, and whether it is the refusal: "Minimum raise is 80", "Preflop · your turn",
 * "Flop · Kip bets 40", "Turn · checked to you", "Kip raises to 120 · Mo is thinking",
 * "Kip wins 480 · Full house, kings over sevens", "Your hand: pair of sevens".
 */
@Composable
internal fun noteText(state: State, record: PokerRecord): Pair<String, Boolean> {
    val hand = record.hand
    val refused = state.event as? PokerVisualEvent.RaiseRefused
    val panel = state.raisePanel
    if (refused != null && panel != null && panel.value == refused.value) {
        val text = if (refused.value < refused.minRaiseTo) {
            stringResource(MR.strings.poker_note_min_raise, chipsText(refused.minRaiseTo))
        } else {
            stringResource(MR.strings.poker_note_max_raise, chipsText(refused.maxRaiseTo))
        }
        return text to true
    }
    val note = state.note
    if (state.corruptSave && note == null) return stringResource(MR.strings.poker_note_corrupt) to false
    val live = state.liveHand
    if (state.liveHandShown && live != null && note !is Note.Won) {
        return stringResource(MR.strings.poker_note_your_hand, handName(live).replaceFirstChar { it.lowercase() }) to false
    }
    val text = when (note) {
        null -> ""
        is Note.YourTurn -> {
            val street = stringResource(streetName(hand!!.street))
            val last = lastOtherAction(hand)
            val detail = when {
                last != null && last.kind != ActionKind.CHECK && last.kind != ActionKind.FOLD -> actionText(last.seat, last.kind, last.amount, last.betTo, last.allIn)
                last != null && last.kind == ActionKind.CHECK -> stringResource(MR.strings.poker_note_checked_to_you)
                else -> stringResource(MR.strings.poker_note_your_turn)
            }
            stringResource(MR.strings.poker_note_street, street, detail)
        }
        is Note.Thinking -> {
            val thinking = stringResource(MR.strings.poker_note_thinking, stringResource(seatName(note.seat)))
            val last = hand?.history?.lastOrNull { it is HandEvent.Action } as HandEvent.Action?
            if (hand != null && last != null && last.street == hand.street) {
                stringResource(MR.strings.poker_note_street, actionText(last.seat, last.kind, last.amount, last.betTo, last.allIn), thinking)
            } else {
                thinking
            }
        }
        is Note.Acted -> actionText(note.seat, note.kind, note.amount, note.betTo, note.allIn)
        is Note.Won -> wonText(note)
    }
    return text to false
}

/** "Kip wins 480 · Full house, kings over sevens", "You win 480", "Kip and Mo split 480". */
@Composable
internal fun wonText(note: Note.Won): String {
    val amount = chipsText(note.amount)
    val head = when {
        note.winners.size > 1 -> stringResource(MR.strings.poker_note_split, namesText(note.winners.map { stringResource(seatName(it)) }), amount)
        note.winners.singleOrNull() == PokerRecord.HUMAN -> stringResource(MR.strings.poker_note_you_win, amount)
        else -> stringResource(MR.strings.poker_note_wins, stringResource(seatName(note.winners.firstOrNull() ?: 0)), amount)
    }
    return note.value?.let { stringResource(MR.strings.poker_note_street, head, handName(it)) } ?: head
}

/** The action row's labels: "Check" or "Call 40", "Raise" or "Bet" (computed off your turn too). */
@Composable
internal fun actionRowModel(state: State, record: PokerRecord, enabled: Boolean): ActionRowModel {
    val hand = record.hand
    val options = state.options
    val toCall = options?.toCall ?: hand?.let { h ->
        val you = h.players.getOrNull(PokerRecord.HUMAN)
        if (you == null || !you.live) 0 else (h.currentBet - you.streetBet).coerceIn(0, you.stack)
    } ?: 0
    val isBet = options?.isBet ?: (hand?.currentBet ?: 0) == 0
    return ActionRowModel(
        enabled = enabled && state.interactive,
        checkLabel = if (toCall > 0) stringResource(MR.strings.poker_call, chipsText(toCall)) else stringResource(MR.strings.poker_check),
        check = toCall == 0,
        raiseLabel = stringResource(if (isBet) MR.strings.poker_bet else MR.strings.poker_raise),
        raiseEnabled = state.canRaise,
        foldLabel = stringResource(MR.strings.poker_fold),
    )
}

/** The raise panel's model, and the confirm's label and whether it may be pressed. */
@Composable
internal fun raisePanelModel(state: State): Triple<RaisePanelModel, String, Boolean>? {
    val panel = state.raisePanel ?: return null
    val options = state.options ?: return null
    val refusedEvent = state.event as? PokerVisualEvent.RaiseRefused
    val refused = refusedEvent != null && refusedEvent.value == panel.value
    val shown = if (refused) panel.value.coerceIn(options.minRaiseTo, options.maxRaiseTo) else panel.value
    val confirm = if (options.isBet) {
        stringResource(MR.strings.poker_bet_amount, chipsText(shown))
    } else {
        stringResource(MR.strings.poker_raise_to, chipsText(shown))
    }
    val presets = listOf(
        RaisePreset.MIN to stringResource(MR.strings.poker_preset_min),
        RaisePreset.HALF_POT to stringResource(MR.strings.poker_preset_half_pot),
        RaisePreset.POT to stringResource(MR.strings.poker_preset_pot),
        RaisePreset.ALL_IN to stringResource(MR.strings.poker_preset_all_in),
    ).map { (preset, label) -> Triple(preset, label, PokerRules.raisePreset(options, preset)) }
    val big = chipsText(PokerSetup.BIG_BLIND)
    val model = RaisePanelModel(
        title = stringResource(if (options.isBet) MR.strings.poker_bet_title else MR.strings.poker_raise_to_title),
        value = panel.value,
        ofText = stringResource(MR.strings.poker_raise_of, chipsText(options.maxRaiseTo)),
        min = options.minRaiseTo,
        max = options.maxRaiseTo,
        steps = state.raiseSteps,
        presets = presets,
        sliderDescription = stringResource(MR.strings.poker_slider_node, confirm, chipsText(panel.value), chipsText(options.maxRaiseTo)),
        addLabel = stringResource(MR.strings.poker_slider_add, big),
        subtractLabel = stringResource(MR.strings.poker_slider_subtract, big),
        refused = refused,
        bigBlind = PokerSetup.BIG_BLIND,
    )
    return Triple(model, confirm, !refused)
}

/** The win popups ("+120", "+480 · Flush", "+1 260") and "Table won". */
@Composable
internal fun effectLabels(event: PokerVisualEvent?): EffectLabels {
    val wins = (event as? PokerVisualEvent.HandWon)?.let { won ->
        won.winnings.indices.filter { won.winnings[it] > 0 }.map { seat ->
            val amount = chipsText(won.winnings[seat])
            val value = won.values[seat]
            val text = if (won.tier == PokerVisualEvent.Tier.M && value != null) {
                stringResource(MR.strings.poker_popup_win_hand, amount, categoryName(value.category))
            } else {
                stringResource(MR.strings.poker_popup_win, amount)
            }
            WinLabel(seat, won.winnings[seat], text)
        }
    }.orEmpty()
    return EffectLabels(wins, stringResource(MR.strings.poker_popup_table_won))
}

/** What a fresh event says aloud (politely): "Kip calls 40", "Flop: king of diamonds, …", "Kip wins 480". */
@Composable
internal fun announcement(event: PokerVisualEvent?, state: State, record: PokerRecord): String? = when (event) {
    is PokerVisualEvent.Dealt -> stringResource(MR.strings.poker_announce_hand, event.handNumber)
    is PokerVisualEvent.Acted -> actionText(event.seat, event.kind, event.amount, event.betTo, event.allIn)
    is PokerVisualEvent.StreetDealt -> stringResource(
        MR.strings.poker_announce_street,
        stringResource(streetName(event.street)),
        event.cards.map { cardName(it) }.joinToString(", "),
    )
    is PokerVisualEvent.HandWon -> (state.note as? Note.Won)?.let { wonText(it) }
    is PokerVisualEvent.RaiseRefused -> noteText(state, record).first
    is PokerVisualEvent.TableWon -> stringResource(MR.strings.poker_popup_table_won)
    is PokerVisualEvent.Bust -> stringResource(MR.strings.poker_out_of_chips)
    null -> null
}
