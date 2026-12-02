package ge.yet.game.solitaire.di

import android.content.Context
import dev.icerock.moko.resources.FileResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import ge.yet.game.solitaire.data.SolitaireDealFiles
import ge.yet.game.solitaire.generated.resources.MR
import ge.yet.game.solitaire.generated.resources.solitaire_deals_draw1_txt
import ge.yet.game.solitaire.generated.resources.solitaire_deals_draw3_txt

/** Android reads moko raw resources through the app [Context] that the app graph provides. */
@ContributesTo(AppScope::class)
@BindingContainer
abstract class SolitairePlatformBindings {
    companion object {
        @Provides
        internal fun dealFiles(context: Context): SolitaireDealFiles = object : SolitaireDealFiles {
            override fun draw1(): String = read(MR.files.solitaire_deals_draw1_txt)
            override fun draw3(): String = read(MR.files.solitaire_deals_draw3_txt)
            private fun read(file: FileResource): String =
                context.resources.openRawResource(file.rawResId).use { it.readBytes().decodeToString() }
        }
    }
}
