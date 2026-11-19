package ge.yet.game.dominoes

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.ai.DominoesAiRunner
import ge.yet.game.dominoes.ai.DominoesView
import ge.yet.game.dominoes.audio.DominoesAudioPlayer
import ge.yet.game.dominoes.component.game.store.DominoesClock
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.component.game.store.DominoesStoreFactory
import ge.yet.game.dominoes.domain.model.DominoesMatch
import ge.yet.game.dominoes.domain.model.DominoesMove
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.DominoesRound
import ge.yet.game.dominoes.domain.model.DominoesSetup
import ge.yet.game.dominoes.domain.repository.DominoesRepository
import ge.yet.game.dominoes.domain.repository.DominoesRestored
import ge.yet.game.dominoes.engine.DominoesRng
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import kotlin.time.TimeSource

internal class FakeDominoesRepository(
    var record: DominoesRecord? = null,
    var corrupt: Boolean = false,
    var tutorialSeen: Boolean = true,
    var levelsBeaten: Set<Int> = emptySet(),
) : DominoesRepository {
    val saved = mutableListOf<DominoesRecord>()

    override suspend fun load() = DominoesRestored(record, corrupt, levelsBeaten, tutorialSeen)
    override suspend fun saveMatch(record: DominoesRecord) {
        this.record = record
        saved += record
    }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { levelsBeaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}

/** Plays the first legal tile at once (or suspends until cancelled); records its calls. */
internal class FakeDominoesAi : DominoesAiRunner {
    var calls = 0
    var suspendForever = false

    override suspend fun choose(view: DominoesView, level: DominoesAiLevel): DominoesMove.Play {
        calls++
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return view.legalPlays.first()
    }
}

internal class RecordingDominoesAudio : DominoesAudioPlayer {
    val events = mutableListOf<String>()
    val tensions = mutableListOf<Float>()
    val thinking = mutableListOf<Boolean>()
    override fun start() { events += "start" }
    override fun onSelect() { events += "select" }
    override fun onPlay() { events += "play" }
    override fun onDraw() { events += "draw" }
    override fun onPass() { events += "pass" }
    override fun onIllegal() { events += "illegal" }
    override fun onDomino() { events += "domino" }
    override fun onRoundPoints(toPlayer: Boolean) { events += if (toPlayer) "points_you" else "points_ai" }
    override fun onBlock() { events += "block" }
    override fun onMatchWin() { events += "match_win" }
    override fun onMatchLoss() { events += "match_loss" }
    override fun onNewBest() { events += "new_best" }
    override fun setTension(level: Float) { tensions += level }
    override suspend fun onAiThinking(thinking: Boolean) { this.thinking += thinking }
}

internal fun createDominoesStore(
    repository: FakeDominoesRepository = FakeDominoesRepository(),
    ai: FakeDominoesAi = FakeDominoesAi(),
    audio: RecordingDominoesAudio = RecordingDominoesAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    clock: TimeSource = TimeSource.Monotonic,
    seed: Long = 1,
): DominoesStore = DominoesStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    ai = ai,
    audio = audio,
    seeds = { seed },
    clock = DominoesClock { clock },
).create()

/** A saved match at [round] with [scores]. */
internal fun savedRecord(
    round: DominoesRound,
    scores: List<Int> = List(round.playerCount) { 0 },
    level: DominoesAiLevel = DominoesAiLevel.CASUAL,
    matchId: Long = 5,
): DominoesRecord = DominoesRecord(
    matchId = matchId,
    setup = DominoesSetup(opponents = round.playerCount - 1, level = level),
    seed = 11,
    match = DominoesMatch(
        playerCount = round.playerCount,
        scores = scores,
        round = round,
        rngState = DominoesRng.seed(11),
        target = 100,
    ),
)
