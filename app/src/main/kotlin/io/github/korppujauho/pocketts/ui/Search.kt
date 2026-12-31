// Part of PocketTS, https://github.com/KorppuJauho/pocketts. Licensed under the GNU GPL v3.0 (see LICENSE), with
// additional terms under its section 7 (see ADDITIONAL_TERMS.md).

package io.github.korppujauho.pocketts.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.korppujauho.pocketts.R
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import java.text.Normalizer
import java.util.Locale

/*
 * Searching the channel list, as TeamSpeak 3's Ctrl+F did: channels and people whose names hold what's typed, found
 * in the list's order and highlighted in place, ▲ ▼ jumping from one to the next.
 */

/** A match in the list: a channel's name, or a person's ([client]) in [channel]. */
data class SearchHit(val channel: Int, val client: Int? = null)

/** What the list's rows need: what's being searched for, and the match jumped to (shown more strongly). */
data class TreeSearch(val query: String, val current: SearchHit?)

private val MARKS = Regex("\\p{Mn}+")

/**
 * [s] in lower case and without accents ("É" as "e", "ö" as "o"), and for each of its characters the index in [s] of
 * the character it came from, so what's found can be marked in [s] itself.
 */
internal fun folded(s: String): Pair<String, IntArray> {
    val out = StringBuilder()
    val from = ArrayList<Int>()
    var i = 0
    while (i < s.length) {
        val cp = s.codePointAt(i)
        val one = String(Character.toChars(cp))
        val plain = MARKS.replace(Normalizer.normalize(one, Normalizer.Form.NFD), "").lowercase(Locale.ROOT)
        for (c in plain) {
            out.append(c)
            from.add(i)
        }
        i += Character.charCount(cp)
    }
    return out.toString() to from.toIntArray()
}

/** Where [query] is in [text], ignoring case and accents, as ranges of [text]; none when [query] is blank. */
fun matchRanges(text: String, query: String): List<IntRange> {
    val q = folded(query.trim()).first
    if (q.isEmpty()) return emptyList()
    val (t, from) = folded(text)
    val found = ArrayList<IntRange>()
    var at = t.indexOf(q)
    while (at >= 0) {
        val start = from[at]
        val lastFrom = from[at + q.length - 1]
        var end = lastFrom + Character.charCount(text.codePointAt(lastFrom))
        // A separate accent mark after the last letter (e + ◌́) belongs to it: marked with it
        while (end < text.length && Character.getType(text.codePointAt(end)) == Character.NON_SPACING_MARK.toInt()) {
            end += Character.charCount(text.codePointAt(end))
        }
        found.add(start until end)
        at = t.indexOf(q, at + q.length)
    }
    return found
}

/** Every match in the list, in its order: each channel's name, then the people in it. Spacers aren't searched. */
fun searchHits(items: List<ChannelItem>, query: String): List<SearchHit> {
    if (query.isBlank()) return emptyList()
    val hits = ArrayList<SearchHit>()
    for (item in items) {
        val ch = item.node.channel
        if (ch.spacer == null && matchRanges(ch.displayName, query).isNotEmpty()) hits.add(SearchHit(ch.id))
        for (c in item.node.clients) {
            if (matchRanges(c.nickname, query).isNotEmpty()) hits.add(SearchHit(ch.id, c.id))
        }
    }
    return hits
}

/** [text] with what [query] finds in it marked (as a browser marks what's found on a page); plain without one. */
@Composable
fun highlighted(text: String, query: String?): AnnotatedString {
    val ranges = if (query.isNullOrBlank()) emptyList() else matchRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val mark = SpanStyle(background = Ts.search, color = Ts.onSearch, fontWeight = FontWeight.Bold)
        for (r in ranges) addStyle(mark, r.first, r.last + 1)
    }
}

/**
 * The row of the match jumped to: tinted while it's the one, after a brighter moment as it's reached, so the eye
 * finds it in a long list.
 */
@Composable
fun Modifier.searchCurrent(current: Boolean): Modifier {
    if (!current) return this
    val glow = remember { Animatable(1f) }
    LaunchedEffect(Unit) { glow.animateTo(0f, tween(900)) }
    val tint = Ts.search
    return background(tint.copy(alpha = 0.18f + 0.32f * glow.value))
}

/**
 * The search over the channel list, in the header's place: the field (focused, with the keyboard), how many it found
 * and which one is shown, ▲ ▼ to the previous and next, and ✕ to close. The keyboard's Search key goes to the next.
 */
@Composable
fun SearchBar(
    query: String,
    onQuery: (String) -> Unit,
    found: Int,
    at: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) = NotSmaller {
    // In the header's place: as large as the header ([AppHeader])
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth().height(44.dp).background(Ts.header).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.Filled.Search, contentDescription = null, tint = Ts.muted, modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        androidx.compose.foundation.layout.Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
            val hint = stringResource(R.string.search_hint)
            if (query.isEmpty()) Text(hint, color = Ts.faint, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            androidx.compose.foundation.text.BasicTextField(
                query, onQuery, singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Ts.bright, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Ts.accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onNext() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = hint },
            )
        }
        if (query.isNotBlank()) {
            // Read out as it changes, in words: "Match 3 of 7", or that there's none
            val said = if (found == 0) stringResource(R.string.search_none) else stringResource(R.string.search_count_a11y, at + 1, found)
            Text(
                stringResource(R.string.search_count, if (found == 0) 0 else at + 1, found),
                color = if (found == 0) Ts.red else Ts.muted, fontSize = 13.sp, maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp).semantics {
                    contentDescription = said
                    liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                },
            )
        }
        val some = found > 0
        HeaderButton(androidx.compose.material.icons.Icons.Filled.KeyboardArrowUp, stringResource(R.string.search_previous), tint = if (some) Ts.text else Ts.faint) {
            if (some) onPrevious()
        }
        HeaderButton(androidx.compose.material.icons.Icons.Filled.KeyboardArrowDown, stringResource(R.string.search_next), tint = if (some) Ts.text else Ts.faint) {
            if (some) onNext()
        }
        HeaderButton(androidx.compose.material.icons.Icons.Filled.Close, stringResource(R.string.search_close), onClick = onClose)
    }
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(1.dp).background(Ts.hairline))
}
