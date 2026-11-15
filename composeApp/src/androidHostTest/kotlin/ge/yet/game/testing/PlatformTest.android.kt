package ge.yet.game.testing

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the common subclass under Robolectric. The display matches the
 * 1024 x 768 px, density 1 window that Compose's skiko test host uses on iOS,
 * so size-dependent layouts see the same constraints on both platforms
 * (Robolectric's default `normal` screen is only 320 x 470 dp).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1024dp-h768dp-mdpi")
actual abstract class PlatformTest actual constructor()
