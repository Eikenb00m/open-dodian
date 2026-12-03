package org.rsmod.content.other.playercommands

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType

internal object ItemLookup {
    private val itemsById: List<ItemServerType> by lazy {
        ServerCacheManager.getItems().values.sortedBy { it.id }
    }

    fun find(query: String): ItemServerType? = findByName(query, itemsById) { it.name }
}

/**
 * Returns the first candidate whose name equals [query] ignoring case, or else the first whose name
 * contains it. Candidates are checked in the order given, so pass them sorted by id to pick the
 * base item over its noted or placeholder variants.
 */
internal fun <T> findByName(query: String, candidates: Iterable<T>, nameOf: (T) -> String?): T? {
    val wanted = query.trim()
    if (wanted.isEmpty()) {
        return null
    }
    val named =
        candidates.mapNotNull { candidate ->
            val name = nameOf(candidate)?.trim()
            if (name.isNullOrEmpty() || name.equals("null", ignoreCase = true)) {
                null
            } else {
                candidate to name
            }
        }
    named.firstOrNull { (_, name) -> name.equals(wanted, ignoreCase = true) }?.let {
        return it.first
    }
    return named.firstOrNull { (_, name) -> name.contains(wanted, ignoreCase = true) }?.first
}
