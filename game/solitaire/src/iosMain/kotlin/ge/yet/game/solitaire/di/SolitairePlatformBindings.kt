package ge.yet.game.solitaire.di

import dev.icerock.moko.resources.FileResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import ge.yet.game.solitaire.data.SolitaireDealFiles
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_deals_draw1_txt
import ge.yet.game.solitaire.generated.resources.solitaire_deals_draw3_txt
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

/** iOS reads moko file resources from the module's resource bundle. */
@ContributesTo(AppScope::class)
@BindingContainer
abstract class SolitairePlatformBindings {
    companion object {
        @Provides
        internal fun dealFiles(): SolitaireDealFiles = IosSolitaireDealFiles
    }
}

internal object IosSolitaireDealFiles : SolitaireDealFiles {
    override fun draw1(): String = read(MR.files.solitaire_deals_draw1_txt)
    override fun draw3(): String = read(MR.files.solitaire_deals_draw3_txt)

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun read(file: FileResource): String =
        checkNotNull(NSString.stringWithContentsOfFile(file.path, NSUTF8StringEncoding, null)) { "Cannot read ${file.fileName}" }
}
