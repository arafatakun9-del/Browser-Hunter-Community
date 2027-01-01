package com.am.arafat.browserhunter

/** Small, deterministic filtering policy shared by Bookmarks and History. */
internal object SavedItemsPolicy {
    fun filter(items: List<String>, query: String): List<String> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return items.toList()
        return items.filter { it.contains(normalizedQuery, ignoreCase = true) }
    }
}
