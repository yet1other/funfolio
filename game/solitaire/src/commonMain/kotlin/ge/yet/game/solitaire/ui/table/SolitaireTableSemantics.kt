package ge.yet.game.solitaire.ui.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.CardSource
import ge.yet.game.solitaire.domain.model.CardTarget
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_action_column
import ge.yet.game.solitaire.generated.resources.solitaire_action_foundation
import ge.yet.game.solitaire.generated.resources.solitaire_action_select
import ge.yet.game.solitaire.generated.resources.solitaire_column
import ge.yet.game.solitaire.generated.resources.solitaire_column_face_down
import ge.yet.game.solitaire.generated.resources.solitaire_column_top
import ge.yet.game.solitaire.generated.resources.solitaire_face_down
import ge.yet.game.solitaire.generated.resources.solitaire_face_up
import ge.yet.game.solitaire.generated.resources.solitaire_foundation_clubs
import ge.yet.game.solitaire.generated.resources.solitaire_foundation_diamonds
import ge.yet.game.solitaire.generated.resources.solitaire_foundation_hearts
import ge.yet.game.solitaire.generated.resources.solitaire_foundation_spades
import ge.yet.game.solitaire.generated.resources.solitaire_pile_empty
import ge.yet.game.solitaire.generated.resources.solitaire_pile_top
import ge.yet.game.solitaire.generated.resources.solitaire_state_last_moved
import ge.yet.game.solitaire.generated.resources.solitaire_state_legal
import ge.yet.game.solitaire.generated.resources.solitaire_state_selected
import ge.yet.game.solitaire.generated.resources.solitaire_stock
import ge.yet.game.solitaire.generated.resources.solitaire_stock_empty
import ge.yet.game.solitaire.generated.resources.solitaire_waste
import ge.yet.game.solitaire.generated.resources.solitaire_waste_empty
import ge.yet.game.solitaire.ui.common.cardName

/**
 * Invisible nodes over the table Canvas, so a screen reader reads every pile and card, plays a
 * card by double-tap (tap-to-move), selects it by long-press and moves a selected card with the
 * "Move to …" actions. Pointer input stays on the Canvas.
 */
@Composable
internal fun SolitaireTableSemantics(model: TableModel, actions: TableActions) {
    val layout = model.layout
    val geometry = layout.geometry
    val game = layout.game

    val stockText = if (game.stock.isEmpty()) {
        stringResource(MR.strings.solitaire_stock_empty)
    } else {
        pluralStringResource(MR.plurals.solitaire_stock, game.stock.size, game.stock.size)
    }
    Node(geometry.stock, stockText, onTap = actions::onStock.takeIf { model.interactive })

    val waste = game.waste.lastOrNull()
    val wasteText = if (waste == null) stringResource(MR.strings.solitaire_waste_empty) else stringResource(MR.strings.solitaire_waste, cardName(waste))
    SourceNode(layout.placed(CardSource.Waste)?.rect ?: geometry.waste, wasteText, CardSource.Waste.takeIf { waste != null }, waste, model, actions)

    for (suit in Suit.entries) {
        val pile = stringResource(
            when (suit) {
                Suit.SPADES -> MR.strings.solitaire_foundation_spades
                Suit.HEARTS -> MR.strings.solitaire_foundation_hearts
                Suit.DIAMONDS -> MR.strings.solitaire_foundation_diamonds
                Suit.CLUBS -> MR.strings.solitaire_foundation_clubs
            },
        )
        val top = game.foundationTop(suit)
        val text = if (top == null) stringResource(MR.strings.solitaire_pile_empty, pile) else stringResource(MR.strings.solitaire_pile_top, pile, cardName(top))
        SourceNode(geometry.foundation(suit), text, CardSource.Foundation(suit).takeIf { top != null }, top, model, actions, CardTarget.Foundation(suit))
    }

    game.columns.forEachIndexed { column, pile ->
        val cards = layout.cards.filter { layout.pileOf(it.card.code) == TableLayout.FIRST_COLUMN_PILE + column }
        val name = stringResource(MR.strings.solitaire_column, column + 1)
        val target = CardTarget.Column(column)
        val top = pile.top
        if (top == null) {
            SourceNode(geometry.emptyColumn(column).atLeast(TableGeometry.MIN_TARGET), stringResource(MR.strings.solitaire_pile_empty, name), null, null, model, actions, target)
        } else {
            // The pile's own node is a line above its cards, so it is read first and covers none of them.
            val summary = if (pile.faceDown.isEmpty()) name else pluralStringResource(MR.plurals.solitaire_column_face_down, pile.faceDown.size, name, pile.faceDown.size)
            val first = cards.first().rect
            Node(Rect(first.left, first.top - 6f, first.right, first.top), stringResource(MR.strings.solitaire_column_top, summary, cardName(top)))
        }
        for (placed in cards) {
            if (placed.faceUp) {
                val text = stringResource(MR.strings.solitaire_face_up, cardName(placed.card))
                SourceNode(placed.strip, text, placed.source, placed.card, model, actions, target.takeIf { placed.card == top })
            } else {
                Node(placed.strip, stringResource(MR.strings.solitaire_face_down))
            }
        }
    }
}

/** A card or pile with its state words ("last moved", "legal target", "selected") and what it can do. */
@Composable
private fun SourceNode(
    rect: Rect,
    text: String,
    source: CardSource?,
    card: Card?,
    model: TableModel,
    actions: TableActions,
    target: CardTarget? = null,
) {
    val selected = source != null && source == model.selected
    val legal = target != null && target in model.targets
    val words = listOfNotNull(
        text,
        stringResource(MR.strings.solitaire_state_last_moved).takeIf { card != null && card in model.lastMoved },
        stringResource(MR.strings.solitaire_state_legal).takeIf { legal },
        stringResource(MR.strings.solitaire_state_selected).takeIf { selected },
    )
    val moves = if (!selected) {
        emptyList()
    } else {
        model.targets.map { to ->
            val label = when (to) {
                is CardTarget.Foundation -> stringResource(MR.strings.solitaire_action_foundation)
                is CardTarget.Column -> stringResource(MR.strings.solitaire_action_column, to.column + 1)
            }
            CustomAccessibilityAction(label) { actions.onTarget(to); true }
        }
    }
    val onTap = when {
        !model.interactive -> null
        legal -> ({ actions.onTarget(target) })
        source != null -> ({ actions.onTap(source) })
        else -> null
    }
    val onSelect = if (model.interactive && source != null) ({ actions.onSelect(source) }) else null
    Node(rect, words.joinToString(", "), onTap, onSelect, moves)
}

@Composable
private fun Node(
    rect: Rect,
    description: String,
    onTap: (() -> Unit)? = null,
    onSelect: (() -> Unit)? = null,
    moves: List<CustomAccessibilityAction> = emptyList(),
) {
    val select = stringResource(MR.strings.solitaire_action_select)
    Box(
        Modifier
            .absoluteOffset(rect.left.dp, rect.top.dp)
            .size(rect.width.dp, rect.height.dp)
            .semantics {
                contentDescription = description
                if (onTap != null) {
                    role = Role.Button
                    onClick { onTap(); true }
                }
                if (onSelect != null) onLongClick(select) { onSelect(); true }
                if (moves.isNotEmpty()) customActions = moves
            },
    )
}

/** Speaks [text] politely once it changes: "7 of hearts to column 2". */
@Composable
internal fun MoveAnnouncer(text: String?) {
    if (text == null) return
    Box(
        Modifier.size(1.dp).semantics {
            contentDescription = text
            liveRegion = LiveRegionMode.Polite
        },
    )
}
