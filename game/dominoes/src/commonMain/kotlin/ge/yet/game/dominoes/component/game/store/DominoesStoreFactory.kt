package ge.yet.game.dominoes.component.game.store

import com.arkivanov.mvikotlin.core.store.Reducer
import com.arkivanov.mvikotlin.core.store.SimpleBootstrapper
import com.arkivanov.mvikotlin.core.store.Store
import com.arkivanov.mvikotlin.core.store.StoreFactory
import com.arkivanov.mvikotlin.extensions.coroutines.CoroutineExecutor
import dev.zacsweers.metro.Inject
import ge.yet.game.dominoes.ai.DominoesAiRunner
import ge.yet.game.dominoes.ai.DominoesStrategy
import ge.yet.game.dominoes.ai.DominoesView
import ge.yet.game.dominoes.audio.DominoesAudioPlayer
import ge.yet.game.dominoes.audio.DominoesTension
import ge.yet.game.dominoes.component.game.DominoesVisualEvent
import ge.yet.game.dominoes.component.game.store.DominoesStore.DominoesDraft
import ge.yet.game.dominoes.component.game.store.DominoesStore.DominoesThinking
import ge.yet.game.dominoes.component.game.store.DominoesStore.Intent
import ge.yet.game.dominoes.component.game.store.DominoesStore.Label
import ge.yet.game.dominoes.component.game.store.DominoesStore.State
import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.DominoesRecord.Companion.HUMAN
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.RoundEndKind
import ge.yet.game.dominoes.domain.model.Tile
import ge.yet.game.dominoes.domain.repository.DominoesRepository
import ge.yet.game.dominoes.domain.repository.DominoesRestored
import ge.yet.game.dominoes.engine.DominoesRules
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.api.MiniAppVisibilitySource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.TimeSource

/** Seeds the shuffle of each new match; replaceable in tests. */
internal fun interface DominoesSeeds {
    fun next(): Long
}

@Inject
internal class DefaultDominoesSeeds : DominoesSeeds {
    override fun next(): Long = Random.nextLong()
}

/** The clock behind the "Thinking" bar; tests use the test scheduler's. */
internal fun interface DominoesClock {
    fun source(): TimeSource
}

@Inject
internal class DefaultDominoesClock : DominoesClock {
    override fun source(): TimeSource = TimeSource.Monotonic
}

@Inject
internal class DominoesStoreFactory(
    private val storeFactory: StoreFactory,
    private val repository: DominoesRepository,
    private val visibility: MiniAppVisibilitySource,
    private val ai: DominoesAiRunner,
    private val audio: DominoesAudioPlayer,
    private val seeds: DominoesSeeds,
    private val clock: DominoesClock,
) {
    fun create(): DominoesStore =
        object : DominoesStore, Store<Intent, State, Label> by storeFactory.create(
            name = "DominoesStore",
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
        private var passJob: Job? = null
        private var roundEndJob: Job? = null
        private var thinkingAudioJob: Job? = null
        private var nextEventId = 1L
        private var lastMatchId = 0L
        private var tensionMatch: DominoesMatch? = null

        private fun update(transform: State.() -> State) {
            dispatch(Msg(transform))
        }

        private fun record(): DominoesRecord? = state().record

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
                DominoesRestored(record = null, corrupt = false, levelsBeaten = emptySet(), tutorialSeen = false)
            }
            val saved = restored.record
            val draft = saved?.setup?.let { DominoesDraft(it.opponents, it.level) } ?: DominoesDraft()
            update { copy(draft = draft, levelsBeaten = restored.levelsBeaten, tutorialSeen = restored.tutorialSeen) }
            scope.launch { visibility.visibility.collect(::onVisibility) }
            audio.start()
            if (saved != null) {
                lastMatchId = saved.matchId
                // A finished match reopens on its result panel, whose New match opens the sheet.
                show(saved, loading = false, sheetOpen = false)
                // A finished round goes straight to its result; an AI's turn starts again.
                continueTurn()
                return
            }
            // No (readable) match: a dealt table under the new-match sheet; play starts with Deal.
            show(newRecord(draft), loading = false, sheetOpen = true, preview = true)
            update { copy(corruptSave = restored.corrupt) }
        }

        override fun executeIntent(intent: Intent) {
            val state = state()
            if (state.loading) return
            when (intent) {
                is Intent.SelectTile -> onSelect(intent.tile)
                is Intent.PlayOn -> onPlayOn(intent.end)
                is Intent.Drop -> onDrop(intent.tile, intent.end)
                Intent.ClearSelection -> clearSelection()
                Intent.Draw -> if (state.canDraw) humanDraw()
                Intent.Pass -> if (state.canPass) humanPass()
                Intent.NextRound -> onNextRound()
                Intent.OpenNewMatch -> update { copy(sheetOpen = true) }
                Intent.DismissNewMatch -> if (!state.preview) update { copy(sheetOpen = false) }
                is Intent.EditDraft -> update { copy(draft = intent.draft) }
                Intent.NewMatch -> startMatch(state.draft)
                Intent.Review -> update { copy(reviewing = true, selected = null, legalEnds = emptyList()) }
                is Intent.EventPlayed -> update { copy(playedEventId = maxOf(playedEventId, intent.id)) }
                Intent.CompleteTutorial -> if (!state.tutorialSeen) {
                    update { copy(tutorialSeen = true) }
                    scope.launch { safely { repository.markTutorialSeen() } }
                }
                Intent.DismissNote -> update { copy(corruptSave = false) }
            }
        }

        // ---- the player's turn ----

        private fun onSelect(tile: Tile) {
            val state = state()
            if (!state.interactive) return
            val round = state.round ?: return
            if (tile !in round.hands[HUMAN]) return
            if (state.selected == tile) {
                if (state.legalEnds.size == 1) humanPlay(tile, state.legalEnds.single()) else clearSelection()
                return
            }
            val ends = DominoesRules.legalEnds(round, tile)
            if (ends.isEmpty()) {
                refuse(tile, null)
                return
            }
            update { copy(selected = tile, legalEnds = ends) }
            audio.onSelect()
        }

        private fun onPlayOn(end: LineEnd) {
            val state = state()
            if (!state.interactive) return
            val tile = state.selected ?: return
            playOrRefuse(tile, end)
        }

        private fun onDrop(tile: Tile, end: LineEnd) {
            val state = state()
            if (!state.interactive) return
            if (tile !in state.round!!.hands[HUMAN]) return
            playOrRefuse(tile, end)
        }

        private fun playOrRefuse(tile: Tile, end: LineEnd) {
            val round = state().round ?: return
            if (DominoesRules.isLegal(round, DominoesMove.Play(tile, end))) humanPlay(tile, end) else refuse(tile, end)
        }

        private fun clearSelection() {
            if (state().selected != null) update { copy(selected = null, legalEnds = emptyList()) }
        }

        private fun refuse(tile: Tile, end: LineEnd?) {
            audio.onIllegal()
            update { copy(selected = null, legalEnds = emptyList(), event = DominoesVisualEvent.Refused(nextEventId++, tile, end)) }
        }

        private fun humanPlay(tile: Tile, end: LineEnd) {
            apply(DominoesMove.Play(tile, end))
            continueTurn()
        }

        private fun humanDraw() {
            apply(DominoesMove.Draw)
            continueTurn()
        }

        private fun humanPass() {
            apply(DominoesMove.Pass)
            continueTurn()
        }

        // ---- shared turn steps ----

        /** Makes [move] for the seat to act, shows it with its event and sound, and saves. */
        private fun apply(move: DominoesMove) {
            val record = record() ?: return
            val round = record.round
            val seat = round.toAct
            val match = DominoesRules.apply(record.match, move)
            val next = record.copy(match = match)
            val event = when (move) {
                is DominoesMove.Play -> DominoesVisualEvent.Played(nextEventId++, match.round.line.last!!)
                DominoesMove.Draw -> DominoesVisualEvent.Drew(nextEventId++, seat, match.round.hands[seat].last().takeIf { seat == HUMAN })
                DominoesMove.Pass -> DominoesVisualEvent.Passed(nextEventId++, seat)
            }
            show(next, event = event)
            when (move) {
                is DominoesMove.Play -> audio.onPlay()
                DominoesMove.Draw -> audio.onDraw()
                DominoesMove.Pass -> {
                    audio.onPass()
                    showPass(seat)
                }
            }
            save()
            if (match.round.isOver) onRoundOver(next)
        }

        /** "Pass" shows on [seat] for [PASS_MILLIS]; the next AI waits for it. */
        private fun showPass(seat: Int) {
            passJob?.cancel()
            update { copy(passSeat = seat) }
            passJob = scope.launch {
                delay(PASS_MILLIS)
                update { copy(passSeat = null) }
            }
        }

        /** Whatever the table needs now: an AI plays, or a finished round goes to its result. */
        private fun continueTurn() {
            val state = state()
            val record = state.record ?: return
            if (state.preview || !state.active || state.reviewing || state.loading) return
            val round = record.round
            when {
                round.isOver -> if (roundEndJob?.isActive != true) publishRoundEnd(record)
                round.toAct != HUMAN -> startAi()
            }
        }

        // ---- the AI turns ----

        private fun startAi() {
            if (aiJob?.isActive == true) return
            val matchId = record()?.matchId ?: return
            aiJob = scope.launch {
                while (true) {
                    passJob?.join()
                    val state = state()
                    val record = state.record ?: return@launch
                    val round = record.round
                    if (record.matchId != matchId || round.isOver || round.toAct == HUMAN || !state.active || state.reviewing) {
                        return@launch
                    }
                    aiTurn(record)
                }
            }
        }

        /**
         * One AI turn: "Thinking" from the start; draws one by one [AI_DRAW_MILLIS] apart while
         * it cannot play; the play (or the pass) no sooner than [AI_MIN_THINK_MILLIS] after the start.
         */
        private suspend fun aiTurn(start: DominoesRecord) {
            val seat = start.round.toAct
            val level = start.setup.level
            update { copy(thinking = DominoesThinking(seat, clock.source().markNow(), AI_MIN_THINK_MILLIS, level.maxThinkMillis)) }
            thinkingAudio(true)
            val minimum = scope.launch { delay(AI_MIN_THINK_MILLIS) }
            try {
                while (DominoesRules.canDraw(record()!!.round)) {
                    delay(AI_DRAW_MILLIS)
                    if (!sameTurn(start, seat)) return
                    apply(DominoesMove.Draw)
                    if (record()!!.round.isOver) return
                }
                val round = record()!!.round
                val move: DominoesMove = if (DominoesRules.canPlay(round)) {
                    val view = DominoesView.of(round)
                    try {
                        ai.choose(view, level).takeIf { DominoesRules.isLegal(round, it) } ?: DominoesStrategy.club(view)
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        DominoesStrategy.club(view)
                    }
                } else {
                    DominoesMove.Pass
                }
                minimum.join()
                if (!sameTurn(start, seat)) return
                stopThinking()
                apply(move)
            } catch (cancellation: CancellationException) {
                minimum.cancel()
                stopThinking()
                throw cancellation
            } finally {
                if (state().thinking?.seat == seat) stopThinking()
            }
        }

        private fun sameTurn(start: DominoesRecord, seat: Int): Boolean {
            val current = record() ?: return false
            return current.matchId == start.matchId && current.round.number == start.round.number &&
                !current.round.isOver && current.round.toAct == seat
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

        // ---- round and match end ----

        /** Book-keeping at once (levels beaten); the visual sequence follows the last play. */
        private fun onRoundOver(record: DominoesRecord) {
            val match = record.match
            val matchWinner = match.result?.winner
            if (matchWinner == HUMAN) {
                val level = record.setup.level.number
                val beaten = state().levelsBeaten
                if (level !in beaten) {
                    val next = beaten + level
                    update { copy(levelsBeaten = next, newBestLevel = level) }
                    scope.launch { safely { repository.saveLevelsBeaten(next) } }
                }
            }
            roundEndJob?.cancel()
            update { copy(roundEnding = true) }
            roundEndJob = scope.launch {
                try {
                    playRoundEnd(record)
                } finally {
                    update { copy(roundEnding = false) }
                }
                publishRoundEnd(record)
            }
        }

        private suspend fun playRoundEnd(record: DominoesRecord) {
            val result = record.round.result ?: return
            delay(ROUND_END_STEP_MILLIS)
            when (result.kind) {
                RoundEndKind.DOMINO -> {
                    update { copy(event = DominoesVisualEvent.Domino(nextEventId++, result.winner!!)) }
                    audio.onDomino()
                }
                RoundEndKind.BLOCK -> {
                    update { copy(event = DominoesVisualEvent.Blocked(nextEventId++, result.winner, result.points)) }
                    audio.onBlock()
                }
            }
            val winner = result.winner
            if (winner != null && result.points > 0) {
                delay(ROUND_END_STEP_MILLIS)
                update { copy(event = DominoesVisualEvent.RoundPoints(nextEventId++, winner, result.points)) }
                audio.onRoundPoints(toPlayer = winner == HUMAN)
                delay(RAIL_MILLIS)
            }
            val matchResult = record.match.result ?: return
            delay(ROUND_END_STEP_MILLIS)
            update { copy(event = DominoesVisualEvent.MatchWon(nextEventId++, matchResult.winner)) }
            if (matchResult.winner == HUMAN) audio.onMatchWin() else audio.onMatchLoss()
            if (state().newBestLevel != null) audio.onNewBest()
            delay(MATCH_MILLIS)
        }

        private fun publishRoundEnd(record: DominoesRecord) {
            if (record.match.isOver) {
                publish(Label.MatchEnded(record.matchId))
            } else {
                publish(Label.RoundEnded(record.matchId, record.round.number))
            }
        }

        private fun onNextRound() {
            val state = state()
            val record = state.record ?: return
            if (state.preview || !record.round.isOver || record.match.isOver || state.roundEnding) return
            val next = record.copy(match = DominoesRules.nextRound(record.match))
            show(next)
            update { copy(reviewing = false) }
            save()
            continueTurn()
        }

        // ---- new match ----

        private fun startMatch(draft: DominoesDraft) {
            cancelAi()
            passJob?.cancel()
            roundEndJob?.cancel()
            val record = newRecord(draft)
            show(record, sheetOpen = false, preview = false)
            update { copy(reviewing = false, newBestLevel = null, corruptSave = false, passSeat = null, roundEnding = false) }
            save()
            continueTurn()
        }

        private fun newRecord(draft: DominoesDraft): DominoesRecord {
            val seed = seeds.next()
            val setup = DominoesSetup(opponents = draft.opponents.coerceIn(1, 3), level = draft.level)
            lastMatchId += 1
            return DominoesRecord(
                matchId = lastMatchId,
                setup = setup,
                seed = seed,
                match = DominoesRules.newMatch(setup.playerCount, seed),
            )
        }

        // ---- state ----

        /** Shows [record]: the player's legal plays when it is their turn; the selection is cleared. */
        private fun show(
            record: DominoesRecord,
            event: DominoesVisualEvent? = null,
            loading: Boolean? = null,
            sheetOpen: Boolean? = null,
            preview: Boolean? = null,
        ) {
            val round = record.round
            val previewing = preview ?: state().preview
            val legal = if (!previewing && !round.isOver && round.toAct == HUMAN) DominoesRules.legalPlays(round) else emptyList()
            update {
                copy(
                    record = record,
                    legalPlays = legal,
                    selected = null,
                    legalEnds = emptyList(),
                    event = event ?: this.event,
                    loading = loading ?: this.loading,
                    sheetOpen = sheetOpen ?: this.sheetOpen,
                    preview = previewing,
                )
            }
            // The music's tension follows the table, and only when a new table is shown.
            if (record.match !== tensionMatch) {
                tensionMatch = record.match
                audio.setTension(DominoesTension.of(record.match))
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
                passJob?.cancel()
                roundEndJob?.cancel()
                update { copy(passSeat = null, roundEnding = false) }
                save()
            }
        }

        // ---- persistence ----

        private fun save() {
            if (state().preview) return
            val snapshot = record() ?: return
            scope.launch { safely { repository.saveMatch(snapshot) } }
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
            passJob?.cancel()
            roundEndJob?.cancel()
            super.dispose()
        }
    }

    companion object {
        /** An AI plays no sooner than this after its turn starts. */
        const val AI_MIN_THINK_MILLIS = 500L

        /** An AI's draws come this far apart. */
        const val AI_DRAW_MILLIS = 180L

        /** "Pass" shows on the seat this long; the next AI waits for it. */
        const val PASS_MILLIS = 900L

        /** The pause between the steps of the round-end sequence (the last play lands, Domino or Blocked). */
        const val ROUND_END_STEP_MILLIS = 400L

        /** The rail marker moves (`combo` 600 ms). */
        const val RAIL_MILLIS = 600L

        /** The match win (`combo` 900 ms). */
        const val MATCH_MILLIS = 900L
    }
}
