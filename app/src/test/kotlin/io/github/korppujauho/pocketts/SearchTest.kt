package io.github.korppujauho.pocketts

import io.github.korppujauho.pocketts.ui.SearchHit
import io.github.korppujauho.pocketts.ui.flattenTree
import io.github.korppujauho.pocketts.ui.matchRanges
import io.github.korppujauho.pocketts.ui.searchHits
import org.junit.Assert.assertEquals
import org.junit.Test

/** Finding channels and people in the list, as TeamSpeak 3's Ctrl+F did: case and accents don't matter. */
class SearchTest {
    @Test
    fun foundInTheNameItself() {
        assertEquals(listOf(0..2), matchRanges("Squad 1", "SQU"))
        assertEquals(listOf(4..4), matchRanges("Jamie", "e"))
        assertEquals(listOf(0..0, 1..1, 2..2), matchRanges("aaa", "a"))
        assertEquals(emptyList<IntRange>(), matchRanges("Jamie", "x"))
        // Nothing typed (or only spaces) finds nothing, rather than everything
        assertEquals(emptyList<IntRange>(), matchRanges("Jamie", "  "))
    }

    @Test
    fun accentsAndCapitalsDontMatter() {
        assertEquals(listOf(0..5), matchRanges("Café Ö", "cafe o"))
        assertEquals(listOf(0..4), matchRanges("jamie", "JÁMIE"))
        // A name written with a separate accent mark (e + ◌́) is marked whole
        assertEquals(listOf(0..4), matchRanges("Cafe\u0301", "café"))
    }

    @Test
    fun marksTheRightPartAfterAnEmoji() {
        // An emoji is two characters in the name: the mark still lands on "Gam"
        assertEquals(listOf(3..5), matchRanges("\uD83C\uDFAE Gaming", "gam"))
    }

    @Test
    fun peopleAndChannelsInTheListsOrder() {
        val items = flattenTree(Example.state().tree)
        val m = Example.state()
        fun name(h: SearchHit) = h.client?.let { m.client(it)!!.nickname } ?: m.channel(h.channel)!!.name
        // A channel's name first, then the people in it, channel by channel down the list
        assertEquals(listOf("Jamie", "Gaming", "Sam"), searchHits(items, "am").map(::name))
        assertEquals(listOf("Squad 1", "Squad 2"), searchHits(items, "squad").map(::name))
    }

    @Test
    fun spacersArentSearched() {
        val items = flattenTree(Example.state().tree)
        assertEquals(emptyList<SearchHit>(), searchHits(items, "Lobbies"))
        assertEquals(emptyList<SearchHit>(), searchHits(items, "-="))
    }
}
