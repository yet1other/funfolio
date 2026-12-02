package ge.yet.game.solitaire

import com.arkivanov.mvikotlin.main.store.DefaultStoreFactory
import ge.yet.game.miniapp.api.MiniAppVisibility
import ge.yet.game.miniapp.testkit.MutableMiniAppVisibilitySource
import ge.yet.game.solitaire.audio.SolitaireAudioPlayer
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.component.game.store.SolitaireStoreFactory
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.Column
import ge.yet.game.solitaire.domain.model.Deal
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.domain.repository.SolitaireDeals
import ge.yet.game.solitaire.domain.repository.SolitaireRepository
import ge.yet.game.solitaire.domain.repository.SolitaireRestored
import ge.yet.game.solitaire.engine.SolitaireSolverRunner
import ge.yet.game.solitaire.engine.SolverResult

internal class FakeSolitaireRepository(
    var game: SolitaireState? = null,
    var corrupt: Boolean = false,
    var bestDraw1: Int? = null,
    var bestDraw3: Int? = null,
    var cursorDraw1: Int = 0,
    var cursorDraw3: Int = 0,
    var fourColour: Boolean = false,
    var tutorialSeen: Boolean = true,
) : SolitaireRepository {
    val saved = mutableListOf<SolitaireState>()

    override suspend fun load() = SolitaireRestored(
        game, corrupt, bestDraw1, bestDraw3, cursorDraw1, cursorDraw3, fourColour, tutorialSeen,
    )

    override suspend fun saveGame(game: SolitaireState) {
        this.game = game
        saved += game
    }

    override suspend fun saveBest(mode: DrawMode, score: Int) {
        if (mode == DrawMode.DRAW_1) bestDraw1 = score else bestDraw3 = score
    }

    override suspend fun saveCursor(mode: DrawMode, cursor: Int) {
        if (mode == DrawMode.DRAW_1) cursorDraw1 = cursor else cursorDraw3 = cursor
    }

    override suspend fun saveFourColour(enabled: Boolean) { fourColour = enabled }
    override suspend fun markTutorialSeen() { tutorialSeen = true }
}

/** Answers [result] at once, or suspends until cancelled; counts its calls. */
internal class FakeSolitaireSolver(var result: SolverResult = SolverResult.Unknown) : SolitaireSolverRunner {
    var calls = 0
    var suspendForever = false

    override suspend fun solve(state: SolitaireState, deadlineMillis: Long, nodeLimit: Long): SolverResult {
        calls++
        if (suspendForever) kotlinx.coroutines.awaitCancellation()
        return result
    }
}

internal class RecordingSolitaireAudio : SolitaireAudioPlayer {
    val events = mutableListOf<String>()
    val tensions = mutableListOf<Float>()
    override fun start() { events += "start" }
    override fun onNewDeal() { events += "new_deal" }
    override fun onStockTurn() { events += "stock" }
    override fun onMove() { events += "move" }
    override fun onFoundation() { events += "foundation" }
    override fun onReveal() { events += "reveal" }
    override fun onRecycle() { events += "recycle" }
    override fun onRefused() { events += "refused" }
    override fun onSuitComplete() { events += "suit" }
    override fun onFinishStep(index: Int) { events += "finish_$index" }
    override fun onWin() { events += "win" }
    override fun setTension(level: Float) { tensions += level }
}

/** Seeds 1000 + cursor (Draw 1) and 3000 + cursor (Draw 3). */
internal val TestDeals = SolitaireDeals { mode, cursor -> (if (mode == DrawMode.DRAW_1) 1_000L else 3_000L) + cursor }

internal fun createSolitaireStore(
    repository: FakeSolitaireRepository = FakeSolitaireRepository(),
    solver: FakeSolitaireSolver = FakeSolitaireSolver(),
    audio: RecordingSolitaireAudio = RecordingSolitaireAudio(),
    visibility: MutableMiniAppVisibilitySource = MutableMiniAppVisibilitySource(MiniAppVisibility.ACTIVE),
    deals: SolitaireDeals = TestDeals,
): SolitaireStore = SolitaireStoreFactory(
    storeFactory = DefaultStoreFactory(),
    repository = repository,
    visibility = visibility,
    solver = solver,
    deals = deals,
    audio = audio,
).create()

/**
 * A position close to the end: Spades, Hearts and Diamonds home to the Jack, Clubs to the Ten,
 * the Kings and Queens face up in four columns, the stock empty and the Jack of Clubs alone on
 * the waste. Moving it home (a tap) empties the waste and starts the automatic finish. The
 * deal's stock is a placeholder: this position is never replayed from its seed.
 */
internal fun nearlyWon(mode: DrawMode = DrawMode.DRAW_3): SolitaireState {
    val deal = Deal(seed = 77, mode = mode, columns = List(7) { Column() }, stock = Card.DECK.take(24))
    // Spades, Hearts, Diamonds home to the Jack; Clubs home to the Ten.
    val foundations = listOf(11, 11, 11, 10)
    val columns = listOf(
        Column(faceUp = listOf(Card(Suit.SPADES, 13), Card(Suit.HEARTS, 12))),
        Column(faceUp = listOf(Card(Suit.HEARTS, 13), Card(Suit.SPADES, 12))),
        Column(faceUp = listOf(Card(Suit.DIAMONDS, 13), Card(Suit.CLUBS, 12))),
        Column(faceUp = listOf(Card(Suit.CLUBS, 13), Card(Suit.DIAMONDS, 12))),
        Column(),
        Column(),
        Column(),
    )
    return SolitaireState(
        deal = deal,
        stock = emptyList(),
        waste = listOf(Card(Suit.CLUBS, 11)),
        foundations = foundations,
        columns = columns,
        score = 500,
        history = emptyList(),
    )
}
