package ge.yet.game.screen.catalog

import com.app.common.decompose.PreviewComponentContext
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.value.MutableValue
import com.arkivanov.decompose.value.Value
import ge.yet.game.feature.catalog.CatalogComponent
import funfolio.composeapp.generated.resources.MR
import funfolio.composeapp.generated.resources.catalog_empty_title
import funfolio.composeapp.generated.resources.catalog_placeholder
import ge.yet.game.miniapp.api.MiniAppCategoryId
import ge.yet.game.miniapp.api.MiniAppId
import ge.yet.game.miniapp.compose.MiniAppManifest

internal class PreviewCatalogComponent : CatalogComponent, ComponentContext by PreviewComponentContext {
    override val model: Value<CatalogComponent.Model> = MutableValue(CatalogComponent.Model(previewManifests))

    override fun onPlayClicked(id: MiniAppId) = Unit
}

private val previewManifests = listOf(
    MiniAppManifest(
        id = MiniAppId("game.preview"),
        title = MR.strings.catalog_empty_title,
        description = MR.strings.catalog_empty_title,
        icon = MR.images.catalog_placeholder,
        category = MiniAppCategoryId("game"),
        sortPriority = 0,
    ),
)