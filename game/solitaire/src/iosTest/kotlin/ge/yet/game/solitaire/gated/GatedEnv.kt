package ge.yet.game.solitaire.gated

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fputs
import platform.posix.getenv

/**
 * The gated runs read their switch from the test process environment. The iOS simulator passes
 * a host variable `SIMCTL_CHILD_<NAME>` to the test as `<NAME>`, so a normal build and
 * `allTests` never set it and the gated tests return at once.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun gatedEnv(name: String): String? = getenv(name)?.toKString()?.takeIf { it.isNotBlank() }

/** Writes [text] to the host path [path] (the simulator shares the Mac's file system). */
@OptIn(ExperimentalForeignApi::class)
internal fun writeTextFile(path: String, text: String) {
    val file = fopen(path, "w") ?: error("cannot open $path")
    try {
        check(fputs(text, file) >= 0) { "cannot write $path" }
    } finally {
        fclose(file)
    }
}
