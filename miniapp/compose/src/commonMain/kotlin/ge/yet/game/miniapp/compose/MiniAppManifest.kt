package ge.yet.game.miniapp.compose

import ge.yet.game.miniapp.api.MiniAppCategoryId
import ge.yet.game.miniapp.api.MiniAppId
import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource

data class MiniAppManifest(
    val id: MiniAppId,
    val title: StringResource,
    val description: StringResource,
    val icon: ImageResource,
    val category: MiniAppCategoryId,
    val sortPriority: Int,
)
