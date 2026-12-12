package org.rsmod.api.player.worn

import dev.openrune.ServerCacheManager
import dev.openrune.types.ItemServerType
import dev.openrune.util.Wearpos
import org.rsmod.api.player.back
import org.rsmod.api.player.vars.VarPlayerIntMapSetter
import org.rsmod.game.entity.Player
import org.rsmod.game.inv.InvObj
import org.rsmod.game.inv.isType

/**
 * State of Dizana's quiver: the extra ammunition slot (kept in two varps the client draws from)
 * and the sunfire charges. Slot interaction lives in the `dizanas-quiver` content module and the
 * stored-ammo firing rule in `DizanasQuiverAmmo`.
 */
public object DizanasQuiver {
    public const val AMMO_OBJ: String = "varp.dizanas_quiver_temp_ammo"
    public const val AMMO_AMOUNT: String = "varp.dizanas_quiver_temp_ammo_amount"
    public const val CHARGES: String = "varbit.charges_dizanas_quiver_quantity"

    public const val MAX_CHARGES: Int = 20_000

    public val UNCHARGED: List<String> =
        listOf("obj.dizanas_quiver_uncharged", "obj.dizanas_quiver_uncharged_trouver")

    public val CHARGED: List<String> =
        listOf("obj.dizanas_quiver_charged", "obj.dizanas_quiver_charged_trouver")

    /** The blessed quiver and the max cape combination never run out of sunfire. */
    public val BLESSED: List<String> =
        listOf(
            "obj.dizanas_quiver_infinite",
            "obj.dizanas_quiver_infinite_trouver",
            "obj.skillcape_max_dizanas",
            "obj.skillcape_max_dizanas_trouver",
        )

    public val ALL: List<String> = UNCHARGED + CHARGED + BLESSED

    public fun isQuiver(obj: InvObj?): Boolean = ALL.any { obj.isType(it) }

    public fun isWorn(player: Player): Boolean = isQuiver(player.back)

    public fun isCarried(player: Player): Boolean =
        isWorn(player) || ALL.any { it in player.inv }

    public fun storedType(player: Player): ItemServerType? {
        val id = player.vars[AMMO_OBJ]
        if (id <= 0 || player.vars[AMMO_AMOUNT] <= 0) {
            return null
        }
        return ServerCacheManager.getItem(id)
    }

    public fun storedAmount(player: Player): Int =
        if (storedType(player) == null) 0 else player.vars[AMMO_AMOUNT]

    public fun setStored(player: Player, objId: Int, amount: Int) {
        val empty = amount <= 0 || objId <= 0
        VarPlayerIntMapSetter.set(player, AMMO_OBJ, if (empty) -1 else objId)
        VarPlayerIntMapSetter.set(player, AMMO_AMOUNT, if (empty) 0 else amount)
    }

    /** Only arrows and bolts fit; javelins, darts and thrown weapons do not. */
    public fun isStorable(type: ItemServerType): Boolean =
        type.isCategoryType("category.arrows") ||
            type.isCategoryType("category.dragon_arrow") ||
            type.isCategoryType("category.crossbow_bolt")

    public fun hasSunfire(player: Player): Boolean {
        val back = player.back
        return when {
            BLESSED.any { back.isType(it) } -> true
            CHARGED.any { back.isType(it) } -> player.vars[CHARGES] > 0
            else -> false
        }
    }

    /** Spends one sunfire charge from a worn charged quiver; the quiver turns uncharged at zero. */
    public fun spendCharge(player: Player) {
        val back = player.back ?: return
        val index = CHARGED.indexOfFirst { back.isType(it) }
        if (index < 0) {
            return
        }
        val charges = player.vars[CHARGES]
        if (charges <= 0) {
            return
        }
        VarPlayerIntMapSetter.set(player, CHARGES, charges - 1)
        if (charges - 1 == 0) {
            player.worn[Wearpos.Back.slot] = InvObj(UNCHARGED[index])
        }
    }
}
