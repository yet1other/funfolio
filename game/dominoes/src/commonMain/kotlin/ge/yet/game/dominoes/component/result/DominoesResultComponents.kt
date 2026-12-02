package ge.yet.game.dominoes.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject

/** The Round result child: the result panel over the table. */
internal interface DominoesRoundResultComponent {
    val snapshot: DominoesRoundSnapshot

    /** Primary: close the panel and deal the next round. */
    fun onNextRound()

    /** Secondary: close the panel and leave the table read-only. */
    fun onReview()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: DominoesRoundSnapshot,
            onNextRound: () -> Unit,
            onReview: () -> Unit,
        ): DominoesRoundResultComponent
    }
}

/** The Match result child: the result panel over the final table. */
internal interface DominoesMatchResultComponent {
    val snapshot: DominoesMatchSnapshot

    /** Primary: close the panel and open the new-match sheet. */
    fun onNewMatch()

    /** Secondary: close the panel and open the new-match sheet on the level choice. */
    fun onChangeLevel()

    /** Secondary: close the panel and leave the table read-only. */
    fun onReview()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: DominoesMatchSnapshot,
            onNewMatch: () -> Unit,
            onReview: () -> Unit,
        ): DominoesMatchResultComponent
    }
}

internal class DefaultDominoesRoundResultComponent(
    componentContext: ComponentContext,
    override val snapshot: DominoesRoundSnapshot,
    private val nextRound: () -> Unit,
    private val review: () -> Unit,
) : DominoesRoundResultComponent, ComponentContext by componentContext {
    override fun onNextRound() = nextRound()
    override fun onReview() = review()
}

internal class DefaultDominoesMatchResultComponent(
    componentContext: ComponentContext,
    override val snapshot: DominoesMatchSnapshot,
    private val newMatch: () -> Unit,
    private val review: () -> Unit,
) : DominoesMatchResultComponent, ComponentContext by componentContext {
    override fun onNewMatch() = newMatch()
    override fun onChangeLevel() = newMatch()
    override fun onReview() = review()
}

@Inject
internal class DefaultDominoesRoundResultComponentFactory : DominoesRoundResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: DominoesRoundSnapshot,
        onNextRound: () -> Unit,
        onReview: () -> Unit,
    ): DominoesRoundResultComponent = DefaultDominoesRoundResultComponent(componentContext, snapshot, onNextRound, onReview)
}

@Inject
internal class DefaultDominoesMatchResultComponentFactory : DominoesMatchResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: DominoesMatchSnapshot,
        onNewMatch: () -> Unit,
        onReview: () -> Unit,
    ): DominoesMatchResultComponent = DefaultDominoesMatchResultComponent(componentContext, snapshot, onNewMatch, onReview)
}
