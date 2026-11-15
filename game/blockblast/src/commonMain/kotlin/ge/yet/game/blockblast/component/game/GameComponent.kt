package ge.yet.game.blockblast.component.game

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.Value
import ge.yet.game.blockblast.component.tray.PieceTrayComponent
import ge.yet.game.blockblast.domain.model.GameState
import kotlinx.coroutines.flow.StateFlow


internal interface GameComponent {

    val model: Value<Model>

    val pieceTray: PieceTrayComponent

    val tutorialSeen: StateFlow<Boolean>

    data class Model(
        val game: GameState,
    )

    fun onCellClicked(pieceId: Long, x: Int, y: Int)
    fun onReviveClicked()
    fun onTutorialSeen()
    fun handleBack(): Boolean

    /** A sound moment raised by the drag gesture, which the store never sees. */
    fun onDragCue(cue: DragCue) = Unit

    enum class DragCue { PickUp, RulerLit, InvalidDrop }


    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            isNewGame: Boolean,
            restoredResultState: GameState?,
            onGameCompleted: (GameState, Boolean, Boolean) -> Unit,
            onReviveCompleted: (GameState) -> Unit,
            onReviveFailed: () -> Unit,
        ): GameComponent
    }

}
