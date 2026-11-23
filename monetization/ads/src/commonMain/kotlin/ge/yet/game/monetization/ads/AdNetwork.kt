package ge.yet.game.monetization.ads

import androidx.compose.runtime.Composable
import dev.jordond.connectivity.compose.rememberConnectivityState

/**
 * Whether ads can reach the network. Monitoring runs only while ads are
 * requested; an unknown status counts as available so an offer never
 * disappears before the platform has answered.
 */
@Composable
internal fun rememberAdNetworkAvailable(monitor: Boolean): Boolean {
    if (!monitor) return true
    val connectivity = rememberConnectivityState { autoStart = true }
    return !connectivity.isDisconnected
}
