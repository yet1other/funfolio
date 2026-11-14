package ge.yet.game

import com.arkivanov.decompose.Cancellation
import com.arkivanov.decompose.value.Value
import ge.yet.game.feature.root.RootComponent
import ge.yet.game.monetization.ads.IosAdsConsent
import ge.yet.game.monetization.core.MonetizationEntitlement
import ge.yet.game.screen.AppMonetizationEntitlement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The Settings dark-theme preference as a Decompose [Value], the observable type SwiftUI reads. */
fun DarkTheme(root: RootComponent): Value<Boolean> = root.darkTheme.asValue()

/** Starts the app-scoped ATT → UMP gate; call once the first window is visible. */
fun StartAdsConsent(root: RootComponent) {
    MainScope().launch {
        root.adsEnabled.collect { enabled ->
            IosAdsConsent.setAdsRequested(
                enabled && AppMonetizationEntitlement != MonetizationEntitlement.AD_FREE,
            )
        }
    }
}

internal fun <T : Any> StateFlow<T>.asValue(): Value<T> = StateFlowValue(this)

private class StateFlowValue<T : Any>(private val flow: StateFlow<T>) : Value<T>() {
    override val value: T
        get() = flow.value

    override fun subscribe(observer: (T) -> Unit): Cancellation {
        val job = MainScope().launch(Dispatchers.Main.immediate) {
            flow.collect { observer(it) }
        }
        return Cancellation { job.cancel() }
    }
}
