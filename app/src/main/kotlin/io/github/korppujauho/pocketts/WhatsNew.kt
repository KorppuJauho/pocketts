// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts

import android.content.Context

/** What changed in this version: its part of CHANGELOG.md, which the build puts in the app (app/build.gradle.kts). */
object WhatsNew {
    /** A change: what it's called, and what it does. */
    data class Change(val title: String, val text: String)

    /** This version's changes, or none for a version the changelog doesn't have. */
    fun load(context: Context): List<Change> = try {
        parse(context.assets.open("whats-new.md").bufferedReader().use { it.readText() })
    } catch (_: java.io.IOException) {
        emptyList()
    }

    /** The changelog's list: "- **Title:** text", going on over indented lines. */
    fun parse(markdown: String): List<Change> = markdown.split(Regex("""(?m)^- """)).drop(1).map { item ->
        val line = item.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        val m = Regex("""^\*\*(.+?):?\*\*:?\s*(.*)$""").find(line)
        if (m == null) return@map Change("", plain(line))
        // The text follows "Title:" in the changelog; under the title it's a sentence of its own
        Change(plain(m.groupValues[1]), plain(m.groupValues[2]).replaceFirstChar { it.uppercase() })
    }

    // Links as their text, and no code marks
    private fun plain(s: String) = s.replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1").replace("`", "").replace("**", "")
}
