package ge.yet.game.miniapp.testkit

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource

/** Platform text of a moko string, or a non-blank marker where only the resource ID is checkable. */
internal expect fun resolveText(resource: StringResource): String

internal expect fun imageResolves(resource: ImageResource): Boolean
