package ge.yet.game.monetization.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AdsConsentGateTest {

    @Test
    fun ads_not_requested_never_requests_tracking_or_consent() = runTest(UnconfinedTestDispatcher()) {
        val setup = Setup(backgroundScope)

        assertFalse(setup.gate.allowsRequests.value)
        assertEquals(0, setup.trackingRequests)
        assertEquals(0, setup.port.infoUpdates)
    }

    @Test
    fun consent_waits_for_tracking_authorization() = runTest(UnconfinedTestDispatcher()) {
        val setup = Setup(backgroundScope)

        setup.adsRequested.value = true

        assertEquals(1, setup.trackingRequests)
        assertEquals(0, setup.port.infoUpdates)
        assertFalse(setup.gate.allowsRequests.value)

        setup.trackingCompleted.value = true

        assertEquals(1, setup.port.infoUpdates)
        assertTrue(setup.gate.allowsRequests.value)
    }

    @Test
    fun form_result_is_published_after_info_update() = runTest(UnconfinedTestDispatcher()) {
        val setup = Setup(backgroundScope, canRequestAds = false)
        setup.trackingCompleted.value = true
        setup.adsRequested.value = true
        assertFalse(setup.gate.allowsRequests.value)

        setup.port.canRequestAds = true
        setup.port.completeInfoUpdate()

        assertEquals(1, setup.port.formsShown)
        assertTrue(setup.gate.allowsRequests.value)
    }

    @Test
    fun late_callback_cannot_reenable_withdrawn_ads() = runTest(UnconfinedTestDispatcher()) {
        val setup = Setup(backgroundScope, canRequestAds = false)
        setup.trackingCompleted.value = true
        setup.adsRequested.value = true

        setup.adsRequested.value = false
        setup.port.canRequestAds = true
        setup.port.completeInfoUpdate()

        assertFalse(setup.gate.allowsRequests.value)
    }

    private class Setup(scope: CoroutineScope, canRequestAds: Boolean = true) {
        val adsRequested = MutableStateFlow(false)
        val trackingCompleted = MutableStateFlow(false)
        val port = FakePort(canRequestAds)
        var trackingRequests = 0
        val gate = AdsConsentGate(
            port = port,
            adsRequested = adsRequested,
            trackingCompleted = trackingCompleted,
            requestTracking = { trackingRequests++ },
            scope = scope,
        )
    }

    private class FakePort(override var canRequestAds: Boolean) : AdsConsentPort {
        var infoUpdates = 0
        var formsShown = 0
        private var pendingCompletion: (() -> Unit)? = null

        override fun requestConsentInfoUpdate(onCompletion: () -> Unit, onError: () -> Unit) {
            infoUpdates++
            pendingCompletion = onCompletion
        }

        override fun loadAndShowConsentForm(onDone: () -> Unit) {
            formsShown++
            onDone()
        }

        fun completeInfoUpdate() {
            pendingCompletion?.invoke()
        }
    }
}
