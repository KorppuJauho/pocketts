package io.github.korppujauho.pocketts

import io.github.korppujauho.pocketts.ui.SETTINGS_INDEX
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every setting in SettingsDialog.kt can be found by Settings' search: a new one needs its line in SETTINGS_INDEX. */
class SettingsIndexTest {
    private val source = File("src/main/kotlin/io/github/korppujauho/pocketts/ui/SettingsDialog.kt").readText()

    private fun id(name: String) = R.string::class.java.getField(name).getInt(null)

    @Test
    fun everySettingIsSearchable() {
        // A section's, group's, switch's or checkbox's name (also on the next line), and the few rows that name themselves as "title"
        val titles = Regex("""\b(?:Section|Group|Toggle|Check)\(\s*(?:label\s*=\s*)?stringResource\(R\.string\.(\w+)\)""").findAll(source).map { it.groupValues[1] } +
            Regex("""val title = stringResource\(R\.string\.(\w+)\)""").findAll(source).map { it.groupValues[1] }
        val names = titles.toSet()
        assertTrue("found too few settings in the source: $names", names.size > 25)
        val indexed = SETTINGS_INDEX.map { it.title }.toSet()
        val missing = names.filter { id(it) !in indexed }
        assertEquals("settings missing from SETTINGS_INDEX", emptyList<String>(), missing)
    }

    @Test
    fun eachSettingOnce() {
        assertEquals(SETTINGS_INDEX.size, SETTINGS_INDEX.map { it.title }.toSet().size)
        assertTrue(SETTINGS_INDEX.all { it.tab in 0..4 })
    }
}
