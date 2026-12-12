package org.rsmod.content.minigames.duelarena

import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.invTransfer
import org.rsmod.api.invtx.select
import org.rsmod.api.invtx.transfer
import org.rsmod.game.entity.Player
import org.rsmod.game.entity.PlayerPersistenceHints
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj

const val STAKE_INV = "inv.duel_stake"
const val PENDING_INV = "inv.duel_pending"

val Player.stakeInv: Inventory
    get() = invMap.getOrPut(STAKE_INV)

val Player.pendingInv: Inventory
    get() = invMap.getOrPut(PENDING_INV)

/**
 * Every movement of staked items is a single [invTransaction]: it either completes in full or
 * leaves all inventories untouched. The stake lives in a persistent inventory, so a crash between
 * two ticks never loses it; [returnStake] hands it back on the next login.
 */
object DuelStakes {
    fun isTradeable(obj: InvObj): Boolean = getInvObj(obj).tradeable

    fun offer(player: Player, invSlot: Int, count: Int): Boolean {
        val obj = player.inv[invSlot] ?: return false
        if (count < 1 || !isTradeable(obj)) {
            return false
        }
        val result =
            player.invTransfer(
                from = player.inv,
                fromSlot = invSlot,
                count = count,
                into = player.stakeInv,
                strict = true,
            )
        if (result.success) {
            PlayerPersistenceHints.notify(player)
        }
        return result.success
    }

    fun remove(player: Player, stakeSlot: Int, count: Int): Boolean {
        if (count < 1 || player.stakeInv[stakeSlot] == null) {
            return false
        }
        val result =
            player.invTransfer(
                from = player.stakeInv,
                fromSlot = stakeSlot,
                count = count,
                into = player.inv,
                strict = true,
            )
        if (result.success) {
            PlayerPersistenceHints.notify(player)
        }
        return result.success
    }

    fun totalCount(inv: Inventory): Long = inv.objs.sumOf { (it?.count ?: 0).toLong() }

    fun snapshot(inv: Inventory): Map<Int, Long> {
        val totals = HashMap<Int, Long>()
        for (obj in inv.objs) {
            if (obj != null) {
                totals.merge(obj.id, obj.count.toLong(), Long::plus)
            }
        }
        return totals
    }

    /** Free inventory slots [receiver] needs to hold everything in [stakes] next to what it has. */
    fun slotsNeeded(receiver: Player, vararg stakes: Inventory): Int {
        val stackIds = HashSet<Int>()
        var slots = 0
        for (stake in stakes) {
            for (obj in stake.objs) {
                if (obj == null) continue
                val stackable = getInvObj(obj).stackable
                if (!stackable) {
                    slots++
                } else if (stackIds.add(obj.id) && receiver.inv.objs.none { it?.id == obj.id }) {
                    slots++
                }
            }
        }
        return slots
    }

    /**
     * Moves every stake slot into [receiver]. First as one all-or-nothing transaction into the
     * inventory; when that does not fit, slot by slot into the inventory and the rest into
     * [Player.pendingInv], which keeps it for the player until there is room.
     */
    fun deliver(receiver: Player, vararg stakes: Inventory) {
        val sources = stakes.filter { it.isNotEmpty() }
        if (sources.isEmpty()) {
            return
        }
        val whole =
            receiver.invTransaction(receiver.inv, null) {
                val into = select(receiver.inv)
                for (stake in sources) {
                    val from = select(stake)
                    for (slot in stake.indices) {
                        val obj = stake[slot] ?: continue
                        transfer(from, slot, obj.count, into, strict = true)
                    }
                }
            }
        if (!whole.success) {
            for (stake in sources) {
                for (slot in stake.indices) {
                    val obj = stake[slot] ?: continue
                    val toInv =
                        receiver.invTransfer(stake, slot, obj.count, receiver.inv, strict = true)
                    if (!toInv.success) {
                        receiver.invTransfer(stake, slot, obj.count, receiver.pendingInv, strict = true)
                    }
                }
            }
        }
        PlayerPersistenceHints.notify(receiver)
    }

    /** Pending items that now fit in the inventory; returns how many slots are still waiting. */
    fun settlePending(player: Player): Int {
        val pending = player.pendingInv
        if (pending.isEmpty()) {
            return 0
        }
        for (slot in pending.indices) {
            val obj = pending[slot] ?: continue
            player.invTransfer(pending, slot, obj.count, player.inv, strict = true)
        }
        PlayerPersistenceHints.notify(player)
        return pending.occupiedSpace()
    }

    fun describe(inv: Inventory): String {
        val parts =
            inv.objs.filterNotNull().groupBy { it.id }.map { (id, objs) ->
                "${getInvObj(objs.first()).name} x${objs.sumOf { it.count.toLong() }}"
            }
        return parts.joinToString(", ").ifEmpty { "nothing" }
    }

    /** Machine-readable form for the duel log: `id:count` pairs. */
    fun encode(inv: Inventory): String =
        snapshot(inv).entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}
