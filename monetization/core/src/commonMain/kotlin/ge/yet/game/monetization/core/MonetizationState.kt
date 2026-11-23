package ge.yet.game.monetization.core

enum class MonetizationEntitlement {
    FREE,
    AD_FREE,
}

data class MonetizationState(
    val adsPreferenceEnabled: Boolean,
    val consentAllowsAds: Boolean,
    val entitlement: MonetizationEntitlement,
    val networkAvailable: Boolean = true,
) {
    val canShowAds: Boolean
        get() = adsPreferenceEnabled &&
            consentAllowsAds &&
            entitlement != MonetizationEntitlement.AD_FREE

    /**
     * Ads are due but none can load right now (the device is offline). A
     * reward that is paid for with an ad must not be offered then: the ad
     * request would complete without an ad and grant it for free. Ad-free
     * users are never affected.
     */
    val adsUnreachable: Boolean
        get() = canShowAds && !networkAvailable
}
