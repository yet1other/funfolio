package ge.yet.game.backgammon.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.icerock.moko.resources.FileResource
import ge.yet.game.backgammon.data.BackgammonWeightFiles
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_contact_bin
import ge.yet.game.backgammon.generated.resources.backgammon_race_bin
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

/** iOS reads moko file resources from the module's resource bundle. */
@ContributesTo(AppScope::class)
@BindingContainer
abstract class BackgammonPlatformBindings {
    companion object {
        @Provides
        internal fun weightFiles(): BackgammonWeightFiles = IosBackgammonWeightFiles
    }
}

internal object IosBackgammonWeightFiles : BackgammonWeightFiles {
    override fun contact(): ByteArray = read(MR.files.backgammon_contact_bin)
    override fun race(): ByteArray = read(MR.files.backgammon_race_bin)

    @OptIn(ExperimentalForeignApi::class)
    private fun read(file: FileResource): ByteArray {
        val data = checkNotNull(NSData.dataWithContentsOfFile(file.path)) { "Cannot read ${file.fileName}" }
        val bytes = ByteArray(data.length.toInt())
        if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
        return bytes
    }
}
