package ge.yet.game.checkers

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.ai.CheckersAiRunner
import ge.yet.game.checkers.audio.CheckersAudioPlayer
import ge.yet.game.checkers.component.game.store.CheckersCoin
import ge.yet.game.checkers.component.game.store.CheckersStore
import ge.yet.game.checkers.component.game.store.CheckersStoreFactory
import ge.yet.game.checkers.domain.model.CheckersRecord
import ge.yet.game.checkers.domain.repository.CheckersRepository
import ge.yet.game.checkers.domain.repository.CheckersRestored
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.domain.rules.CheckersMove
import ge.yet.game.checkers.domain.rules.CheckersRules
import ge.yet.game.checkers.domain.rules.CheckersSquare
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource

internal fun sq(name: String): Int = requireNotNull(CheckersSquare.parse(name))

internal class FakeCheckersRepository(
    var record: CheckersRecord? = null,
    var corrupt: Boolean = false,
    var tutorialSeen: Boolean = true,
    var lastLevel: CheckersAiLevel? = null,
    var levelsBeaten: Set<Int> = emptySet(),
) : CheckersRepository {
    val saved = mutableListOf<CheckersRecord>()
    override suspend fun load() = CheckersRestored(record, corrupt, lastLevel, levelsBeaten, tutorialSeen)
    override suspend fun saveGame(record: CheckersRecord) {
        this.record = record
        saved += record
    }
    override suspend fun saveLastLevel(level: CheckersAiLevel) { lastLevel = level }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { levelsBeaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}

internal class FakeCheckersAi(var script: (CheckersRules) -> CheckersMove? = { it.legalMoves().firstOrNull() }) : CheckersAiRunner {
    var calls = 0
    val hintCalls = mutableListOf<CheckersAiLevel>()
    var suspendForever = false
    override suspend fun think(position: CheckersRules, level: CheckersAiLevel, hint: Boolean): CheckersMove? {
        calls++
        if (hint) hintCalls += level
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return script(position.copy())
    }
}

internal class RecordingCheckersAudio : CheckersAudioPlayer {
    val events = mutableListOf<String>()
    /** Tension levels, kept apart from [events] so event-order assertions stay unchanged. */
    val tensions = mutableListOf<Float>()
    override fun setTension(level: Float) { tensions += level }
    override fun start() { events += "start" }
    override fun onSelect() { events += "select" }
    override fun onStep() { events += "step" }
    override fun onLanding(count: Int) { events += "landing_$count" }
    override fun onHop() { events += "hop" }
    override fun onBlocked() { events += "blocked" }
    override fun onKing() { events += "king" }
    override fun onWin() { events += "win" }
    override fun onLoss() { events += "loss" }
    override fun onDraw() { events += "draw" }
    override fun onNewBest() { events += "new_best" }
}

internal fun createCheckersStore(
    repository: FakeCheckersRepository = FakeCheckersRepository(),
    ai: FakeCheckersAi = FakeCheckersAi(),
    audio: RecordingCheckersAudio = RecordingCheckersAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    coin: CheckersColor = CheckersColor.BLACK,
): CheckersStore = CheckersStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    ai = ai,
    audio = audio,
    coin = CheckersCoin { coin },
).create()
