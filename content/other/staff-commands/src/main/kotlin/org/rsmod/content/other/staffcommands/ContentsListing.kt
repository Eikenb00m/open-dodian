@file:OptIn(UncheckedType::class)

package org.rsmod.content.other.staffcommands

import dev.openrune.types.util.UncheckedType
import org.rsmod.game.inv.InvObj

internal object ContentsListing {
    const val PAGE_SIZE = 25

    data class Page(val page: Int, val pages: Int, val lines: List<String>)

    /** One line per distinct obj, in first-seen slot order, with its summed count. */
    fun entries(slots: Array<InvObj?>, nameOf: (Int) -> String?): List<String> {
        val totals = LinkedHashMap<Int, Long>()
        for (obj in slots) {
            if (obj != null) {
                totals.merge(obj.id, obj.count.toLong(), Long::plus)
            }
        }
        return totals.map { (id, count) -> "${nameOf(id) ?: "obj $id"} x $count" }
    }

    fun page(entries: List<String>, requested: Int): Page {
        val pages = maxOf(1, (entries.size + PAGE_SIZE - 1) / PAGE_SIZE)
        val page = requested.coerceIn(1, pages)
        val from = (page - 1) * PAGE_SIZE
        return Page(page, pages, entries.drop(from).take(PAGE_SIZE))
    }
}
