package ge.yet.game.dominoes.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.dominoes.ai.DominoesAiLevel
import ge.yet.game.dominoes.domain.model.DominoesRecord
import ge.yet.game.dominoes.domain.model.LineEnd
import ge.yet.game.dominoes.domain.model.Placement
import ge.yet.game.dominoes.generated.resources.MR
import ge.yet.game.dominoes.generated.resources.dominoes_level_casual
import ge.yet.game.dominoes.generated.resources.dominoes_level_club
import ge.yet.game.dominoes.generated.resources.dominoes_level_expert
import ge.yet.game.dominoes.generated.resources.dominoes_level_novice
import ge.yet.game.dominoes.generated.resources.dominoes_level_strong
import ge.yet.game.dominoes.generated.resources.dominoes_note_leads
import ge.yet.game.dominoes.generated.resources.dominoes_note_plays_left
import ge.yet.game.dominoes.generated.resources.dominoes_note_plays_right
import ge.yet.game.dominoes.generated.resources.dominoes_note_you_lead
import ge.yet.game.dominoes.generated.resources.dominoes_note_you_play_left
import ge.yet.game.dominoes.generated.resources.dominoes_note_you_play_right
import ge.yet.game.dominoes.generated.resources.dominoes_seat_ada
import ge.yet.game.dominoes.generated.resources.dominoes_seat_kip
import ge.yet.game.dominoes.generated.resources.dominoes_seat_mo
import ge.yet.game.dominoes.generated.resources.dominoes_seat_you

/** The seat names: you, then Kip, Mo and Ada clockwise. */
internal fun seatName(seat: Int): StringResource = when (seat) {
    DominoesRecord.HUMAN -> MR.strings.dominoes_seat_you
    1 -> MR.strings.dominoes_seat_kip
    2 -> MR.strings.dominoes_seat_mo
    else -> MR.strings.dominoes_seat_ada
}

internal fun levelName(level: DominoesAiLevel): StringResource = when (level) {
    DominoesAiLevel.NOVICE -> MR.strings.dominoes_level_novice
    DominoesAiLevel.CASUAL -> MR.strings.dominoes_level_casual
    DominoesAiLevel.CLUB -> MR.strings.dominoes_level_club
    DominoesAiLevel.STRONG -> MR.strings.dominoes_level_strong
    DominoesAiLevel.EXPERT -> MR.strings.dominoes_level_expert
}

/** "Kip plays 6 and 3 on the right end", "You lead 6 and 6": the note and the polite announcement. */
@Composable
internal fun playText(placement: Placement): String {
    val high = placement.tile.high
    val low = placement.tile.low
    val you = placement.seat == DominoesRecord.HUMAN
    return when {
        placement.end == null && you -> stringResource(MR.strings.dominoes_note_you_lead, high, low)
        placement.end == null -> stringResource(MR.strings.dominoes_note_leads, stringResource(seatName(placement.seat)), high, low)
        you -> stringResource(if (placement.end == LineEnd.LEFT) MR.strings.dominoes_note_you_play_left else MR.strings.dominoes_note_you_play_right, high, low)
        else -> stringResource(
            if (placement.end == LineEnd.LEFT) MR.strings.dominoes_note_plays_left else MR.strings.dominoes_note_plays_right,
            stringResource(seatName(placement.seat)),
            high,
            low,
        )
    }
}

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
