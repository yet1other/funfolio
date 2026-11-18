package ge.yet.game.backgammon

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.ai.BackgammonAiRunner
import ge.yet.game.backgammon.audio.BackgammonAudioPlayer
import ge.yet.game.backgammon.component.game.store.BackgammonStore
import ge.yet.game.backgammon.component.game.store.BackgammonStoreFactory
import ge.yet.game.backgammon.domain.model.BackgammonBoard
import ge.yet.game.backgammon.domain.model.BackgammonDice
import ge.yet.game.backgammon.domain.model.BackgammonGame
import ge.yet.game.backgammon.domain.model.BackgammonMode
import ge.yet.game.backgammon.domain.model.BackgammonPlay
import ge.yet.game.backgammon.domain.model.BackgammonRecord
import ge.yet.game.backgammon.domain.model.BackgammonSetup
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.BackgammonWinKind
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.domain.repository.BackgammonRepository
import ge.yet.game.backgammon.domain.repository.BackgammonRestored
import ge.yet.game.backgammon.engine.BackgammonDiceRng
import ge.yet.game.backgammon.engine.BackgammonRules
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource

internal class FakeBackgammonRepository(
    var record: BackgammonRecord? = null,
    var corrupt: Boolean = false,
    var tutorialSeen: Boolean = true,
    var lastLevel: BackgammonAiLevel? = null,
    var levelsBeaten: Set<Int> = emptySet(),
) : BackgammonRepository {
    val saved = mutableListOf<BackgammonRecord>()

    override suspend fun load() = BackgammonRestored(record, corrupt, lastLevel, levelsBeaten, tutorialSeen)
    override suspend fun saveGame(record: BackgammonRecord) {
        this.record = record
        saved += record
    }
    override suspend fun saveLastLevel(level: BackgammonAiLevel) { lastLevel = level }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { levelsBeaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}

/** Plays the first legal play instantly (or suspends forever); records its calls. */
internal class FakeBackgammonAi : BackgammonAiRunner {
    var calls = 0
    var hintCalls = 0
    var suspendForever = false

    override suspend fun choose(game: BackgammonGame, level: BackgammonAiLevel): BackgammonPlay {
        calls++
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return BackgammonRules.remainingPlays(game).firstOrNull() ?: BackgammonPlay(emptyList(), game.board)
    }

    override suspend fun hint(game: BackgammonGame): CheckerMove? {
        hintCalls++
        return BackgammonRules.legalMoves(game).firstOrNull()
    }
}

internal class RecordingBackgammonAudio : BackgammonAudioPlayer {
    val events = mutableListOf<String>()
    val tensions = mutableListOf<Float>()
    override fun start() { events += "start" }
    override fun onRoll() { events += "roll" }
    override fun onSelect() { events += "select" }
    override fun onMove() { events += "move" }
    override fun onHit() { events += "hit" }
    override fun onEnter() { events += "enter" }
    override fun onBearOff() { events += "bear_off" }
    override fun onIllegal() { events += "illegal" }
    override fun onNoMove() { events += "no_move" }
    override fun onWin(kind: BackgammonWinKind) { events += "win_${kind.name.lowercase()}" }
    override fun onLoss() { events += "loss" }
    override fun onNewBest() { events += "new_best" }
    override fun setTension(level: Float) { tensions += level }
    val thinking = mutableListOf<Boolean>()
    override suspend fun onAiThinking(thinking: Boolean) { this.thinking += thinking }
}

internal fun createBackgammonStore(
    repository: FakeBackgammonRepository = FakeBackgammonRepository(),
    ai: FakeBackgammonAi = FakeBackgammonAi(),
    audio: RecordingBackgammonAudio = RecordingBackgammonAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    seed: Long = 1,
): BackgammonStore = BackgammonStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    ai = ai,
    audio = audio,
    seeds = { seed },
).create()

/** A saved game with [board], [side] to move and optional [dice]. */
internal fun savedRecord(
    board: BackgammonBoard = BackgammonBoard.STARTING,
    side: BackgammonSide = BackgammonSide.WHITE,
    dice: BackgammonDice? = null,
    mode: BackgammonMode = BackgammonMode.AI,
    level: BackgammonAiLevel = BackgammonAiLevel.CASUAL,
    human: BackgammonSide = BackgammonSide.WHITE,
    gameId: Long = 5,
): BackgammonRecord = BackgammonRecord(
    gameId = gameId,
    setup = BackgammonSetup(mode = mode, level = level, humanSide = human),
    game = BackgammonGame(
        board = board,
        sideToMove = side,
        dice = dice,
        turnMoves = emptyList(),
        turnStart = board,
        rngState = BackgammonDiceRng.seed(11),
    ),
)

/** A board from own-numbering slot maps; checkers not placed are borne off. */
internal fun testBoard(white: Map<Int, Int>, black: Map<Int, Int>): BackgammonBoard {
    fun side(slots: Map<Int, Int>): List<Int> {
        val list = MutableList(BackgammonBoard.SLOTS) { 0 }
        for ((slot, count) in slots) list[slot] += count
        list[BackgammonBoard.OFF] += BackgammonBoard.CHECKERS - list.sum()
        return list
    }
    return BackgammonBoard(side(white), side(black))
}
