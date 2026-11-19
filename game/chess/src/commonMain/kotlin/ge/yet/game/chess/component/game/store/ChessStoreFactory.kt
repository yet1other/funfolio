package ge.yet.game.chess.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.ai.ChessAiRunner
import ge.yet.game.chess.audio.ChessAudioPlayer
import ge.yet.game.chess.audio.ChessTension
import ge.yet.game.chess.component.game.ChessVisualEvent
import ge.yet.game.chess.component.game.store.ChessStore.ChessDraft
import ge.yet.game.chess.component.game.store.ChessStore.Intent
import ge.yet.game.chess.component.game.store.ChessStore.Label
import ge.yet.game.chess.component.game.store.ChessStore.PendingPromotion
import ge.yet.game.chess.component.game.store.ChessStore.State
import ge.yet.game.chess.component.game.store.ChessStore.Thinking
import ge.yet.game.chess.domain.model.ChessEnd
import ge.yet.game.chess.domain.model.ChessMode
import ge.yet.game.chess.domain.model.ChessPosition
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.model.ChessSetup
import ge.yet.game.chess.domain.model.ChessSideChoice
import ge.yet.game.chess.domain.repository.ChessRepository
import ge.yet.game.chess.domain.repository.ChessRestored
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessOutcome
import ge.yet.game.chess.domain.rules.ChessPieceType
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

/** Picks White or Black for [ChessSideChoice.RANDOM]; replaceable in tests. */
internal fun interface ChessCoin {
    fun flip(): ChessColor
}

@Inject
internal class DefaultChessCoin : ChessCoin {
    override fun flip(): ChessColor = if (Random.nextBoolean()) ChessColor.WHITE else ChessColor.BLACK
}

@Inject
internal class ChessStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: ChessRepository,
    private val visibility: MiniAppVisibilitySource,
    private val ai: ChessAiRunner,
    private val audio: ChessAudioPlayer,
    private val coin: ChessCoin,
) {
    fun create(): ChessStore =
        object : ChessStore, Store<Intent, State, Label> by storeFactory.create(
            name = "ChessStore",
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
        private var rules: ChessRules = ChessRules.standard()
        private var record: ChessRecord = ChessRecord(gameId = 0, setup = ChessSetup())
        private var aiJob: Job? = null
        private var hintJob: Job? = null
        private var tutorialJob: Job? = null
        private var nextEventId = 1L
        private var nextThinkId = 1L

        private var tensionPosition: ChessPosition? = null

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
            // The music's intensity follows the position, and only when a new position is shown.
            val position = state().position
            if (position != null && position !== tensionPosition) {
                tensionPosition = position
                audio.setTension(ChessTension.of(position))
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
                ChessRestored(record = null, corrupt = false, lastLevel = null, levelsBeaten = emptySet(), tutorialSeen = false)
            }
            val draft = ChessDraft(
                mode = restored.record?.setup?.mode ?: ChessMode.AI,
                level = restored.record?.setup?.level ?: restored.lastLevel ?: ChessAiLevel.CASUAL,
                side = when (restored.record?.setup?.humanColor) {
                    ChessColor.BLACK -> ChessSideChoice.BLACK
                    else -> ChessSideChoice.WHITE
                },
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
                    ChessRules.fromSan(saved.startFen, saved.sans)
                } catch (_: IllegalArgumentException) {
                    null
                }
                if (replayed != null) {
                    rules = replayed
                    record = saved
                    val position = ChessPosition.of(record, rules)
                    // A finished game reopens on its result panel, whose New game opens the sheet.
                    // An open sheet under the panel would be a modal that no input can close.
                    update { copy(loading = false, position = position, sheetOpen = false) }
                    if (position.isOver) publish(Label.GameEnded(record.gameId)) else maybeStartAi()
                    return
                }
                corrupt = true
            }
            // No (readable) game: a fresh board under the new-game sheet.
            rules = ChessRules.standard()
            record = ChessRecord(gameId = (saved?.gameId ?: 0L) + 1L, setup = draft.toSetup(ChessColor.WHITE))
            update {
                copy(loading = false, position = ChessPosition.of(record, rules), sheetOpen = true, corruptSave = corrupt)
            }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            when (intent) {
                is Intent.TapSquare -> onTap(intent.square)
                is Intent.Drop -> onDrop(intent.from, intent.to)
                is Intent.Promote -> onPromote(intent.type)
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
            return state.active && position.humanToMove && state.thinking == null && state.promotion == null
        }

        private fun onTap(square: Int) {
            // The hint is shown until the next tap.
            if (state().hint != null) {
                hintJob?.cancel()
                update { copy(hint = null) }
            }
            val state = state()
            val position = state.position ?: return
            if (state.promotion != null) {
                update { copy(promotion = null) } // tapping outside the picker cancels the move
                return
            }
            if (state.tutorial != null && !tutorialAllowsTap(state.tutorial, square)) return
            val piece = position.pieces[square]
            val selected = state.selected
            if (selected != null && state.targets.any { it.to == square } && canMove(state)) {
                playTarget(selected, square)
                return
            }
            if (selected == square) {
                update { copy(selected = null, targets = emptyList()) }
                return
            }
            val own = piece != null && if (position.setup.mode == ChessMode.AI) {
                piece.color == position.setup.humanColor
            } else {
                piece.color == position.sideToMove
            }
            if (own && !position.isOver) {
                val targets = if (canMove(state)) rules.legalMovesFrom(square) else emptyList()
                update { copy(selected = square, targets = targets) }
                audio.onSelect()
                if (state.tutorial == ChessTutorialStep.SELECT_KNIGHT) update { copy(tutorial = ChessTutorialStep.MOVE_KNIGHT) }
                return
            }
            if (selected != null) update { copy(selected = null, targets = emptyList()) }
        }

        private fun onDrop(from: Int, to: Int) {
            val state = state()
            if (state.tutorial == ChessTutorialStep.SELECT_KNIGHT || state.tutorial == ChessTutorialStep.MOVE_KNIGHT) {
                if (from != SQ_B1) return
            }
            if (from == to) return
            if (!canMove(state) || rules.legalMovesFrom(from).none { it.to == to }) {
                blocked(from)
                return
            }
            playTarget(from, to)
        }

        private fun playTarget(from: Int, to: Int) {
            val candidates = rules.legalMovesFrom(from).filter { it.to == to }
            if (candidates.isEmpty()) {
                blocked(from)
                return
            }
            if (candidates.size > 1 || candidates.first().promotion != null) {
                update { copy(promotion = PendingPromotion(from, to), selected = from, targets = emptyList()) }
                return
            }
            playHuman(candidates.first())
        }

        private fun onPromote(type: ChessPieceType?) {
            val pending = state().promotion ?: return
            if (type == null) {
                update { copy(promotion = null, selected = null, targets = emptyList()) }
                return
            }
            val move = rules.legalMovesFrom(pending.from).firstOrNull { it.to == pending.to && it.promotion == type }
            update { copy(promotion = null) }
            if (move != null) playHuman(move)
        }

        private fun blocked(from: Int) {
            audio.onBlocked()
            update { copy(selected = null, targets = emptyList(), event = ChessVisualEvent.Blocked(nextEventId++, from)) }
        }

        private fun playHuman(move: ChessMove) {
            hintJob?.cancel()
            update { copy(hint = null) }
            applyMove(move)
            when (state().tutorial) {
                ChessTutorialStep.SELECT_KNIGHT, ChessTutorialStep.MOVE_KNIGHT -> advanceTutorialToRook()
                ChessTutorialStep.CAPTURE_WITH_ROOK -> if (move.from == SQ_H1 && move.to == SQ_H3) {
                    tutorialJob = scope.launch {
                        delay(TUTORIAL_STEP_PAUSE_MILLIS)
                        finishTutorial()
                    }
                }
                null -> Unit
            }
        }

        // ---- plies ----

        private fun applyMove(move: ChessMove) {
            val san = rules.toSan(move)
            val gain = rules.capturedBy(move)?.let { ChessPosition.pawns(it.type) } ?: 0
            val castle = rules.isCastle(move)
            rules.playUnchecked(move)
            record = record.copy(sans = record.sans + san)
            val position = ChessPosition.of(record, rules)
            val ply = requireNotNull(position.lastPly)
            update {
                copy(
                    position = position,
                    selected = null,
                    targets = emptyList(),
                    promotion = null,
                    event = ChessVisualEvent.Moved(
                        id = nextEventId++,
                        ply = ply,
                        check = position.inCheck,
                        checkedKing = position.checkedKing,
                        end = position.end,
                        materialGain = gain,
                    ),
                )
            }
            if (move.promotion != null) audio.onPromote()
            audio.onMove(capture = ply.captured != null, castle = castle)
            val end = position.end
            when {
                end is ChessEnd.ByRule && end.outcome is ChessOutcome.Checkmate -> audio.onCheckmate()
                end != null -> audio.onDraw()
                position.inCheck -> audio.onCheck()
            }
            if (state().tutorial != null) return
            save()
            if (end != null) onGameEnded(position) else maybeStartAi()
        }

        private fun onGameEnded(position: ChessPosition) {
            cancelAi()
            val setup = position.setup
            val winner = position.end?.winner
            if (setup.mode == ChessMode.AI && winner == setup.humanColor && position.end is ChessEnd.ByRule) {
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
            val state = state()
            if (!state.undoAvailable) return
            cancelAi()
            hintJob?.cancel()
            val setup = record.setup
            if (setup.mode == ChessMode.AI) {
                // Take back the AI's reply (if any) and the player's last move; while the
                // AI thinks only the player's last ply goes.
                while (rules.plyCount > 0) {
                    rules.undoMove() ?: break
                    record = record.copy(sans = record.sans.dropLast(1))
                    // After the undo the side to move is the one whose ply was taken back.
                    if (rules.sideToMove == setup.humanColor) break
                }
            } else {
                rules.undoMove()
                record = record.copy(sans = record.sans.dropLast(1))
            }
            record = record.copy(resignedBy = null)
            val position = ChessPosition.of(record, rules)
            update {
                copy(
                    position = position,
                    selected = null,
                    targets = emptyList(),
                    promotion = null,
                    hint = null,
                    thinking = null,
                    event = ChessVisualEvent.Undone(nextEventId++),
                )
            }
            save()
            maybeStartAi()
        }

        private fun onResign() {
            val state = state()
            val position = state.position ?: return
            if (state.tutorial != null || position.isOver || position.setup.mode != ChessMode.AI) return
            cancelAi()
            record = record.copy(resignedBy = position.setup.humanColor)
            val ended = ChessPosition.of(record, rules)
            update {
                copy(
                    position = ended,
                    sheetOpen = false,
                    selected = null,
                    targets = emptyList(),
                    event = ChessVisualEvent.Resigned(nextEventId++, requireNotNull(ended.end)),
                )
            }
            audio.onDraw()
            save()
            onGameEnded(ended)
        }

        private fun startGame(draft: ChessDraft) {
            cancelAi()
            hintJob?.cancel()
            val human = when (draft.side) {
                ChessSideChoice.WHITE -> ChessColor.WHITE
                ChessSideChoice.BLACK -> ChessColor.BLACK
                ChessSideChoice.RANDOM -> coin.flip()
            }
            rules = ChessRules.standard()
            record = ChessRecord(gameId = record.gameId + 1, setup = draft.toSetup(human))
            update {
                copy(
                    position = ChessPosition.of(record, rules),
                    sheetOpen = false,
                    selected = null,
                    targets = emptyList(),
                    promotion = null,
                    hint = null,
                    thinking = null,
                    corruptSave = false,
                    newBestLevel = null,
                    event = null,
                )
            }
            save()
            if (draft.mode == ChessMode.AI) scope.launch { safely { repository.saveLastLevel(draft.level) } }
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
            update { copy(thinking = Thinking(nextThinkId++, level.maxThinkMillis), selected = null, targets = emptyList()) }
            aiJob = scope.launch {
                val started = TimeSource.Monotonic.markNow()
                val move = try {
                    ai.think(rules, level, withNoise = true)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                }
                val wait = MIN_REPLY_MILLIS - started.elapsedNow().inWholeMilliseconds
                if (wait > 0) delay(wait)
                update { copy(thinking = null) }
                if (move != null && record.gameId == gameId && rules.plyCount == ply && rules.isLegal(move)) {
                    applyMove(move)
                }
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
                    ai.think(rules, ChessAiLevel.Hint, withNoise = false)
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
                update { copy(hint = null) }
                save()
            }
        }

        // ---- tutorial ----

        private fun tutorialAllowsTap(step: ChessTutorialStep, square: Int): Boolean = when (step) {
            ChessTutorialStep.SELECT_KNIGHT -> square == SQ_B1
            ChessTutorialStep.MOVE_KNIGHT -> square == SQ_B1 || state().targets.any { it.to == square }
            ChessTutorialStep.CAPTURE_WITH_ROOK -> square == SQ_H1 || square == SQ_H3
        }

        private fun startTutorial() {
            rules = ChessRules.fromFen(ChessTutorialStep.KNIGHT_FEN)
            record = ChessRecord(gameId = 0, setup = ChessSetup(mode = ChessMode.TWO_PLAYERS), startFen = ChessTutorialStep.KNIGHT_FEN)
            update {
                copy(loading = false, tutorial = ChessTutorialStep.SELECT_KNIGHT, position = ChessPosition.of(record, rules))
            }
        }

        private fun advanceTutorialToRook() {
            tutorialJob?.cancel()
            tutorialJob = scope.launch {
                delay(TUTORIAL_STEP_PAUSE_MILLIS)
                rules = ChessRules.fromFen(ChessTutorialStep.ROOK_FEN)
                record = record.copy(startFen = ChessTutorialStep.ROOK_FEN, sans = emptyList())
                update {
                    copy(
                        tutorial = ChessTutorialStep.CAPTURE_WITH_ROOK,
                        position = ChessPosition.of(record, rules),
                        selected = null,
                        targets = emptyList(),
                        event = null,
                    )
                }
            }
        }

        private fun finishTutorial() {
            tutorialJob?.cancel()
            scope.launch { safely { repository.markTutorialSeen() } }
            rules = ChessRules.standard()
            val draft = state().draft
            record = ChessRecord(gameId = 1, setup = draft.toSetup(ChessColor.WHITE))
            update {
                copy(
                    tutorial = null,
                    tutorialSeen = true,
                    position = ChessPosition.of(record, rules),
                    selected = null,
                    targets = emptyList(),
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

    private fun ChessDraft.toSetup(human: ChessColor) = ChessSetup(mode = mode, level = level, humanColor = human)

    companion object {
        const val MIN_REPLY_MILLIS = 250L
        const val HINT_MILLIS = 2_000L
        const val TUTORIAL_STEP_PAUSE_MILLIS = 450L
        private val SQ_B1 = ChessSquare.of(1, 0)
        private val SQ_H1 = ChessSquare.of(7, 0)
        private val SQ_H3 = ChessSquare.of(7, 2)
    }
}
