package org.rsmod.content.other.lootingbag

import dev.openrune.rscm.RSCM.asRSCM
import dev.openrune.rscm.RSCMType
import org.rsmod.api.area.checker.isInWildernessBasic
import org.rsmod.api.invtx.add
import org.rsmod.api.invtx.invTransaction
import org.rsmod.api.invtx.select
import org.rsmod.api.player.output.UpdateInventory
import org.rsmod.api.player.protect.ProtectedAccess
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.Inventory
import org.rsmod.game.type.getInvObj
import org.rsmod.objtx.isOk

/**
 * The looting bag (https://oldschool.runescape.wiki/w/Looting_bag): the carried obj says whether
 * the bag is open, and what it holds lives in the cache's own `inv.looting_bag`.
 */
public object LootingBag {
    public const val BAG: String = "obj.looting_bag"
    public const val OPEN_BAG: String = "obj.looting_bag_open"
    public const val INV: String = "inv.looting_bag"

    private const val BANK = "inv.bank"
    private val BAGS = listOf(BAG, OPEN_BAG)

    public fun contents(player: Player): Inventory = player.invMap.getOrPut(INV)

    public fun isOpen(player: Player): Boolean = OPEN_BAG in player.inv

    public fun owns(player: Player): Boolean {
        val bank = player.invMap[BANK]
        return BAGS.any { it in player.inv || bank != null && it in bank }
    }

    /** Puts every one of [objs] into the bag, or nothing when it can't hold them all. */
    public fun add(player: Player, objs: List<InvObj>): Boolean {
        val bag = contents(player)
        return player
            .invTransaction(bag) {
                val into = select(bag)
                for (obj in objs) {
                    add(into, obj.id, obj.count)
                }
            }
            .success
    }

    /**
     * Moves up to [count] of the obj in inventory [slot] into the bag. Only works in the
     * Wilderness, and never moves the bag itself or anything untradeable.
     */
    public fun deposit(access: ProtectedAccess, slot: Int, count: Int): Boolean {
        val inv = access.inv
        val obj = inv[slot]
        if (obj == null) {
            UpdateInventory.resendSlot(inv, 0)
            return false
        }
        if (!access.player.coords.isInWildernessBasic()) {
            access.mes(OUTSIDE_WILDERNESS)
            return false
        }
        if (obj.id in bagIds) {
            access.mes(BAGCEPTION)
            return false
        }
        if (!getInvObj(obj).tradeable) {
            access.mes(UNTRADEABLE)
            return false
        }
        val bag = contents(access.player)
        val moved =
            access.invMoveFromSlot(from = inv, into = bag, fromSlot = slot, count = count, strict = false)
        if (!moved[0].isOk()) {
            access.mes(BAG_FULL)
            return false
        }
        return true
    }

    private val bagIds: Set<Int> by lazy {
        BAGS.mapTo(hashSetOf()) { it.asRSCM(RSCMType.OBJ) }
    }

    // UNVERIFIED: wording guessed, except bagception.
    private const val OUTSIDE_WILDERNESS = "You can only add items to the bag in the Wilderness."
    private const val UNTRADEABLE = "You can't put that item in the looting bag."
    private const val BAGCEPTION = "You may be surprised to learn that bagception is not permitted."
    private const val BAG_FULL = "Your looting bag is full."
}
