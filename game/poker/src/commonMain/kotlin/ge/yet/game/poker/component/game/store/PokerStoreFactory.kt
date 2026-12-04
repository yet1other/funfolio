package ge.yet.game.poker.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import ge.yet.game.poker.ai.PokerAiRunner
import ge.yet.game.poker.ai.PokerStrategy
import ge.yet.game.poker.ai.PokerView
import ge.yet.game.poker.audio.PokerAudioPlayer
import ge.yet.game.poker.audio.PokerTension
import ge.yet.game.poker.component.game.PokerVisualEvent
import ge.yet.game.poker.component.game.store.PokerStore.Intent
import ge.yet.game.poker.component.game.store.PokerStore.Label
import ge.yet.game.poker.component.game.store.PokerStore.PokerDraft
import ge.yet.game.poker.component.game.store.PokerStore.PokerThinking
import ge.yet.game.poker.component.game.store.PokerStore.RaisePanel
import ge.yet.game.poker.component.game.store.PokerStore.State
import ge.yet.game.poker.domain.model.ActionKind
import ge.yet.game.poker.domain.model.HandCategory
import ge.yet.game.poker.domain.model.HandEvent
import ge.yet.game.poker.domain.model.HandPhase
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerRecord.Companion.HUMAN
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.TableEnd
import ge.yet.game.poker.domain.repository.PokerRepository
import ge.yet.game.poker.domain.repository.PokerRestored
import ge.yet.game.poker.engine.PokerRng
import ge.yet.game.poker.engine.PokerRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

/** Seeds each new table; replaceable in tests. */
internal fun interface PokerSeeds {
    fun next(): Long
}

@Inject
internal class DefaultPokerSeeds : PokerSeeds {
    override fun next(): Long = Random.nextLong()
}

/** The clock behind the "Thinking" bar; tests use the test scheduler's. */
internal fun interface PokerClock {
    fun source(): TimeSource
}

@Inject
internal class DefaultPokerClock : PokerClock {
    override fun source(): TimeSource = TimeSource.Monotonic
}

/**
 * The table's store. One driver, [ExecutorImpl.continueFlow], decides what the table needs
 * next after every change: deal a hand, wait for the deal, deal the next street, show a won
 * hand, hold the showdown, end the table, let an AI act, or wait for you. Each timed step runs
 * alone in `flowJob`; the AI's turns run in `aiJob`. Both stop when the session is hidden and
 * start again when it is shown.
 */
@Inject
internal class PokerStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: PokerRepository,
    private val visibility: MiniAppVisibilitySource,
    private val ai: PokerAiRunner,
    private val audio: PokerAudioPlayer,
    private val seeds: PokerSeeds,
    private val clock: PokerClock,
) {
    fun create(): PokerStore =
        object : PokerStore, Store<Intent, State, Label> by storeFactory.create(
            name = "PokerStore",
            initialState = State(active = visibility.visibility.value == MiniAppVisibility.ACTIVE),
            bootstrapper = SimpleBootstrapper(Action.Init),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl,
        ) {}

    private sealed interface Action {
        data object Init : Action
    }

    /** Every change replaces the state: the reducer only copies. */
    private data class Msg(val transform: State.() -> State)

    private object ReducerImpl : Reducer<State, Msg> {
        override fun State.reduce(msg: Msg): State = msg.transform(this)
    }

    private inner class ExecutorImpl : CoroutineExecutor<Intent, Action, State, Msg, Label>() {
        private var aiJob: Job? = null
        private var flowJob: Job? = null
        private var thinkingAudioJob: Job? = null
        private var nextEventId = 1L
        private var lastTableId = 0L

        /** The table just ended: its end sequence and label are still to come. */
        private var endPending = false

        private var youToAct: Boolean? = null
        private var tension = Float.NaN

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
        }

        private fun record(): PokerRecord? = state().record

        override fun executeAction(action: Action) {
            when (action) {
                Action.Init -> scope.launch { initialize() }
            }
        }

        private suspend fun initialize() {
            val restored = try {
                repository.load()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                PokerRestored(record = null, corrupt = false, bestStack = 0, levelsBeaten = emptySet(), tutorialSeen = false, fourColour = false)
            }
            val saved = restored.record
            val draft = saved?.setup?.let { PokerDraft(it.seats, it.level) } ?: PokerDraft()
            update {
                copy(
                    draft = draft,
                    bestStack = maxOf(restored.bestStack, saved?.bestStack ?: 0),
                    levelsBeaten = restored.levelsBeaten,
                    tutorialSeen = restored.tutorialSeen,
                    fourColour = restored.fourColour,
                )
            }
            scope.launch { visibility.visibility.collect(::onVisibility) }
            audio.start()
            if (saved != null) {
                lastTableId = saved.tableId
                // A table whose last hand ended it is over even if the save came before its end.
                val record = if (saved.end == null) PokerRules.outcome(saved.table)?.let { saved.copy(end = it) } ?: saved else saved
                // A finished table reopens on its result panel, whose buttons open the sheet.
                show(record, loading = false, sheetOpen = false)
                val end = record.end
                if (end != null) {
                    if (saved.end == null) save()
                    publish(Label.TableEnded(record.tableId, end))
                    return
                }
                // The hand goes on at the same action; nothing is replayed.
                continueFlow()
                return
            }
            // No (readable) table: seats under the new-table sheet; play starts with Sit down.
            show(newRecord(PokerSetup(draft.seats, draft.level), tableId = 0), loading = false, sheetOpen = true, preview = true)
            update { copy(corruptSave = restored.corrupt) }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            when (intent) {
                Intent.Fold -> humanAct(PokerAction.Fold)
                Intent.Check -> humanAct(PokerAction.Check)
                Intent.Call -> humanAct(PokerAction.Call)
                Intent.OpenRaise -> state.options?.takeIf { it.canRaise }?.let { update { copy(raisePanel = RaisePanel(it.minRaiseTo)) } }
                is Intent.SetRaise -> setRaise(intent.value, intent.snap)
                is Intent.SetRaisePreset -> {
                    val options = state.options ?: return
                    if (state.raisePanel != null) update { copy(raisePanel = RaisePanel(PokerRules.raisePreset(options, intent.preset))) }
                }
                Intent.ConfirmRaise -> confirmRaise()
                Intent.CancelRaise -> update { copy(raisePanel = null) }
                Intent.NextHand -> if (state.nextHandShown) {
                    cancelFlow()
                    deal()
                    continueFlow()
                }
                Intent.SkipShowdown -> if (state.showdownHold) {
                    cancelFlow()
                    update { copy(showdownHold = false) }
                    continueFlow()
                }
                Intent.ToggleLiveHand -> if (state.hand?.player(HUMAN)?.hole?.isNotEmpty() == true) update { copy(liveHandShown = !liveHandShown) }
                Intent.OpenNewTable -> update { copy(sheetOpen = true, raisePanel = null, leaveDialogOpen = false) }
                Intent.DismissNewTable -> if (!state.preview && !state.tableOver) {
                    update { copy(sheetOpen = false) }
                    continueFlow()
                }
                is Intent.EditDraft -> editDraft(intent.draft)
                Intent.NewTable -> startTable(PokerSetup(state.draft.seats.coerceIn(PokerSetup.MIN_SEATS, PokerSetup.MAX_SEATS), state.draft.level))
                Intent.FreeNewTable -> startTable(state.setup ?: PokerSetup(state.draft.seats, state.draft.level))
                Intent.AskLeave -> if (!state.preview && !state.tableOver && state.record != null) update { copy(leaveDialogOpen = true, raisePanel = null) }
                Intent.DismissLeave -> if (state.leaveDialogOpen) {
                    update { copy(leaveDialogOpen = false) }
                    continueFlow()
                }
                Intent.ConfirmLeave -> if (state.leaveDialogOpen) leave()
                is Intent.EventPlayed -> update { copy(playedEventId = maxOf(playedEventId, intent.id)) }
                Intent.CompleteTutorial -> if (!state.tutorialSeen) {
                    update { copy(tutorialSeen = true) }
                    scope.launch { safely { repository.markTutorialSeen() } }
                }
                is Intent.SetFourColour -> if (state.fourColour != intent.enabled) {
                    update { copy(fourColour = intent.enabled) }
                    scope.launch { safely { repository.saveFourColour(intent.enabled) } }
                }
                Intent.DismissNote -> update { copy(corruptSave = false) }
            }
        }

        // ---- your turn ----

        private fun humanAct(action: PokerAction) {
            val state = state()
            val options = state.options ?: return
            if (!PokerRules.isLegal(options, action)) return
            update { copy(raisePanel = null) }
            applyAction(action)
            continueFlow()
        }

        private fun setRaise(value: Int, snap: Boolean) {
            val state = state()
            val options = state.options ?: return
            if (state.raisePanel == null) return
            val next = if (snap) PokerRules.snapRaise(options, value) else value
            update { copy(raisePanel = RaisePanel(next)) }
        }

        private fun confirmRaise() {
            val state = state()
            val options = state.options ?: return
            val panel = state.raisePanel ?: return
            if (!options.canRaise) return
            if (panel.value in options.minRaiseTo..options.maxRaiseTo) {
                humanAct(PokerAction.RaiseTo(panel.value))
            } else {
                audio.onInvalidRaise()
                update { copy(event = PokerVisualEvent.RaiseRefused(nextEventId++, panel.value, options.minRaiseTo, options.maxRaiseTo)) }
            }
        }

        // ---- the driver ----

        /** Whatever the table needs now. Does nothing while a timed step or an AI turn runs. */
        private fun continueFlow() {
            val state = state()
            val record = state.record ?: return
            if (state.preview || !state.active || state.loading || state.sheetOpen || state.leaveDialogOpen) return
            if (record.end != null && !endPending && !state.settling && !state.showdownHold) return
            if (flowJob?.isActive == true || aiJob?.isActive == true) return
            val hand = record.hand
            when {
                hand == null -> {
                    deal()
                    continueFlow()
                }
                state.dealing -> runStep {
                    delay(dealMillis(hand.players.count { it.inHand } * 2))
                    update { copy(dealing = false) }
                    syncYouToAct()
                }
                state.settling -> runStep {
                    delay(WIN_PAUSE_MILLIS)
                    showWin()
                }
                state.showdownHold -> runStep {
                    delay(SHOWDOWN_HOLD_MILLIS)
                    update { copy(showdownHold = false) }
                }
                endPending -> runStep { endSequence() }
                hand.isComplete -> if (!hand.player(HUMAN).live) {
                    // You folded (or sat the hand out): the next hand comes by itself.
                    runStep {
                        delay(AUTO_NEXT_HAND_MILLIS)
                        deal()
                    }
                }
                hand.phase == HandPhase.STREET_END -> runStep {
                    update { copy(streetPause = true) }
                    try {
                        delay(STREET_PAUSE_MILLIS)
                    } finally {
                        update { copy(streetPause = false) }
                    }
                    advanceStreet()
                }
                hand.toAct == HUMAN -> Unit
                else -> startAi()
            }
        }

        /** Runs one timed step alone; the driver decides again when it ends. */
        private fun runStep(block: suspend () -> Unit) {
            flowJob = scope.launch {
                block()
                flowJob = null
                continueFlow()
            }
        }

        private fun cancelFlow() {
            flowJob?.cancel()
            flowJob = null
            update { copy(streetPause = false) }
        }

        // ---- hands ----

        /** Deals the next hand: blinds, hole cards (they fly while [State.dealing]), and saves. */
        private fun deal() {
            val record = record() ?: return
            if (record.end != null) return
            val table = PokerRules.startHand(record.table)
            val hand = table.hand!!
            val order = PokerRules.dealOrder(table.seats, hand.smallBlind)
            val next = record.copy(table = table)
            update { copy(dealing = true, liveHandShown = false, raisePanel = null, showdownHold = false) }
            show(next, event = PokerVisualEvent.Dealt(nextEventId++, hand.number, order))
            save()
            val cards = order.size * 2
            scope.launch {
                repeat(cards) { index ->
                    if (index > 0) delay(DEAL_GAP_MILLIS)
                    audio.onDealCard()
                }
            }
        }

        /** The seat to act makes [action]: it is shown with its event and sound, and saved. */
        private fun applyAction(action: PokerAction) {
            val record = record() ?: return
            val table = PokerRules.apply(record.table, action)
            val hand = table.hand!!
            val acted = hand.history.last { it is HandEvent.Action } as HandEvent.Action
            val next = record.copy(table = table)
            show(next, event = PokerVisualEvent.Acted(nextEventId++, acted.seat, acted.kind, acted.amount, acted.betTo, acted.allIn))
            when {
                acted.allIn -> audio.onAllIn()
                acted.kind == ActionKind.FOLD -> audio.onFold()
                acted.kind == ActionKind.CHECK -> audio.onCheck()
                acted.kind == ActionKind.CALL -> audio.onCall(acted.amount)
                acted.kind == ActionKind.BET -> audio.onBet(acted.amount)
                acted.kind == ActionKind.RAISE -> audio.onRaise(acted.amount)
            }
            if (hand.isComplete) settle(next) else save()
        }

        /** The next street's cards (they flip), or the showdown after the river. */
        private fun advanceStreet() {
            val record = record() ?: return
            val table = PokerRules.advance(record.table)
            val hand = table.hand!!
            val next = record.copy(table = table)
            if (hand.isComplete) {
                show(next)
                settle(next)
                return
            }
            val dealt = hand.history.last() as HandEvent.Dealt
            show(next, event = PokerVisualEvent.StreetDealt(nextEventId++, dealt.street, dealt.cards))
            save()
            scope.launch {
                repeat(dealt.cards.size) { index ->
                    if (index > 0) delay(FLIP_GAP_MILLIS)
                    audio.onCardFlip()
                }
            }
        }

        /**
         * Book-keeping at once when a hand completes: best stacks, the table's end and the
         * levels beaten are saved; the win itself shows a moment later ([showWin]).
         */
        private fun settle(completed: PokerRecord) {
            val stack = completed.table.seats[HUMAN].stack
            var record = completed.copy(bestStack = maxOf(completed.bestStack, stack))
            val outcome = PokerRules.outcome(record.table)
            if (outcome != null) record = record.copy(end = outcome)
            show(record)
            save(record)
            update { copy(settling = true) }
            endPending = outcome != null
            if (stack > state().bestStack) {
                update { copy(bestStack = stack) }
                scope.launch { safely { repository.saveBestStack(stack) } }
            }
            if (outcome == TableEnd.WON) {
                val level = record.setup.level.number
                val beaten = state().levelsBeaten
                if (level !in beaten) {
                    val next = beaten + level
                    update { copy(levelsBeaten = next) }
                    scope.launch { safely { repository.saveLevelsBeaten(next) } }
                }
            }
        }

        private fun showWin() {
            update { copy(settling = false) }
            val record = record() ?: return
            val hand = record.hand ?: return
            val result = hand.result ?: return
            val winners = result.winners
            val best = winners.mapNotNull { result.values[it] }.maxOrNull()
            val allInShowdown = result.showdown && hand.players.any { it.allIn }
            val tier = when {
                allInShowdown -> PokerVisualEvent.Tier.L
                result.showdown && best != null && best.category >= HandCategory.STRAIGHT -> PokerVisualEvent.Tier.M
                else -> PokerVisualEvent.Tier.S
            }
            val event = PokerVisualEvent.HandWon(
                id = nextEventId++,
                handNumber = hand.number,
                winnings = result.winnings,
                showdown = result.showdown,
                showOrder = result.showOrder,
                values = result.values,
                winningCards = best?.cards ?: emptyList(),
                tier = tier,
            )
            update { copy(event = event, showdownHold = result.showdown) }
            audio.onPotWon(toYou = result.winnings[HUMAN] > 0)
        }

        /** The table ended: the Table won or Bust moment, then the result panel. */
        private suspend fun endSequence() {
            val record = record() ?: return
            val end = record.end ?: return
            when (end) {
                TableEnd.WON -> {
                    update { copy(event = PokerVisualEvent.TableWon(nextEventId++)) }
                    audio.onTableWon()
                }
                TableEnd.BUST -> {
                    update { copy(event = PokerVisualEvent.Bust(nextEventId++)) }
                    audio.onBust()
                }
                TableEnd.LEFT -> Unit
            }
            delay(TABLE_END_MILLIS)
            endPending = false
            publish(Label.TableEnded(record.tableId, end))
        }

        // ---- the AI ----

        private fun startAi() {
            if (aiJob?.isActive == true) return
            val tableId = record()?.tableId ?: return
            aiJob = scope.launch {
                while (true) {
                    val state = state()
                    val record = state.record ?: break
                    val hand = record.hand ?: break
                    if (record.tableId != tableId || !state.active || state.dealing || state.sheetOpen || state.leaveDialogOpen) break
                    if (hand.phase != HandPhase.BETTING || hand.toAct == null || hand.toAct == HUMAN) break
                    aiTurn(record)
                }
                aiJob = null
                continueFlow()
            }
        }

        /**
         * One AI action: "Thinking" for a time drawn from the level's range (seeded by the hand),
         * the search on Dispatchers.Default with the level's deadline, and the action no sooner
         * than the think time.
         */
        private suspend fun aiTurn(start: PokerRecord) {
            val hand = start.hand!!
            val seat = hand.toAct!!
            val level = start.setup.level
            val span = (level.thinkMaxMillis - level.thinkMinMillis + 1).toInt()
            val thinkMillis = level.thinkMinMillis + PokerRng.pick(hand.seed, hand.history.size, span)
            update { copy(thinking = PokerThinking(seat, clock.source().markNow(), thinkMillis, level.thinkMaxMillis)) }
            thinkingAudio(true)
            val minimum = scope.launch { delay(thinkMillis) }
            try {
                val view = PokerView.of(start.table)
                val action = try {
                    ai.choose(view, level, PokerRng.mix(hand.seed + hand.history.size)).takeIf { PokerRules.isLegal(view.options, it) }
                        ?: PokerStrategy.fallback(view)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    PokerStrategy.fallback(view)
                }
                minimum.join()
                if (!sameTurn(start, seat)) return
                stopThinking()
                applyAction(action)
            } catch (cancellation: CancellationException) {
                minimum.cancel()
                stopThinking()
                throw cancellation
            } finally {
                if (state().thinking?.seat == seat) stopThinking()
            }
        }

        private fun sameTurn(start: PokerRecord, seat: Int): Boolean {
            val current = record() ?: return false
            val hand = current.hand ?: return false
            return current.tableId == start.tableId && hand.number == start.hand?.number &&
                hand.phase == HandPhase.BETTING && hand.toAct == seat && hand.history.size == start.hand?.history?.size
        }

        private fun stopThinking() {
            if (state().thinking != null) {
                update { copy(thinking = null) }
                thinkingAudio(false)
            }
        }

        private fun cancelAi() {
            aiJob?.cancel()
            aiJob = null
            stopThinking()
        }

        /** The music thins while an AI thinks; a newer call replaces a fade still running. */
        private fun thinkingAudio(thinking: Boolean) {
            thinkingAudioJob?.cancel()
            thinkingAudioJob = scope.launch { audio.onAiThinking(thinking) }
        }

        // ---- tables ----

        private fun editDraft(draft: PokerDraft) {
            val clean = draft.copy(seats = draft.seats.coerceIn(PokerSetup.MIN_SEATS, PokerSetup.MAX_SEATS))
            update { copy(draft = clean) }
            // The seats under the sheet follow the draft while nothing is played.
            if (state().preview) show(newRecord(PokerSetup(clean.seats, clean.level), tableId = 0))
        }

        private fun startTable(setup: PokerSetup) {
            cancelAi()
            cancelFlow()
            endPending = false
            lastTableId += 1
            val record = newRecord(setup, lastTableId)
            update {
                copy(
                    dealing = false,
                    settling = false,
                    showdownHold = false,
                    raisePanel = null,
                    leaveDialogOpen = false,
                    liveHandShown = false,
                    corruptSave = false,
                    draft = PokerDraft(setup.seats, setup.level),
                )
            }
            show(record, sheetOpen = false, preview = false)
            save()
            continueFlow()
        }

        private fun newRecord(setup: PokerSetup, tableId: Long): PokerRecord {
            val seed = seeds.next()
            return PokerRecord(
                tableId = tableId,
                setup = setup,
                seed = seed,
                table = PokerRules.newTable(setup.seats, seed),
                bestStack = PokerSetup.STARTING_STACK,
                bestBefore = state().bestStack,
            )
        }

        private fun leave() {
            val record = record() ?: return
            cancelAi()
            cancelFlow()
            endPending = false
            val left = record.copy(end = TableEnd.LEFT)
            update { copy(leaveDialogOpen = false, raisePanel = null, settling = false, showdownHold = false, dealing = false) }
            show(left)
            save(left)
            publish(Label.TableEnded(left.tableId, TableEnd.LEFT))
        }

        // ---- state ----

        /** Shows [record]; the raise panel closes when it is no longer your turn. */
        private fun show(
            record: PokerRecord,
            event: PokerVisualEvent? = null,
            loading: Boolean? = null,
            sheetOpen: Boolean? = null,
            preview: Boolean? = null,
        ) {
            update {
                copy(
                    record = record,
                    event = event ?: this.event,
                    loading = loading ?: this.loading,
                    sheetOpen = sheetOpen ?: this.sheetOpen,
                    preview = preview ?: this.preview,
                )
            }
            if (!state().humanToAct && state().raisePanel != null) update { copy(raisePanel = null) }
            syncYouToAct()
            val level = PokerTension.of(record)
            if (level != tension) {
                tension = level
                audio.setTension(level)
            }
        }

        /** The music drops while you have to act (once the cards are out). */
        private fun syncYouToAct() {
            val state = state()
            val toAct = state.humanToAct && !state.dealing
            if (toAct != youToAct) {
                youToAct = toAct
                audio.onYouToAct(toAct)
            }
        }

        private fun onVisibility(current: MiniAppVisibility) {
            val active = current == MiniAppVisibility.ACTIVE
            if (active == state().active) return
            update { copy(active = active) }
            if (active) {
                // A fade sent while hidden was rejected; restore the full music first.
                thinkingAudio(false)
                continueFlow()
            } else {
                cancelAi()
                cancelFlow()
                save()
            }
        }

        // ---- persistence ----

        private fun save(snapshot: PokerRecord? = record()) {
            if (state().preview || snapshot == null) return
            scope.launch { safely { repository.saveTable(snapshot) } }
        }

        private suspend fun safely(block: suspend () -> Unit) {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // Persistence is best effort; the session keeps playing.
            }
        }

        override fun dispose() {
            thinkingAudioJob?.cancel()
            aiJob?.cancel()
            flowJob?.cancel()
            super.dispose()
        }
    }

    companion object {
        /** Each card's flight (`snap` 160). */
        const val DEAL_CARD_MILLIS = 160L

        /** The cards leave 60 ms apart. */
        const val DEAL_GAP_MILLIS = 60L

        /** The community cards flip 80 ms apart. */
        const val FLIP_GAP_MILLIS = 80L

        /** A finished street waits this long before the next is dealt. */
        const val STREET_PAUSE_MILLIS = 600L

        /** The last action lands before the pot goes to the winner. */
        const val WIN_PAUSE_MILLIS = 400L

        /** The showdown holds this long, or until a tap. */
        const val SHOWDOWN_HOLD_MILLIS = 2_400L

        /** When you folded, the next hand starts by itself after this. */
        const val AUTO_NEXT_HAND_MILLIS = 2_400L

        /** The Table won / Bust moment before the result panel (`combo` 900). */
        const val TABLE_END_MILLIS = 900L

        /** The whole deal: the last card leaves after `(cards - 1)` gaps and flies 160 ms. */
        fun dealMillis(cards: Int): Long = DEAL_CARD_MILLIS + DEAL_GAP_MILLIS * (cards - 1).coerceAtLeast(0)
    }
}
