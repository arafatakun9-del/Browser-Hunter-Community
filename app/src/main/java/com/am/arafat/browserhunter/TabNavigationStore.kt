package com.am.arafat.browserhunter

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

internal data class TabNavigationState(val entries: List<List<String>>, val indices: List<Int>)

/** Bounded top-level URL history. Page contents, cookies, forms and screenshots are never serialized. */
internal object TabNavigationStore {
    const val MAX_TABS = 4
    const val MAX_ENTRIES_PER_TAB = 30
    const val MAX_TOTAL_ENTRIES = 80
    private const val MAX_URL_LENGTH = 4096

    fun restore(raw: String?, currentUrls: List<String>): TabNavigationState {
        val fallback = currentUrls.take(MAX_TABS).map { url ->
            safeUrl(url).let { if (it.isBlank()) emptyList() else listOf(it) }
        }
        val root = try { JSONObject(raw ?: "") } catch (_: Exception) { return fromEntries(fallback) }
        val tabs = root.optJSONArray("tabs") ?: return fromEntries(fallback)
        val decoded = buildList {
            for (i in 0 until minOf(tabs.length(), MAX_TABS)) {
                val urls = tabs.optJSONObject(i)?.optJSONArray("urls") ?: JSONArray()
                add(buildList {
                    for (j in 0 until minOf(urls.length(), MAX_ENTRIES_PER_TAB)) {
                        safeUrl(urls.optString(j)).takeIf { it.isNotBlank() }?.let(::add)
                    }
                })
            }
        }.toMutableList()
        while (decoded.size < fallback.size) decoded.add(fallback[decoded.size])
        val bounded = enforceTotalBudget(decoded.take(MAX_TABS))
        val indices = bounded.indices.map { i ->
            val requested = tabs.optJSONObject(i)?.optInt("index", bounded[i].lastIndex) ?: bounded[i].lastIndex
            requested.coerceIn(-1, (bounded[i].size - 1).coerceAtLeast(-1))
        }
        return TabNavigationState(bounded, indices)
    }

    fun record(state: TabNavigationState, tabIndex: Int, rawUrl: String, historyTraversal: Boolean): TabNavigationState {
        if (tabIndex !in state.entries.indices) return state
        val url = safeUrl(rawUrl)
        if (url.isBlank()) return state
        val entries = state.entries.map { it.toMutableList() }.toMutableList()
        val indices = state.indices.toMutableList()
        val current = entries[tabIndex]
        val index = indices.getOrElse(tabIndex) { -1 }
        if (historyTraversal) {
            val found = current.indexOf(url)
            if (found >= 0) indices[tabIndex] = found
            else {
                current.add(url)
                if (current.size > MAX_ENTRIES_PER_TAB) current.removeAt(0)
                indices[tabIndex] = current.lastIndex
            }
        } else if (current.getOrNull(index) != url) {
            while (current.lastIndex > index && index >= 0) current.removeAt(current.lastIndex)
            current.add(url)
            if (current.size > MAX_ENTRIES_PER_TAB) current.removeAt(0)
            indices[tabIndex] = current.lastIndex
        }
        return normalize(TabNavigationState(entries, indices))
    }

    fun move(state: TabNavigationState, tabIndex: Int, direction: Int): String? {
        if (tabIndex !in state.entries.indices || direction !in -1..1 || direction == 0) return null
        return state.entries[tabIndex].getOrNull(state.indices.getOrElse(tabIndex) { -1 } + direction)
    }

    fun resetTab(state: TabNavigationState, tabIndex: Int): TabNavigationState {
        if (tabIndex !in state.entries.indices) return state
        val entries = state.entries.map { it.toList() }.toMutableList()
        val indices = state.indices.toMutableList()
        entries[tabIndex] = emptyList()
        indices[tabIndex] = -1
        return TabNavigationState(entries, indices)
    }

    fun ensureTabCount(state: TabNavigationState, count: Int): TabNavigationState {
        val entries = state.entries.take(MAX_TABS).map { it.toList() }.toMutableList()
        val indices = state.indices.take(MAX_TABS).toMutableList()
        while (entries.size < count.coerceIn(1, MAX_TABS)) {
            entries.add(emptyList())
            indices.add(-1)
        }
        return TabNavigationState(entries, indices)
    }

    fun removeTab(state: TabNavigationState, tabIndex: Int): TabNavigationState {
        if (tabIndex !in state.entries.indices) return state
        val entries = state.entries.map { it.toList() }.toMutableList()
        val indices = state.indices.toMutableList()
        entries.removeAt(tabIndex)
        indices.removeAt(tabIndex)
        if (entries.isEmpty()) { entries.add(emptyList()); indices.add(-1) }
        return TabNavigationState(entries, indices)
    }

    fun encode(state: TabNavigationState): String {
        val root = JSONObject()
        val tabs = JSONArray()
        for (i in 0 until minOf(state.entries.size, MAX_TABS)) {
            val tab = JSONObject()
            val urls = JSONArray()
            state.entries[i].take(MAX_ENTRIES_PER_TAB).forEach { safeUrl(it).takeIf { value -> value.isNotBlank() }?.let(urls::put) }
            tab.put("urls", urls)
            tab.put("index", state.indices.getOrElse(i) { -1 }.coerceIn(-1, (urls.length() - 1).coerceAtLeast(-1)))
            tabs.put(tab)
        }
        root.put("version", 1)
        root.put("tabs", tabs)
        return root.toString()
    }

    private fun fromEntries(entries: List<List<String>>) =
        normalize(TabNavigationState(entries, entries.map { it.lastIndex }))

    private fun normalize(state: TabNavigationState): TabNavigationState {
        val entries = enforceTotalBudget(state.entries.take(MAX_TABS))
        val indices = entries.indices.map { i ->
            state.indices.getOrElse(i) { entries[i].lastIndex }
                .coerceIn(-1, (entries[i].size - 1).coerceAtLeast(-1))
        }
        return TabNavigationState(entries, indices)
    }

    private fun enforceTotalBudget(source: List<List<String>>): List<List<String>> {
        val result = source.map { it.takeLast(MAX_ENTRIES_PER_TAB).toMutableList() }.toMutableList()
        var total = result.sumOf { it.size }
        while (total > MAX_TOTAL_ENTRIES) {
            val oldest = result.indexOfFirst { it.isNotEmpty() }
            if (oldest < 0) break
            result[oldest].removeAt(0)
            total--
        }
        return result.map { it.toList() }
    }

    private fun safeUrl(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty() || value.length > MAX_URL_LENGTH) return ""
        val uri = try { URI(value) } catch (_: Exception) { return "" }
        return if (uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank()) value else ""
    }
}
