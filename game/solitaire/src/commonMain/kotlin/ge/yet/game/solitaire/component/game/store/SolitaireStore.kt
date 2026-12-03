package ge.yet.game.solitaire.component.game.store

import com.arkivanov.mvikotlin.core.store.Store
import ge.yet.game.solitaire.component.game.SolitaireVisualEvent
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState
import ge.yet.game.solitaire.engine.SolitaireRules

internal interface SolitaireStore : Store<SolitaireStore.Intent, SolitaireStore.State, SolitaireStore.Label> {
    sealed interface Intent {
        /** A tap on the stock: turns it, or recycles the waste. */
        data object StockTap : Intent

        /** Tap-to-move: moves [source] (with the cards on it) to its best target, or refuses it. */
        data class Tap(val source: CardSource) : Intent

        /** A long-press: selects [source] and shows its legal targets without moving. */
        data class Select(val source: CardSource) : Intent

        /** A tap on [target] while a card is selected: moves it there, or refuses it. */
        data class MoveTo(val target: CardTarget) : Intent

        /** A drag of [source] released over [target]. */
        data class Drop(val source: CardSource, val target: CardTarget) : Intent

        /** A move chosen directly (accessibility actions). */
        data class Play(val move: Move) : Intent

        /** A tap elsewhere, or Back: drops the selection and the hint. */
        data object ClearSelection : Intent

        data object Undo : Intent
        data object Hint : Intent

        /** ⋯ → New deal: asks first while a deal is in progress, then opens the new-game sheet. */
        data object RequestNewDeal : Intent

        /** ⋯ → Replay deal: asks first while a deal is in progress, then deals the same seed again. */
        data object RequestReplay : Intent

        /** The dialog's confirm button. */
        data object Confirm : Intent

        /** The dialog's cancel button (or Back). */
        data object DismissDialog : Intent

        /** The result's New deal: opens the new-game sheet without a dialog. */
        data object OpenNewDeal : Intent

        /** The result's Replay deal: deals the same seed again without a dialog. */
        data object ReplayDeal : Intent

        data object DismissNewDeal : Intent

        /** The sheet's Draw segment. */
        data class SelectMode(val mode: DrawMode) : Intent

        /** The sheet's Deal: the next unused seed of the chosen mode. */
        data object Deal : Intent

        /** The four-colour deck toggle (sheet and ⋯ menu); saved at once. */
        data class SetFourColour(val enabled: Boolean) : Intent

        /** The screen played the events up to [id]; a recreated screen will not play them again. */
        data class EventPlayed(val id: Long) : Intent

        data object CompleteTutorial : Intent
        data object DismissNote : Intent
    }

    /** What the dialog asks. */
    enum class Dialog { NEW_DEAL, REPLAY }

    /** Hint's answer: the move to point at, and whether "No sure win from here" shows. */
    data class HintShown(val move: Move?, val noSureWin: Boolean)

    data class State(
        val loading: Boolean = true,
        val game: SolitaireState? = null,
        /** True while [game] is only the table under the first new-game sheet: nothing is played or saved. */
        val preview: Boolean = false,
        val sheetOpen: Boolean = false,
        /** The sheet's Draw choice. */
        val draftMode: DrawMode = DrawMode.DRAW_1,
        val fourColour: Boolean = false,
        val dialog: Dialog? = null,
        val selected: CardSource? = null,
        /** The legal targets of [selected] (tap-to-move order). */
        val targets: List<CardTarget> = emptyList(),
        val hint: HintShown? = null,
        val hintSearching: Boolean = false,
        /** The automatic finish is running. */
        val finishing: Boolean = false,
        val bestDraw1: Int? = null,
        val bestDraw3: Int? = null,
        val tutorialSeen: Boolean = false,
        /** The wordless tutorial's scripted table, shown instead of the first deal. */
        val lesson: SolitaireLesson? = null,
        val corruptSave: Boolean = false,
        val active: Boolean = true,
        /** The events of the last action, oldest first. */
        val events: List<SolitaireVisualEvent> = emptyList(),
        val playedEventId: Long = 0,
    ) {
        val mode: DrawMode? get() = game?.mode

        /** The table to show: the tutorial's, or the deal's. */
        val table: SolitaireState? get() = lesson?.table ?: game

        val isWon: Boolean get() = game?.isWon == true

        /** The player may act on the table right now. */
        val interactive: Boolean
            get() = !loading && active && !preview && game != null && !game.isWon && !finishing

        val canUndo: Boolean get() = interactive && lesson == null && SolitaireRules.canUndo(game!!)

        val canHint: Boolean get() = interactive && lesson == null && !hintSearching

        /** Every legal move; empty when the table is not interactive. */
        val legalMoves: List<Move> get() = if (interactive) SolitaireRules.legalMoves(table!!) else emptyList()

        /** A deal with at least one move that is not won: ⋯ → New deal and Replay ask first. */
        val inProgress: Boolean get() = !preview && game != null && !game.isWon && game.history.isNotEmpty()

        fun best(mode: DrawMode): Int? = if (mode == DrawMode.DRAW_1) bestDraw1 else bestDraw3

        /** The events the screen still has to play; empty after a recreation once they were played. */
        val pendingEvents: List<SolitaireVisualEvent> get() = events.filter { it.id > playedEventId }
    }

    sealed interface Label {
        /**
         * The deal [seed] in [mode] was won with [score] in [moves] moves. [newBest] is set only when
         * this win beat [previousBest] (null when the mode had no best yet).
         */
        data class Won(
            val seed: Long,
            val mode: DrawMode,
            val score: Int,
            val moves: Int,
            val previousBest: Int?,
            val newBest: Int?,
        ) : Label
    }
}
