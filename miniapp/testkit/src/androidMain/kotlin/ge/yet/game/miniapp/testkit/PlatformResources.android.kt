package ge.yet.game.miniapp.testkit

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource

// Without a Context the generated Android resource IDs are what can be checked.
internal actual fun resolveText(resource: StringResource): String =
    if (resource.resourceId != 0) resource.resourceId.toString() else ""

internal actual fun imageResolves(resource: ImageResource): Boolean = resource.drawableResId != 0
