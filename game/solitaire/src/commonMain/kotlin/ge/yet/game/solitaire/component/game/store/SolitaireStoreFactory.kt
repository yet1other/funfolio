package ge.yet.game.solitaire.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import ge.yet.game.solitaire.audio.SolitaireAudioPlayer
import ge.yet.game.solitaire.audio.SolitaireTension
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Dialog
import ge.yet.game.solitaire.component.game.store.SolitaireStore.HintShown
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Intent
import ge.yet.game.solitaire.component.game.store.SolitaireStore.Label
import ge.yet.game.solitaire.component.game.store.SolitaireStore.State
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.repository.SolitaireDeals
import ge.yet.game.solitaire.domain.repository.SolitaireRepository
import ge.yet.game.solitaire.domain.repository.SolitaireRestored
import ge.yet.game.solitaire.engine.SolitaireHint
import ge.yet.game.solitaire.engine.SolitaireHintBudget
import ge.yet.game.solitaire.engine.SolitaireRules
import ge.yet.game.solitaire.engine.SolitaireSolverRunner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Inject
internal class SolitaireStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: SolitaireRepository,
    private val visibility: MiniAppVisibilitySource,
    private val solver: SolitaireSolverRunner,
    private val deals: SolitaireDeals,
    private val audio: SolitaireAudioPlayer,
) {
    fun create(): SolitaireStore =
        object : SolitaireStore, Store<Intent, State, Label> by storeFactory.create(
            name = "SolitaireStore",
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
        private var hintJob: Job? = null
        private var finishJob: Job? = null
        private var lessonJob: Job? = null
        private var nextEventId = 1L
        private var cursorDraw1 = 0
        private var cursorDraw3 = 0

        /** The rest of the last winning line, valid while the history has [lineAt] moves. */
        private var line: List<Move> = emptyList()
        private var lineAt = -1

        /** The win waiting for its sequence to end before the result panel. */
        private var pendingWon: Label.Won? = null

        /** The current deal's win was counted (best score, label); a new deal or a replay resets it. */
        private var winHandled = false

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
        }

        private fun eventId(): Long = nextEventId++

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
                SolitaireRestored(game = null)
            }
            cursorDraw1 = restored.cursorDraw1
            cursorDraw3 = restored.cursorDraw3
            update {
                copy(
                    bestDraw1 = restored.bestDraw1,
                    bestDraw3 = restored.bestDraw3,
                    fourColour = restored.fourColour,
                    tutorialSeen = restored.tutorialSeen,
                )
            }
            scope.launch { visibility.visibility.collect(::onVisibility) }
            audio.start()
            val saved = restored.game
            if (saved != null) {
                update {
                    copy(
                        game = saved,
                        draftMode = saved.mode,
                        loading = false,
                        sheetOpen = false,
                        preview = false,
                        lesson = lessonFor(saved),
                    )
                }
                audio.setTension(SolitaireTension.of(saved))
                if (saved.isWon) {
                    winHandled = true
                    // A finished deal reopens on its result panel, whose New deal opens the sheet.
                    publish(wonLabel(saved, previousBest = state().best(saved.mode), newBest = null))
                } else {
                    continueFinish()
                }
                return
            }
            // No (readable) deal: the next deal under the new-game sheet; play starts with Deal.
            val mode = DrawMode.DRAW_1
            update {
                copy(
                    game = SolitaireRules.newGame(seedFor(mode), mode),
                    draftMode = mode,
                    loading = false,
                    sheetOpen = true,
                    preview = true,
                    corruptSave = restored.corrupt,
                )
            }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            // The player's next action ends the refusal's note.
            if (intent !is Intent.EventPlayed && state.events.lastOrNull() is SolitaireVisualEvent.Refused) update { copy(events = emptyList()) }
            if (onLesson(intent)) return
            when (intent) {
                Intent.StockTap -> onStockTap()
                is Intent.Tap -> onTap(intent.source)
                is Intent.Select -> onSelect(intent.source)
                is Intent.MoveTo -> onMoveTo(intent.target)
                is Intent.Drop -> onDrop(intent.source, intent.target)
                is Intent.Play -> if (state.interactive) playOrRefuse(intent.move, null)
                Intent.ClearSelection -> clearSelection()
                Intent.Undo -> onUndo()
                Intent.Hint -> onHint()
                Intent.RequestNewDeal -> if (state.inProgress) {
                    update { copy(dialog = Dialog.NEW_DEAL) }
                } else {
                    openSheet()
                }
                Intent.RequestReplay -> if (state.inProgress) {
                    update { copy(dialog = Dialog.REPLAY) }
                } else {
                    replay()
                }
                Intent.Confirm -> when (state.dialog) {
                    Dialog.NEW_DEAL -> {
                        update { copy(dialog = null) }
                        openSheet()
                    }
                    Dialog.REPLAY -> {
                        update { copy(dialog = null) }
                        replay()
                    }
                    null -> Unit
                }
                Intent.DismissDialog -> update { copy(dialog = null) }
                Intent.OpenNewDeal -> openSheet()
                Intent.ReplayDeal -> replay()
                Intent.DismissNewDeal -> if (!state.preview) update { copy(sheetOpen = false) }
                is Intent.SelectMode -> onSelectMode(intent.mode)
                Intent.Deal -> if (state.sheetOpen) deal(state.draftMode)
                is Intent.SetFourColour -> if (state.fourColour != intent.enabled) {
                    update { copy(fourColour = intent.enabled) }
                    scope.launch { safely { repository.saveFourColour(intent.enabled) } }
                }
                is Intent.EventPlayed -> update { copy(playedEventId = maxOf(playedEventId, intent.id)) }
                Intent.CompleteTutorial -> completeTutorial()
                Intent.DismissNote -> update { copy(corruptSave = false) }
            }
        }

        // ---- the player's input ----

        private fun onStockTap() {
            val state = state()
            if (!state.interactive) return
            val move = SolitaireRules.stockTap(state.game!!)
            if (move == null) refuse(null) else play(move)
        }

        private fun onTap(source: CardSource) {
            val state = state()
            if (!state.interactive) return
            val game = state.game!!
            val card = SolitaireRules.cardAt(game, source) ?: return
            val selected = state.selected
            // A tap on a target while a card is selected moves the selected card there.
            if (selected != null && selected != source) {
                val target = targetOf(source)
                if (target != null && target in state.targets) {
                    play(SolitaireRules.moveTo(game, selected, target)!!)
                    return
                }
            }
            val move = SolitaireRules.tapMove(game, source)
            if (move == null) refuse(card) else play(move)
        }

        private fun onSelect(source: CardSource) {
            val state = state()
            if (!state.interactive) return
            val game = state.game!!
            SolitaireRules.cardAt(game, source) ?: return
            update { copy(selected = source, targets = SolitaireRules.legalTargets(game, source), hint = null) }
        }

        private fun onMoveTo(target: CardTarget) {
            val state = state()
            if (!state.interactive) return
            val source = state.selected ?: return
            moveOrRefuse(source, target)
        }

        private fun onDrop(source: CardSource, target: CardTarget) {
            if (!state().interactive) return
            moveOrRefuse(source, target)
        }

        private fun moveOrRefuse(source: CardSource, target: CardTarget) {
            val game = state().game ?: return
            val card = SolitaireRules.cardAt(game, source) ?: return
            val move = SolitaireRules.moveTo(game, source, target)
            if (move == null) refuse(card) else play(move)
        }

        private fun playOrRefuse(move: Move, card: Card?) {
            val game = state().game ?: return
            if (SolitaireRules.isLegal(game, move)) play(move) else refuse(card)
        }

        private fun clearSelection() {
            val state = state()
            if (state.selected != null || state.hint != null) update { copy(selected = null, targets = emptyList(), hint = null) }
        }

        private fun refuse(card: Card?) {
            update { copy(selected = null, targets = emptyList(), hint = null, events = listOf(SolitaireVisualEvent.Refused(eventId(), card))) }
            audio.onRefused()
        }

        // ---- the tutorial ----

        /** The scripted table for a deal nobody has played yet, until the tutorial was seen. */
        private fun lessonFor(game: SolitaireState): SolitaireLesson? =
            if (state().tutorialSeen || game.isWon || game.history.isNotEmpty()) null else SolitaireLesson.start(game.mode)

        /** While the tutorial shows, the table's input goes to it: only the step's own move plays. True when it took [intent]. */
        private fun onLesson(intent: Intent): Boolean {
            val state = state()
            val lesson = state.lesson ?: return false
            val table = lesson.table
            val move = when (intent) {
                Intent.StockTap -> SolitaireRules.stockTap(table)
                is Intent.Tap -> SolitaireRules.tapMove(table, intent.source)
                is Intent.Drop -> SolitaireRules.moveTo(table, intent.source, intent.target)
                is Intent.MoveTo -> state.selected?.let { SolitaireRules.moveTo(table, it, intent.target) }
                is Intent.Play -> intent.move
                is Intent.Select -> {
                    if (state.interactive) update { copy(selected = intent.source, targets = SolitaireRules.legalTargets(table, intent.source)) }
                    return true
                }
                Intent.Undo, Intent.Hint -> return true
                else -> return false
            }
            if (!state.interactive) return true
            if (move == null || move != lesson.expected) {
                clearSelection()
                return true
            }
            val after = SolitaireRules.apply(table, move)
            val events = eventsOf(table, after)
            update { copy(lesson = SolitaireLesson(lesson.step + 1, after), selected = null, targets = emptyList(), events = events) }
            soundsOf(events)
            if (state().lesson?.expected == null) {
                lessonJob = scope.launch {
                    delay(LESSON_END_MILLIS)
                    completeTutorial()
                }
            }
            return true
        }

        /** The real deal takes the table. */
        private fun completeTutorial() {
            lessonJob?.cancel()
            if (state().tutorialSeen) return
            update {
                copy(tutorialSeen = true, lesson = null, selected = null, targets = emptyList(), events = listOf(SolitaireVisualEvent.Dealt(eventId())))
            }
            scope.launch { safely { repository.markTutorialSeen() } }
        }

        // ---- moves ----

        private fun play(move: Move) {
            cancelHint()
            val before = state().game ?: return
            val after = SolitaireRules.apply(before, move)
            val events = eventsOf(before, after)
            update { copy(game = after, selected = null, targets = emptyList(), hint = null, events = events) }
            soundsOf(events)
            audio.setTension(SolitaireTension.of(after))
            save()
            // The last card can also go home by hand, with the stock or the waste never emptied.
            if (after.isWon) win(after) else continueFinish()
        }

        private fun eventsOf(before: SolitaireState, after: SolitaireState): List<SolitaireVisualEvent> {
            val played = after.history.last()
            val move = played.move
            val events = ArrayList<SolitaireVisualEvent>(3)
            when (move) {
                Move.Draw -> events += SolitaireVisualEvent.StockTurned(eventId(), after.waste.takeLast(played.drawn))
                Move.Recycle -> events += SolitaireVisualEvent.Recycled(eventId())
                else -> {
                    val reveal = if (played.revealed) REVEAL_POINTS else 0
                    val points = after.score - before.score - reveal
                    events += SolitaireVisualEvent.Moved(eventId(), move, movedCards(before, move), points)
                    if (move is Move.WasteToFoundation || move is Move.ColumnToFoundation) {
                        events += SolitaireVisualEvent.ToFoundation(eventId(), played.card!!, points)
                    }
                    if (played.revealed) {
                        val column = (move as? Move.ColumnToColumn)?.from ?: (move as Move.ColumnToFoundation).column
                        events += SolitaireVisualEvent.Revealed(eventId(), column, after.columns[column].top!!, REVEAL_POINTS)
                    }
                    val card = played.card
                    if (card != null && card.rank == Card.KING && after.foundations[card.suit.ordinal] == Card.KING &&
                        before.foundations[card.suit.ordinal] != Card.KING
                    ) {
                        events += SolitaireVisualEvent.SuitComplete(eventId(), card.suit)
                    }
                }
            }
            return events
        }

        private fun movedCards(before: SolitaireState, move: Move): List<Card> = when (move) {
            is Move.ColumnToColumn -> before.columns[move.from].faceUp.takeLast(move.count)
            is Move.ColumnToFoundation -> listOf(before.columns[move.column].top!!)
            is Move.WasteToColumn, Move.WasteToFoundation -> listOf(before.waste.last())
            is Move.FoundationToColumn -> listOf(before.foundationTop(move.suit)!!)
            Move.Draw, Move.Recycle -> emptyList()
        }

        private fun soundsOf(events: List<SolitaireVisualEvent>) {
            for (event in events) {
                when (event) {
                    is SolitaireVisualEvent.StockTurned -> audio.onStockTurn()
                    is SolitaireVisualEvent.Recycled -> audio.onRecycle()
                    is SolitaireVisualEvent.Moved ->
                        if (event.move !is Move.WasteToFoundation && event.move !is Move.ColumnToFoundation) audio.onMove()
                    is SolitaireVisualEvent.ToFoundation -> audio.onFoundation()
                    is SolitaireVisualEvent.Revealed -> audio.onReveal()
                    is SolitaireVisualEvent.SuitComplete -> audio.onSuitComplete()
                    else -> Unit
                }
            }
        }

        private fun onUndo() {
            val state = state()
            if (!state.canUndo) return
            cancelHint()
            val game = state.game!!
            val move = game.history.last().move
            val undone = SolitaireRules.undo(game)
            update {
                copy(
                    game = undone,
                    selected = null,
                    targets = emptyList(),
                    hint = null,
                    events = listOf(SolitaireVisualEvent.Undone(eventId(), move)),
                )
            }
            audio.setTension(SolitaireTension.of(undone))
            save()
        }

        // ---- hint ----

        private fun onHint() {
            val state = state()
            if (!state.canHint || state.hint != null) return
            val game = state.game!!
            // The player followed the last winning line: its next move, with no search.
            if (lineAt == game.history.size && line.isNotEmpty() && SolitaireRules.isLegal(game, line.first())) {
                showHint(HintShown(line.first(), noSureWin = false))
                line = line.drop(1)
                lineAt = game.history.size + 1
                return
            }
            update { copy(hintSearching = true) }
            hintJob = scope.launch {
                try {
                    val result = solver.solve(game, SolitaireHintBudget.DEADLINE_MILLIS, SolitaireHintBudget.NODE_LIMIT)
                    if (state().game !== game) return@launch
                    val hint = SolitaireHint.of(game, result)
                    line = hint.line
                    lineAt = game.history.size + 1
                    showHint(HintShown(hint.move, hint.noSureWin))
                } finally {
                    update { copy(hintSearching = false) }
                }
            }
        }

        private fun showHint(hint: HintShown) {
            update { copy(hint = hint, selected = null, targets = emptyList()) }
        }

        private fun cancelHint() {
            hintJob?.cancel()
            hintJob = null
            if (state().hintSearching || state().hint != null) update { copy(hintSearching = false, hint = null) }
        }

        // ---- the automatic finish and the win ----

        /** Starts (or resumes, after a hide) the automatic finish when the table allows it, or the win. */
        private fun continueFinish() {
            val state = state()
            val game = state.game ?: return
            if (state.preview || !state.active || finishJob?.isActive == true) return
            if (game.isWon) {
                // Hidden during the win sequence: the result panel still comes.
                if (pendingWon != null) publishWon()
                return
            }
            if (!SolitaireRules.canAutoFinish(game)) return
            // The table locks at once: no move, Undo or Hint slips in before the first step.
            update { copy(finishing = true, events = listOf(SolitaireVisualEvent.Finishing(eventId()))) }
            audio.setTension(1f)
            finishJob = scope.launch {
                var index = 0
                while (true) {
                    delay(FINISH_STEP_MILLIS)
                    val current = state().game ?: break
                    val move = SolitaireRules.nextFinishMove(current) ?: break
                    val next = SolitaireRules.apply(current, move)
                    val card = next.history.last().card!!
                    val events = buildList {
                        add(SolitaireVisualEvent.FinishStep(eventId(), index, card))
                        if (card.rank == Card.KING) add(SolitaireVisualEvent.SuitComplete(eventId(), card.suit))
                    }
                    update { copy(game = next, events = events) }
                    audio.onFinishStep(index)
                    if (card.rank == Card.KING) audio.onSuitComplete()
                    index += 1
                    save()
                    if (next.isWon) break
                }
                val finished = state().game
                update { copy(finishing = false) }
                if (finished != null && finished.isWon) win(finished)
            }
        }

        private fun win(game: SolitaireState) {
            if (winHandled) return
            winHandled = true
            val previous = state().best(game.mode)
            val newBest = game.score.takeIf { previous == null || it > previous }
            if (newBest != null) {
                update { if (game.mode == DrawMode.DRAW_1) copy(bestDraw1 = newBest) else copy(bestDraw3 = newBest) }
                scope.launch { safely { repository.saveBest(game.mode, newBest) } }
            }
            pendingWon = wonLabel(game, previous, newBest)
            update { copy(events = listOf(SolitaireVisualEvent.Won(eventId(), game.score))) }
            audio.onWin()
            audio.setTension(1f)
            publishWon()
        }

        /** The result panel comes after the win sequence; a hide postpones it to the next show. */
        private fun publishWon() {
            finishJob = scope.launch {
                delay(WIN_MILLIS)
                val label = pendingWon ?: return@launch
                pendingWon = null
                publish(label)
            }
        }

        private fun wonLabel(game: SolitaireState, previousBest: Int?, newBest: Int?) = Label.Won(
            seed = game.seed,
            mode = game.mode,
            score = game.score,
            moves = game.moveCount,
            previousBest = previousBest,
            newBest = newBest,
        )

        // ---- deals ----

        private fun openSheet() {
            val state = state()
            update { copy(sheetOpen = true, draftMode = state.game?.mode ?: draftMode, selected = null, targets = emptyList()) }
        }

        private fun onSelectMode(mode: DrawMode) {
            val state = state()
            if (state.draftMode == mode) return
            update { copy(draftMode = mode) }
            // The first sheet shows the deal it will play.
            if (state.preview) update { copy(game = SolitaireRules.newGame(seedFor(mode), mode)) }
        }

        /** Deals the next unused seed of [mode] and moves that mode's cursor on. */
        private fun deal(mode: DrawMode) {
            val seed = seedFor(mode)
            val cursor = (if (mode == DrawMode.DRAW_1) cursorDraw1 else cursorDraw3) + 1
            if (mode == DrawMode.DRAW_1) cursorDraw1 = cursor else cursorDraw3 = cursor
            scope.launch { safely { repository.saveCursor(mode, cursor) } }
            start(SolitaireRules.newGame(seed, mode))
        }

        /** The same seed and mode again, from the start. */
        private fun replay() {
            val game = state().game ?: return
            if (state().preview) return
            start(SolitaireRules.newGame(game.seed, game.mode))
        }

        private fun start(game: SolitaireState) {
            cancelHint()
            finishJob?.cancel()
            lessonJob?.cancel()
            pendingWon = null
            winHandled = false
            line = emptyList()
            lineAt = -1
            update {
                copy(
                    game = game,
                    preview = false,
                    sheetOpen = false,
                    dialog = null,
                    selected = null,
                    targets = emptyList(),
                    finishing = false,
                    corruptSave = false,
                    lesson = lessonFor(game),
                    events = listOf(SolitaireVisualEvent.Dealt(eventId())),
                )
            }
            audio.onNewDeal()
            audio.setTension(SolitaireTension.of(game))
            save()
        }

        private fun seedFor(mode: DrawMode): Long =
            deals.seed(mode, if (mode == DrawMode.DRAW_1) cursorDraw1 else cursorDraw3)

        // ---- visibility and persistence ----

        private fun onVisibility(current: MiniAppVisibility) {
            val active = current == MiniAppVisibility.ACTIVE
            if (active == state().active) return
            update { copy(active = active) }
            if (active) {
                continueFinish()
            } else {
                cancelHint()
                finishJob?.cancel()
                finishJob = null
                update { copy(finishing = false) }
                save()
            }
        }

        private fun targetOf(source: CardSource): CardTarget? = when (source) {
            is CardSource.Column -> CardTarget.Column(source.column)
            is CardSource.Foundation -> CardTarget.Foundation(source.suit)
            CardSource.Waste -> null
        }

        /** Saves the deal after every move; the preview table is never saved. */
        private fun save() {
            val state = state()
            if (state.preview) return
            val game = state.game ?: return
            scope.launch { safely { repository.saveGame(game) } }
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
            hintJob?.cancel()
            finishJob?.cancel()
            lessonJob?.cancel()
            super.dispose()
        }
    }

    companion object {
        /** The automatic finish moves one card this often (`snap` 160 each, 80 ms stagger). */
        const val FINISH_STEP_MILLIS = 80L

        /** The win sequence (`combo` 900) plays before the result panel. */
        const val WIN_MILLIS = 900L

        /** The tutorial's last move stays on the table this long before the deal. */
        const val LESSON_END_MILLIS = 900L

        private const val REVEAL_POINTS = 5
    }
}
