package ge.yet.game.solitaire.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.solitaire.domain.model.Card
import ge.yet.game.solitaire.domain.model.DrawMode
import ge.yet.game.solitaire.domain.model.Suit
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_card_clubs
import ge.yet.game.solitaire.generated.resources.solitaire_card_diamonds
import ge.yet.game.solitaire.generated.resources.solitaire_card_hearts
import ge.yet.game.solitaire.generated.resources.solitaire_card_spades
import ge.yet.game.solitaire.generated.resources.solitaire_draw_1
import ge.yet.game.solitaire.generated.resources.solitaire_draw_3
import ge.yet.game.solitaire.generated.resources.solitaire_rank_ace
import ge.yet.game.solitaire.generated.resources.solitaire_rank_jack
import ge.yet.game.solitaire.generated.resources.solitaire_rank_king
import ge.yet.game.solitaire.generated.resources.solitaire_rank_queen

@Composable
internal fun modeText(mode: DrawMode): String =
    stringResource(if (mode == DrawMode.DRAW_1) MR.strings.solitaire_draw_1 else MR.strings.solitaire_draw_3)

/** "7 of hearts", "Queen of spades". */
@Composable
internal fun cardName(card: Card): String {
    val rank = when (card.rank) {
        Card.ACE -> stringResource(MR.strings.solitaire_rank_ace)
        11 -> stringResource(MR.strings.solitaire_rank_jack)
        12 -> stringResource(MR.strings.solitaire_rank_queen)
        Card.KING -> stringResource(MR.strings.solitaire_rank_king)
        else -> card.rank.toString()
    }
    return stringResource(
        when (card.suit) {
            Suit.SPADES -> MR.strings.solitaire_card_spades
            Suit.HEARTS -> MR.strings.solitaire_card_hearts
            Suit.DIAMONDS -> MR.strings.solitaire_card_diamonds
            Suit.CLUBS -> MR.strings.solitaire_card_clubs
        },
        rank,
    )
}

/** "1 240": groups of three with a no-break space, as the canvas. */
internal fun scoreText(score: Long): String = score.toString().reversed().chunked(3).joinToString(" ").reversed()

/** The canvas "⋯": three dots, drawn so the glyph does not depend on the platform font. */
internal val MoreDots: ImageVector by lazy {
    ImageVector.Builder(name = "MoreDots", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            for (x in listOf(5f, 12f, 19f)) {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(x - 2f, 12f)
                    arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x + 2f, y1 = 12f)
                    arcTo(2f, 2f, 0f, isMoreThanHalf = true, isPositiveArc = true, x1 = x - 2f, y1 = 12f)
                    close()
                }
            }
        }
        .build()
}

/** A light bulb for Hint, drawn for this game. */
internal val HintBulb: ImageVector by lazy {
    ImageVector.Builder(name = "HintBulb", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 17f)
                curveTo(9f, 14.6f, 6f, 13.4f, 6f, 9.2f)
                curveTo(6f, 5.8f, 8.7f, 3f, 12f, 3f)
                curveTo(15.3f, 3f, 18f, 5.8f, 18f, 9.2f)
                curveTo(18f, 13.4f, 15f, 14.6f, 15f, 17f)
                close()
                moveTo(10f, 21f)
                lineTo(14f, 21f)
            }
        }
        .build()
}
