package com.tokimusic.app.ui.search

import org.json.JSONArray
import org.json.JSONObject

internal data class SearchHistoryEntry(val query: String, val filter: SearchFilter)
private const val MAX_SEARCH_HISTORY = 12

internal fun pushSearchHistory(
    history: List<SearchHistoryEntry>,
    entry: SearchHistoryEntry,
): List<SearchHistoryEntry> {
    val clean = entry.copy(query = entry.query.trim())
    if (clean.query.isEmpty()) return history
    return (listOf(clean) + history.filterNot {
        it.filter == clean.filter && it.query.equals(clean.query, ignoreCase = true)
    }).take(MAX_SEARCH_HISTORY)
}

internal fun decodeSearchHistory(json: String): List<SearchHistoryEntry> {
    val array = runCatching { JSONArray(json) }.getOrElse { return emptyList() }
    return buildList {
        for (index in 0 until array.length()) {
            if (size >= MAX_SEARCH_HISTORY) break
            val record = array.optJSONObject(index) ?: continue
            val query = record.optString("query").trim().takeIf { it.isNotEmpty() } ?: continue
            val filter = SearchFilter.entries.firstOrNull { it.name == record.optString("scope") } ?: continue
            add(SearchHistoryEntry(query, filter))
        }
    }
}

internal fun encodeSearchHistory(history: List<SearchHistoryEntry>): String =
    JSONArray().apply {
        history.take(MAX_SEARCH_HISTORY).forEach { entry ->
            put(JSONObject().put("query", entry.query).put("scope", entry.filter.name))
        }
    }.toString()
