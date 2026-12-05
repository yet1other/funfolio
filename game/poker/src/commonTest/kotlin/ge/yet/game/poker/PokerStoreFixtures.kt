package ge.yet.game.poker

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.poker.ai.PokerAiLevel
import ge.yet.game.poker.ai.PokerAiRunner
import ge.yet.game.poker.ai.PokerView
import ge.yet.game.poker.audio.PokerAudioPlayer
import ge.yet.game.poker.component.game.store.PokerClock
import ge.yet.game.poker.component.game.store.PokerStore
import ge.yet.game.poker.component.game.store.PokerStoreFactory
import ge.yet.game.poker.domain.model.PokerAction
import ge.yet.game.poker.domain.model.PokerRecord
import ge.yet.game.poker.domain.model.PokerSetup
import ge.yet.game.poker.domain.model.PokerTable
import ge.yet.game.poker.domain.repository.PokerRepository
import ge.yet.game.poker.domain.repository.PokerRestored
import kotlin.time.TimeSource

internal class FakePokerRepository(
    var record: PokerRecord? = null,
    var corrupt: Boolean = false,
    var bestStack: Int = 0,
    var levelsBeaten: Set<Int> = emptySet(),
    var tutorialSeen: Boolean = true,
    var fourColour: Boolean = false,
) : PokerRepository {
    val saved = mutableListOf<PokerRecord>()

    override suspend fun load() = PokerRestored(record, corrupt, bestStack, levelsBeaten, tutorialSeen, fourColour)
    override suspend fun saveTable(record: PokerRecord) {
        this.record = record
        saved += record
    }
    override suspend fun saveBestStack(stack: Int) { bestStack = stack }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { levelsBeaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
    override suspend fun saveFourColour(enabled: Boolean) { fourColour = enabled }
}

/** Checks when it may, else calls (or plays [script]); or suspends until cancelled. Records its calls. */
internal class FakePokerAi(var script: (PokerView) -> PokerAction? = { null }) : PokerAiRunner {
    var calls = 0
    var suspendForever = false
    val seats = mutableListOf<Int>()

    override suspend fun choose(view: PokerView, level: PokerAiLevel, seed: Long): PokerAction {
        calls++
        seats += view.seat
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return script(view) ?: if (view.options.canCheck) PokerAction.Check else PokerAction.Call
    }
}

internal class RecordingPokerAudio : PokerAudioPlayer {
    val events = mutableListOf<String>()
    val tensions = mutableListOf<Float>()
    val thinking = mutableListOf<Boolean>()
    val toAct = mutableListOf<Boolean>()
    override fun start() { events += "start" }
    override fun onDealCard() { events += "deal" }
    override fun onCheck() { events += "check" }
    override fun onCall(chips: Int) { events += "call $chips" }
    override fun onBet(chips: Int) { events += "bet $chips" }
    override fun onRaise(chips: Int) { events += "raise $chips" }
    override fun onAllIn() { events += "all_in" }
    override fun onFold() { events += "fold" }
    override fun onCardFlip() { events += "flip" }
    override fun onPotWon(toYou: Boolean) { events += if (toYou) "pot_you" else "pot_ai" }
    override fun onInvalidRaise() { events += "invalid_raise" }
    override fun onBust() { events += "bust" }
    override fun onTableWon() { events += "table_won" }
    override fun onYouToAct(toAct: Boolean) { this.toAct += toAct }
    override fun setTension(level: Float) { tensions += level }
    override suspend fun onAiThinking(thinking: Boolean) { this.thinking += thinking }
}

internal fun createPokerStore(
    repository: FakePokerRepository = FakePokerRepository(),
    ai: FakePokerAi = FakePokerAi(),
    audio: RecordingPokerAudio = RecordingPokerAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    clock: TimeSource = TimeSource.Monotonic,
    seed: Long = 1,
): PokerStore = PokerStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    ai = ai,
    audio = audio,
    seeds = { seed },
    clock = PokerClock { clock },
).create()

/** A saved table in play: [table] (a hand dealt by the engine test fixtures), Loose AI by default. */
internal fun savedRecord(
    table: PokerTable,
    level: PokerAiLevel = PokerAiLevel.LOOSE,
    tableId: Long = 5,
    bestBefore: Int = 0,
): PokerRecord = PokerRecord(
    tableId = tableId,
    setup = PokerSetup(seats = table.seats.size, level = level),
    seed = 11,
    table = table,
    bestStack = PokerSetup.STARTING_STACK,
    bestBefore = bestBefore,
)
