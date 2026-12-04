package ge.yet.game.poker.component.result

import com.arkivanov.decompose.ComponentContext
import dev.zacsweers.metro.Inject

/** The Result child: the session's result panel over the final table. */
internal interface PokerResultComponent {
    val snapshot: PokerResultSnapshot

    /** Primary: "Free new table" after a bust, "New table" otherwise: the same setup, 2 000 chips each. */
    fun onNewTable()

    /** Secondary: "Change table": the new-table sheet. */
    fun onChangeTable()

    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            snapshot: PokerResultSnapshot,
            onNewTable: () -> Unit,
            onChangeTable: () -> Unit,
        ): PokerResultComponent
    }
}

internal class DefaultPokerResultComponent(
    componentContext: ComponentContext,
    override val snapshot: PokerResultSnapshot,
    private val newTable: () -> Unit,
    private val changeTable: () -> Unit,
) : PokerResultComponent, ComponentContext by componentContext {
    override fun onNewTable() = newTable()
    override fun onChangeTable() = changeTable()
}

@Inject
internal class DefaultPokerResultComponentFactory : PokerResultComponent.Factory {
    override fun create(
        componentContext: ComponentContext,
        snapshot: PokerResultSnapshot,
        onNewTable: () -> Unit,
        onChangeTable: () -> Unit,
    ): PokerResultComponent = DefaultPokerResultComponent(componentContext, snapshot, onNewTable, onChangeTable)
}
