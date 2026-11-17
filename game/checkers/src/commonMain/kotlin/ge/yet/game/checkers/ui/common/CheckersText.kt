package ge.yet.game.checkers.ui.common

import dev.icerock.moko.resources.StringResource
import ge.yet.game.checkers.ai.CheckersAiLevel
import ge.yet.game.checkers.domain.rules.CheckersColor
import ge.yet.game.checkers.generated.resources.MR
import ge.yet.game.checkers.generated.resources.checkers_black
import ge.yet.game.checkers.generated.resources.checkers_king
import ge.yet.game.checkers.generated.resources.checkers_level_1
import ge.yet.game.checkers.generated.resources.checkers_level_2
import ge.yet.game.checkers.generated.resources.checkers_level_3
import ge.yet.game.checkers.generated.resources.checkers_level_4
import ge.yet.game.checkers.generated.resources.checkers_level_5
import ge.yet.game.checkers.generated.resources.checkers_man
import ge.yet.game.checkers.generated.resources.checkers_white

internal fun colorRes(color: CheckersColor): StringResource =
    if (color == CheckersColor.WHITE) MR.strings.checkers_white else MR.strings.checkers_black

internal fun kindRes(king: Boolean): StringResource = if (king) MR.strings.checkers_king else MR.strings.checkers_man

internal fun levelRes(level: CheckersAiLevel): StringResource = when (level) {
    CheckersAiLevel.NOVICE -> MR.strings.checkers_level_1
    CheckersAiLevel.CASUAL -> MR.strings.checkers_level_2
    CheckersAiLevel.CLUB -> MR.strings.checkers_level_3
    CheckersAiLevel.STRONG -> MR.strings.checkers_level_4
    CheckersAiLevel.EXPERT -> MR.strings.checkers_level_5
}
