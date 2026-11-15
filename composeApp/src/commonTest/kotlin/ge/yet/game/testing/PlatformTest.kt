package ge.yet.game.testing

/**
 * Base for common tests that need a real platform runtime: Compose UI tests
 * (`runComposeUiTest`) and tests that reach Android framework classes such as
 * `android.util.Log` or `org.json`.
 *
 * On the Android host it runs the subclass under Robolectric, because plain
 * JUnit only sees the `android.jar` stubs. On iOS it adds nothing.
 */
expect abstract class PlatformTest()
