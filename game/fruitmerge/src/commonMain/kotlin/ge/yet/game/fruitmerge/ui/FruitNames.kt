package ge.yet.game.fruitmerge.ui

import dev.icerock.moko.resources.StringResource
import ge.yet.game.fruitmerge.domain.model.FruitLevel
import ge.yet.game.fruitmerge.generated.resources.MR
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_apple
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_blueberry
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_lime
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_mandarin
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_peach
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_pear
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_pineapple
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_raspberry
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_strawberry
import ge.yet.game.fruitmerge.generated.resources.fruitmerge_watermelon

internal fun fruitNameResource(level: FruitLevel): StringResource = when (level) {
    FruitLevel.BLUEBERRY -> MR.strings.fruitmerge_blueberry
    FruitLevel.RASPBERRY -> MR.strings.fruitmerge_raspberry
    FruitLevel.STRAWBERRY -> MR.strings.fruitmerge_strawberry
    FruitLevel.LIME -> MR.strings.fruitmerge_lime
    FruitLevel.MANDARIN -> MR.strings.fruitmerge_mandarin
    FruitLevel.APPLE -> MR.strings.fruitmerge_apple
    FruitLevel.PEAR -> MR.strings.fruitmerge_pear
    FruitLevel.PEACH -> MR.strings.fruitmerge_peach
    FruitLevel.PINEAPPLE -> MR.strings.fruitmerge_pineapple
    FruitLevel.WATERMELON -> MR.strings.fruitmerge_watermelon
}
