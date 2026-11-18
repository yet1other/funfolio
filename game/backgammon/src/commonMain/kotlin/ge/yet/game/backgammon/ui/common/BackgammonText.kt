package ge.yet.game.backgammon.ui.common

import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.compose.stringResource
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.domain.model.BackgammonSide
import ge.yet.game.backgammon.domain.model.CheckerMove
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_bar_word
import ge.yet.game.backgammon.generated.resources.backgammon_black
import ge.yet.game.backgammon.generated.resources.backgammon_level_casual
import ge.yet.game.backgammon.generated.resources.backgammon_level_club
import ge.yet.game.backgammon.generated.resources.backgammon_level_expert
import ge.yet.game.backgammon.generated.resources.backgammon_level_novice
import ge.yet.game.backgammon.generated.resources.backgammon_level_strong
import ge.yet.game.backgammon.generated.resources.backgammon_off_word
import ge.yet.game.backgammon.generated.resources.backgammon_white

internal fun levelName(level: BackgammonAiLevel): StringResource = when (level) {
    BackgammonAiLevel.NOVICE -> MR.strings.backgammon_level_novice
    BackgammonAiLevel.CASUAL -> MR.strings.backgammon_level_casual
    BackgammonAiLevel.CLUB -> MR.strings.backgammon_level_club
    BackgammonAiLevel.STRONG -> MR.strings.backgammon_level_strong
    BackgammonAiLevel.EXPERT -> MR.strings.backgammon_level_expert
}

internal fun sideName(side: BackgammonSide): StringResource =
    if (side == BackgammonSide.WHITE) MR.strings.backgammon_white else MR.strings.backgammon_black

/**
 * The place a move leaves or reaches, in [view]'s own numbering (the side at
 * the bottom of the table, so the words match the board the player sees):
 * a point number, "bar" or "off".
 */
@Composable
internal fun moveFrom(move: CheckerMove, view: BackgammonSide): String =
    move.fromPoint?.let { view.ownPoint(it).toString() } ?: stringResource(MR.strings.backgammon_bar_word)

@Composable
internal fun moveTo(move: CheckerMove, view: BackgammonSide): String =
    move.toPoint?.let { view.ownPoint(it).toString() } ?: stringResource(MR.strings.backgammon_off_word)
