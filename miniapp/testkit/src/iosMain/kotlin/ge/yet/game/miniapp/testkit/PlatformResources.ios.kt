package ge.yet.game.miniapp.testkit

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.StringDesc

internal actual fun resolveText(resource: StringResource): String {
    val text = StringDesc.Resource(resource).localized()
    // An unresolved key comes back unchanged on Apple platforms.
    return if (text == resource.resourceId) "" else text
}

internal actual fun imageResolves(resource: ImageResource): Boolean = resource.toUIImage() != null
