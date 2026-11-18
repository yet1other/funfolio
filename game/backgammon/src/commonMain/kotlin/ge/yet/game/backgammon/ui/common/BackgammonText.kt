package ge.yet.game.backgammon.ui.common

import dev.icerock.moko.resources.StringResource
import ge.yet.game.backgammon.ai.BackgammonAiLevel
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_level_casual
import ge.yet.game.backgammon.generated.resources.backgammon_level_club
import ge.yet.game.backgammon.generated.resources.backgammon_level_expert
import ge.yet.game.backgammon.generated.resources.backgammon_level_novice
import ge.yet.game.backgammon.generated.resources.backgammon_level_strong

internal fun levelName(level: BackgammonAiLevel): StringResource = when (level) {
    BackgammonAiLevel.NOVICE -> MR.strings.backgammon_level_novice
    BackgammonAiLevel.CASUAL -> MR.strings.backgammon_level_casual
    BackgammonAiLevel.CLUB -> MR.strings.backgammon_level_club
    BackgammonAiLevel.STRONG -> MR.strings.backgammon_level_strong
    BackgammonAiLevel.EXPERT -> MR.strings.backgammon_level_expert
}
