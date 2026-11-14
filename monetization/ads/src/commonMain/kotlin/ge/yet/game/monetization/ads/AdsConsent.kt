package ge.yet.game.monetization.ads

import androidx.compose.runtime.Composable

/**
 * Whether the combined tracking + UMP gate currently allows ad requests.
 *
 * Android runs UMP inside the composition because it needs the hosting Activity.
 * iOS delegates to the app-scoped [IosAdsConsent] gate, because its native host
 * creates a Compose view controller only while a MiniApp is running.
 */
@Composable
internal expect fun rememberAdsConsentAllowsRequests(adsRequested: Boolean): Boolean
