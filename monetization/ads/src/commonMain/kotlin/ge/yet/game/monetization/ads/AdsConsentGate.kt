package ge.yet.game.monetization.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** The UMP operations the consent gate needs, so the gate can run without Compose or the SDK in tests. */
internal interface AdsConsentPort {
    val canRequestAds: Boolean

    fun requestConsentInfoUpdate(onCompletion: () -> Unit, onError: () -> Unit)

    fun loadAndShowConsentForm(onDone: () -> Unit)
}

/**
 * App-scoped consent gate that runs outside any composition.
 *
 * It keeps the same order as the Compose flow: tracking authorization is requested
 * as soon as ads are requested, and UMP runs only after it completes. Ads may be
 * requested only while ads are wanted, tracking has completed and UMP allows requests.
 */
internal class AdsConsentGate(
    private val port: AdsConsentPort,
    private val adsRequested: StateFlow<Boolean>,
    private val trackingCompleted: StateFlow<Boolean>,
    private val requestTracking: () -> Unit,
    scope: CoroutineScope,
) {
    private val allows = MutableStateFlow(false)
    val allowsRequests: StateFlow<Boolean> = allows.asStateFlow()

    init {
        scope.launch {
            adsRequested.collect { requested -> if (requested) requestTracking() }
        }
        scope.launch {
            combine(adsRequested, trackingCompleted) { requested, tracked -> requested && tracked }
                .distinctUntilChanged()
                .collect { ready ->
                    if (!ready) {
                        allows.value = false
                        return@collect
                    }
                    port.requestConsentInfoUpdate(
                        onCompletion = { port.loadAndShowConsentForm(onDone = ::publish) },
                        onError = ::publish,
                    )
                    publish()
                }
        }
    }

    // Callbacks from an earlier run can arrive late; they never re-enable ads the inputs have since withdrawn.
    private fun publish() {
        allows.value = adsRequested.value && trackingCompleted.value && port.canRequestAds
    }
}
