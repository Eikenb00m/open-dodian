@file:OptIn(UncheckedType::class)

package org.rsmod.content.other.staffcommands

import dev.openrune.types.util.UncheckedType
import org.rsmod.game.inv.InvObj

internal object ItemRemoval {
    /**
     * Takes up to [amount] of [objId] from [slots], emptying or shrinking stacks in slot order.
     * [onSlotChanged] is called for every slot that was touched. Returns how many were taken.
     */
    fun take(
        slots: Array<InvObj?>,
        objId: Int,
        amount: Int,
        onSlotChanged: (Int) -> Unit = {},
    ): Int {
        if (amount <= 0) {
            return 0
        }
        var remaining = amount
        for (slot in slots.indices) {
            if (remaining == 0) {
                break
            }
            val obj = slots[slot] ?: continue
            if (obj.id != objId) {
                continue
            }
            val taken = minOf(obj.count, remaining)
            slots[slot] = if (taken == obj.count) null else InvObj(objId, obj.count - taken, obj.vars)
            remaining -= taken
            onSlotChanged(slot)
        }
        return amount - remaining
    }

    fun count(slots: Array<InvObj?>, objId: Int): Long =
        slots.sumOf { if (it != null && it.id == objId) it.count.toLong() else 0L }
}
