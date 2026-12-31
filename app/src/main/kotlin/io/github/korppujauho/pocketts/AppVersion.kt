// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

/** Which PocketTS this is, for a bug report. */
object AppVersion {
    /** Where this version comes from: Google Play's and GitHub's differ in the update check. */
    val from: String = when (BuildConfig.BUILD_TYPE) {
        "play" -> "Google Play"
        "release" -> "GitHub"
        else -> "Test build"
    }
}
