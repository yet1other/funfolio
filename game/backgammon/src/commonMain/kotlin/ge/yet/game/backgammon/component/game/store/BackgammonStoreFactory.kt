package ge.yet.game.backgammon.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.backgammon.ai.BackgammonAiRunner
import ge.yet.game.backgammon.audio.BackgammonAudioPlayer
import ge.yet.game.backgammon.audio.BackgammonTension
import ge.yet.game.backgammon.component.game.BackgammonTarget
import ge.yet.game.backgammon.component.game.BackgammonVisualEvent
import ge.yet.game.backgammon.component.game.store.BackgammonStore.BackgammonDraft
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Intent
import ge.yet.game.backgammon.component.game.store.BackgammonStore.Label
import ge.yet.game.backgammon.component.game.store.BackgammonStore.State
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSetup
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonSideChoice
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.domain.repository.BackgammonRepository
import ge.yet.game.backgammon.domain.repository.BackgammonRestored
import ge.yet.game.backgammon.engine.BackgammonDiceRng
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Seeds the dice of each new game (and resolves a Random colour); replaceable in tests. */
internal fun interface BackgammonSeeds {
    fun next(): Long
}

@Inject
internal class DefaultBackgammonSeeds : BackgammonSeeds {
    override fun next(): Long = Random.nextLong()
}

@Inject
internal class BackgammonStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: BackgammonRepository,
    private val visibility: MiniAppVisibilitySource,
    private val ai: BackgammonAiRunner,
    private val audio: BackgammonAudioPlayer,
    private val seeds: BackgammonSeeds,
) {
    fun create(): BackgammonStore =
        object : BackgammonStore, Store<Intent, State, Label> by storeFactory.create(
            name = "BackgammonStore",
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
        private var hintJob: Job? = null
        private var passJob: Job? = null
        private var thinkingAudioJob: Job? = null
        private var nextEventId = 1L
        private var lastGameId = 0L
        private var tensionGame: BackgammonGame? = null

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
        }

        private fun record(): BackgammonRecord? = state().record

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
                BackgammonRestored(record = null, corrupt = false, lastLevel = null, levelsBeaten = emptySet(), tutorialSeen = false)
            }
            val saved = restored.record
            val draft = BackgammonDraft(
                mode = saved?.setup?.mode ?: BackgammonMode.AI,
                level = saved?.setup?.level ?: restored.lastLevel ?: BackgammonDraft().level,
                side = if (saved?.setup?.humanSide == BackgammonSide.BLACK) BackgammonSideChoice.BLACK else BackgammonSideChoice.WHITE,
            )
            update { copy(draft = draft, levelsBeaten = restored.levelsBeaten, tutorialSeen = restored.tutorialSeen) }
            scope.launch { visibility.visibility.collect(::onVisibility) }
            audio.start()
            if (saved != null) {
                lastGameId = saved.gameId
                // A finished game reopens on its result panel, whose New game opens the sheet.
                show(saved, loading = false, sheetOpen = false)
                if (saved.game.isOver) publish(Label.GameEnded(saved.gameId)) else continueTurn()
                return
            }
            // No (readable) game: a fresh board under the new-game sheet; play starts with Start.
            val fresh = newRecord(draft)
            show(fresh, loading = false, sheetOpen = true)
            update { copy(corruptSave = restored.corrupt) }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            // The hint shows until the next tap.
            if (state.hint != null && intent.isTableInput) clearHint()
            when (intent) {
                Intent.Roll -> onRoll()
                is Intent.Tap -> onTap(intent.target)
                is Intent.Move -> onMove(intent.move)
                is Intent.Drop -> onDrop(intent.from, intent.to)
                Intent.Undo -> onUndo()
                Intent.Done -> onDone()
                Intent.Hint -> onHint()
                Intent.OpenNewGame -> update { copy(sheetOpen = true) }
                Intent.DismissNewGame -> update { copy(sheetOpen = false) }
                is Intent.EditDraft -> update { copy(draft = intent.draft) }
                Intent.NewGame -> startGame(state.draft)
                Intent.Resign -> onResign()
                Intent.Review -> update { copy(reviewing = true, selected = null, targets = emptyList()) }
                is Intent.EventPlayed -> update { copy(playedEventId = maxOf(playedEventId, intent.id)) }
                Intent.CompleteTutorial -> if (!state.tutorialSeen) {
                    update { copy(tutorialSeen = true) }
                    scope.launch { safely { repository.markTutorialSeen() } }
                }
                Intent.DismissNote -> update { copy(corruptSave = false) }
            }
        }

        private val Intent.isTableInput: Boolean
            get() = this is Intent.Tap || this is Intent.Move || this is Intent.Drop || this == Intent.Roll ||
                this == Intent.Undo || this == Intent.Done

        // ---- the human turn ----

        private fun onRoll() {
            if (!state().canRoll) return
            roll()
            afterRoll()
        }

        private fun onTap(target: BackgammonTarget) {
            val state = state()
            if (!state.interactive) return
            val selected = state.selected
            if (selected != null) {
                val move = chooseMove(state.targets, target)
                if (move != null) {
                    play(move)
                    return
                }
                if (selected == target) {
                    update { copy(selected = null, targets = emptyList()) }
                    return
                }
            }
            val own = state.legalMoves.filter { BackgammonTarget.from(it) == target }
            if (own.isNotEmpty()) {
                update { copy(selected = target, targets = own) }
                audio.onSelect()
                return
            }
            if (selected != null) refuse(selected, target) else update { copy(selected = null, targets = emptyList()) }
        }

        private fun onMove(move: CheckerMove) {
            val state = state()
            if (!state.interactive) return
            val legal = state.legalMoves.firstOrNull { it.from == move.from && it.die == move.die && it.side == move.side }
            if (legal == null) {
                refuse(BackgammonTarget.from(move), BackgammonTarget.to(move))
                return
            }
            play(legal)
        }

        private fun onDrop(from: BackgammonTarget, to: BackgammonTarget) {
            val state = state()
            if (!state.interactive || from == to) return
            val move = chooseMove(state.legalMoves.filter { BackgammonTarget.from(it) == from }, to)
            if (move == null) refuse(from, to) else play(move)
        }

        /**
         * The move of [candidates] that lands on [target]. Two dice can bear the same checker off;
         * then the exact die, or else the smallest one that reaches, is used.
         */
        private fun chooseMove(candidates: List<CheckerMove>, target: BackgammonTarget): CheckerMove? {
            val matching = candidates.filter { BackgammonTarget.to(it) == target }
            if (matching.size <= 1) return matching.firstOrNull()
            return matching.firstOrNull { it.from - it.die == 0 } ?: matching.minBy { it.die }
        }

        private fun refuse(from: BackgammonTarget?, target: BackgammonTarget) {
            audio.onIllegal()
            update {
                copy(selected = null, targets = emptyList(), event = BackgammonVisualEvent.Refused(nextEventId++, from, target))
            }
        }

        private fun onUndo() {
            if (!state().canUndo) return
            hintJob?.cancel()
            aiJob?.cancel()
            val record = record() ?: return
            val game = BackgammonRules.undo(record.game)
            show(record.copy(game = game), event = BackgammonVisualEvent.Undone(nextEventId++))
            save()
        }

        private fun onDone() {
            val state = state()
            if (!state.canDone) return
            passTurn()
        }

        // ---- shared turn steps ----

        private fun roll() {
            val record = record() ?: return
            val game = BackgammonRules.roll(record.game)
            show(record.copy(game = game), event = BackgammonVisualEvent.Rolled(nextEventId++, game.sideToMove, game.dice!!))
            audio.onRoll()
            save()
        }

        /** After a human roll: a roll with no legal move passes by itself after [HUMAN_PASS_MILLIS]. */
        private fun afterRoll() {
            val record = record() ?: return
            if (BackgammonRules.hasNoLegalMove(record.game)) {
                noLegalMove(record.game.sideToMove)
                passJob?.cancel()
                passJob = scope.launch {
                    delay(HUMAN_PASS_MILLIS)
                    if (state().noLegalMove && record()?.game?.sideToMove == record.game.sideToMove) passTurn()
                }
            }
        }

        private fun noLegalMove(side: BackgammonSide) {
            audio.onNoMove()
            update { copy(noLegalMove = true, event = BackgammonVisualEvent.NoLegalMove(nextEventId++, side)) }
        }

        private fun play(move: CheckerMove) {
            val record = record() ?: return
            val game = BackgammonRules.move(record.game, move)
            val next = record.copy(game = game, lastTurn = if (record.game.turnMoves.isEmpty()) emptyList() else record.lastTurn)
            val result = game.result
            val event = if (result != null) BackgammonVisualEvent.Won(nextEventId++, result, move) else BackgammonVisualEvent.of(nextEventId++, move)
            show(next, event = event)
            when {
                move.bearsOff -> audio.onBearOff()
                move.hit -> audio.onHit()
                move.fromBar -> audio.onEnter()
                else -> audio.onMove()
            }
            save()
            if (result != null) onGameEnded(next)
        }

        /** Ends the turn: the opponent is to roll; the AI starts when it is its turn. */
        private fun passTurn() {
            passJob?.cancel()
            hintJob?.cancel()
            val record = record() ?: return
            if (!BackgammonRules.isTurnComplete(record.game)) return
            val finished = record.game.turnMoves
            show(record.copy(game = BackgammonRules.done(record.game), lastTurn = finished))
            save()
            continueTurn()
        }

        /** Whatever the side to move needs now: the AI plays, or a human's pending pass is rescheduled. */
        private fun continueTurn() {
            val state = state()
            val record = state.record ?: return
            val game = record.game
            if (game.isOver || !state.active || state.reviewing) return
            if (!record.setup.isHuman(game.sideToMove)) {
                startAi()
            } else if (game.rolled && BackgammonRules.hasNoLegalMove(game)) {
                afterRoll()
            }
        }

        // ---- the AI turn ----

        private fun startAi() {
            if (aiJob?.isActive == true) return
            val start = record() ?: return
            val gameId = start.gameId
            val level = start.setup.level
            aiJob = scope.launch {
                if (!start.game.rolled) roll()
                val rolled = record() ?: return@launch
                if (rolled.gameId != gameId) return@launch
                val game = rolled.game
                if (game.turnMoves.isNotEmpty() && BackgammonRules.isTurnComplete(game)) {
                    passTurn()
                    return@launch
                }
                if (BackgammonRules.hasNoLegalMove(game)) {
                    noLegalMove(game.sideToMove)
                    delay(AI_PASS_MILLIS)
                    passTurn()
                    return@launch
                }
                update { copy(thinking = true) }
                thinkingAudio(true)
                val thinking = scope.launch { delay(AI_ROLL_PAUSE_MILLIS) }
                val play = try {
                    ai.choose(game, level)
                } catch (cancellation: CancellationException) {
                    update { copy(thinking = false) }
                    thinkingAudio(false)
                    throw cancellation
                } catch (_: Exception) {
                    fallbackPlay(game)
                }
                thinking.join()
                update { copy(thinking = false) }
                thinkingAudio(false)
                for ((index, move) in play.moves.withIndex()) {
                    if (index > 0) delay(AI_MOVE_MILLIS)
                    val current = record() ?: return@launch
                    if (current.gameId != gameId) return@launch
                    val legal = BackgammonRules.legalMoves(current.game).firstOrNull { it.from == move.from && it.die == move.die }
                        ?: return@launch
                    play(legal)
                    if (record()?.game?.isOver == true) return@launch
                }
                delay(AI_MOVE_MILLIS)
                if (record()?.gameId == gameId) passTurn()
            }
        }

        /** If the search fails, the first legal play keeps the game going. */
        private fun fallbackPlay(game: BackgammonGame): BackgammonPlay =
            BackgammonRules.remainingPlays(game).firstOrNull() ?: BackgammonPlay(emptyList(), game.board)

        private fun cancelAi() {
            aiJob?.cancel()
            aiJob = null
            if (state().thinking) {
                update { copy(thinking = false) }
                thinkingAudio(false)
            }
        }

        /** The music thins while the AI thinks; a newer call replaces a fade still running. */
        private fun thinkingAudio(thinking: Boolean) {
            thinkingAudioJob?.cancel()
            thinkingAudioJob = scope.launch { audio.onAiThinking(thinking) }
        }

        // ---- hint ----

        private fun onHint() {
            if (!state().hintAvailable) return
            val game = record()?.game ?: return
            hintJob?.cancel()
            hintJob = scope.launch {
                val move = try {
                    ai.hint(game)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                } ?: return@launch
                if (record()?.game == game) update { copy(hint = move) }
            }
        }

        private fun clearHint() {
            hintJob?.cancel()
            update { copy(hint = null) }
        }

        // ---- game end, new game, resign ----

        private fun onGameEnded(record: BackgammonRecord) {
            cancelAi()
            passJob?.cancel()
            val result = record.game.result ?: return
            val setup = record.setup
            if (setup.mode == BackgammonMode.AI && result.winner != setup.humanSide) {
                audio.onLoss()
            } else {
                audio.onWin(result.kind)
            }
            if (setup.mode == BackgammonMode.AI && result.winner == setup.humanSide && !result.resigned) {
                val level = setup.level.number
                val beaten = state().levelsBeaten
                if (level !in beaten) {
                    val next = beaten + level
                    update { copy(levelsBeaten = next, newBestLevel = level) }
                    audio.onNewBest()
                    scope.launch { safely { repository.saveLevelsBeaten(next) } }
                }
            }
            publish(Label.GameEnded(record.gameId))
        }

        private fun onResign() {
            val state = state()
            val record = state.record ?: return
            if (record.game.isOver || state.reviewing) return
            val loser = if (record.setup.mode == BackgammonMode.AI) record.setup.humanSide else record.game.sideToMove
            cancelAi()
            hintJob?.cancel()
            passJob?.cancel()
            val ended = record.copy(game = BackgammonRules.resign(record.game, loser))
            show(ended, event = BackgammonVisualEvent.Won(nextEventId++, ended.game.result!!, null))
            update { copy(sheetOpen = false) }
            save()
            onGameEnded(ended)
        }

        private fun startGame(draft: BackgammonDraft) {
            cancelAi()
            hintJob?.cancel()
            passJob?.cancel()
            val record = newRecord(draft)
            val opening = BackgammonVisualEvent.Rolled(nextEventId++, record.game.sideToMove, record.game.dice!!)
            show(record, event = opening, sheetOpen = false)
            update { copy(reviewing = false, newBestLevel = null, corruptSave = false, noLegalMove = false) }
            save()
            if (draft.mode == BackgammonMode.AI) scope.launch { safely { repository.saveLastLevel(draft.level) } }
            audio.onRoll()
            continueTurn()
        }

        private fun newRecord(draft: BackgammonDraft): BackgammonRecord {
            val seed = seeds.next()
            val human = when (draft.side) {
                BackgammonSideChoice.WHITE -> BackgammonSide.WHITE
                BackgammonSideChoice.BLACK -> BackgammonSide.BLACK
                BackgammonSideChoice.RANDOM -> if (seed and 1L == 0L) BackgammonSide.WHITE else BackgammonSide.BLACK
            }
            lastGameId += 1
            return BackgammonRecord(
                gameId = lastGameId,
                setup = BackgammonSetup(mode = draft.mode, level = draft.level, humanSide = human),
                game = BackgammonRules.newGame(BackgammonDiceRng.seed(seed)),
            )
        }

        // ---- state ----

        /** Shows [record]: the legal moves for a human to move, cleared selection and hint. */
        private fun show(
            record: BackgammonRecord,
            event: BackgammonVisualEvent? = null,
            loading: Boolean? = null,
            sheetOpen: Boolean? = null,
        ) {
            val human = !record.game.isOver && record.setup.isHuman(record.game.sideToMove)
            val legal = if (human) BackgammonRules.legalMoves(record.game) else emptyList()
            val noMove = record.game.rolled && BackgammonRules.hasNoLegalMove(record.game)
            update {
                copy(
                    record = record,
                    legalMoves = legal,
                    selected = null,
                    targets = emptyList(),
                    hint = null,
                    noLegalMove = noMove,
                    event = event ?: this.event,
                    loading = loading ?: this.loading,
                    sheetOpen = sheetOpen ?: this.sheetOpen,
                )
            }
            // The music's tension follows the table, and only when a new position is shown.
            if (record.game !== tensionGame) {
                tensionGame = record.game
                audio.setTension(BackgammonTension.of(record.game))
            }
        }

        private fun onVisibility(current: MiniAppVisibility) {
            val active = current == MiniAppVisibility.ACTIVE
            if (active == state().active) return
            update { copy(active = active) }
            if (active) {
                // A fade sent while hidden was rejected; restore the full music first.
                thinkingAudio(false)
                continueTurn()
            } else {
                cancelAi()
                hintJob?.cancel()
                passJob?.cancel()
                update { copy(hint = null) }
                save()
            }
        }

        // ---- persistence ----

        private fun save() {
            val snapshot = record() ?: return
            scope.launch { safely { repository.saveGame(snapshot) } }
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
            hintJob?.cancel()
            passJob?.cancel()
            super.dispose()
        }
    }

    companion object {
        /** The AI waits this long after its roll before its first move. */
        const val AI_ROLL_PAUSE_MILLIS = 400L

        /** The AI's moves follow each other this far apart (a 260 ms move plus a 160 ms pause). */
        const val AI_MOVE_MILLIS = 420L

        /** "No legal move" passes a human's turn after this long (or on Done). */
        const val HUMAN_PASS_MILLIS = 1_500L

        /** "No legal move" passes the AI's turn after this long. */
        const val AI_PASS_MILLIS = 900L
    }
}
