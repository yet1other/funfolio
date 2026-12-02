package ge.yet.game.solitaire.engine

import ge.yet.game.solitaire.domain.model.Move
import ge.yet.game.solitaire.domain.model.SolitaireState

/**
 * A hint: the move to show and whether the note line "No sure win from here: undo to go back"
 * shows. [line] is the rest of a winning line after [move], for the next hint without a search.
 */
internal data class SolitaireHintResult(
    val move: Move?,
    val noSureWin: Boolean,
    val line: List<Move> = emptyList(),
)

internal object SolitaireHint {
    /**
     * [SolverResult.Won]: its first move (and the rest as the cached line).
     * [SolverResult.NoWin]: the safe move and the note.
     * [SolverResult.Unknown] (deadline): the safe move without the note (a win may exist).
     */
    fun of(state: SolitaireState, result: SolverResult): SolitaireHintResult = when (result) {
        is SolverResult.Won -> if (result.moves.isEmpty()) {
            SolitaireHintResult(null, noSureWin = false)
        } else {
            SolitaireHintResult(result.moves.first(), noSureWin = false, line = result.moves.drop(1))
        }
        SolverResult.NoWin -> SolitaireHintResult(SolitaireRules.safeMove(state), noSureWin = true)
        SolverResult.Unknown -> SolitaireHintResult(SolitaireRules.safeMove(state), noSureWin = false)
    }
}
