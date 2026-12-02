package ge.yet.game.solitaire.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject
import ge.yet.game.solitaire.component.game.store.SolitaireStore
import ge.yet.game.solitaire.domain.model.DrawMode
import kotlinx.serialization.Serializable

/**
 * Everything the win panel shows; kept in the Decompose configuration. The score line is
 * [score]; the detail line is "Draw [drawCount] · [moves] moves". [newBest] is set only when
 * this win beat [previousBest] (null when the mode had none): the panel then runs the count
 * form of `NewBestSequence(previousBest ?: 0, newBest, "Best score")`.
 */
@Serializable
internal data class SolitaireResultSnapshot(
    val seed: Long,
    val drawCount: Int,
    val score: Int,
    val moves: Int,
    val previousBest: Int?,
    val newBest: Int?,
) {
    val mode: DrawMode get() = if (drawCount == 1) DrawMode.DRAW_1 else DrawMode.DRAW_3

    companion object {
        fun from(label: SolitaireStore.Label.Won) = SolitaireResultSnapshot(
            seed = label.seed,
            drawCount = label.mode.drawCount,
            score = label.score,
            moves = label.moves,
            previousBest = label.previousBest,
            newBest = label.newBest,
        )
    }
}

/** The Result child: the win panel over the final table. */
internal interface SolitaireResultComponent {
    val snapshot: SolitaireResultSnapshot

    /** Primary: close the panel and open the new-game sheet. */
    fun onNewDeal()

    /** Secondary: close the panel and deal the same seed again. */
    fun onReplayDeal()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: SolitaireResultSnapshot,
            onNewDeal: () -> Unit,
            onReplayDeal: () -> Unit,
        ): SolitaireResultComponent
    }
}

internal class DefaultSolitaireResultComponent(
    componentContext: ComponentContext,
    override val snapshot: SolitaireResultSnapshot,
    private val newDeal: () -> Unit,
    private val replayDeal: () -> Unit,
) : SolitaireResultComponent, ComponentContext by componentContext {
    override fun onNewDeal() = newDeal()
    override fun onReplayDeal() = replayDeal()
}

@Inject
internal class DefaultSolitaireResultComponentFactory : SolitaireResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: SolitaireResultSnapshot,
        onNewDeal: () -> Unit,
        onReplayDeal: () -> Unit,
    ): SolitaireResultComponent = DefaultSolitaireResultComponent(componentContext, snapshot, onNewDeal, onReplayDeal)
}
