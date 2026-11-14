package ge.yet.game.monetization.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.lexilabs.basic.ads.Consent
import app.lexilabs.basic.ads.DependsOnGoogleUserMessagingPlatform
import app.lexilabs.basic.ads.getActivity

@OptIn(DependsOnGoogleUserMessagingPlatform::class)
@Composable
internal actual fun rememberAdsConsentAllowsRequests(adsRequested: Boolean): Boolean {
    val activity = LocalContext.current.getActivity()
    val consent = remember(activity) { Consent(activity) }
    var consentAllowsRequests by remember(consent) { mutableStateOf(false) }

    LaunchedEffect(consent, adsRequested) {
        if (!adsRequested) {
            consentAllowsRequests = false
            return@LaunchedEffect
        }

        fun publishCurrentConsent() {
            consentAllowsRequests = consent.canRequestAds
        }

        consent.requestConsentInfoUpdate(
            onCompletion = {
                consent.loadAndShowConsentForm(
                    onLoaded = ::publishCurrentConsent,
                    onError = { publishCurrentConsent() },
                )
            },
            onError = { publishCurrentConsent() },
        )
        publishCurrentConsent()
    }

    return consentAllowsRequests
}
