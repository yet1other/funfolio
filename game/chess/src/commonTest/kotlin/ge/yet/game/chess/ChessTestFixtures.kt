package ge.yet.game.chess

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.chess.ai.ChessAiLevel
import ge.yet.game.chess.ai.ChessAiRunner
import ge.yet.game.chess.audio.ChessAudioPlayer
import ge.yet.game.chess.component.game.store.ChessCoin
import ge.yet.game.chess.component.game.store.ChessStore
import ge.yet.game.chess.component.game.store.ChessStoreFactory
import ge.yet.game.chess.domain.model.ChessRecord
import ge.yet.game.chess.domain.repository.ChessRepository
import ge.yet.game.chess.domain.repository.ChessRestored
import ge.yet.game.chess.domain.rules.ChessColor
import ge.yet.game.chess.domain.rules.ChessMove
import ge.yet.game.chess.domain.rules.ChessRules
import ge.yet.game.chess.domain.rules.ChessSquare
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource

internal fun sq(name: String): Int = requireNotNull(ChessSquare.parse(name))

internal class FakeChessRepository(
    var record: ChessRecord? = null,
    var corrupt: Boolean = false,
    var tutorialSeen: Boolean = true,
    var lastLevel: ChessAiLevel? = null,
    var levelsBeaten: Set<Int> = emptySet(),
) : ChessRepository {
    val saved = mutableListOf<ChessRecord>()

    override suspend fun load() = ChessRestored(record, corrupt, lastLevel, levelsBeaten, tutorialSeen)
    override suspend fun saveGame(record: ChessRecord) {
        this.record = record
        saved += record
    }
    override suspend fun saveLastLevel(level: ChessAiLevel) { lastLevel = level }
    override suspend fun saveLevelsBeaten(levels: Set<Int>) { levelsBeaten = levels }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}

/** Plays the first legal move (or a scripted one) instantly; records how often it was asked. */
internal class FakeChessAi(var script: (ChessRules) -> ChessMove? = { it.legalMoves().firstOrNull() }) : ChessAiRunner {
    var calls = 0
    val hintCalls = mutableListOf<ChessAiLevel>()
    var suspendForever = false

    override suspend fun think(position: ChessRules, level: ChessAiLevel, withNoise: Boolean): ChessMove? {
        calls++
        if (!withNoise) hintCalls += level
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return script(position.copy())
    }
}

internal class RecordingChessAudio : ChessAudioPlayer {
    val events = mutableListOf<String>()
    /** Tension levels, kept apart from [events] so event-order assertions stay unchanged. */
    val tensions = mutableListOf<Float>()
    override fun setTension(level: Float) { tensions += level }
    override fun start() { events += "start" }
    override fun onSelect() { events += "select" }
    override fun onMove(capture: Boolean, castle: Boolean) { events += if (castle) "castle" else if (capture) "capture" else "move" }
    override fun onPromote() { events += "promote" }
    override fun onCheck() { events += "check" }
    override fun onBlocked() { events += "blocked" }
    override fun onCheckmate() { events += "mate" }
    override fun onDraw() { events += "draw" }
    override fun onNewBest() { events += "new_best" }
}

internal fun createChessStore(
    repository: FakeChessRepository = FakeChessRepository(),
    ai: FakeChessAi = FakeChessAi(),
    audio: RecordingChessAudio = RecordingChessAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    coin: ChessColor = ChessColor.BLACK,
): ChessStore = ChessStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    ai = ai,
    audio = audio,
    coin = ChessCoin { coin },
).create()
