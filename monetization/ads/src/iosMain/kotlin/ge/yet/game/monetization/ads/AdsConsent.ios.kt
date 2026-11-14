package ge.yet.game.monetization.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.lexilabs.basic.ads.Consent
import app.lexilabs.basic.ads.DependsOnGoogleUserMessagingPlatform
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AdMobTrackingAuthorizationBridge {
    internal val completed = MutableStateFlow(false)
    private var requestPending = false

    var requestAuthorization: (() -> Unit)? = null
        set(value) {
            field = value
            if (requestPending) value?.invoke()
        }

    internal fun requestIfNeeded() {
        if (completed.value) return
        requestPending = true
        requestAuthorization?.invoke()
    }

    fun markCompleted() {
        requestPending = false
        completed.value = true
    }
}

/**
 * App-scoped iOS consent gate: ATT first, then UMP, independent of any Compose view.
 *
 * The native host feeds [setAdsRequested] at launch, so the privacy prompts keep
 * appearing when the app first becomes visible rather than when a game opens.
 */
object IosAdsConsent {
    private val adsRequested = MutableStateFlow(false)

    @OptIn(DependsOnGoogleUserMessagingPlatform::class)
    private val gate: AdsConsentGate by lazy {
        AdsConsentGate(
            port = LexilabsConsentPort(Consent(null)),
            adsRequested = adsRequested,
            trackingCompleted = AdMobTrackingAuthorizationBridge.completed,
            requestTracking = AdMobTrackingAuthorizationBridge::requestIfNeeded,
            scope = MainScope(),
        )
    }

    val allowsRequests: StateFlow<Boolean>
        get() = gate.allowsRequests

    fun setAdsRequested(requested: Boolean) {
        gate
        adsRequested.value = requested
    }
}

@OptIn(DependsOnGoogleUserMessagingPlatform::class)
private class LexilabsConsentPort(private val consent: Consent) : AdsConsentPort {
    override val canRequestAds: Boolean
        get() = consent.canRequestAds

    override fun requestConsentInfoUpdate(onCompletion: () -> Unit, onError: () -> Unit) {
        consent.requestConsentInfoUpdate(
            onCompletion = onCompletion,
            onError = { onError() },
        )
    }

    override fun loadAndShowConsentForm(onDone: () -> Unit) {
        consent.loadAndShowConsentForm(
            onLoaded = onDone,
            onError = { onDone() },
        )
    }
}

@Composable
internal actual fun rememberAdsConsentAllowsRequests(adsRequested: Boolean): Boolean {
    SideEffect { IosAdsConsent.setAdsRequested(adsRequested) }
    val allows by IosAdsConsent.allowsRequests.collectAsState()
    return adsRequested && allows
}
