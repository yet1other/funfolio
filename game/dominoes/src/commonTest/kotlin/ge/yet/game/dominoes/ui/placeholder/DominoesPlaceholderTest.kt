package ge.yet.game.dominoes.ui.placeholder

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.arkivanov.decompose.value.Value
import ge.yet.game.dominoes.FakeDominoesAi
import ge.yet.game.dominoes.FakeDominoesRepository
import ge.yet.game.dominoes.component.game.DominoesComponent
import ge.yet.game.dominoes.component.game.store.DominoesStore
import ge.yet.game.dominoes.createDominoesStore
import ge.yet.game.dominoes.domain.model.LineEnd.RIGHT
import ge.yet.game.dominoes.lineOf
import ge.yet.game.dominoes.savedRecord
import ge.yet.game.dominoes.t
import ge.yet.game.dominoes.testRound
import com.app.common.decompose.asValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** The temporary screen drives the real store: a tap-tap play shows on the line. */
@OptIn(ExperimentalTestApi::class)
class DominoesPlaceholderTest {
    @Test
    fun aTapTapPlayShowsOnTheLine() = runComposeUiTest {
        val round = testRound(hands = listOf(listOf(t(3, 1), t(4, 5)), listOf(t(0, 0), t(6, 6))), line = lineOf(t(6, 3) to RIGHT))
        val store = createDominoesStore(
            repository = FakeDominoesRepository(savedRecord(round)),
            ai = FakeDominoesAi().apply { suspendForever = true },
        )
        val component = object : DominoesComponent {
            override val model: Value<DominoesStore.State> = store.asValue()
            override fun accept(intent: DominoesStore.Intent) = store.accept(intent)
            override fun handleBack(): Boolean = false
        }
        setContent { DominoesPlaceholderScreen(component) }
        waitUntil(timeoutMillis = 5_000) { !store.state.loading }
        onNodeWithText("Line: [3|6]").assertExists()
        onNodeWithText("Your turn").assertExists()
        onNodeWithText("[1|3]").performClick()
        onNodeWithText("Left end (3)").performClick()
        waitForIdle()
        onNodeWithText("Line: [1|3] [3|6]").assertExists()
        assertEquals(1, store.state.round!!.toAct)
        store.dispose()
    }
}
