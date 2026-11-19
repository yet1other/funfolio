package ge.yet.game.checkers.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.ai.CheckersAiRunner
import ge.yet.game.checkers.audio.CheckersAudioPlayer
import ge.yet.game.checkers.audio.CheckersTension
import ge.yet.game.checkers.component.game.CheckersVisualEvent
import ge.yet.game.checkers.component.game.store.CheckersStore.CheckersDraft
import ge.yet.game.checkers.component.game.store.CheckersStore.Intent
import ge.yet.game.checkers.component.game.store.CheckersStore.Label
import ge.yet.game.checkers.component.game.store.CheckersStore.State
import ge.yet.game.checkers.component.game.store.CheckersStore.Thinking
import ge.yet.game.checkers.domain.model.CheckersEnd
import ge.yet.game.checkers.domain.model.CheckersMode
import ge.yet.game.checkers.domain.model.CheckersPosition
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.model.CheckersSetup
import ge.yet.game.checkers.domain.model.CheckersSideChoice
import ge.yet.game.checkers.domain.repository.CheckersRepository
import ge.yet.game.checkers.domain.repository.CheckersRestored
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersMove
import ge.yet.game.checkers.domain.rules.CheckersOutcome
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

/** Picks White or Black for [CheckersSideChoice.RANDOM]; replaceable in tests. */
internal fun interface CheckersCoin {
    fun flip(): CheckersColor
}

@Inject
internal class DefaultCheckersCoin : CheckersCoin {
    override fun flip(): CheckersColor = if (Random.nextBoolean()) CheckersColor.WHITE else CheckersColor.BLACK
}

@Inject
internal class CheckersStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: CheckersRepository,
    private val visibility: MiniAppVisibilitySource,
    private val ai: CheckersAiRunner,
    private val audio: CheckersAudioPlayer,
    private val coin: CheckersCoin,
) {
    fun create(): CheckersStore =
        object : CheckersStore, Store<Intent, State, Label> by storeFactory.create(
            name = "CheckersStore",
            initialState = State(active = visibility.visibility.value == MiniAppVisibility.ACTIVE),
            bootstrapper = SimpleBootstrapper(Action.Init),
            executorFactory = ::ExecutorImpl,
            reducer = ReducerImpl,
        ) {}

    private sealed interface Action {
        data object Init : Action
    }

    private data class Msg(val transform: State.() -> State)

    private object ReducerImpl : Reducer<State, Msg> {
        override fun State.reduce(msg: Msg): State = msg.transform(this)
    }

    private inner class ExecutorImpl : CoroutineExecutor<Intent, Action, State, Msg, Label>() {
        private var rules: CheckersRules = CheckersRules.standard()
        private var record: CheckersRecord = CheckersRecord(gameId = 0, setup = CheckersSetup())
        private var aiJob: Job? = null
        private var hintJob: Job? = null
        private var tutorialJob: Job? = null
        private var nextEventId = 1L
        private var nextThinkId = 1L

        private var tensionPosition: CheckersPosition? = null

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
            // The music's intensity follows the position, and only when a new position is shown.
            val position = state().position
            if (position != null && position !== tensionPosition) {
                tensionPosition = position
                audio.setTension(CheckersTension.of(position))
            }
        }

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
                CheckersRestored(null, corrupt = false, lastLevel = null, levelsBeaten = emptySet(), tutorialSeen = false)
            }
            val draft = CheckersDraft(
                mode = restored.record?.setup?.mode ?: CheckersMode.AI,
                level = restored.record?.setup?.level ?: restored.lastLevel ?: CheckersAiLevel.CASUAL,
                side = if (restored.record?.setup?.humanColor == CheckersColor.BLACK) CheckersSideChoice.BLACK else CheckersSideChoice.WHITE,
            )
            update { copy(draft = draft, levelsBeaten = restored.levelsBeaten, tutorialSeen = restored.tutorialSeen) }
            scope.launch { visibility.visibility.collect(::onVisibility) }
            audio.start()

            if (!restored.tutorialSeen) {
                startTutorial()
                return
            }
            val saved = restored.record
            var corrupt = restored.corrupt
            if (saved != null) {
                val replayed = try {
                    CheckersRules.fromMoves(saved.startFen, saved.moves)
                } catch (_: IllegalArgumentException) {
                    null
                }
                if (replayed != null) {
                    rules = replayed
                    record = saved
                    val position = CheckersPosition.of(record, rules)
                    // A finished game reopens on its result panel, whose New game opens the sheet.
                    // An open sheet under the panel would be a modal that no input can close.
                    update { copy(loading = false, position = position, sheetOpen = false) }
                    if (position.isOver) publish(Label.GameEnded(record.gameId)) else maybeStartAi()
                    return
                }
                corrupt = true
            }
            rules = CheckersRules.standard()
            record = CheckersRecord(gameId = (saved?.gameId ?: 0L) + 1L, setup = draft.toSetup(CheckersColor.WHITE))
            update { copy(loading = false, position = CheckersPosition.of(record, rules), sheetOpen = true, corruptSave = corrupt) }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            when (intent) {
                is Intent.TapSquare -> onTap(intent.square)
                is Intent.Drag -> onDrag(intent.from, intent.through)
                Intent.Undo -> onUndo()
                Intent.Hint -> onHint()
                Intent.OpenNewGame -> if (state.tutorial == null) update { copy(sheetOpen = true) }
                Intent.DismissNewGame -> update { copy(sheetOpen = false) }
                is Intent.EditDraft -> update { copy(draft = intent.draft) }
                Intent.StartGame -> if (state.tutorial == null) startGame(state.draft)
                Intent.Resign -> onResign()
                Intent.SkipTutorial -> if (state.tutorial != null) finishTutorial()
                Intent.DismissNote -> update { copy(corruptSave = false) }
            }
        }

        // ---- input ----

        private fun canMove(state: State): Boolean {
            val position = state.position ?: return false
            return state.active && position.humanToMove && state.thinking == null
        }

        private fun isOwn(position: CheckersPosition, square: Int): Boolean {
            val piece = position.pieces[square] ?: return false
            return if (position.setup.mode == CheckersMode.AI) piece.color == position.setup.humanColor else piece.color == position.sideToMove
        }

        private fun onTap(square: Int) {
            // The hint is shown until the next tap.
            if (state().hint != null) {
                hintJob?.cancel()
                update { copy(hint = null) }
            }
            val state = state()
            val position = state.position ?: return
            if (position.isOver) return
            // A tap on a knot extends the stitch path.
            if (state.path.isNotEmpty() && square in state.landings && canMove(state)) {
                extendPath(square)
                return
            }
            // A tap on a dot plays the step.
            state.steps.firstOrNull { it.to == square }?.let { step ->
                if (canMove(state)) playHuman(step)
                return
            }
            if (isOwn(position, square)) {
                if (state.selected == square && state.path.size <= 1) {
                    clearSelection()
                    return
                }
                select(square)
                return
            }
            // An empty dark cell while a piece is selected: an illegal step.
            val selected = state.selected
            if (selected != null && CheckersSquare.isDark(square) && position.pieces[square] == null) {
                blocked(selected, square)
                return
            }
            clearSelection()
        }

        private fun select(square: Int) {
            val state = state()
            val position = state.position ?: return
            val movable = canMove(state)
            if (movable && position.mustCapture.isNotEmpty() && square !in position.mustCapture) {
                // This piece cannot move while another must capture.
                blocked(square, null)
                return
            }
            val path = listOf(square)
            val landings = if (movable) rules.nextLandings(path) else emptyList()
            val steps = if (movable && position.mustCapture.isEmpty()) rules.legalMovesFrom(square) else emptyList()
            update { copy(selected = square, path = if (landings.isEmpty()) emptyList() else path, landings = landings, steps = steps) }
            audio.onSelect()
        }

        private fun clearSelection() = update { copy(selected = null, path = emptyList(), landings = emptyList(), steps = emptyList()) }

        private fun extendPath(landing: Int) {
            val state = state()
            val path = state.path + landing
            val completions = rules.completions(path)
            if (completions.isEmpty()) return
            audio.onLanding(path.size - 1)
            val landings = rules.nextLandings(path)
            val complete = completions.size == 1
            update {
                copy(
                    path = path,
                    landings = if (complete) emptyList() else landings,
                    event = CheckersVisualEvent.Landing(nextEventId++, landing, path.size - 1),
                )
            }
            // The player confirms only at a real branch: one completion left plays at once.
            if (complete) playHuman(completions.single())
        }

        private fun onDrag(from: Int, through: List<Int>) {
            val state = state()
            val position = state.position ?: return
            if (!canMove(state) || !isOwn(position, from) || position.isOver) {
                blocked(from, through.lastOrNull())
                return
            }
            if (state.selected != from) select(from)
            val now = state()
            if (now.selected != from) return
            if (now.path.isNotEmpty()) {
                // Follow the landings the finger crossed, in order.
                for (square in through) {
                    if (state().path.isEmpty()) break
                    if (square in state().landings) extendPath(square)
                }
                return
            }
            val target = through.lastOrNull() ?: return
            val step = now.steps.firstOrNull { it.to == target }
            if (step != null) playHuman(step) else blocked(from, target)
        }

        private fun blocked(from: Int, toward: Int?) {
            audio.onBlocked()
            val mustCapture = state().position?.mustCapture?.isNotEmpty() == true
            update {
                copy(
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    event = CheckersVisualEvent.Blocked(nextEventId++, from, toward, mustCapture),
                )
            }
        }

        private fun playHuman(move: CheckersMove) {
            hintJob?.cancel()
            update { copy(hint = null) }
            applyMove(move)
            val step = state().tutorial ?: return
            tutorialJob?.cancel()
            tutorialJob = scope.launch {
                delay(TUTORIAL_STEP_PAUSE_MILLIS + move.captured.size * JUMP_MILLIS)
                when (step) {
                    CheckersTutorialStep.STEP -> loadTutorial(CheckersTutorialStep.CAPTURE)
                    CheckersTutorialStep.CAPTURE -> loadTutorial(CheckersTutorialStep.DOUBLE_JUMP)
                    CheckersTutorialStep.DOUBLE_JUMP -> finishTutorial()
                }
            }
        }

        // ---- plies ----

        private fun applyMove(move: CheckersMove) {
            if (!rules.doMove(move)) return
            record = record.copy(moves = record.moves + move.notation)
            val position = CheckersPosition.of(record, rules)
            val ply = requireNotNull(position.lastPly)
            update {
                copy(
                    position = position,
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    event = CheckersVisualEvent.Moved(nextEventId++, ply, position.end),
                )
            }
            if (move.isCapture) repeat(move.captured.size) { audio.onHop() } else audio.onStep()
            if (move.promotes) audio.onKing()
            val end = position.end
            if (end != null) {
                val winner = end.winner
                val setup = position.setup
                when {
                    winner == null -> audio.onDraw()
                    setup.mode == CheckersMode.AI && winner != setup.humanColor -> audio.onLoss()
                    else -> audio.onWin()
                }
            }
            if (state().tutorial != null) return
            save()
            if (end != null) onGameEnded(position) else maybeStartAi()
        }

        private fun onGameEnded(position: CheckersPosition) {
            cancelAi()
            val setup = position.setup
            if (setup.mode == CheckersMode.AI && position.end?.winner == setup.humanColor && position.end is CheckersEnd.ByRule) {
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

        private fun onUndo() {
            if (!state().undoAvailable) return
            cancelAi()
            hintJob?.cancel()
            val setup = record.setup
            if (setup.mode == CheckersMode.AI) {
                while (rules.plyCount > 0) {
                    if (!rules.undoMove()) break
                    record = record.copy(moves = record.moves.dropLast(1))
                    if (rules.sideToMove == setup.humanColor) break
                }
            } else {
                rules.undoMove()
                record = record.copy(moves = record.moves.dropLast(1))
            }
            record = record.copy(resignedBy = null)
            update {
                copy(
                    position = CheckersPosition.of(record, rules),
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    hint = null,
                    thinking = null,
                    event = CheckersVisualEvent.Undone(nextEventId++),
                )
            }
            save()
            maybeStartAi()
        }

        private fun onResign() {
            val state = state()
            val position = state.position ?: return
            if (state.tutorial != null || position.isOver || position.setup.mode != CheckersMode.AI) return
            cancelAi()
            record = record.copy(resignedBy = position.setup.humanColor)
            val ended = CheckersPosition.of(record, rules)
            update { copy(position = ended, sheetOpen = false, selected = null, event = CheckersVisualEvent.Resigned(nextEventId++, requireNotNull(ended.end))) }
            audio.onLoss()
            save()
            onGameEnded(ended)
        }

        private fun startGame(draft: CheckersDraft) {
            cancelAi()
            hintJob?.cancel()
            val human = when (draft.side) {
                CheckersSideChoice.WHITE -> CheckersColor.WHITE
                CheckersSideChoice.BLACK -> CheckersColor.BLACK
                CheckersSideChoice.RANDOM -> coin.flip()
            }
            rules = CheckersRules.standard()
            record = CheckersRecord(gameId = record.gameId + 1, setup = draft.toSetup(human))
            update {
                copy(
                    position = CheckersPosition.of(record, rules),
                    sheetOpen = false,
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    hint = null,
                    thinking = null,
                    corruptSave = false,
                    newBestLevel = null,
                    event = null,
                )
            }
            save()
            if (draft.mode == CheckersMode.AI) scope.launch { safely { repository.saveLastLevel(draft.level) } }
            maybeStartAi()
        }

        // ---- AI and hint ----

        private fun maybeStartAi() {
            val state = state()
            val position = state.position ?: return
            val aiColor = position.setup.aiColor ?: return
            if (state.tutorial != null || position.isOver || position.sideToMove != aiColor || !state.active) return
            if (aiJob?.isActive == true) return
            val level = position.setup.level
            val gameId = record.gameId
            val ply = rules.plyCount
            update { copy(thinking = Thinking(nextThinkId++, level.maxThinkMillis), selected = null, path = emptyList(), landings = emptyList(), steps = emptyList()) }
            aiJob = scope.launch {
                val started = TimeSource.Monotonic.markNow()
                val move = try {
                    ai.think(rules, level, hint = false)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
                val wait = MIN_REPLY_MILLIS - started.elapsedNow().inWholeMilliseconds
                if (wait > 0) delay(wait)
                update { copy(thinking = null) }
                if (move != null && record.gameId == gameId && rules.plyCount == ply && rules.isLegal(move)) applyMove(move)
            }
        }

        private fun cancelAi() {
            aiJob?.cancel()
            aiJob = null
            if (state().thinking != null) update { copy(thinking = null) }
        }

        private fun onHint() {
            if (!state().hintAvailable) return
            hintJob?.cancel()
            val ply = rules.plyCount
            hintJob = scope.launch {
                val move = try {
                    ai.think(rules, CheckersAiLevel.Hint, hint = true)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                } ?: return@launch
                if (rules.plyCount != ply) return@launch
                record = record.copy(hintsUsed = record.hintsUsed + 1)
                update { copy(hint = move, position = position?.copy(record = record)) }
                save()
                delay(HINT_MILLIS)
                update { copy(hint = null) }
            }
        }

        private fun onVisibility(current: MiniAppVisibility) {
            val active = current == MiniAppVisibility.ACTIVE
            if (active == state().active) return
            update { copy(active = active) }
            if (active) {
                maybeStartAi()
            } else {
                cancelAi()
                hintJob?.cancel()
                // A half-built capture path is not kept.
                update { copy(hint = null, selected = null, path = emptyList(), landings = emptyList(), steps = emptyList()) }
                save()
            }
        }

        // ---- tutorial ----

        private fun startTutorial() {
            update { copy(loading = false) }
            loadTutorial(CheckersTutorialStep.STEP)
        }

        private fun loadTutorial(step: CheckersTutorialStep) {
            val fen = when (step) {
                CheckersTutorialStep.STEP -> CheckersTutorialStep.STEP_FEN
                CheckersTutorialStep.CAPTURE -> CheckersTutorialStep.CAPTURE_FEN
                CheckersTutorialStep.DOUBLE_JUMP -> CheckersTutorialStep.DOUBLE_FEN
            }
            rules = CheckersRules.fromFen(fen)
            record = CheckersRecord(gameId = 0, setup = CheckersSetup(mode = CheckersMode.TWO_PLAYERS), startFen = fen)
            update {
                copy(
                    tutorial = step,
                    position = CheckersPosition.of(record, rules),
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    event = null,
                )
            }
        }

        private fun finishTutorial() {
            tutorialJob?.cancel()
            scope.launch { safely { repository.markTutorialSeen() } }
            rules = CheckersRules.standard()
            record = CheckersRecord(gameId = 1, setup = state().draft.toSetup(CheckersColor.WHITE))
            update {
                copy(
                    tutorial = null,
                    tutorialSeen = true,
                    position = CheckersPosition.of(record, rules),
                    selected = null,
                    path = emptyList(),
                    landings = emptyList(),
                    steps = emptyList(),
                    event = null,
                    sheetOpen = true,
                )
            }
        }

        // ---- persistence ----

        private fun save() {
            if (state().tutorial != null) return
            val snapshot = record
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
            aiJob?.cancel()
            hintJob?.cancel()
            tutorialJob?.cancel()
            super.dispose()
        }
    }

    private fun CheckersDraft.toSetup(human: CheckersColor) = CheckersSetup(mode = mode, level = level, humanColor = human)

    companion object {
        const val MIN_REPLY_MILLIS = 250L
        const val HINT_MILLIS = 2_000L
        const val TUTORIAL_STEP_PAUSE_MILLIS = 450L

        /** One jump of a capture plays in this long (`drop`). */
        const val JUMP_MILLIS = 180L
    }
}
