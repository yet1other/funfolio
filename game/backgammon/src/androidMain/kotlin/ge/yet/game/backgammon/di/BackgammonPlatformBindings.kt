package ge.yet.game.backgammon.di

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.icerock.moko.resources.FileResource
import ge.yet.game.backgammon.data.BackgammonWeightFiles
import ge.yet.game.backgammon.generated.resources.MR
import ge.yet.game.backgammon.generated.resources.backgammon_contact_bin
import ge.yet.game.backgammon.generated.resources.backgammon_race_bin

/** Android reads moko raw resources through the app [Context] that the app graph provides. */
@ContributesTo(AppScope::class)
@BindingContainer
abstract class BackgammonPlatformBindings {
    companion object {
        @Provides
        internal fun weightFiles(context: Context): BackgammonWeightFiles = object : BackgammonWeightFiles {
            override fun contact(): ByteArray = read(MR.files.backgammon_contact_bin)
            override fun race(): ByteArray = read(MR.files.backgammon_race_bin)
            private fun read(file: FileResource): ByteArray =
                context.resources.openRawResource(file.rawResId).use { it.readBytes() }
        }
    }
}
